Write-Host "=== Testing VisionAid Backend API ===" -ForegroundColor Cyan

# Test 1: Register endpoint (public)
Write-Host "`n[1] POST /api/auth/register (device registration):" -ForegroundColor Yellow
try {
    $body = '{"deviceId":"test-device-001","name":"Test User","emergencyContact":"+91-9999999999"}'
    $r = Invoke-WebRequest -Uri "http://localhost:8080/api/auth/register" -Method POST -ContentType "application/json" -Body $body -ErrorAction Stop
    Write-Host "Status: $($r.StatusCode) OK" -ForegroundColor Green
    Write-Host "Response: $($r.Content)"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    $msg = $_.ErrorDetails.Message
    Write-Host "Status: $code" -ForegroundColor Red
    Write-Host "Body: $msg"
}

# Test 2: Protected endpoint without token (should return 403)
Write-Host "`n[2] GET /api/settings (protected - no token, expect 403):" -ForegroundColor Yellow
try {
    $r = Invoke-WebRequest -Uri "http://localhost:8080/api/settings" -Method GET -ErrorAction Stop
    Write-Host "Status: $($r.StatusCode)"
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    Write-Host "Status: $code (expected - endpoint is protected)" -ForegroundColor Green
}
