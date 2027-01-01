<#
.SYNOPSIS
    一键更新 NeoForge 1.21.4 模组版本号、重新编译打包、可选提交推送。
#>
param(
    [string]$NewVersion,
    [switch]$SkipBuild,
    [switch]$GitPush
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$propsPath = Join-Path $PSScriptRoot "gradle.properties"
if (-not (Test-Path $propsPath)) {
    Write-Error "未找到 gradle.properties！"
    exit 1
}

$propsContent = Get-Content -Path $propsPath -Raw -Encoding UTF8
$oldVersion = ""
if ($propsContent -match "(?m)^mod_version=(.+)$") {
    $oldVersion = $Matches[1].Trim()
}
$archiveBase = "toaru-phases-magic"
if ($propsContent -match "(?m)^archives_base_name=(.+)$") {
    $archiveBase = $Matches[1].Trim()
}

if (-not $NewVersion) {
    $NewVersion = (Read-Host "请输入新版本号 (例如 2.2.0)").Trim()
}
if (-not ($NewVersion -match "^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z\.-]+)?$")) {
    Write-Error "版本号格式不合法：$NewVersion"
    exit 1
}

$updatedProps = $propsContent -replace "(?m)^mod_version=.+$", "mod_version=$NewVersion"
[System.IO.File]::WriteAllText($propsPath, $updatedProps, (New-Object System.Text.UTF8Encoding($false)))
Write-Host "[1/2] 已更新 gradle.properties: $oldVersion -> $NewVersion" -ForegroundColor Green

if (-not $SkipBuild) {
    $jdk21 = Join-Path $env:USERPROFILE ".jdks\temurin-21"
    if (Test-Path $jdk21) {
        $env:JAVA_HOME = $jdk21
        $env:PATH = "$jdk21\bin;$env:PATH"
    }
    Write-Host "[2/2] 正在使用 Gradle 编译 NeoForge 1.21.4 $NewVersion ..." -ForegroundColor Cyan
    & .\gradlew.bat build --no-daemon
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Gradle 编译失败！"
        exit $LASTEXITCODE
    }
}

if ($GitPush.IsPresent) {
    git add gradle.properties
    git commit -m "chore(1.21.4): bump version to $NewVersion"
    git push origin 1.21.4
}
