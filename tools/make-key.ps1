# Run ONCE. Creates the key that signs every Motekey release.
# If this key or its password is lost, existing installs can never be updated again: keep a backup.
$ErrorActionPreference = "Stop"
$file = Join-Path $PSScriptRoot "motekey.keystore"
if (Test-Path $file) { Write-Host "$file already exists. Not touching it." -ForegroundColor Red; exit 1 }

$keytool = @("$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe", "$env:JAVA_HOME\bin\keytool.exe",
    (Get-Command keytool -ErrorAction SilentlyContinue | Select-Object -First 1).Source) |
    Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
if (-not $keytool) { Write-Host "keytool not found. It comes with Android Studio or any JDK." -ForegroundColor Red; exit 1 }

function Plain($s) { return (New-Object System.Net.NetworkCredential("", $s)).Password }
$a = Plain (Read-Host "New password (12+ characters: letters, digits, - or _)" -AsSecureString)
$b = Plain (Read-Host "Same password again" -AsSecureString)
if ($a -cne $b) { Write-Host "The passwords do not match." -ForegroundColor Red; exit 1 }
if ($a -notmatch '^[A-Za-z0-9_-]{12,}$') { Write-Host "Use 12 or more letters, digits, - or _." -ForegroundColor Red; exit 1 }

$ErrorActionPreference = "Continue"
$env:MOTEKEY_PASS = $a
& $keytool -genkeypair -keystore $file -storetype PKCS12 -storepass:env MOTEKEY_PASS -alias motekey -keyalg RSA -keysize 4096 -validity 20000 -dname "CN=Motekey"
Remove-Item Env:\MOTEKEY_PASS
if (-not (Test-Path $file)) { Write-Host "The key was not created. See the message above." -ForegroundColor Red; exit 1 }

[Convert]::ToBase64String([IO.File]::ReadAllBytes($file)) | Set-Clipboard
Write-Host "Created $file" -ForegroundColor Green
Write-Host "GitHub > motekey > Settings > Secrets and variables > Actions > New repository secret:"
Write-Host "  KEYSTORE_BASE64    paste it: it is in your clipboard now"
Write-Host "  KEYSTORE_PASSWORD  the password you just typed"
Write-Host "Then save motekey.keystore and the password somewhere safe. Never put them in the repo."
