$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$javaHome = 'C:\Program Files\Java\jdk-21.0.12.1'
Push-Location $projectRoot
try {
    & '.\gradlew.bat' coniferBiomeCheck --console=plain "-Dorg.gradle.java.home=$javaHome"
    if ($LASTEXITCODE -ne 0) { throw 'Regression check failed' }
} finally {
    Pop-Location
}