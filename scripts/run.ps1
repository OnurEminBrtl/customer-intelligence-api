$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
$settings = Start-ProjectDatabase -ClusterPath (Join-Path $ProjectRoot '.local\development') -DatabaseName customer_intelligence -Port 55432
$previous = @{}
foreach ($name in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')) { $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
try {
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
