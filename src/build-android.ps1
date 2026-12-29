$ErrorActionPreference="Stop"
Set-Location (Split-Path $PSScriptRoot)
$bt=".\tooling\bt\android-15"
$jar=".\tooling\platform\android-35\android.jar"
function Assert-ToolSuccess {if($LASTEXITCODE -ne 0){throw "Build command failed: $LASTEXITCODE"}}
New-Item -ItemType Directory -Force build\classes,build\dex,build\res\drawable-nodpi,dist | Out-Null
Copy-Item src\relay.png build\res\drawable-nodpi\relay.png
& "$bt\aapt2.exe" compile --dir build\res -o build\res.zip
Assert-ToolSuccess
& "$bt\aapt2.exe" link -o build\unsigned.apk -I $jar --manifest src\AndroidManifest.xml build\res.zip
Assert-ToolSuccess
javac --release 17 -encoding UTF-8 -cp "$jar;tooling\tunnel\classes.jar" -d build\classes src\Profiles.java src\Main.java src\ArraySet.java
Assert-ToolSuccess
jar cf build\app.jar -C build\classes .
Assert-ToolSuccess
java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --min-api 34 --lib $jar --output build\dex build\app.jar tooling\tunnel\classes.jar
Assert-ToolSuccess
python src\package.py
Assert-ToolSuccess
& "$bt\zipalign.exe" -f -P 16 4 build\complete.apk build\aligned.apk
Assert-ToolSuccess
if(!(Test-Path env:EVPN_STORE_PASS)){throw "Set EVPN_STORE_PASS for your own signing keystore"}
if(!(Test-Path evpn.p12)){
 keytool -genkeypair -keystore evpn.p12 -storetype PKCS12 -alias evpn -keyalg RSA -keysize 3072 -validity 10000 -storepass:env EVPN_STORE_PASS -dname 'CN=E-VPN, O=EL Ecosystem'
 Assert-ToolSuccess
}
java -jar "$bt\lib\apksigner.jar" sign --ks evpn.p12 --ks-pass env:EVPN_STORE_PASS --ks-key-alias evpn --v4-signing-enabled false --out dist\E-VPN-Android.apk build\aligned.apk
Assert-ToolSuccess
java -jar "$bt\lib\apksigner.jar" verify --verbose --print-certs dist\E-VPN-Android.apk
Assert-ToolSuccess
& "$bt\aapt.exe" dump badging dist\E-VPN-Android.apk | Select-String 'package:|native-code|launchable-activity|Version:|application-label:'

