[CmdletBinding()]
param(
    [switch]$IncludeIncidentReplica
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$services = @(
    [pscustomobject]@{ Name = 'discovery-server'; Port = 8761; Database = $null; Jar = 'discovery-server\target\discovery-server-1.0.0-exec.jar' },
    [pscustomobject]@{ Name = 'auth-service'; Port = 8081; Database = 'aegis_auth'; Jar = 'auth-service\target\auth-service-1.0.0-exec.jar' },
    [pscustomobject]@{ Name = 'incident-service'; Port = 8082; Database = 'aegis_incident'; Jar = 'incident-service\target\incident-service-1.0.0-exec.jar' },
    [pscustomobject]@{ Name = 'resource-service'; Port = 8083; Database = 'aegis_resource'; Jar = 'resource-service\target\resource-service-1.0.0-exec.jar' },
    [pscustomobject]@{ Name = 'response-service'; Port = 8084; Database = 'aegis_response'; Jar = 'response-service\target\response-service-1.0.0-exec.jar' },
    [pscustomobject]@{ Name = 'api-gateway'; Port = 8090; Database = $null; Jar = 'api-gateway\target\api-gateway-1.0.0-exec.jar' }
)

if ($IncludeIncidentReplica) {
    $services += [pscustomobject]@{ Name = 'incident-service'; Port = 8085; Database = 'aegis_incident'; Jar = 'incident-service\target\incident-service-1.0.0-exec.jar' }
}

$java = (Get-Command java -ErrorAction SilentlyContinue).Source
if (-not $java) { throw 'Java was not found on PATH. Install a JDK 17 or later, then reopen PowerShell.' }

$missingJars = @($services | Where-Object { -not (Test-Path -LiteralPath (Join-Path $projectRoot $_.Jar)) })
if ($missingJars.Count -gt 0) {
    $maven = Get-Command mvn -ErrorAction SilentlyContinue
    if (-not $maven) {
        throw 'Executable JARs are missing and mvn was not found. Import the root pom.xml in Spring Tool Suite, run Maven > Update Project, then run mvn package and rerun this script.'
    }
    Push-Location $projectRoot
    try {
        & $maven.Source -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'Maven packaging failed. Review the Maven output and fix the build before starting services.' }
    }
    finally { Pop-Location }
}

if (-not (Test-NetConnection -ComputerName localhost -Port 5432 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
    throw 'PostgreSQL is not accepting connections on localhost:5432. Start PostgreSQL, run scripts\setup-databases.ps1, and retry.'
}

function Test-AegisPortInUse([int]$port) {
    $probe = [System.Net.Sockets.TcpClient]::new()
    try {
        $probe.Connect('127.0.0.1', $port)
        return $true
    }
    catch [System.Net.Sockets.SocketException] { return $false }
    finally { $probe.Dispose() }
}

foreach ($service in $services) {
    if (-not (Test-AegisPortInUse ([int]$service.Port))) { continue }
    if ($service.Name -eq 'api-gateway') {
        $candidatePort = 8090
        while (Test-AegisPortInUse $candidatePort) { $candidatePort++ }
        Write-Host "The configured API Gateway port is already in use; using port $candidatePort."
        $service.Port = $candidatePort
        continue
    }
    throw "Port $($service.Port) is already in use. Stop the existing service before starting Aegis."
}

$environmentNames = @('DB_USERNAME', 'DB_PASSWORD', 'DB_URL', 'JWT_SECRET', 'EUREKA_URL', 'SERVER_PORT', 'INITIAL_OFFICIAL_USERNAME', 'INITIAL_OFFICIAL_PASSWORD')
$originalEnvironment = @{}
foreach ($name in $environmentNames) {
    $originalEnvironment[$name] = [pscustomobject]@{ Exists = Test-Path "Env:$name"; Value = (Get-Item "Env:$name" -ErrorAction SilentlyContinue).Value }
}
$started = [System.Collections.Generic.List[object]]::new()
$runStamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$logDirectory = Join-Path $projectRoot ".run\logs\$runStamp"
$stateFile = Join-Path $projectRoot '.run\aegis-processes.json'

try {
    New-Item -ItemType Directory -Path $logDirectory -Force | Out-Null
    $databaseUser = $env:DB_USERNAME
    if ([string]::IsNullOrWhiteSpace($databaseUser)) {
        $databaseUser = Read-Host 'PostgreSQL username [postgres]'
        if ([string]::IsNullOrWhiteSpace($databaseUser)) { $databaseUser = 'postgres' }
    }
    $databasePassword = $env:DB_PASSWORD
    if ([string]::IsNullOrWhiteSpace($databasePassword)) {
        $secureDbPassword = Read-Host 'PostgreSQL password (hidden)' -AsSecureString
        $databasePassword = [System.Net.NetworkCredential]::new('', $secureDbPassword).Password
    }
    if ([string]::IsNullOrWhiteSpace($databasePassword)) { throw 'The PostgreSQL password cannot be empty.' }

    $officialUsername = $env:INITIAL_OFFICIAL_USERNAME
    if ([string]::IsNullOrWhiteSpace($officialUsername)) { $officialUsername = Read-Host 'Initial official username' }
    if ([string]::IsNullOrWhiteSpace($officialUsername)) { throw 'The initial official username cannot be empty.' }
    $officialPassword = $env:INITIAL_OFFICIAL_PASSWORD
    if ([string]::IsNullOrWhiteSpace($officialPassword)) {
        $secureOfficialPassword = Read-Host 'Initial official password (12+ characters, hidden)' -AsSecureString
        $officialPassword = [System.Net.NetworkCredential]::new('', $secureOfficialPassword).Password
    }
    if ($officialPassword.Length -lt 12) { throw 'The initial official password must be at least 12 characters.' }

    $keyBytes = New-Object byte[] 48
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($keyBytes) }
    finally { $random.Dispose() }
    $jwtSecret = [Convert]::ToBase64String($keyBytes)

    $env:DB_USERNAME = $databaseUser
    $env:DB_PASSWORD = $databasePassword
    $env:JWT_SECRET = $jwtSecret
    $env:EUREKA_URL = 'http://localhost:8761/eureka/'

    foreach ($service in $services) {
        $jarPath = Join-Path $projectRoot $service.Jar
        $env:SERVER_PORT = [string]$service.Port
        if ($service.Database) { $env:DB_URL = "jdbc:postgresql://localhost:5432/$($service.Database)" }
        else { Remove-Item Env:DB_URL -ErrorAction SilentlyContinue }

        if ($service.Name -eq 'auth-service') {
            $env:INITIAL_OFFICIAL_USERNAME = $officialUsername
            $env:INITIAL_OFFICIAL_PASSWORD = $officialPassword
        }
        else {
            Remove-Item Env:INITIAL_OFFICIAL_USERNAME -ErrorAction SilentlyContinue
            Remove-Item Env:INITIAL_OFFICIAL_PASSWORD -ErrorAction SilentlyContinue
        }

        $stdout = Join-Path $logDirectory "$($service.Name).out.log"
        $stderr = Join-Path $logDirectory "$($service.Name).err.log"
        $process = Start-Process -FilePath $java -ArgumentList "-jar `"$jarPath`"" -WorkingDirectory $projectRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
        $startedProcess = Get-Process -Id $process.Id -ErrorAction Stop
        $resolvedJavaPath = if ($startedProcess.Path) { $startedProcess.Path } else { $java }
        $started.Add([pscustomobject]@{
            Name = $service.Name
            Port = $service.Port
            ProcessId = $process.Id
            StartTimeUtc = $process.StartTime.ToUniversalTime().ToString('o')
            JavaPath = $resolvedJavaPath
            JarPath = $jarPath
            Stdout = $stdout
            Stderr = $stderr
        })
        Write-Host "Starting $($service.Name) on port $($service.Port)..."

        $healthy = $false
        for ($attempt = 1; $attempt -le 60; $attempt++) {
            if (-not (Get-Process -Id $process.Id -ErrorAction SilentlyContinue)) { break }
            try {
                $health = Invoke-RestMethod -Uri "http://localhost:$($service.Port)/actuator/health" -TimeoutSec 2
                if ($health.status -eq 'UP') { $healthy = $true; break }
            }
            catch { }
            Start-Sleep -Seconds 2
        }
        if (-not $healthy) { throw "$($service.Name) did not become healthy. Check $stderr and $stdout." }
        Write-Host "$($service.Name) is healthy."
    }

    New-Item -ItemType Directory -Path (Split-Path -Parent $stateFile) -Force | Out-Null
    $started | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath $stateFile -Encoding UTF8
    Write-Host ''
    Write-Host 'Aegis services are running. Open http://localhost:8761 to show Eureka registrations.'
    Write-Host 'Run scripts\run-demo.ps1 to create an incident, allocate rescue inventory, and complete a response.'
    Write-Host "Logs: $logDirectory"
}
catch {
    foreach ($entry in $started) {
        $process = Get-Process -Id $entry.ProcessId -ErrorAction SilentlyContinue
        if ($process -and $process.Path -eq $entry.JavaPath) {
            try {
                $recordedStart = $entry.StartTimeUtc
                if ($recordedStart -is [datetime]) {
                    $expectedStart = $recordedStart.ToLocalTime()
                }
                else {
                    $expectedStart = [datetimeoffset]::Parse([string]$recordedStart, [Globalization.CultureInfo]::InvariantCulture).LocalDateTime
                }
                if ([Math]::Abs(($process.StartTime - $expectedStart).TotalSeconds) -lt 5) { Stop-Process -Id $entry.ProcessId -Force }
            }
            catch { }
        }
    }
    throw
}
finally {
    foreach ($name in $environmentNames) {
        $saved = $originalEnvironment[$name]
        if ($saved.Exists) { Set-Item -Path "Env:$name" -Value $saved.Value }
        else { Remove-Item -Path "Env:$name" -ErrorAction SilentlyContinue }
    }
    $databasePassword = $null
    $officialPassword = $null
    $jwtSecret = $null
    $keyBytes = $null
    $secureDbPassword = $null
    $secureOfficialPassword = $null
}
