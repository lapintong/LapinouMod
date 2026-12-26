# Installs or removes LapinouMod on a Fire TV over the home network.
#   install.ps1 [-Ip 192.168.1.50] [-Uninstall]
param([string]$Ip, [switch]$Uninstall)

$package = 'local.lapinoumod'
$service = "$package/$package.ModService"

function Stop-Install([string]$message) { Write-Host "`n$message" -ForegroundColor Red; exit 1 }
function Invoke-Shell([string]$command) { ((& $adb -s $device shell $command) -join "`n").Trim() }
function Get-Services {
    $value = Invoke-Shell 'settings get secure enabled_accessibility_services'
    @($value -split ':' | Where-Object { $_ -and $_ -ne 'null' })
}
function Set-Services([string[]]$list) {
    if ($list.Count) {
        Invoke-Shell "settings put secure enabled_accessibility_services '$($list -join ':')'" | Out-Null
        Invoke-Shell 'settings put secure accessibility_enabled 1' | Out-Null
    } else {
        Invoke-Shell 'settings delete secure enabled_accessibility_services' | Out-Null
        Invoke-Shell 'settings put secure accessibility_enabled 0' | Out-Null
    }
}

# 1. Google's adb tool
$adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $adb) { $adb = "$PSScriptRoot\platform-tools\adb.exe" }
if (-not (Test-Path $adb)) {
    Write-Host "This needs Google's adb tool, which is not on this PC."
    if ((Read-Host 'Download it from dl.google.com into this folder, about 8 MB? (y/n)') -ne 'y') { exit 1 }
    $ProgressPreference = 'SilentlyContinue'
    $zip = "$env:TEMP\platform-tools-$PID.zip"
    try {
        Invoke-WebRequest -UseBasicParsing 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip -ErrorAction Stop
        Expand-Archive $zip $PSScriptRoot -Force -ErrorAction Stop
    } catch { Stop-Install "The download failed: $($_.Exception.Message)" }
    Remove-Item $zip
    $signature = Get-AuthenticodeSignature $adb
    if ($signature.Status -ne 'Valid' -or $signature.SignerCertificate.Subject -notmatch 'O=Google LLC') {
        Stop-Install 'The downloaded adb is not signed by Google, so it was not used.'
    }
}

# 2. Connect
if (-not $Ip) { $Ip = Read-Host 'IP address of the Fire TV (Settings > My Fire TV > About > Network)' }
$Ip = $Ip.Trim()
$parsed = $null
if ($Ip -notmatch '^\d+\.\d+\.\d+\.\d+$' -or -not [Net.IPAddress]::TryParse($Ip, [ref]$parsed)) { Stop-Install "'$Ip' is not an IP address." }
$device = "${Ip}:5555"
Write-Host "Connecting to $Ip. If the TV asks to allow USB debugging, choose Always allow."
$state = ''
for ($i = 0; $i -lt 30 -and $state -ne 'device'; $i++) {
    if ($state -ne 'unauthorized') { & $adb connect $device | Out-Null }
    $line = & $adb devices | Where-Object { $_ -like "$device*" } | Select-Object -First 1
    $state = if ($line) { ($line -split '\s+')[1] } else { '' }
    if ($state -ne 'device') { Start-Sleep 2 }
}
if ($state -eq 'unauthorized') { Stop-Install 'The TV did not allow the connection. Run this again and accept the message on the TV.' }
if ($state -ne 'device') { Stop-Install "Could not reach $Ip. Check that the TV is awake, ADB Debugging is on, and both are on the same network." }

if ($Uninstall) {
    Set-Services @(Get-Services | Where-Object { $_ -notlike "$package/*" })
    & $adb -s $device uninstall $package
    Write-Host "`nLapinouMod is removed. The Fire TV is back to normal." -ForegroundColor Green
    & $adb disconnect $device | Out-Null
    exit 0
}

# 3. Check that this Fire TV can run it
$maker = Invoke-Shell 'getprop ro.product.manufacturer'
$sdk = 0; [void][int]::TryParse((Invoke-Shell 'getprop ro.build.version.sdk'), [ref]$sdk)
$version = Invoke-Shell 'getprop ro.build.version.name'
if ($maker -ne 'Amazon') { Stop-Install "This is not an Amazon Fire TV (it says '$maker')." }
if ($sdk -lt 28) { Stop-Install "LapinouMod needs Fire OS 7 or newer. This one has $version." }
Write-Host "Found $(Invoke-Shell 'getprop ro.product.model') with $version."

# 4. Keep a note of the settings this changes
$before = "$PSScriptRoot\fire-tv-before-$(Get-Date -Format yyyyMMdd-HHmmss).txt"
@("$version", "enabled_accessibility_services=$(Invoke-Shell 'settings get secure enabled_accessibility_services')",
  "accessibility_enabled=$(Invoke-Shell 'settings get secure accessibility_enabled')") | Out-File $before -Encoding utf8

# 5. Install and switch on
$apk = "$PSScriptRoot\LapinouMod.apk"
if (-not (Test-Path $apk)) { Stop-Install 'LapinouMod.apk is missing from this folder.' }
& $adb -s $device install -r $apk
if ($LASTEXITCODE -ne 0) { Stop-Install 'The app could not be installed.' }
Invoke-Shell "pm grant $package android.permission.WRITE_SECURE_SETTINGS" | Out-Null
Set-Services (@(Get-Services | Where-Object { $_ -notlike "$package/*" }) + $service)
Start-Sleep 2
if ((Get-Services) -notcontains $service) { Stop-Install 'The app is installed, but Fire OS refused its accessibility service, so the Home button will not change.' }
Invoke-Shell "am start -n $package/.HomeActivity" | Out-Null
& $adb disconnect $device | Out-Null
Write-Host "`nDone. Choose your startup app on the TV." -ForegroundColor Green
Write-Host 'You can now turn ADB Debugging off again in Settings > My Fire TV > Developer Options.'