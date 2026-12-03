param([string]$JarDirectory = $PSScriptRoot)
$ErrorActionPreference = 'Stop'
$dir = (Resolve-Path -LiteralPath $JarDirectory).Path
foreach ($name in @('account-server.jar','game-server.jar')) {
    if (-not (Test-Path -LiteralPath (Join-Path $dir $name) -PathType Leaf)) { throw "Missing $name in $dir" }
}
$java = (Get-Command java.exe -CommandType Application | Select-Object -First 1).Source
foreach ($port in @(5000,5001)) {
    if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { throw "Port $port is already in use." }
}
function Read-Default($Prompt, $Default) {
    $value = Read-Host "$Prompt [$Default]"
    if ([string]::IsNullOrWhiteSpace($value)) { return $Default }
    return $value
}
function Read-Secret($Prompt) {
    $secret = Read-Host $Prompt -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $secret.Dispose() }
}
$keys = @('BATTLESHIP_DB_URL','BATTLESHIP_DB_USER','BATTLESHIP_DB_PASSWORD','BATTLESHIP_TLS_KEYSTORE','BATTLESHIP_TLS_PASSWORD')
$original = @{}
foreach ($key in $keys) { $original[$key] = [Environment]::GetEnvironmentVariable($key,'Process') }
$processes = @()
try {
    $env:BATTLESHIP_DB_URL = Read-Default 'DB URL' 'jdbc:mariadb://localhost:3306/battleship_dev'
    $env:BATTLESHIP_DB_USER = Read-Default 'DB user' 'battleship_server'
    $env:BATTLESHIP_DB_PASSWORD = Read-Secret 'DB password'
    $path = (Read-Default 'TLS keystore path' (Join-Path $HOME 'battleship-certs\server.p12')).Trim('"')
    $env:BATTLESHIP_TLS_KEYSTORE = (Resolve-Path -LiteralPath $path).Path
    $env:BATTLESHIP_TLS_PASSWORD = Read-Secret 'TLS password'
    if (-not $env:BATTLESHIP_DB_PASSWORD -or -not $env:BATTLESHIP_TLS_PASSWORD) { throw 'Passwords must not be empty.' }
    $processes += Start-Process -FilePath $java -ArgumentList '-jar account-server.jar 0.0.0.0' -WorkingDirectory $dir -PassThru
    # GameServer needs only database settings.
    Remove-Item Env:BATTLESHIP_TLS_KEYSTORE, Env:BATTLESHIP_TLS_PASSWORD -ErrorAction SilentlyContinue
    $processes += Start-Process -FilePath $java -ArgumentList '-jar game-server.jar' -WorkingDirectory $dir -PassThru
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$original[$key],'Process') }
    Write-Host 'Servers launched. Verify both server consoles and ports 5000/5001.'
    Read-Host 'Press Enter to stop these server processes' | Out-Null
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$original[$key],'Process') }
    foreach ($process in $processes) {
        if (-not $process.HasExited) { Stop-Process -InputObject $process -ErrorAction SilentlyContinue }
        $process.Dispose()
    }
}
