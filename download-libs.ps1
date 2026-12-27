$ErrorActionPreference = "Stop"
$libs = Join-Path $PSScriptRoot "libs"
New-Item -ItemType Directory -Force -Path $libs | Out-Null
$v = "3.3.4"
$base = "https://repo.maven.apache.org/maven2/org/lwjgl"
$files = @()
foreach ($m in @("lwjgl", "lwjgl-glfw", "lwjgl-opengl", "lwjgl-stb")) {
    $files += "$base/$m/$v/$m-$v.jar"
    $files += "$base/$m/$v/$m-$v-natives-windows.jar"
}
$files += "https://repo.maven.apache.org/maven2/org/joml/joml/1.10.8/joml-1.10.8.jar"
foreach ($u in $files) {
    $name = Split-Path $u -Leaf
    $dst = Join-Path $libs $name
    if (-not (Test-Path $dst)) {
        Write-Host "Downloading $name"
        Invoke-WebRequest -Uri $u -OutFile $dst -UseBasicParsing
    }
}
Write-Host "Done."
