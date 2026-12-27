function Get-JavaCraftTool([string]$Tool) {
    $roots = @()
    if ($env:JAVA_HOME) { $roots += $env:JAVA_HOME }
    $latest = Join-Path $env:ProgramFiles "Java\latest"
    if (Test-Path $latest) {
        $roots += Get-ChildItem -LiteralPath $latest -Directory -Filter 'jdk-*' |
            Sort-Object Name -Descending | Select-Object -ExpandProperty FullName
    }
    foreach ($root in $roots) {
        $jdk = Get-Item -LiteralPath $root -ErrorAction SilentlyContinue
        if ($jdk.Target) { $root = @($jdk.Target)[0] }
        $exe = Join-Path $root "bin\$Tool.exe"
        if ((Test-Path -LiteralPath $exe) -and (Test-Path -LiteralPath (Join-Path $root 'bin\javac.exe'))) { return $exe }
    }
    return (Get-Command "$Tool.exe" -CommandType Application -ErrorAction Stop).Source
}

