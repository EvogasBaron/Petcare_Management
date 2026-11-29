# Khởi động toàn bộ môi trường demo PetCare
#   1. Bật VM Kali (chạy nền) và đợi lấy IP
#   2. Đợi back-end trong VM sẵn sàng (container tự chạy lại nhờ restart: unless-stopped)
#   3. Mở emulator Android
# Cách chạy:  powershell -ExecutionPolicy Bypass -File D:\lab_mobile\scripts\start-demo.ps1

$vmrun = "C:\Program Files (x86)\VMware\VMware Workstation\vmrun.exe"
$vmx   = "D:\VM\kali-linux-2025.4-vmware-amd64.vmwarevm\kali-linux-2025.4-vmware-amd64.vmx"
$emu   = "D:\Android\Sdk\emulator\emulator.exe"
$api   = "http://192.168.200.131:3000/api/health"

Write-Host "[1/3] Bat VM Kali..." -ForegroundColor Cyan
& $vmrun -T ws start $vmx nogui | Out-Null
$ip = & $vmrun -T ws getGuestIPAddress $vmx -wait
Write-Host "      IP cua VM: $ip"
if ($ip -ne "192.168.200.131") {
    Write-Host "      Canh bao: IP khac 192.168.200.131 -> sua API_BASE_URL trong android/app/build.gradle.kts" -ForegroundColor Yellow
}

Write-Host "[2/3] Doi back-end san sang..." -ForegroundColor Cyan
$ok = $false
for ($i = 0; $i -lt 40; $i++) {
    try {
        $r = Invoke-RestMethod -Uri $api -TimeoutSec 3
        if ($r.ok) { $ok = $true; break }
    } catch { Start-Sleep -Seconds 3 }
}
if ($ok) { Write-Host "      Back-end OK: $api" -ForegroundColor Green }
else { Write-Host "      Back-end chua chay. SSH vao VM: cd ~/petcare/backend && docker compose up -d" -ForegroundColor Red }

Write-Host "[3/3] Mo emulator..." -ForegroundColor Cyan
Start-Process $emu -ArgumentList "-avd", "PetCare_API35", "-no-snapshot-save"
Write-Host "Xong. Tai khoan demo (mat khau 123456): user@petcare.vn | clinic1@petcare.vn | admin@petcare.vn"
