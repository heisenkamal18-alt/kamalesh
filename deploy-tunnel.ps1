# =============================================================================
# SyncWave - Cloudflare Public Deployment Tunnel Script
# Exposes http://localhost:8080 via Cloudflare Global Edge Network
# =============================================================================

Write-Host "=================================================================" -ForegroundColor Cyan
Write-Host " Launching Cloudflare Public Deployment for SyncWave Chat..." -ForegroundColor Yellow
Write-Host " Local Port: http://localhost:8080" -ForegroundColor White
Write-Host "=================================================================" -ForegroundColor Cyan

# Check if application is running locally
try {
    $check = Invoke-WebRequest -Uri "http://localhost:8080" -UseBasicParsing -TimeoutSec 3
    Write-Host "[OK] Backend server is active on port 8080!" -ForegroundColor Green
} catch {
    Write-Host "[NOTICE] Starting backend from JAR..." -ForegroundColor Yellow
    Start-Process java -ArgumentList "-jar target\chat-conflict-detection-1.0.0.jar" -WindowStyle Hidden
    Start-Sleep -Seconds 5
}

# Run Cloudflare tunnel
& "C:\Users\ELCOT\Tools\cloudflared.exe" tunnel --url http://localhost:8080
