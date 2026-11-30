# Shared helpers for the newly installed, project-local PostgreSQL only.
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$PostgresBin = Join-Path $ProjectRoot '.tools\postgresql-17.12-2\pgsql\bin'

function Assert-ProjectPostgres {
    if (-not (Test-Path -LiteralPath (Join-Path $PostgresBin 'initdb.exe'))) {
        throw 'Project-local PostgreSQL 17.12 is missing. See README installation instructions. No system PostgreSQL fallback is used.'
    }
}

function Invoke-ProjectPgCtl {
    param([string]$ClusterPath, [string]$Action, [int]$Port)
    $data = Join-Path $ClusterPath 'data'
    $arguments = @('-D', ('"' + $data + '"'), '-w', '-t', '90')
    if ($Action -eq 'start') {
        $arguments += @('-l', ('"' + (Join-Path $ClusterPath 'server.log') + '"'),
                '-o', ('"-h 127.0.0.1 -p ' + $Port + ' -c log_min_error_statement=panic -c log_error_verbosity=terse"'), 'start')
    } else {
        $arguments += @('-m', 'fast', 'stop')
    }
    $control = Start-Process -FilePath (Join-Path $PostgresBin 'pg_ctl.exe') -ArgumentList $arguments `
        -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $ClusterPath 'control.log') `
        -RedirectStandardError (Join-Path $ClusterPath 'control-error.log')
    if (-not $control.WaitForExit(100000)) { throw 'pg_ctl did not finish within 100 seconds.' }
    if ($control.ExitCode -ne 0) { throw "pg_ctl $Action failed. Inspect ignored logs under $ClusterPath." }
}

function Start-ProjectDatabase {
    param([string]$ClusterPath, [string]$DatabaseName, [int]$Port)
    Assert-ProjectPostgres
    $connectionPath = Join-Path $ClusterPath 'connection.json'
    if (Test-Path -LiteralPath $connectionPath) {
        $settings = Get-Content -LiteralPath $connectionPath -Raw | ConvertFrom-Json
        & (Join-Path $PostgresBin 'pg_ctl.exe') -D (Join-Path $ClusterPath 'data') status *> $null
        if ($LASTEXITCODE -ne 0) { Invoke-ProjectPgCtl -ClusterPath $ClusterPath -Action start -Port $settings.port }
        return $settings
    }
    if (Test-Path -LiteralPath $ClusterPath) { throw 'Cluster directory exists without connection metadata; refusing to overwrite it.' }
    New-Item -ItemType Directory -Path $ClusterPath -Force | Out-Null
    $adminPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $appPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $passwordFile = Join-Path $ClusterPath 'admin-password.txt'
    [System.IO.File]::WriteAllText($passwordFile, $adminPassword)
    & (Join-Path $PostgresBin 'initdb.exe') -D (Join-Path $ClusterPath 'data') -U novashop_admin `
        --pwfile=$passwordFile --auth=scram-sha-256 --encoding=UTF8 --locale=C *> (Join-Path $ClusterPath 'initdb.log')
    if ($LASTEXITCODE -ne 0) { throw "initdb failed. Inspect ignored logs under $ClusterPath." }
    Invoke-ProjectPgCtl -ClusterPath $ClusterPath -Action start -Port $Port
    $previousPassword = $env:PGPASSWORD
    $previousOptions = $env:PGOPTIONS
    try {
        $env:PGPASSWORD = $adminPassword
        $env:PGOPTIONS = ''
        # Generated hex passwords and validated fixed database names contain no SQL metacharacters.
        if ($DatabaseName -notin @('customer_intelligence', 'novashop_test')) { throw 'Unexpected database name.' }
        $sql = "CREATE ROLE novashop_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '$appPassword';`nCREATE DATABASE $DatabaseName OWNER novashop_app;"
        $sql | & (Join-Path $PostgresBin 'psql.exe') -X -h 127.0.0.1 -p $Port -U novashop_admin -d postgres -v ON_ERROR_STOP=1 *> (Join-Path $ClusterPath 'provision.log')
        if ($LASTEXITCODE -ne 0) { throw "Database provisioning failed. Inspect ignored logs under $ClusterPath." }
        $settings = [pscustomobject]@{
            url = "jdbc:postgresql://127.0.0.1:$Port/$DatabaseName"
            username = 'novashop_app'
            password = $appPassword
            port = $Port
        }
        [System.IO.File]::WriteAllText($connectionPath, ($settings | ConvertTo-Json))
        return $settings
    } finally {
        $env:PGPASSWORD = $previousPassword
        $env:PGOPTIONS = $previousOptions
    }
}

function Stop-ProjectDatabase {
    param([string]$ClusterPath)
    Assert-ProjectPostgres
    $data = Join-Path $ClusterPath 'data'
    if (Test-Path -LiteralPath $data) {
        & (Join-Path $PostgresBin 'pg_ctl.exe') -D $data status *> $null
        if ($LASTEXITCODE -eq 0) { Invoke-ProjectPgCtl -ClusterPath $ClusterPath -Action stop }
    }
}
