param([Parameter(Mandatory=$true)][string]$LogicalZoomJar)
$ErrorActionPreference = 'Stop'
$jar = (Resolve-Path -LiteralPath $LogicalZoomJar).Path
if ((Get-FileHash -LiteralPath $jar -Algorithm SHA512).Hash -ne '3914D15F37FC208496A13E8956988FC8CBE4B7673E39B4835748FF3655267F4F3D99E39EE4926880D562663E354966096E4B1ABA65C5C66DED947DD7A28CC1ED') { throw 'Expected Logical Zoom 0.0.26 from Modrinth 8T4BLoiy' }
Set-Location (Split-Path -Parent $PSScriptRoot)
. .\java-tools.ps1
$src = (Get-ChildItem launcher\source\adapters -Filter *.java).FullName
& (Get-JavaCraftTool javac) -proc:none -encoding UTF-8 -cp "out;libs/*;launcher/loader/*;$jar" -d launcher\adapters $src
if ($LASTEXITCODE) {throw 'Adapter build failed'}

