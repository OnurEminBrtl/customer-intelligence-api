$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
$settings = Start-ProjectDatabase -ClusterPath (Join-Path $ProjectRoot '.local\development') -DatabaseName customer_intelligence -Port 55432
# Generate local-only login credentials once. Never put them in source or browser storage.
$authPath = Join-Path $ProjectRoot '.local\development\auth.json'
if (-not (Test-Path -LiteralPath $authPath)) {
    $localAuth = @{ adminPassword = [guid]::NewGuid().ToString('N'); readerPassword = [guid]::NewGuid().ToString('N') }
    [IO.File]::WriteAllText($authPath, ($localAuth | ConvertTo-Json))
}
$localAuth = Get-Content -LiteralPath $authPath -Raw | ConvertFrom-Json
$previous = @{}
foreach ($name in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'AUTH_ADMIN_PASSWORD', 'AUTH_READER_PASSWORD')) { $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
try {
    if (-not $env:AUTH_ADMIN_PASSWORD) { $env:AUTH_ADMIN_PASSWORD = $localAuth.adminPassword }
    if (-not $env:AUTH_READER_PASSWORD) { $env:AUTH_READER_PASSWORD = $localAuth.readerPassword }
    Write-Output 'Local login users: admin / reader. Passwords are in ignored .local/development/auth.json.'
    $env:DB_URL = $settings.url
    $env:DB_USERNAME = $settings.username
    $env:DB_PASSWORD = $settings.password
    Push-Location $ProjectRoot
    try {
        & .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=development'
        if ($LASTEXITCODE -ne 0) { throw 'Application run failed.' }
    } finally { Pop-Location }
} finally {
    foreach ($name in $previous.Keys) { [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process') }
}
