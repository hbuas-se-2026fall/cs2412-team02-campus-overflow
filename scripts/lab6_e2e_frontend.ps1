param(
    [string]$Base = "http://127.0.0.1",
    [switch]$SkipWrite
)

# 实验六 E2E 入口：包装 scripts/e2e-smoke.mjs，供 docs/lab6/e2e-develop-report.md 中的命令直接调用。
#   .\scripts\lab6_e2e_frontend.ps1 -Base http://127.0.0.1
#   .\scripts\lab6_e2e_frontend.ps1 -Base http://127.0.0.1:5173 -SkipWrite
$ErrorActionPreference = "Stop"

$scriptPath = Join-Path $PSScriptRoot "e2e-smoke.mjs"
if (-not (Test-Path $scriptPath)) {
    Write-Error "找不到 $scriptPath"
    exit 1
}

$nodeArgs = @($scriptPath, "--base", $Base)
if ($SkipWrite) { $nodeArgs += "--skip-write" }

& node @nodeArgs
exit $LASTEXITCODE
