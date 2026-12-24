# Build QDiyMedia (q.diy.media) release APK with Gradle.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1
# 需要 JDK 17+ 与 Android SDK 35：设置环境变量 JAVA_HOME / ANDROID_HOME（或在 local.properties 写 sdk.dir）。
# 可选：在本目录放一个 build.env（KEY=VALUE，不入库）覆盖本机路径：
#   JAVA_HOME=... / ANDROID_HOME=... / GRADLE_USER_HOME=... / gradle=.../gradle.bat
$ErrorActionPreference = 'Stop'
$gradleExe = $null
$envFile = Join-Path $PSScriptRoot 'build.env'
if (Test-Path $envFile) {
    foreach ($line in Get-Content -LiteralPath $envFile) {
        $t = $line.Trim()
        if (-not $t -or $t.StartsWith('#')) { continue }
        $kv = $t -split '=', 2
        if ($kv.Count -ne 2) { continue }
        $k = $kv[0].Trim()
        $v = $kv[1].Trim().Trim('"').Trim("'")
        if ($k -ieq 'JAVA_HOME') { if (-not $env:JAVA_HOME) { $env:JAVA_HOME = $v } }
        elseif ($k -ieq 'ANDROID_HOME') { if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = $v } }
        elseif ($k -ieq 'GRADLE_USER_HOME') { if (-not $env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME = $v } }
        elseif ($k -ieq 'gradle') { $gradleExe = $v }
    }
}

$gradle = $gradleExe
if (-not $gradle) {
    $wrapper = Join-Path $PSScriptRoot 'gradlew.bat'
    $gradle = if (Test-Path $wrapper) { $wrapper } else { 'gradle.bat' }
}
& $gradle -p $PSScriptRoot assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw 'gradle assembleRelease failed' }
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\release\app-release.apk'
Copy-Item $apk (Join-Path $PSScriptRoot 'QDiyMedia_v1.7.0.apk') -Force
Write-Host ("OK -> " + (Join-Path $PSScriptRoot 'QDiyMedia_v1.7.0.apk'))
