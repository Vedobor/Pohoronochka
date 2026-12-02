$ErrorActionPreference = 'Stop'
$releaseCode = 17
$releaseName = '1.0 alpha'
$root = Split-Path $PSScriptRoot -Parent
Set-Location -LiteralPath $root
$jdk = (Get-ChildItem .tools/jdk -Directory | Select-Object -First 1).FullName
$bt = Join-Path $root '.tools/build-tools/android-15'
$platform = Join-Path $root '.tools/platform/android-35/android.jar'
$java = Join-Path $jdk 'bin/java.exe'
$javac = Join-Path $jdk 'bin/javac.exe'
$jar = Join-Path $jdk 'bin/jar.exe'
function Check([string]$step) { if ($LASTEXITCODE -ne 0) { throw "$step failed ($LASTEXITCODE)" } }
New-Item -ItemType Directory -Force build,build/assets/web,build/classes,build/generated,build/dex,artifacts,.signing | Out-Null
Copy-Item web/* build/assets/web -Force
Copy-Item THIRD_PARTY_NOTICES.txt build/assets/THIRD_PARTY_NOTICES.txt -Force
& "$bt/aapt2.exe" compile --dir android/app/src/main/res -o build/resources.zip
Check 'Resource compilation'
& "$bt/aapt2.exe" link -o build/base.apk -I $platform --manifest android/app/src/main/AndroidManifest.xml --java build/generated --min-sdk-version 26 --target-sdk-version 35 --version-code $releaseCode --version-name $releaseName build/resources.zip
Check 'Resource linking'
$sources = @(Get-ChildItem android/app/src/main/java,build/generated -Recurse -Filter '*.java' | ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' })
$sources | Set-Content build/sources.txt -Encoding utf8NoBOM
& $javac --release 8 -encoding UTF-8 -cp "$platform;.tools/lib/brotli.jar" -d build/classes '@build/sources.txt'
Check 'Java compilation'
& $jar cf build/classes.jar -C build/classes .
Check 'Class archive'
& $java -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib $platform --output build/dex build/classes.jar .tools/lib/brotli.jar
Check 'DEX generation'
Copy-Item build/base.apk build/unsigned.apk -Force
& $jar uf build/unsigned.apk -C build/dex classes.dex -C build assets
Check 'DEX packaging'
$entries = & $jar tf build/unsigned.apk
if (($entries | Where-Object { $_.Contains('\') }) -or !($entries -contains 'assets/web/index.html')) { throw 'Invalid APK asset paths' }
& "$bt/zipalign.exe" -f -p 4 build/unsigned.apk build/aligned.apk
Check 'Alignment'
if (!(Test-Path .signing/release.jks)) {
 $bytes = New-Object byte[] 32
 [System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
 [Convert]::ToBase64String($bytes) | Set-Content .signing/password.txt -NoNewline -Encoding ascii
 & "$jdk/bin/keytool.exe" -genkeypair -keystore .signing/release.jks -storepass:file .signing/password.txt -keypass:file .signing/password.txt -alias pohoronochka -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Pohoronochka Art Project,O=Independent Art,C=AM' -storetype PKCS12
 Check 'Signing key'
}
& $java -jar "$bt/lib/apksigner.jar" sign --ks .signing/release.jks --ks-key-alias pohoronochka --ks-pass file:.signing/password.txt --out artifacts/Pohoronochka-1.0-alpha.apk build/aligned.apk
Check 'APK signing'
& $java -jar "$bt/lib/apksigner.jar" verify --verbose --print-certs artifacts/Pohoronochka-1.0-alpha.apk
Check 'Signature verification'
$manifestBadging = & "$bt/aapt.exe" dump badging artifacts/Pohoronochka-1.0-alpha.apk
Check 'Manifest verification'
$manifestBadging
if (($manifestBadging -join "`n") -notmatch "versionCode='$releaseCode' versionName='$releaseName'") { throw 'APK version differs from release: update AndroidManifest.xml' }
(Get-FileHash artifacts/Pohoronochka-1.0-alpha.apk -Algorithm SHA256).Hash.ToLower() + '  Pohoronochka-1.0-alpha.apk' | Set-Content artifacts/SHA256.txt
Write-Output 'APK ready: artifacts/Pohoronochka-1.0-alpha.apk'
