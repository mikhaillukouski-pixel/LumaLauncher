$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
. (Join-Path $PSScriptRoot "java-tools.ps1")
$main = Get-Item -LiteralPath (Join-Path $PSScriptRoot "out\javacraft\Main.class") -ErrorAction SilentlyContinue
if (!$main -or (Get-ChildItem src -Recurse -Filter "*.java" | Where-Object { $_.LastWriteTimeUtc -gt $main.LastWriteTimeUtc } | Select-Object -First 1)) {
    & (Join-Path $PSScriptRoot "build.ps1")
}
$cp = (Join-Path $PSScriptRoot "out") + ";" + ((Get-ChildItem (Join-Path $PSScriptRoot "libs") -Filter "*.jar" | ForEach-Object { $_.FullName }) -join ";")
& (Get-JavaCraftTool java) --enable-native-access=ALL-UNNAMED -cp "launcher/loader/*;libs/*" net.fabricmc.loader.impl.launch.knot.KnotClient @args

