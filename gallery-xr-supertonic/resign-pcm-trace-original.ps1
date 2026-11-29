param([string]$OutputDirectory = (Join-Path $env:USERPROFILE "Downloads"), [string]$ApkSigner = "")
$ErrorActionPreference = "Stop"
$expected = "710fbeefbf62b248c7b9e7f92c4e15a1b803f3220815ee86f088cea95feb6c7a"
$sourceSha = "f8d82fb08817cc4abca02f3e2c85912c86010332"
$work = Join-Path ([IO.Path]::GetTempPath()) ("HITEL-sign-" + [Guid]::NewGuid().ToString("N"))
function Invoke-Native([string]$exe,[string[]]$argsList) {
    & $exe @argsList
    if ($LASTEXITCODE -ne 0) { throw "$exe failed: exit $LASTEXITCODE" }
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw "GitHub CLI (gh) is required." }
if (-not $ApkSigner) {
    $sdkRoots = @($env:ANDROID_SDK_ROOT, $env:ANDROID_HOME, (Join-Path $env:LOCALAPPDATA "Android\Sdk")) | Where-Object { $_ -and (Test-Path $_) } | Select-Object -Unique
    foreach ($root in $sdkRoots) {
        $candidate = Get-ChildItem (Join-Path $root "build-tools") -Filter apksigner.bat -Recurse -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
        if ($candidate) { $ApkSigner = $candidate.FullName; break }
    }
}
if (-not $ApkSigner -or -not (Test-Path $ApkSigner)) { throw "Android SDK Build Tools apksigner.bat is required. Supply -ApkSigner with its full path." }
Add-Type -AssemblyName System.IO.Compression.FileSystem
function Get-Payload([string]$apk) {
    $zip = [IO.Compression.ZipFile]::OpenRead($apk)
    try {
        $result = @{}
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '(?i)^META-INF/(?:MANIFEST\.MF|.*\.(SF|RSA|DSA|EC))$') { continue }
            $stream = $entry.Open()
            $hasher = [Security.Cryptography.SHA256]::Create()
            try { $result[$entry.FullName] = [BitConverter]::ToString($hasher.ComputeHash($stream)) }
            finally { $stream.Dispose(); $hasher.Dispose() }
        }
        return $result
    } finally { $zip.Dispose() }
}
try {
    $inputDir = Join-Path $work "input"
    $keyDir = Join-Path $work "private-key"
    New-Item -ItemType Directory -Force -Path $inputDir,$keyDir,$OutputDirectory | Out-Null
    Invoke-Native "gh" @("auth","status","--hostname","github.com")
    Invoke-Native "gh" @("run","download","46267411701","--repo","lyonbegin/hitel-room","--name","gallery-pcm-trace-compile-evidence","--dir",$inputDir)
    if ((Get-Content (Join-Path $inputDir "source.sha") -Raw).Trim() -ne $sourceSha) { throw "Source SHA mismatch" }
    if (-not (Select-String -Path (Join-Path $inputDir "patch.log") -SimpleMatch "HITEL_PCM_TRACE_LOG_ONLY_APPLIED 68")) { throw "Trace patch verification absent" }
    $inputApk = Join-Path $inputDir "HITEL_Gallery_PCM_TRACE_NEEDS_ORIGINAL_SIGNING.apk"
    $apkHash = ((Get-Content (Join-Path $inputDir "SHA256SUMS.txt") -Raw).Trim() -split '\s+')[0]
    if ((Get-FileHash $inputApk -Algorithm SHA256).Hash.ToLowerInvariant() -ne $apkHash) { throw "APK checksum mismatch" }
    $repo = Invoke-Native "gh" @("repo","view","lyonbegin/webrtcsignal","--json","visibility","--jq",".visibility")
    if ($repo -ne "PRIVATE") { throw "Original key repository is not private" }
    Invoke-Native "gh" @("release","download","hitel-gallery-private-debug-signing-v1","--repo","lyonbegin/webrtcsignal","--pattern","gallery-debug.keystore","--pattern","gallery-cert.sha256","--dir",$keyDir)
    if ((Get-Content (Join-Path $keyDir "gallery-cert.sha256") -Raw).Trim().ToLowerInvariant() -ne $expected) { throw "Original key fingerprint record mismatch" }
    $signed = Join-Path $work "HITEL_Gallery_PCM_TRACE.apk"
    Invoke-Native $ApkSigner @("sign","--ks",(Join-Path $keyDir "gallery-debug.keystore"),"--ks-key-alias","androiddebugkey","--ks-pass","pass:android","--key-pass","pass:android","--out",$signed,$inputApk)
    $verification = Invoke-Native $ApkSigner @("verify","--verbose","--print-certs",$signed)
    $line = $verification | Where-Object { $_ -match '^Signer #1 certificate SHA-256 digest: ' } | Select-Object -First 1
    if (-not $line -or ($line -replace '^Signer #1 certificate SHA-256 digest: ','').Trim().ToLowerInvariant() -ne $expected) { throw "Final signer differs from original; APK will not be released." }
    $a = Get-Payload $inputApk
    $b = Get-Payload $signed
    if ($a.Count -ne $b.Count) { throw "APK payload entry count changed" }
    foreach ($name in $a.Keys) { if (-not $b.ContainsKey($name) -or $a[$name] -ne $b[$name]) { throw "APK payload changed: $name" } }
    $out = Join-Path $OutputDirectory "HITEL_Gallery_PCM_TRACE.apk"
    Copy-Item $signed $out -Force
    $verification | Set-Content (Join-Path $OutputDirectory "HITEL_Gallery_PCM_TRACE_signature.txt")
    Write-Host "ORIGINAL_SIGNER_PASS $expected"
    Write-Host "UNCHANGED_APK_PAYLOAD_PASS entries=$($a.Count)"
    Write-Host "APK_READY $out"
} finally {
    Remove-Item -LiteralPath $work -Recurse -Force -ErrorAction SilentlyContinue
}
