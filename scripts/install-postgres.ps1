$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$toolsRoot = Join-Path $projectRoot '.tools'
$destination = Join-Path $toolsRoot 'postgresql-17.12-2'
if (Test-Path -LiteralPath $destination) { throw 'Project-local PostgreSQL directory already exists; refusing to overwrite it.' }
New-Item -ItemType Directory -Path $toolsRoot -Force | Out-Null
$url = 'https://get.enterprisedb.com/postgresql/postgresql-17.12-2-windows-x64-binaries.zip'
$archive = Join-Path $toolsRoot 'postgresql-17.12-2-windows-x64-binaries.zip'
Invoke-WebRequest -Uri ($url + '.sha256') -OutFile ($archive + '.sha256')
Invoke-WebRequest -Uri $url -OutFile $archive
$checksum = Get-Content -LiteralPath ($archive + '.sha256') -Raw
$expected = [regex]::Match($checksum, '(?i)\b[0-9a-f]{64}\b').Value
$actual = (Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash
if (-not $expected -or $actual -ne $expected) { throw 'PostgreSQL SHA-256 verification failed.' }
New-Item -ItemType Directory -Path $destination | Out-Null
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::OpenRead($archive)
try {
    foreach ($entry in $zip.Entries) {
        if ($entry.FullName -notmatch '^pgsql/(bin|lib|share)/' -and $entry.FullName -notmatch '^pgsql/(COPYRIGHT|LICENSE|README)') { continue }
        $target = [System.IO.Path]::GetFullPath((Join-Path $destination $entry.FullName))
        if (-not $target.StartsWith($destination + [System.IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe archive entry.' }
        if ($entry.Name -eq '') { New-Item -ItemType Directory -Path $target -Force | Out-Null; continue }
        New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target)
    }
} finally { $zip.Dispose() }
& (Join-Path $destination 'pgsql\bin\postgres.exe') --version
if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL binary verification failed.' }
Write-Output 'Installed separate project-local PostgreSQL. No system services or PATH settings were changed.'
