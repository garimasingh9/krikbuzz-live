param([Parameter(Mandatory=$true)][string]$BriefPath)
$ErrorActionPreference = 'Stop'
$brief = Get-Content -Raw -LiteralPath $BriefPath
$value = [regex]::Match($brief, '(?m)^\s*GEMINI_API_KEY=([^\s]+)').Groups[1].Value.Trim()
if ([string]::IsNullOrWhiteSpace($value)) { throw 'No Gemini key found in the supplied brief.' }
$secure = ConvertTo-SecureString $value -AsPlainText -Force
$secure | Export-Clixml -LiteralPath (Join-Path $PSScriptRoot '.env.gemini.clixml')
Remove-Variable value, brief, secure -ErrorAction SilentlyContinue
Write-Output 'Encrypted local Gemini credential saved for this Windows user.'
