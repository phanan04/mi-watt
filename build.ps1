# Build miWatt.apk. Needs a JDK 17+ and the Android SDK (build-tools + one platform).
param(
    [string]$Jdk = $env:JAVA_HOME,
    [string]$Sdk = $env:ANDROID_HOME
)
$ErrorActionPreference = 'Stop'
if (-not $Jdk -or -not $Sdk) { throw 'Set JAVA_HOME and ANDROID_HOME, or pass -Jdk and -Sdk.' }

$env:JAVA_HOME = $Jdk
$env:Path = "$Jdk\bin;$env:Path"
$bt = (Get-ChildItem "$Sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName
$jar = (Get-ChildItem "$Sdk\platforms\*\android.jar" | Sort-Object FullName | Select-Object -Last 1).FullName
$o = "$PSScriptRoot\build"

function Check { if ($LASTEXITCODE -ne 0) { throw "Build step failed ($LASTEXITCODE)" } }

if (Test-Path $o) { Remove-Item $o -Recurse -Force }
New-Item -ItemType Directory -Force "$o\classes", "$o\dex", "$o\gen" | Out-Null

& "$bt\aapt2.exe" compile --dir "$PSScriptRoot\res" -o "$o\res.zip"; Check
& "$bt\aapt2.exe" link -I $jar --manifest "$PSScriptRoot\AndroidManifest.xml" --java "$o\gen" -o "$o\unsigned.apk" "$o\res.zip"; Check
$src = (Get-ChildItem "$PSScriptRoot\src", "$o\gen" -Recurse -Filter *.java).FullName
javac -encoding utf8 --release 8 -classpath $jar -d "$o\classes" $src; Check
& "$bt\d8.bat" --min-api 24 --lib $jar --output "$o\dex" (Get-ChildItem "$o\classes" -Recurse -Filter *.class).FullName; Check
jar uf "$o\unsigned.apk" -C "$o\dex" classes.dex; Check
& "$bt\zipalign.exe" -f 4 "$o\unsigned.apk" "$o\aligned.apk"; Check

# A personal signing key, created on first build and never committed.
$ks = "$PSScriptRoot\miwatt.keystore"
if (-not (Test-Path $ks)) {
    keytool -genkeypair -keystore $ks -storepass android -keypass android -alias d -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=miWatt'; Check
}
& "$bt\apksigner.bat" sign --ks $ks --ks-pass pass:android --out "$PSScriptRoot\miWatt.apk" "$o\aligned.apk"; Check
Write-Host "Built $PSScriptRoot\miWatt.apk"
