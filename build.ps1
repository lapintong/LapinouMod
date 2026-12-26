# Builds LapinouMod.apk. Needs a JDK (17 or newer) and an Android SDK with build-tools and one platform.
# -Keystore signs with your own key. Without it, a throwaway key is made in .\signing.
param(
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$Keystore = "$PSScriptRoot\signing\lapinoumod.keystore",
    [string]$PasswordFile = "$PSScriptRoot\signing\password.txt"
)
$ErrorActionPreference = 'Stop'
if (-not $Sdk) { throw 'Set ANDROID_HOME, or pass -Sdk <folder of the Android SDK>.' }
$tools = (Get-ChildItem "$Sdk\build-tools" | Sort-Object { [version]($_.Name -replace '-.*') } | Select-Object -Last 1).FullName
$jar = (Get-ChildItem "$Sdk\platforms\*\android.jar" | Sort-Object { [version](($_.Directory.Name -replace '^android-') + $(if ($_.Directory.Name -notmatch '\.') { '.0' })) } | Select-Object -Last 1).FullName
$out = "$PSScriptRoot\build"
if (Test-Path $out) { Remove-Item -Recurse $out }
New-Item -ItemType Directory "$out\classes" | Out-Null
function Assert-Ok($step) { if ($LASTEXITCODE -ne 0) { throw "$step failed" } }

& "$tools\aapt2.exe" compile --dir "$PSScriptRoot\res" -o "$out\res.zip"; Assert-Ok 'aapt2 compile'
& "$tools\aapt2.exe" link -I $jar --manifest "$PSScriptRoot\AndroidManifest.xml" --java "$out\gen" -o "$out\base.apk" "$out\res.zip"; Assert-Ok 'aapt2 link'
& javac -nowarn -Xlint:-options --release 8 -cp $jar -d "$out\classes" (Get-ChildItem "$PSScriptRoot\src", "$out\gen" -Recurse -Filter *.java).FullName; Assert-Ok 'javac'
& "$tools\d8.bat" --release --min-api 28 --lib $jar --output $out (Get-ChildItem "$out\classes" -Recurse -Filter *.class).FullName; Assert-Ok 'd8'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open("$out\base.apk", 'Update')
[void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$out\classes.dex", 'classes.dex')
$zip.Dispose()
& "$tools\zipalign.exe" -f 4 "$out\base.apk" "$out\aligned.apk"; Assert-Ok 'zipalign'

if (-not (Test-Path $Keystore)) {
    New-Item -ItemType Directory -Force (Split-Path $Keystore) | Out-Null
    $bytes = New-Object byte[] 24
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    [IO.File]::WriteAllText($PasswordFile, [BitConverter]::ToString($bytes).Replace('-', ''))
    # keytool reports progress on stderr, which PowerShell would treat as a failure
    $ErrorActionPreference = 'Continue'
    & keytool -genkeypair -keystore $Keystore -storepass:file $PasswordFile -alias lapinoumod -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=LapinouMod'
    $ErrorActionPreference = 'Stop'
    if (-not (Test-Path $Keystore)) { throw 'keytool failed' }
}
& "$tools\apksigner.bat" sign --v4-signing-enabled false --ks $Keystore --ks-pass "file:$PasswordFile" --out "$PSScriptRoot\LapinouMod.apk" "$out\aligned.apk"; Assert-Ok 'apksigner'
& "$tools\apksigner.bat" verify "$PSScriptRoot\LapinouMod.apk"; Assert-Ok 'apksigner verify'
Remove-Item -Recurse $out
Write-Output "Built LapinouMod.apk, SHA-256 $((Get-FileHash "$PSScriptRoot\LapinouMod.apk").Hash.ToLower())"