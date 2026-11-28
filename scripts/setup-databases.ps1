[CmdletBinding()]
param(
    [string]$HostName = 'localhost',
    [int]$Port = 5432
)

$ErrorActionPreference = 'Stop'
$databaseUser = Read-Host 'PostgreSQL username [postgres]'
if ([string]::IsNullOrWhiteSpace($databaseUser)) { $databaseUser = 'postgres' }
$securePassword = Read-Host 'PostgreSQL password (hidden)' -AsSecureString
$databasePassword = [System.Net.NetworkCredential]::new('', $securePassword).Password
if ([string]::IsNullOrWhiteSpace($databasePassword)) { throw 'The PostgreSQL password cannot be empty.' }

$psql = (Get-Command psql -ErrorAction SilentlyContinue).Source
if (-not $psql) {
    $installRoot = 'C:\Program Files\PostgreSQL'
    if (Test-Path -LiteralPath $installRoot) {
        $psql = Get-ChildItem -LiteralPath $installRoot -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            ForEach-Object { Join-Path $_.FullName 'bin\psql.exe' } |
            Where-Object { Test-Path -LiteralPath $_ } |
            Select-Object -First 1
    }
}
if (-not $psql) { throw 'psql.exe was not found. Add PostgreSQL\bin to PATH and run this script again.' }

$previousPgPassword = $env:PGPASSWORD
try {
    $env:PGPASSWORD = $databasePassword
    $existing = & $psql -h $HostName -p $Port -U $databaseUser -d postgres -t -A -c 'SELECT datname FROM pg_database WHERE datistemplate = false;'
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL connection failed. Check that the server is running and the username/password are correct.' }

    $existingNames = @($existing | ForEach-Object { ([string]$_).Trim() })
    foreach ($name in @('aegis_auth', 'aegis_incident', 'aegis_resource', 'aegis_response')) {
        if ($existingNames -contains $name) {
            Write-Host "$name already exists."
            continue
        }
        & $psql -h $HostName -p $Port -U $databaseUser -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE $name;"
        if ($LASTEXITCODE -ne 0) { throw "Could not create $name." }
        Write-Host "Created $name."
    }
    Write-Host 'PostgreSQL setup is ready for Aegis.'
}
finally {
    if ($null -eq $previousPgPassword) { Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue }
    else { $env:PGPASSWORD = $previousPgPassword }
    $databasePassword = $null
    $securePassword = $null
}
