$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$root = Split-Path $PSScriptRoot -Parent
$cache = Join-Path $root '.tools'
New-Item -ItemType Directory -Force $cache | Out-Null
if (!(Test-Path (Join-Path $cache 'jdk.json'))) { Invoke-WebRequest 'https://api.adoptium.net/v3/assets/latest/17/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse' -OutFile (Join-Path $cache 'jdk.json') }
$jdkInfo = (Get-Content (Join-Path $cache 'jdk.json') -Raw | ConvertFrom-Json)[0].binary.package
$downloads = @(
 @{ Name='jdk'; Url=$jdkInfo.link; Hash=$jdkInfo.checksum; Algorithm='SHA256' },
 @{ Name='platform'; Url='https://dl.google.com/android/repository/platform-35_r02.zip'; Hash='0bb560a90a7a2cbd0dd8348224d518b638fe7949'; Algorithm='SHA1' },
 @{ Name='build-tools'; Url='https://dl.google.com/android/repository/build-tools_r35_windows.zip'; Hash='af059bb67cf7786f45ee0db85e2d24985df1b4b6'; Algorithm='SHA1' },
 @{ Name='platform-tools'; Url='https://dl.google.com/android/repository/platform-tools_r37.0.1-win.zip'; Hash='e03e78b1d80b396f1c3358e31251cb31740e1110'; Algorithm='SHA1' }
)
$downloads | ForEach-Object -Parallel {
 $d = $_; $c = $using:cache
 $zip = Join-Path $c ($d.Name + '.zip')
 if (!(Test-Path $zip)) { Invoke-WebRequest $d.Url -OutFile $zip }
 if ((Get-FileHash $zip -Algorithm $d.Algorithm).Hash -ne $d.Hash) { throw "Checksum mismatch: $($d.Name)" }
 Expand-Archive -LiteralPath $zip -DestinationPath (Join-Path $c $d.Name) -Force
 Write-Output "Ready: $($d.Name)"
} -ThrottleLimit 4
New-Item -ItemType Directory -Force (Join-Path $cache 'lib') | Out-Null
$brotli = Join-Path $cache 'lib/brotli.jar'
if (!(Test-Path $brotli)) { Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/brotli/dec/0.1.2/dec-0.1.2.jar' -OutFile $brotli }
$expected = (Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/brotli/dec/0.1.2/dec-0.1.2.jar.sha1').Content.Trim()
if ((Get-FileHash $brotli -Algorithm SHA1).Hash -ne $expected) { throw 'Brotli checksum mismatch' }
