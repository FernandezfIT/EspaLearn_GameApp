# Detiene exclusivamente el helper LAN de ESTE repo, nunca Spring/MySQL/emulador.
param([switch]$QuitarFirewall)
$ErrorActionPreference = 'Stop'
$script = Join-Path $PSScriptRoot 'servidor_demo_lan.py'
$ids = @(Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique)
foreach ($numero in $ids) {
    $p = Get-CimInstance Win32_Process -Filter ('ProcessId=' + $numero)
    if (-not $p -or -not $p.CommandLine.Contains($script)) { throw '8081 pertenece a otro proceso: no se detiene nada automaticamente.' }
}
foreach ($numero in $ids) { Stop-Process -Id $numero -ErrorAction Stop }
Write-Host 'Acceso LAN de la demo detenido (o ya estaba detenido). Spring/MySQL no se modifican.'
if ($QuitarFirewall) {
    $fw = Join-Path $PSScriptRoot 'firewall_demo_local.ps1'
    $admin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
    if ($admin) { & $fw -Accion Quitar }
    else {
        $argumentos = '-NoProfile -ExecutionPolicy Bypass -File "' + $fw + '" -Accion Quitar'
        $p = Start-Process powershell.exe -Verb RunAs -ArgumentList $argumentos -Wait -PassThru
        if ($p.ExitCode -ne 0) { throw 'Acceso detenido, pero no se confirmo quitar la regla de firewall.' }
    }
}
