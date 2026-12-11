param(
    [Parameter(Mandatory = $true)]
    [string]$BackendPath,
    [switch]$DeviceTests
)

$ErrorActionPreference = 'Stop'
$androidPath = Split-Path $PSScriptRoot -Parent
$resolvedBackend = (Resolve-Path -LiteralPath $BackendPath).Path
if (-not (Test-Path -LiteralPath (Join-Path $resolvedBackend 'server.js'))) {
    throw 'No se encontró server.js en BackendPath.'
}
$previousBackend = $env:KAHU_BACKEND_PATH
if (-not $env:KAHU_TEST_VET_PASSWORD) {
    Write-Warning 'Falta KAHU_TEST_VET_PASSWORD: las pruebas de login veterinario se marcarán omitidas.'
}
try {
    $env:KAHU_BACKEND_PATH = $resolvedBackend
    Push-Location -LiteralPath $resolvedBackend
    try {
        & npm.cmd test
        if ($LASTEXITCODE -ne 0) { throw 'Fallaron las pruebas HTTP del backend.' }
    } finally { Pop-Location }

    Push-Location -LiteralPath $androidPath
    try {
        & .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest --rerun-tasks --console=plain
        if ($LASTEXITCODE -ne 0) { throw 'Fallaron las comprobaciones Android.' }
        if ($DeviceTests) {
            # Start the real backend separately before requesting device tests.
            & .\gradlew.bat :app:connectedDebugAndroidTest --console=plain
            if ($LASTEXITCODE -ne 0) { throw 'Fallaron las pruebas en dispositivo.' }
        }
    } finally { Pop-Location }
} finally {
    $env:KAHU_BACKEND_PATH = $previousBackend
}
