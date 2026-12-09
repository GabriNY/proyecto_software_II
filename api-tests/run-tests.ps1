param([ValidateSet('all','functional','security')][string]$Suite = 'all')
$ErrorActionPreference = 'Stop'
$names = @('ESHOP_CUSTOMER_PASSWORD','ESHOP_MANAGER_PASSWORD','ESHOP_EMPLOYEE_PASSWORD')
$previous = @{}
Push-Location $PSScriptRoot
try {
    if ($Suite -ne 'security') {
        foreach ($key in $names) {
            $previous[$key] = [Environment]::GetEnvironmentVariable($key, 'Process')
            if (-not $previous[$key]) {
                $secret = Read-Host "Contrasena de prueba para $key" -AsSecureString
                $plain = [System.Net.NetworkCredential]::new('', $secret).Password
                [Environment]::SetEnvironmentVariable($key, $plain, 'Process')
                Remove-Variable plain,secret
            }
        }
    }
    node run-tests.js $Suite
    $result = $LASTEXITCODE
} finally {
    foreach ($key in $previous.Keys) { [Environment]::SetEnvironmentVariable($key, $previous[$key], 'Process') }
    Pop-Location
}
exit $result
