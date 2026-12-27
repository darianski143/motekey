# Installs motekey on a Google TV over ADB, allows it to auto-start and turns its service on.
# Uses motekey.apk next to this script, or downloads the latest release.  Remove it again: add -Uninstall
param([Parameter(Mandatory=$true)][string]$Adb, [Parameter(Mandatory=$true)][string]$Tv, [switch]$Uninstall)
$ErrorActionPreference = "Continue"
$pkg = "ro.razandtim.motekey"
$svc = "$pkg/$pkg.KeyService"
$old = "ro.razvan.tclbuttons"   # earlier test version of this app
$apk = Join-Path $PSScriptRoot "motekey.apk"

function Sh([string]$c) { return (& $Adb -s $Tv shell $c 2>&1 | ForEach-Object { "$_" } | Out-String).Trim() }

& $Adb connect $Tv 2>&1 | Out-Host
if ((& $Adb -s $Tv get-state 2>&1 | Out-String).Trim() -ne "device") {
    Write-Host "TV not connected. Check the IP and port on the Wireless debugging page." -ForegroundColor Red; exit 1
}

# Keep every other accessibility service
$now = Sh "settings get secure enabled_accessibility_services"
if ($now -and $now -ne "null" -and $now -notmatch '^[\w.$/:]+$') {
    Write-Host "Unexpected answer from the TV, nothing changed: $now" -ForegroundColor Red; exit 1
}
$others = @($now -split ":" | Where-Object { $_ -and $_ -ne "null" -and -not $_.StartsWith("$pkg/") -and -not $_.StartsWith("$old/") })

if ($Uninstall) {
    if ($others.Count) { Sh "settings put secure enabled_accessibility_services '$($others -join ':')'" | Out-Null }
    else { Sh "settings delete secure enabled_accessibility_services" | Out-Null; Sh "settings put secure accessibility_enabled 0" | Out-Null }
    & $Adb -s $Tv uninstall $pkg 2>&1 | Out-Host
    exit 0
}

if (-not (Test-Path $apk)) {
    Write-Host "Downloading the latest release..."
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    try { Invoke-WebRequest "https://github.com/razandtim/motekey/releases/latest/download/motekey.apk" -OutFile $apk -UseBasicParsing -ErrorAction Stop }
    catch { Write-Host "Download failed: $_" -ForegroundColor Red; exit 1 }
}
Write-Host "Installing (accept any prompt on the TV)..."
$r = (& $Adb -s $Tv install -r $apk 2>&1 | ForEach-Object { "$_" } | Out-String).Trim()
Write-Host $r
if ($r -notmatch "Success") { Write-Host "Install failed, nothing else was changed." -ForegroundColor Red; exit 1 }

if ((Sh "pm list packages $old") -match [regex]::Escape($old)) {
    Write-Host "Removing the earlier test version (TCL Buttons)..."
    & $Adb -s $Tv uninstall $old 2>&1 | Out-Null
}

# TCL blocks new apps from auto-starting, which stops the service. Allow it for this app only.
# TVs without this setting answer with an error here, which is harmless.
Write-Host ("Auto-start: " + (Sh "pm grant $pkg android.permission.BLUETOOTH_CONNECT >/dev/null 2>&1; appops set $pkg AUTO_START allow; appops write-settings; appops get $pkg AUTO_START"))

if ($others.Count) { Sh "settings put secure enabled_accessibility_services '$($others -join ':')'" | Out-Null }
else { Sh "settings delete secure enabled_accessibility_services" | Out-Null }
Start-Sleep -Seconds 1
Sh "settings put secure enabled_accessibility_services '$((@($others) + $svc) -join ':')'" | Out-Null
Sh "settings put secure accessibility_enabled 1" | Out-Null
Start-Sleep -Seconds 3
$bound = Sh "dumpsys accessibility | grep 'Bound services'"
if ($bound -match "motekey") { Write-Host "Service is running." -ForegroundColor Green }
else { Write-Host "The service has not started. TV answered: $bound" -ForegroundColor Yellow }
Sh "am start -n $pkg/.MainActivity" | Out-Null
Write-Host "motekey is open on the TV: pick a button, then its app." -ForegroundColor Green
