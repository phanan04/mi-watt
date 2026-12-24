# Installs miWatt on a phone connected by USB. Run it through Cai-dat.bat.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$package = 'local.miwatt'
$apk = Join-Path $PSScriptRoot 'miWatt.apk'

function Stop-WithMessage($text) { Write-Host "`n$text" -ForegroundColor Red; exit 1 }

if (-not (Test-Path $apk)) { Stop-WithMessage 'Không thấy miWatt.apk. Hãy giải nén cả file zip rồi chạy lại.' }

# Use adb if it is already here, otherwise fetch Google's platform-tools once.
$adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $adb) {
    $adb = Join-Path $PSScriptRoot 'platform-tools\adb.exe'
    if (-not (Test-Path $adb)) {
        Write-Host 'Đang tải adb từ Google (vài MB)...'
        $zip = Join-Path $PSScriptRoot 'platform-tools.zip'
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip -UseBasicParsing
        Expand-Archive $zip $PSScriptRoot -Force
        Remove-Item $zip
    }
}

# adb writes progress to stderr, so judge its calls by their output from here on.
$ErrorActionPreference = 'Continue'

Write-Host 'Đang tìm điện thoại... (cắm cáp, mở khóa máy, chọn Allow nếu được hỏi)'
$ready = $false
for ($i = 0; $i -lt 60 -and -not $ready; $i++) {
    $devices = @(& $adb devices | Select-String "`tdevice$")
    if ($devices.Count -gt 1) { Stop-WithMessage 'Đang có nhiều thiết bị. Chỉ cắm một điện thoại rồi chạy lại.' }
    $ready = $devices.Count -eq 1
    if (-not $ready) { Start-Sleep 2 }
}
if (-not $ready) { Stop-WithMessage 'Không thấy điện thoại. Kiểm tra cáp và mục USB debugging.' }

Write-Host 'Đang cài app... (nếu điện thoại hỏi, bấm cho phép ngay)'
$result = (& $adb install -r --no-incremental $apk) -join "`n"
if ($result -notmatch 'Success') {
    Stop-WithMessage "Cài không được. Bật 'Install via USB' trong Developer options rồi chạy lại."
}

& $adb shell cmd statusbar add-tile "$package/.WattTileService" | Out-Null

Write-Host "`nXong! Vuốt mở Cài đặt nhanh, nút miWatt nằm ở cuối (bấm Edit để kéo lên)." -ForegroundColor Green
Write-Host 'Bạn có thể tắt USB debugging, nút vẫn hoạt động.'
