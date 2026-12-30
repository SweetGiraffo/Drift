$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$b="$env:ANDROID_HOME/build-tools/36.0.0"
$jar="$env:ANDROID_HOME/platforms/android-35/android.jar"
function Invoke-BuildTool($tool){ & $tool @args
 if($LASTEXITCODE){throw "$tool failed"} }
New-Item -ItemType Directory -Force build/classes,build/gen,build/dex | Out-Null
Invoke-BuildTool "$b/aapt2.exe" compile --dir res -o build/res.zip
Invoke-BuildTool "$b/aapt2.exe" link -I $jar --manifest AndroidManifest.xml --java build/gen -o build/raw.apk build/res.zip
Invoke-BuildTool javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar;$b/core-lambda-stubs.jar" -d build/classes build/gen/local/drift/web/R.java src/Main.java
Invoke-BuildTool jar cf build/code.jar -C build/classes .
Invoke-BuildTool "$b/d8.bat" --lib $jar --min-api 26 --output build/dex build/code.jar

Invoke-BuildTool jar uf build/raw.apk -C build/dex classes.dex
Invoke-BuildTool "$b/zipalign.exe" -f 4 build/raw.apk build/aligned.apk
if(!(Test-Path local.jks)){Invoke-BuildTool keytool -genkeypair -keystore local.jks -storepass android -keypass android -alias local -keyalg RSA -validity 10000 -dname CN=DriftLocal}
Invoke-BuildTool "$b/apksigner.bat" sign --ks local.jks --ks-pass pass:android --out Drift.apk build/aligned.apk
Invoke-BuildTool "$b/apksigner.bat" verify --verbose --min-sdk-version 26 Drift.apk
& "$b/aapt.exe" dump badging Drift.apk | Select-String '^(package|sdkVersion|targetSdk|launchable)'


