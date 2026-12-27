$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
. .\java-tools.ps1
& (Get-JavaCraftTool javac) -proc:none -encoding UTF-8 -cp "launcher/loader/*" -d launcher/compiler launcher/source/AnalyzeMod.java
if ($LASTEXITCODE) {throw "Mod analyzer build failed"}
$framework = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319'
$sources = (Get-ChildItem launcher\source -Filter '*.cs').FullName
& "$framework\csc.exe" /nologo /target:winexe /main:Hub /optimize+ $(if(Test-Path Luma.ico){"/win32icon:Luma.ico"}) /out:Luma-1.2.exe /r:"$framework\WPF\PresentationCore.dll" /r:"$framework\WPF\WindowsBase.dll" /r:System.Xaml.dll /r:System.Net.Http.dll /r:System.Web.Extensions.dll /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll $sources
if ($LASTEXITCODE) {throw 'Luma build failed'}

