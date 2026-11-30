# =============================================================================
# SyncWave - Instant Public Deployment Tunnel Script
# Exposes http://localhost:8080 to a live public HTTPS URL with auto-keepalive
# =============================================================================

Write-Host "=================================================================" -ForegroundColor Cyan
Write-Host " Launching Public Deployment Tunnel for SyncWave Chat..." -ForegroundColor Yellow
Write-Host " Target: http://localhost:8080" -ForegroundColor White
Write-Host "=================================================================" -ForegroundColor Cyan

# Check if application is running locally
try {
    $check = Invoke-WebRequest -Uri "http://localhost:8080" -UseBasicParsing -TimeoutSec 3
    Write-Host "[OK] Backend is active on port 8080!" -ForegroundColor Green
} catch {
    Write-Host "[NOTICE] Backend is starting up. Launching tunnel..." -ForegroundColor Yellow
}

# Run SSH tunnel to obtain public URL with keepalive
ssh -p 443 -o ServerAliveInterval=30 -o ServerAliveCountMax=3 -o StrictHostKeyChecking=no -R0:localhost:8080 a.pinggy.io
