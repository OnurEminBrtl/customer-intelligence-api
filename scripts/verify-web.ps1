# Run browser checks against an isolated database and packaged Java API. Never seed development data.
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
$localRoot = [IO.Path]::GetFullPath((Join-Path $ProjectRoot '.local'))
$cluster = [IO.Path]::GetFullPath((Join-Path $localRoot ('web-test-' + [guid]::NewGuid().ToString('N'))))
if (-not $cluster.StartsWith($localRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe test cluster path.' }
foreach ($apiPort in @(8080,5173)) {
    $probe = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,$apiPort)
    try { $probe.Start() } catch { throw "Port $apiPort is in use. Stop your local preview before running this isolated check." } finally { $probe.Stop() }
}
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
$listener.Start(); $dbPort = $listener.LocalEndpoint.Port; $listener.Stop()
$previous = @{}
foreach ($name in @('DB_URL','DB_USERNAME','DB_PASSWORD','AUTH_ADMIN_PASSWORD','AUTH_READER_PASSWORD','WEB_LIVE_API','WEB_ADMIN_PASSWORD','WEB_READER_PASSWORD','PGPASSWORD','PGOPTIONS')) {
    $previous[$name] = [Environment]::GetEnvironmentVariable($name,'Process')
}
$apiProcess = $null
$passed = $false
try {
    $settings = Start-ProjectDatabase -ClusterPath $cluster -DatabaseName novashop_test -Port $dbPort
    $env:DB_URL=$settings.url; $env:DB_USERNAME=$settings.username; $env:DB_PASSWORD=$settings.password
    $env:AUTH_ADMIN_PASSWORD=[guid]::NewGuid().ToString('N'); $env:AUTH_READER_PASSWORD=[guid]::NewGuid().ToString('N')
    $env:WEB_ADMIN_PASSWORD=$env:AUTH_ADMIN_PASSWORD; $env:WEB_READER_PASSWORD=$env:AUTH_READER_PASSWORD; $env:WEB_LIVE_API='1'
    $java = (Get-Command java -ErrorAction Stop).Source
    $jar = Join-Path $ProjectRoot 'target/customer-intelligence-api-0.0.1-SNAPSHOT.jar'
    if (-not (Test-Path -LiteralPath $jar)) { throw 'Run scripts/verify.ps1 first to build the JAR.' }
    $apiProcess = Start-Process -FilePath $java -ArgumentList @('-jar',('"'+$jar+'"'),'--spring.profiles.active=development','--server.port=8080','--server.address=127.0.0.1') -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $cluster 'api.log') -RedirectStandardError (Join-Path $cluster 'api-error.log')
    $ready=$false
    for ($attempt=0; $attempt -lt 60; $attempt++) {
        if ($apiProcess.HasExited) { throw 'Verification API exited. Inspect ignored web-test logs.' }
        try { $null=Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/auth/csrf' -TimeoutSec 2; $ready=$true; break } catch { Start-Sleep -Milliseconds 500 }
    }
    if (-not $ready) { throw 'Verification API was not ready within the allowance.' }
    $env:PGPASSWORD=$settings.password; $env:PGOPTIONS=''
    & (Join-Path $PostgresBin 'psql.exe') -X -h 127.0.0.1 -p $dbPort -U $settings.username -d novashop_test -v ON_ERROR_STOP=1 -f (Join-Path $ProjectRoot 'demo/seed.sql') *> (Join-Path $cluster 'seed.log')
    if ($LASTEXITCODE -ne 0) { throw 'Isolated synthetic seed failed.' }
    Push-Location (Join-Path $ProjectRoot 'web')
    try { & npm run test:e2e; if ($LASTEXITCODE -ne 0) { throw 'Browser verification failed.' } } finally { Pop-Location }
    $passed=$true
} finally {
    if ($apiProcess -and -not $apiProcess.HasExited) { Stop-Process -Id $apiProcess.Id; $apiProcess.WaitForExit() }
    Stop-ProjectDatabase -ClusterPath $cluster
    foreach ($name in $previous.Keys) { [Environment]::SetEnvironmentVariable($name,$previous[$name],'Process') }
    if ($passed) {
        $resolved=[IO.Path]::GetFullPath($cluster)
        if (-not $resolved.StartsWith($localRoot + [IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe cleanup path.' }
        Remove-Item -LiteralPath $resolved -Recurse -Force
        Write-Output 'Isolated web verification passed; owned API and database stopped and test database removed.'
    } else { Write-Output "Stopped owned API/database; diagnostic files retained in $cluster" }
}
