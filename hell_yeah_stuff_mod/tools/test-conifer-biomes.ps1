$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$javaHome = 'C:\Program Files\Java\jdk-21.0.12.1'
Push-Location $projectRoot
try {
    & '.\gradlew.bat' classes --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    $minecraftJar = Get-ChildItem "$projectRoot\build\moddev\artifacts\neoforge-*.jar" |
        Where-Object Name -Match '^neoforge-[\d.]+\.jar$' |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($null -eq $minecraftJar) { throw 'Minecraft runtime artifact not found' }
    $classPath = ((Get-Content "$projectRoot\build\moddev\serverLegacyClasspath.txt") + @(
        $minecraftJar.FullName, "$projectRoot\build\classes\java\main"
    )) -join ';'
    $output = "$projectRoot\build\biome-check"
    New-Item -ItemType Directory -Force -Path $output | Out-Null
    & "$javaHome\bin\javac.exe" -proc:none -sourcepath $output -encoding UTF-8 -cp $classPath -d $output "$PSScriptRoot\ConiferBiomeCheckTest.java"
    if ($LASTEXITCODE -ne 0) { throw 'Regression check compilation failed' }
    & "$javaHome\bin\java.exe" -cp "$output;$classPath" com.example.hell_yeah_stuff.worldgen.ConiferBiomeCheckTest
    if ($LASTEXITCODE -ne 0) { throw 'Regression check failed' }
} finally {
    Pop-Location
}