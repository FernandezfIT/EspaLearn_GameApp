# Inicia SOLO el acceso LAN. Spring/MySQL deben estar listos según docs/f1-backend.md.
param(
    [Parameter(Mandatory=$true)][string]$Interfaz,
    [switch]$ConfigurarFirewall,
    [string]$Python
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$red = Get-NetIPConfiguration -InterfaceAlias $Interfaz
$ips = @($red.IPv4Address | Where-Object { $_.IPAddress -notlike '169.254.*' })
$gateways = @($red.IPv4DefaultGateway)
if ($ips.Count -ne 1 -or $gateways.Count -ne 1) { throw 'Red ambigua: conecta el PC solo al hotspot del telefono y revisa la interfaz.' }
$pc = $ips[0].IPAddress
$telefono = $gateways[0].NextHop
if (-not $Python) { $Python = (Get-Command python.exe).Source }
if (-not (Test-Path -LiteralPath $Python -PathType Leaf)) { throw 'No se encontro Python.' }
# Validacion del mismo helper que atiende las conexiones, sin iniciar el servidor.
& $Python -c 'import sys;sys.path.insert(0,sys.argv[1]);from servidor_demo_lan import privada;privada(sys.argv[2]);privada(sys.argv[3])' $PSScriptRoot $pc $telefono
if ($LASTEXITCODE -ne 0) { throw 'Solo se admite una red privada RFC1918.' }
try {
    $c = Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/catalogo?version=catalogo-150-v1' -TimeoutSec 8
    if ($c.versionCatalogo -ne 'catalogo-150-v1' -or $c.palabras.Count -ne 150) { throw 'Catalogo incorrecto.' }
} catch { throw 'Primero inicia Spring/MySQL locales con catalogo150, GroqOFF. No se abrira acceso a otro backend.' }
Write-Host 'Usar EXCLUSIVAMENTE conectado al punto de acceso de tu telefono, no en una red institucional.' -ForegroundColor Yellow
Write-Host ('IP del PC para guardar en la app: ' + $pc) -ForegroundColor Cyan
Write-Host ('Telefono/puerta de enlace: ' + $telefono)
Write-Host 'No se abren 8080/3307 ni se modifican perfiles o recorridos.'
if ($ConfigurarFirewall) {
    $fw = Join-Path $PSScriptRoot 'firewall_demo_local.ps1'
    $admin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
    if ($admin) {
        & $fw -Accion Crear -IpPc $pc -IpTelefono $telefono -Interfaz $Interfaz -Python $Python
    } else {
        $argumentos = '-NoProfile -ExecutionPolicy Bypass -File "' + $fw + '" -Accion Crear -IpPc "' + $pc + '" -IpTelefono "' + $telefono + '" -Interfaz "' + $Interfaz + '" -Python "' + $Python + '"'
        $p = Start-Process powershell.exe -Verb RunAs -ArgumentList $argumentos -Wait -PassThru
        if ($p.ExitCode -ne 0) { throw 'No se confirmo la regla limitada; no se inicia el acceso.' }
    }
}
$escuchas = @(Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue)
if ($escuchas.Count -gt 0) {
    if ($escuchas.Count -eq 1 -and $escuchas[0].LocalAddress -eq $pc) {
        $owner = Get-CimInstance Win32_Process -Filter ('ProcessId=' + $escuchas[0].OwningProcess)
        if ($owner.CommandLine -like '*servidor_demo_lan.py*' -and $owner.CommandLine.Contains($pc) -and $owner.CommandLine.Contains($telefono)) {
            Write-Host 'El acceso de esta demo ya esta iniciado para esas direcciones. No se duplica.'
            exit 0
        }
    }
    throw '8081 ya esta ocupado: revisar proceso antes de cambiar o detener nada.'
}
Write-Host 'Deja esta ventana abierta durante la demo. Ctrl+C detiene SOLO el acceso LAN.' -ForegroundColor Green
& $Python (Join-Path $PSScriptRoot 'servidor_demo_lan.py') --pc-ip $pc --telefono-ip $telefono
