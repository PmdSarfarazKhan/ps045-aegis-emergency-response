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
$username = $env:DEMO_USERNAME
if ([string]::IsNullOrWhiteSpace($username)) { $username = Read-Host 'Aegis demo username' }
$password = $env:DEMO_PASSWORD
if ([string]::IsNullOrWhiteSpace($password)) {
    $securePassword = Read-Host 'Aegis demo password (hidden)' -AsSecureString
    $password = [System.Net.NetworkCredential]::new('', $securePassword).Password
}
if ([string]::IsNullOrWhiteSpace($username) -or [string]::IsNullOrWhiteSpace($password)) {
    throw 'A demo username and password are required.'
}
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

    $resources = @(Invoke-RestMethod -Method Get -Uri "$Gateway/api/resources" -Headers $headers)
    $resource = $resources | Where-Object { [int]$_.availableQuantity -gt 0 } | Sort-Object id | Select-Object -First 1
    if (-not $resource) {
        throw 'No rescue resource has available units. Sign in as an official and add inventory through POST /api/resources, then rerun the demo.'
    }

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
    $username = $null
    $loginBody = $null
    $login = $null
    $headers = $null
}
