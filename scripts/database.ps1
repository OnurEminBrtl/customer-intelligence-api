param([ValidateSet('Start', 'Stop', 'Status')][string]$Action = 'Status')
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Postgres.ps1')
$cluster = Join-Path $ProjectRoot '.local\development'
if ($Action -eq 'Start') {
    $settings = Start-ProjectDatabase -ClusterPath $cluster -DatabaseName customer_intelligence -Port 55432
    Write-Output "Development database ready at $($settings.url), user $($settings.username)."
    Write-Output 'Credentials are in ignored .local/development/connection.json; do not share or commit that file.'
} elseif ($Action -eq 'Stop') {
    Stop-ProjectDatabase -ClusterPath $cluster
    Write-Output 'Project development database stopped; data preserved.'
} else {
    Assert-ProjectPostgres
    if (-not (Test-Path -LiteralPath (Join-Path $cluster 'data'))) { Write-Output 'Development database has not been initialized.'; exit 0 }
    & (Join-Path $PostgresBin 'pg_ctl.exe') -D (Join-Path $cluster 'data') status
}
