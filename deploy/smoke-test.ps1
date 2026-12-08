param(
    [string]$BaseUrl = 'http://localhost'
)

$ErrorActionPreference = 'Stop'

Write-Host "Smoke test against $BaseUrl"

$health = Invoke-RestMethod -Uri "$BaseUrl/actuator/health" -TimeoutSec 10
if ($health.status -ne 'UP') {
    throw "health status is $($health.status)"
}
Write-Host "  [OK] /actuator/health = UP"

$csrf = Invoke-WebRequest -Uri "$BaseUrl/api/v1/auth/csrf" -UseBasicParsing -TimeoutSec 10
if ($csrf.StatusCode -ne 200 -or $csrf.Content -notmatch 'X-XSRF-TOKEN') {
    throw "csrf endpoint failed: $($csrf.StatusCode)"
}
Write-Host "  [OK] /api/v1/auth/csrf = 200"

$index = Invoke-WebRequest -Uri "$BaseUrl/" -UseBasicParsing -TimeoutSec 10
if ($index.StatusCode -ne 200 -or $index.Content -notmatch 'CampusOverflow') {
    throw "frontend index failed: $($index.StatusCode)"
}
Write-Host "  [OK] / (SPA) = 200"

Write-Host 'Smoke test passed.'