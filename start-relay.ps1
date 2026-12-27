$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (-not (Test-Path "out\javacraft\RelayServer.class")) {
    & "$PSScriptRoot\build.ps1"
}
$port = if ($args.Count -ge 1) { $args[0] } else { "25566" }
Write-Host "Starting JavaCraft Relay & Accounts Server on TCP port $port..."
Write-Host "Friends in other cities/countries can connect by entering this server's IP:$port as the Relay address."
& java -cp out javacraft.RelayServer $port
