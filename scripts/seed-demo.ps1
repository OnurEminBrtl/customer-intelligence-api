$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
$settings = Start-ProjectDatabase -ClusterPath (Join-Path $ProjectRoot '.local\development') -DatabaseName customer_intelligence -Port 55432
$previousPassword = $env:PGPASSWORD
$previousOptions = $env:PGOPTIONS
try {
    $env:PGPASSWORD = $settings.password
    $env:PGOPTIONS = ''
    & (Join-Path $PostgresBin 'psql.exe') -X -h 127.0.0.1 -p 55432 -U $settings.username -d customer_intelligence `
        -v ON_ERROR_STOP=1 --file (Join-Path $ProjectRoot 'demo\seed.sql')
    if ($LASTEXITCODE -ne 0) {
        throw 'Demo load refused or failed. Start the application once to apply migrations; seed only empty customer/order tables. Existing data was not reset.'
    }
    Write-Output 'Loaded 6 synthetic customers and 16 orders. Use referenceDate=2026-06-30 and currency=PLN.'
} finally {
    $env:PGPASSWORD = $previousPassword
    $env:PGOPTIONS = $previousOptions
}
