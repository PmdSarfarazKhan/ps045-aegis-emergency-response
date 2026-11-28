[CmdletBinding()]
param(
    [string]$Gateway
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($Gateway)) {
    $projectRoot = Split-Path -Parent $PSScriptRoot
    $stateFile = Join-Path $projectRoot '.run\aegis-processes.json'
    $gatewayPort = 8090
    if (Test-Path -LiteralPath $stateFile) {
        $gatewayProcess = @(Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json) | Where-Object { $_.Name -eq 'api-gateway' } | Select-Object -First 1
        if ($gatewayProcess) { $gatewayPort = [int]$gatewayProcess.Port }
    }
    $Gateway = "http://localhost:$gatewayPort"
}
$username = Read-Host 'Initial official username'
$securePassword = Read-Host 'Initial official password (hidden)' -AsSecureString
$password = [System.Net.NetworkCredential]::new('', $securePassword).Password
try {
    $loginBody = @{ username = $username; password = $password } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$Gateway/api/auth/login" -ContentType 'application/json' -Body $loginBody
    if (-not $login.accessToken) { throw 'Login did not return an access token.' }
    $headers = @{ Authorization = "Bearer $($login.accessToken)" }

    $incidentBody = @{
        title = 'Flooding near North Bridge'
        description = 'Water is rising and residents need evacuation support.'
        category = 'FLOOD'
        location = 'North Bridge'
        severity = 'HIGH'
        reporterName = 'Emergency Control Room'
    } | ConvertTo-Json
    $incident = Invoke-RestMethod -Method Post -Uri "$Gateway/api/incidents" -Headers $headers -ContentType 'application/json' -Body $incidentBody

    $resourceBody = @{
        name = 'North Rescue Boat Team'
        category = 'RESCUE_BOAT'
        description = 'Inflatable boat with trained crew.'
        deploymentZone = 'North'
        totalQuantity = 3
    } | ConvertTo-Json
    $resource = Invoke-RestMethod -Method Post -Uri "$Gateway/api/resources" -Headers $headers -ContentType 'application/json' -Body $resourceBody

    $dispatchBody = @{
        incidentId = $incident.id
        resourceId = $resource.id
        quantity = 1
        responderName = 'North Team 1'
    } | ConvertTo-Json
    $response = Invoke-RestMethod -Method Post -Uri "$Gateway/api/responses" -Headers $headers -ContentType 'application/json' -Body $dispatchBody

    foreach ($status in @('EN_ROUTE', 'ON_SCENE', 'COMPLETED')) {
        $statusBody = @{ status = $status } | ConvertTo-Json
        $response = Invoke-RestMethod -Method Patch -Uri "$Gateway/api/responses/$($response.id)/status" -Headers $headers -ContentType 'application/json' -Body $statusBody
    }

    $savedIncident = Invoke-RestMethod -Method Get -Uri "$Gateway/api/incidents/$($incident.id)" -Headers $headers
    $savedResource = Invoke-RestMethod -Method Get -Uri "$Gateway/api/resources/$($resource.id)" -Headers $headers
    Write-Host 'End-to-end flow succeeded through API Gateway:'
    [pscustomobject]@{
        IncidentId = $savedIncident.id
        IncidentStatus = $savedIncident.status
        ResourceId = $savedResource.id
        ResourceAfterAllocationAndCompletion = $savedResource
        ResponseId = $response.id
        ResponseStatus = $response.status
    } | ConvertTo-Json -Depth 6
}
finally {
    $password = $null
    $securePassword = $null
    $loginBody = $null
    $login = $null
    $headers = $null
}
