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
$javaProcesses = @(Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -in @('java.exe', 'javaw.exe') -and $_.CommandLine })
foreach ($entry in $instances) {
    $jarPath = [string]$entry.JarPath
    if ([string]::IsNullOrWhiteSpace($jarPath)) {
        Write-Warning "Skipped $($entry.Name): no JAR path was recorded, so the process cannot be identified safely."
        continue
    }
    $expectedJar = [System.IO.Path]::GetFullPath($jarPath)
    $matches = @($javaProcesses | Where-Object {
        $_.CommandLine.IndexOf($expectedJar, [StringComparison]::OrdinalIgnoreCase) -ge 0
    })
    if ($matches.Count -eq 0) { Write-Host "$($entry.Name) is already stopped."; continue }
    foreach ($candidate in $matches) {
        try {
            Stop-Process -Id ([int]$candidate.ProcessId) -Force
            Write-Host "Stopped $($entry.Name) (PID $($candidate.ProcessId))."
        }
        catch { Write-Warning "Could not stop $($entry.Name) (PID $($candidate.ProcessId)): $($_.Exception.Message)" }
    }
}
