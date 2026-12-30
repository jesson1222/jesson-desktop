param(
    [string]$ApplicationId = 'com.jesson.desktop'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$source = Join-Path $root 'source'
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }

if ($ApplicationId -notmatch '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$') { throw 'ApplicationId 格式不正确' }
if (-not (Test-Path -LiteralPath $sdk)) { throw '未找到 Android SDK。请安装 Android Studio，并设置 ANDROID_HOME。' }

$platform = Get-ChildItem -LiteralPath (Join-Path $sdk 'platforms') -Directory -ErrorAction Stop |
    Where-Object { $_.Name -match '^android-(\d+)$' } |
    Sort-Object { [int]($_.Name -replace 'android-', '') } -Descending | Select-Object -First 1
$buildTools = Get-ChildItem -LiteralPath (Join-Path $sdk 'build-tools') -Directory -ErrorAction Stop |
    Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
    Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
if (-not $platform -or -not $buildTools) { throw 'Android SDK 缺少 platform 或 build-tools。' }
if ([int]($platform.Name -replace 'android-', '') -lt 28) { throw '需要 Android API 28 或更新的平台文件。' }

$javaBin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' } else { '' }
function Find-JavaTool([string]$name) {
    $local = if ($javaBin) { Join-Path $javaBin ($name + '.exe') } else { '' }
    if ($local -and (Test-Path -LiteralPath $local)) { return $local }
    $found = Get-Command ($name + '.exe') -ErrorAction SilentlyContinue
    if ($found) { return $found.Source }
    throw "未找到 $name。请安装 JDK 17，并设置 JAVA_HOME。"
}
function Run([string]$exe, [string[]]$arguments) {
    & $exe @arguments
    if ($LASTEXITCODE -ne 0) { throw "$exe 执行失败，退出码 $LASTEXITCODE" }
}

$javac = Find-JavaTool 'javac'
$jar = Find-JavaTool 'jar'
$keytool = Find-JavaTool 'keytool'
$aapt = Join-Path $buildTools.FullName 'aapt.exe'
$d8 = Join-Path $buildTools.FullName 'd8.bat'
$zipalign = Join-Path $buildTools.FullName 'zipalign.exe'
$apksigner = Join-Path $buildTools.FullName 'apksigner.bat'
foreach ($tool in @($aapt, $d8, $zipalign, $apksigner)) { if (-not (Test-Path -LiteralPath $tool)) { throw "缺少构建工具：$tool" } }

$work = Join-Path $env:TEMP ('shanlan-community-' + [guid]::NewGuid().ToString('N'))
$dist = Join-Path $root 'dist'
$signingDir = Join-Path $env:LOCALAPPDATA 'ShanlanCommunity\Signing'
$keystore = Join-Path $signingDir 'debug.jks'
New-Item -ItemType Directory -Path $work, (Join-Path $work 'classes'), $dist, $signingDir -Force | Out-Null

$manifest = Get-Content -LiteralPath (Join-Path $source 'AndroidManifest.xml') -Raw -Encoding UTF8
$manifest = $manifest.Replace('package="cn.vv5.shanlan"', ('package="' + $ApplicationId + '"'))
$manifest = $manifest.Replace('android:versionCode="40"', 'android:versionCode="61"')
$manifest = $manifest.Replace('android:versionName="1.0"', 'android:versionName="1.0-jesson"')
$manifest = $manifest.Replace('android:name=".Main$Boot"', 'android:name="cn.vv5.shanlan.Main$Boot"')
$manifest = $manifest.Replace('android:name=".Main$Listener"', 'android:name="cn.vv5.shanlan.Main$Listener"')
$manifest = $manifest.Replace('android:name=".Main"', 'android:name="cn.vv5.shanlan.Main"')
$manifest = $manifest.Replace('android:name=".VehicleReceiver"', 'android:name="cn.vv5.shanlan.VehicleReceiver"')
$manifest = $manifest.Replace('android:name=".ApkFileProvider"', 'android:name="cn.vv5.shanlan.ApkFileProvider"')
$manifest = $manifest.Replace('android:authorities="cn.vv5.shanlan.updateprovider"', ('android:authorities="' + $ApplicationId + '.updateprovider"'))
[IO.File]::WriteAllText((Join-Path $work 'AndroidManifest.xml'), $manifest, [Text.UTF8Encoding]::new($false))

if (-not (Test-Path -LiteralPath $keystore)) {
    Run $keytool @('-genkeypair', '-keystore', $keystore, '-storepass', 'android', '-keypass', 'android', '-alias', 'androiddebugkey', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000', '-dname', 'CN=Android Debug,O=Android,C=US')
}

$javaFiles = @(Get-ChildItem -LiteralPath (Join-Path $source 'src') -Filter '*.java' -File | ForEach-Object { $_.FullName })
if ($javaFiles.Count -eq 0) { throw 'source/src 中没有 Java 源文件。' }
$androidJar = Join-Path $platform.FullName 'android.jar'
Push-Location $work
try {
    Run $javac (@('-encoding', 'UTF-8', '-source', '8', '-target', '8', '-classpath', $androidJar, '-d', (Join-Path $work 'classes')) + $javaFiles)
    Run $jar @('cf', 'code.jar', '-C', 'classes', 'cn')
    Run $d8 @('--lib', $androidJar, '--min-api', '26', '--output', '.', 'code.jar')
    Run $aapt @('package', '-f', '-M', (Join-Path $work 'AndroidManifest.xml'), '-S', (Join-Path $source 'res'), '-A', (Join-Path $source 'assets'), '-I', $androidJar, '-F', 'raw.apk')
    Run $aapt @('add', 'raw.apk', 'classes.dex')
    Run $zipalign @('-f', '4', 'raw.apk', 'aligned.apk')
    $output = Join-Path $dist 'Jesson-desktop-debug.apk'
    Run $apksigner @('sign', '--ks', $keystore, '--ks-key-alias', 'androiddebugkey', '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', $output, 'aligned.apk')
    Run $apksigner @('verify', '--min-sdk-version', '26', $output)
    Write-Host "构建完成：$output"
    Get-FileHash -LiteralPath $output -Algorithm SHA256
} finally {
    Pop-Location
}
