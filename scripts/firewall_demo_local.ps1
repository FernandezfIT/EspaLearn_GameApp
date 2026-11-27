# Sólo la regla de la demo: nunca desactiva firewall ni publica MySQL/backend8080.
param(
    [ValidateSet('Ver','Crear','Quitar')][string]$Accion = 'Ver',
    [string]$IpPc,
    [string]$IpTelefono, # Una o varias IPs, separadas por coma. No es necesariamente el gateway.
    [string]$Interfaz,
    [string]$Python
)
$ErrorActionPreference = 'Stop'
$nombre = 'EspaLearn-DemoLocal-8081'
$grupo = 'EspaLearn-DemoLocal'
$carpeta = Join-Path $env:LOCALAPPDATA 'EspaLearn\operatividad-lan'
New-Item -ItemType Directory -Force -Path $carpeta | Out-Null
function IpPrivada([string]$texto) {
    $ip = [Net.IPAddress]::Parse($texto)
    if ($ip.AddressFamily -ne [Net.Sockets.AddressFamily]::InterNetwork) { throw 'Se requiere IPv4' }
    $b = $ip.GetAddressBytes()
    if (-not ($b[0] -eq 10 -or ($b[0] -eq 172 -and $b[1] -ge 16 -and $b[1] -le 31) -or ($b[0] -eq 192 -and $b[1] -eq 168))) { throw 'Solo direcciones privadas RFC1918' }
    return $ip.ToString()
}
$existente = Get-NetFirewallRule -Name $nombre -ErrorAction SilentlyContinue
if ($existente -and $existente.Group -ne $grupo) { throw 'Nombre ocupado por una regla ajena: no modificar' }
if ($Accion -eq 'Ver') {
    if ($existente) {
        $existente | Select-Object Name,Enabled,Direction,Action,Profile | Format-List
        $existente | Get-NetFirewallAddressFilter | Select-Object LocalAddress,RemoteAddress | Format-List
        $existente | Get-NetFirewallPortFilter | Select-Object Protocol,LocalPort | Format-List
    } else { Write-Host 'Regla de demo no creada.' }
    exit 0
}
$admin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $admin) { throw 'Esta accion requiere PowerShell elevado; no se cambia nada.' }
if ($Accion -eq 'Quitar') {
    if ($existente) { $existente | Remove-NetFirewallRule }
    @{ accion='Quitada'; regla=$nombre; fecha=(Get-Date).ToString('o') } | ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $carpeta 'firewall-estado.json')
    Write-Host 'Regla exclusiva de la demo eliminada. Ninguna otra regla modificada.'
    exit 0
}
$IpPc = IpPrivada $IpPc
$clientes = @($IpTelefono.Split(',') | ForEach-Object { IpPrivada $_.Trim() } | Select-Object -Unique)
if ($clientes.Count -lt 1 -or $clientes -contains $IpPc) { throw 'Indica IPs de telefonos distintas a la del PC' }
$direcciones = @(Get-NetIPAddress -AddressFamily IPv4 -IPAddress $IpPc -ErrorAction Stop)
if ($Interfaz) { $direcciones = @($direcciones | Where-Object InterfaceAlias -eq $Interfaz) }
if ($direcciones.Count -ne 1) { throw 'No se identifica una unica interfaz con esa IP; indica -Interfaz' }
$Interfaz = $direcciones[0].InterfaceAlias
# La red puede ser un router propio o el hotspot: el telefono no tiene por que ser el gateway.
$red = Get-NetIPConfiguration -InterfaceAlias $Interfaz
if ($red.IPv4Address.IPAddress -notcontains $IpPc) { throw 'La IP del PC cambio: no abrir una regla equivocada' }
if (-not $Python) { $Python = (Get-Command python.exe).Source }
if (-not (Test-Path -LiteralPath $Python -PathType Leaf)) { throw 'Python no encontrado' }
if ($existente) {
    # Se sustituye exclusivamente nuestra regla al cambiar de punto de acceso.
    $existente | Select-Object Name,Group,Enabled,Direction,Action,Profile | ConvertTo-Json |
        Set-Content -Encoding UTF8 (Join-Path $carpeta ('firewall-previo-' + (Get-Date -Format yyyyMMdd-HHmmss) + '.json'))
    $existente | Remove-NetFirewallRule
}
New-NetFirewallRule -Name $nombre -DisplayName 'EspaLearn demo local - solo telefono' -Group $grupo `
    -Description 'Acceso temporal controlado al proxy LAN; no abrir a Internet.' `
    -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8081 `
    -LocalAddress $IpPc -RemoteAddress $clientes -InterfaceAlias $Interfaz `
    -Profile Any -Program $Python -EdgeTraversalPolicy Block | Out-Null
@{ accion='Creada'; regla=$nombre; pc=$IpPc; telefono=$clientes; puerto=8081; interfaz=$Interfaz; python=$Python; fecha=(Get-Date).ToString('o') } |
    ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $carpeta 'firewall-estado.json')
Write-Host 'Regla creada: solo TCP8081 desde el telefono, en la IP e interfaz indicadas. No cambia el perfil de red.'
