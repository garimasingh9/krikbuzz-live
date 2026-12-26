$ErrorActionPreference = 'Stop'
$geminiFile = Join-Path $PSScriptRoot '.env.gemini.clixml'
if (-not $env:GEMINI_API_KEY -and (Test-Path -LiteralPath $geminiFile)) {
    $secret = Import-Clixml -LiteralPath $geminiFile
    $env:GEMINI_API_KEY = [System.Net.NetworkCredential]::new('', $secret).Password
    if (-not $env:AI_PROVIDER) { $env:AI_PROVIDER = 'gemini' }
}
$modelFile = Join-Path $PSScriptRoot '.env.gemini-model'
if (-not $env:GEMINI_MODEL -and (Test-Path -LiteralPath $modelFile)) {
    $env:GEMINI_MODEL = (Get-Content -Raw -LiteralPath $modelFile).Trim()
}
if (-not $env:DB_PASSWORD) {
    $securePassword = Read-Host 'PostgreSQL password' -AsSecureString
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
}
try {
    & "$PSScriptRoot\mvnw.cmd" -B spring-boot:run
    exit $LASTEXITCODE
} finally {
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
}
