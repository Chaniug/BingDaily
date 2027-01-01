# 本地日常一键装机（debug 包：不混淆、编译快；正式证书签名，可直接覆盖手机上的 release 版）
# 用法：powershell -ExecutionPolicy Bypass -File .\install-debug.ps1 [-Serial <adb序列号>]
param(
    [string]$Serial = "",
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$ExtraGradleArgs
)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$adb = 'C:\AndroidSDK\platform-tools\adb.exe'
$gradleBat = Join-Path $root 'gradlew.bat'
$jksFile = Join-Path $root 'bingdaily-release.jks'
$credFile = Join-Path $root '签名密码与证书信息.txt'
Set-Location $root  # Gradle 以 CWD 定位工程根，必须先切到仓库目录

# debug 包要与手机上的正式签名版同证书才能覆盖安装，注入签名环境变量（用完即焚，不落盘）
if (Test-Path -LiteralPath $jksFile) {
    if (-not (Test-Path -LiteralPath $credFile)) { throw "找不到密码说明文件：$credFile" }
    $lines = Get-Content -LiteralPath $credFile -Encoding UTF8

    function Get-SigningField {
        param([string[]]$Lines, [string]$Label)
        $line = $Lines | Where-Object { $_.TrimStart().StartsWith($Label) } | Select-Object -First 1
        if ([string]::IsNullOrWhiteSpace($line)) { throw "在 $credFile 中找不到字段：$Label" }
        $val = ($line -replace '^[^:：]+[:：]\s*', '').Trim()
        if ([string]::IsNullOrWhiteSpace($val)) { throw "字段 $Label 的值为空" }
        return $val
    }

    $env:BINGDAILY_KEYSTORE_PATH = $jksFile
    $env:BINGDAILY_KEYSTORE_PASSWORD = Get-SigningField $lines '密钥库密码'
    $env:BINGDAILY_KEY_ALIAS = Get-SigningField $lines '证书别名'
    $env:BINGDAILY_KEY_PASSWORD = Get-SigningField $lines '密钥密码'
    Write-Host '签名：正式证书（与手机上已装版本同签名，可覆盖安装）' -ForegroundColor Green
} else {
    Write-Host '未找到密钥库，debug 包将使用默认 debug 签名（无法覆盖正式版，只能全新安装）' -ForegroundColor Yellow
}

try {
    Write-Host '=== assembleDebug（不混淆、不收缩资源，本地调试用）===' -ForegroundColor Cyan
    Push-Location $root
    & $gradleBat ':app:assembleDebug' --console=plain @ExtraGradleArgs
    if ($LASTEXITCODE -ne 0) { throw "assembleDebug failed（退出码 $LASTEXITCODE）" }
}
finally {
    Pop-Location
    Remove-Item Env:\BINGDAILY_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:\BINGDAILY_KEY_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:\BINGDAILY_KEY_ALIAS -ErrorAction SilentlyContinue
    Remove-Item Env:\BINGDAILY_KEYSTORE_PATH -ErrorAction SilentlyContinue
}

$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$sizeMB = [math]::Round((Get-Item -LiteralPath $apk).Length / 1MB, 2)
Write-Host ('APK: {0}（{1} MB）' -f $apk, $sizeMB) -ForegroundColor Green

Write-Host '=== adb install -r ===' -ForegroundColor Cyan
if ([string]::IsNullOrWhiteSpace($Serial)) {
    & $adb install -r $apk
} else {
    & $adb -s $Serial install -r $apk
}
if ($LASTEXITCODE -ne 0) { throw "adb install failed" }
Write-Host '安装完成 ✓' -ForegroundColor Green
