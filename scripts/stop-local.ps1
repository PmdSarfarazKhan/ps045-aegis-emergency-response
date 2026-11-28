[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$stateFile = Join-Path $projectRoot '.run\aegis-processes.json'
if (-not (Test-Path -LiteralPath $stateFile)) {
    Write-Host 'No Aegis process list was found. The project services may already be stopped.'
    exit 0
}

$instances = @(Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json)
foreach ($entry in $instances) {
    $process = Get-Process -Id ([int]$entry.ProcessId) -ErrorAction SilentlyContinue
    if (-not $process) { Write-Host "$($entry.Name) is already stopped."; continue }
    if ($process.Path -ne $entry.JavaPath) { Write-Warning "Skipped PID $($entry.ProcessId): it is not the recorded Java process."; continue }
    try {
        $recordedStart = $entry.StartTimeUtc
        if ($recordedStart -is [datetime]) {
            $expectedStart = $recordedStart.ToLocalTime()
        }
        else {
            $expectedStart = [datetimeoffset]::Parse([string]$recordedStart, [Globalization.CultureInfo]::InvariantCulture).LocalDateTime
        }
        if ([Math]::Abs(($process.StartTime - $expectedStart).TotalSeconds) -ge 5) {
            Write-Warning "Skipped PID $($entry.ProcessId): its start time does not match the recorded Aegis process."
            continue
        }
        Stop-Process -Id $entry.ProcessId -Force
        Write-Host "Stopped $($entry.Name)."
    }
    catch { Write-Warning "Could not stop $($entry.Name): $($_.Exception.Message)" }
}
