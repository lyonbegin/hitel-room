param(
    [string]$UnsignedApk,
    [string]$OutputApk,
    [switch]$ConfigureGitHub
)
$ErrorActionPreference = 'Stop'
$keyDir = Join-Path $env:LOCALAPPDATA 'HITEL\CallProxySigning'
New-Item -ItemType Directory -Force -Path $keyDir | Out-Null
$key = Join-Path $keyDir 'callproxy-debug.jks'
$certFile = Join-Path $keyDir 'certificate.sha256'
$keytool = (Get-Command keytool.exe -ErrorAction Stop).Source
if (-not (Test-Path $key)) {
    & $keytool -genkeypair -keystore $key -storepass android -keypass android -alias callproxydebug -dname 'CN=HITEL CallProxy dedicated test key' -keyalg RSA -keysize 2048 -validity 10000
    if ($LASTEXITCODE -ne 0) { throw 'Key generation failed' }
}
$cert = Join-Path $keyDir 'certificate.der'
& $keytool -exportcert -keystore $key -storepass android -alias callproxydebug -file $cert
if ($LASTEXITCODE -ne 0) { throw 'Certificate export failed' }
$sha = (Get-FileHash -Algorithm SHA256 $cert).Hash.ToLowerInvariant()
if ((Test-Path $certFile) -and ((Get-Content $certFile -Raw).Trim() -ne $sha)) { throw 'Signing identity mismatch; restore original key' }
Set-Content -Encoding ASCII -Path $certFile -Value $sha
Write-Host "FIXED_SIGNER_CERT_SHA256=$sha"
if ($ConfigureGitHub) {
    $gh = (Get-Command gh.exe -ErrorAction Stop).Source
    [Convert]::ToBase64String([IO.File]::ReadAllBytes($key)) | & $gh secret set CALLPROXY_TEST_KEYSTORE_B64 --repo lyonbegin/hitel-room
    if ($LASTEXITCODE -ne 0) { throw 'GitHub secret setup failed' }
    Write-Host 'GitHub Actions signing secret configured.'
}
if ($UnsignedApk) {
    if (-not (Test-Path $UnsignedApk)) { throw 'Unsigned APK not found' }
    if (-not $OutputApk) { $OutputApk = Join-Path (Split-Path -Parent (Resolve-Path $UnsignedApk)) 'CallProxyAssistant_Korean_Lite.apk' }
    $roots = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, (Join-Path $env:LOCALAPPDATA 'Android\Sdk')) | Where-Object { $_ -and (Test-Path $_) }
    $signer = $null
    foreach ($root in $roots) {
        $signer = Get-ChildItem (Join-Path $root 'build-tools') -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { Join-Path $_.FullName 'apksigner.bat' } | Where-Object { Test-Path $_ } | Select-Object -First 1
        if ($signer) { break }
    }
    if (-not $signer) { throw 'Install Android SDK Build Tools 35.0.0 (apksigner) first.' }
    & $signer sign --alignment-preserved true --ks $key --ks-key-alias callproxydebug --ks-pass pass:android --key-pass pass:android --out $OutputApk $UnsignedApk
    if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
    $verify = & $signer verify --verbose --print-certs $OutputApk
    if ($LASTEXITCODE -ne 0) { throw 'APK verification failed' }
    $verify | Write-Host
    if (($verify -join "\n") -notmatch [regex]::Escape($sha)) { throw 'Signed APK certificate mismatch' }
    Write-Host "APK=$OutputApk"
}
