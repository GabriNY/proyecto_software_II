param([switch]$AuthorizedLocal,[switch]$Authenticated)
if (-not $AuthorizedLocal) { Write-Error 'Confirma el entorno de pruebas con -AuthorizedLocal'; exit 3 }
$cliArgs = @('--authorized-local')
if ($Authenticated) { $cliArgs += '--authenticated' }
& node (Join-Path $PSScriptRoot 'run-zap.js') @cliArgs
exit $LASTEXITCODE
