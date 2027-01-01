<#
.SYNOPSIS
    一键更新模组版本号、重新编译打包、同步到测试端 mods，并可选自动提交打 Tag 推送至 GitHub。
.EXAMPLE
    .\bump-version.ps1
    .\bump-version.ps1 -NewVersion 2.1.0
    .\bump-version.ps1 -NewVersion 2.1.0 -GitPush
    .\bump-version.ps1 -NewVersion 2.1.0 -SkipBuild
#>
param(
    [string]$NewVersion,
    [switch]$SkipBuild,
    [switch]$GitPush,
    [string]$ModsDir = "C:\Users\96913\Desktop\.minecraft\versions\1.20.1-魔禁系列测试\mods"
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

Write-Host "==============================================" -ForegroundColor Cyan
Write-Host "  Toaru: Phases & Magic 一键版本更新工具" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host "当前版本号: $oldVersion" -ForegroundColor Yellow

if (-not $NewVersion) {
    $NewVersion = (Read-Host "请输入新版本号 (例如 2.1.0 或 3.0.0)").Trim()
}

if (-not ($NewVersion -match "^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z\.-]+)?$")) {
    Write-Error "版本号格式不合法：$NewVersion（请使用语义化版本号，如 2.1.0 或 3.0.0-beta.1）"
    exit 1
}

# 1. 更新 gradle.properties
$updatedProps = $propsContent -replace "(?m)^mod_version=.+$", "mod_version=$NewVersion"
[System.IO.File]::WriteAllText($propsPath, $updatedProps, (New-Object System.Text.UTF8Encoding($false)))
Write-Host "[1/4] 已更新 gradle.properties: $oldVersion -> $NewVersion" -ForegroundColor Green

# 2. 重新编译构建
if (-not $SkipBuild) {
    $jdk17 = Join-Path $env:USERPROFILE ".jdks\temurin-17"
    if (Test-Path $jdk17) {
        $env:JAVA_HOME = $jdk17
        $env:PATH = "$jdk17\bin;$env:PATH"
    }
    Write-Host "[2/4] 正在使用 Gradle 编译 Forge 1.20.1 新版本 $NewVersion ..." -ForegroundColor Cyan
    & .\gradlew.bat :forge:build --no-daemon
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Gradle 编译失败，请检查报错！"
        exit $LASTEXITCODE
    }

    $jarName = "$archiveBase-$NewVersion+mc1.20.1-forge.jar"
    $builtJar = Join-Path $PSScriptRoot "forge\build\libs\$jarName"
    if (-not (Test-Path $builtJar)) {
        Write-Error "未找到构建产物：$builtJar"
        exit 1
    }
    Write-Host "[2/4] 编译成功！产物：$builtJar" -ForegroundColor Green

    # 3. 同步到测试端 mods 目录（自动清理旧版同名模组 jar，防止双版本冲突）
    if (Test-Path $ModsDir) {
        Get-ChildItem -Path $ModsDir -Filter "$archiveBase-*.jar" -ErrorAction SilentlyContinue | Remove-Item -Force
        Copy-Item -Path $builtJar -Destination (Join-Path $ModsDir $jarName) -Force
        Write-Host "[3/4] 已清理旧版本并同步 $jarName 至测试端 mods 目录" -ForegroundColor Green
    } else {
        Write-Host "[3/4] 未检测到测试端 mods 目录，跳过同步" -ForegroundColor DarkGray
    }
} else {
    Write-Host "[2/4] 已跳过编译构建 (-SkipBuild)" -ForegroundColor DarkGray
    Write-Host "[3/4] 已跳过同步 mods 目录" -ForegroundColor DarkGray
}

# 4. 可选：Git 提交、打 Tag 并推送到 GitHub
$doPush = $GitPush.IsPresent
if (-not $doPush) {
    $ans = (Read-Host "是否自动 Git 提交、打标签 v$NewVersion 并推送到 GitHub？(y/N)").Trim().ToLower()
    if ($ans -eq "y" -or $ans -eq "yes") {
        $doPush = $true
    }
}

if ($doPush) {
    Write-Host "[4/4] 正在提交并推送 v$NewVersion 到 GitHub ..." -ForegroundColor Cyan
    git add gradle.properties
    git commit -m "chore: bump version to $NewVersion"
    if ($LASTEXITCODE -eq 0) {
        git tag -f "v$NewVersion"
        git push origin HEAD
        git push origin "v$NewVersion" --force
        Write-Host "[4/4] 已成功推送代码与标签 v$NewVersion 到 GitHub！" -ForegroundColor Green
    } else {
        Write-Warning "Git 提交未执行（可能没有变更或有冲突），请手动检查 git status。"
    }
} else {
    Write-Host "[4/4] 已跳过 Git 推送。" -ForegroundColor DarkGray
}

Write-Host "`n版本更新完成：$oldVersion -> $NewVersion" -ForegroundColor Cyan
