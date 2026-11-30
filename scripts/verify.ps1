$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
Assert-ProjectPostgres
$localRoot = [System.IO.Path]::GetFullPath((Join-Path $ProjectRoot '.local'))
$cluster = [System.IO.Path]::GetFullPath((Join-Path $localRoot ('test-' + [guid]::NewGuid().ToString('N'))))
if (-not $cluster.StartsWith($localRoot + [System.IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe test cluster path.' }
$listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()
$previous = @{}
foreach ($name in @('TEST_DB_URL', 'TEST_DB_USERNAME', 'TEST_DB_PASSWORD')) { $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
$passed = $false
try {
    $settings = Start-ProjectDatabase -ClusterPath $cluster -DatabaseName novashop_test -Port $port
    $env:TEST_DB_URL = $settings.url
    $env:TEST_DB_USERNAME = $settings.username
    $env:TEST_DB_PASSWORD = $settings.password
    Push-Location $ProjectRoot
    try {
        & .\mvnw.cmd -B -ntp clean verify -Ppostgres-integration
        if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL verification failed. Inspect Maven reports and the ignored test cluster logs.' }
        $passed = $true
    } finally { Pop-Location }
} finally {
    foreach ($name in $previous.Keys) { [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process') }
    Stop-ProjectDatabase -ClusterPath $cluster
    if ($passed) {
        # Only remove this invocation's generated directory after verifying the absolute boundary.
        $resolved = [System.IO.Path]::GetFullPath($cluster)
        if (-not $resolved.StartsWith($localRoot + [System.IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe cleanup target.' }
        Remove-Item -LiteralPath $resolved -Recurse -Force
        Write-Output 'Fresh PostgreSQL verification passed; temporary database stopped and removed.'
    } else {
        Write-Output "Temporary database stopped; diagnostic files retained under $cluster."
    }
}
