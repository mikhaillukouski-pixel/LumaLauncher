$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
. .\java-tools.ps1
& .\download-libs.ps1
$loader = 'launcher\loader'
New-Item -ItemType Directory -Force $loader | Out-Null
foreach ($line in Get-Content launcher\dependencies.txt) {
    $sha, $url = $line.Split(' ')
    $path = Join-Path $loader ($url.Split('/')[-1])
    if (!(Test-Path -LiteralPath $path)) {
        $tmp = "$path.$([Guid]::NewGuid()).part"
        try {
            Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $tmp
            if ((Get-FileHash $tmp).Hash -ne $sha) { throw "Checksum mismatch for $url" }
            Move-Item -LiteralPath $tmp -Destination $path
        } finally { if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp } }
    }
    if ((Get-FileHash $path).Hash -ne $sha) { throw "Unexpected library $path" }
}
& .\build.ps1
if ($LASTEXITCODE) {throw 'Game build failed'}
$bridge='launcher\compiler\bridge'
New-Item -ItemType Directory -Force "$bridge\META-INF\services" | Out-Null
& (Get-JavaCraftTool javac) -proc:none -encoding UTF-8 -cp 'launcher/loader/*' -d $bridge launcher/source/Provider.java
if ($LASTEXITCODE) {throw 'Provider build failed'}
'luma.Provider' | Set-Content -Encoding ASCII "$bridge\META-INF\services\net.fabricmc.loader.impl.game.GameProvider"
& (Get-JavaCraftTool jar) cf launcher/loader/bridge.jar -C $bridge .
if ($LASTEXITCODE) {throw 'Bridge build failed'}
& .\launcher\build-luma.ps1

