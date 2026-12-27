$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
. (Join-Path $PSScriptRoot "java-tools.ps1")
$out = Join-Path $PSScriptRoot "out"
if (-not (Test-Path $out)) { New-Item -ItemType Directory -Path $out | Out-Null }
$cp = (Get-ChildItem (Join-Path $PSScriptRoot "libs") -Filter "*.jar" | ForEach-Object { $_.FullName }) -join ";"
$srcs = Get-ChildItem (Join-Path $PSScriptRoot "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
Write-Host "Compiling $($srcs.Count) Java files..."
& (Get-JavaCraftTool javac) -encoding UTF-8 -cp $cp -d $out $srcs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Build succeeded."

