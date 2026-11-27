"""Extrae cobertura binaria ya generada SÓLO de emulator5556/AVD de pruebas.

No instala, inicia pruebas/apps, crea recorridos ni altera datos del dispositivo.
Usa TAR: adb exec-out puede mezclar estadísticas stderr de dd con el binario.
"""
import argparse
import io
import os
from pathlib import Path
import shutil
import subprocess
import tarfile

ROOT = Path(__file__).resolve().parents[1]
SERIAL = 'emulator-5556'
AVD = 'EspaLearn_F4_Verificacion'
PAQUETE = 'com.example.espalearn'


def extraer(adb):
    nombre = subprocess.run([adb, '-s', SERIAL, 'emu', 'avd', 'name'], check=True,
                            capture_output=True, text=True, timeout=15).stdout.splitlines()
    if AVD not in nombre:
        raise ValueError('5556 no corresponde al AVD dedicado; no tocar el personal')
    archivo = subprocess.run([adb, '-s', SERIAL, 'exec-out', 'run-as', PAQUETE,
                              'tar', '-cf', '-', 'files/cobertura.ec'], check=True,
                             capture_output=True, timeout=30).stdout
    with tarfile.open(fileobj=io.BytesIO(archivo)) as tar:
        miembro = tar.getmember('files/cobertura.ec')
        if not miembro.isfile():
            raise ValueError('La cobertura no es un archivo regular')
        datos = tar.extractfile(miembro).read()
    if len(datos) != miembro.size or len(datos) < 100 or not datos.startswith(bytes.fromhex('01c0c0')):
        raise ValueError('Cobertura vacía/inválida; no producir informe')
    return datos


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    if not sdk:
        sdk = str(Path(os.environ['LOCALAPPDATA'])/'Android/Sdk') if 'LOCALAPPDATA' in os.environ else str(Path.home()/'Android/Sdk')
    candidato = Path(sdk)/'platform-tools'/('adb.exe' if os.name == 'nt' else 'adb')
    parser.add_argument('--adb', default=shutil.which('adb') or str(candidato))
    args = parser.parse_args()
    datos = extraer(args.adb)
    destino = ROOT/'app/build/outputs/code_coverage/manual5556/coverage.ec'
    destino.parent.mkdir(parents=True, exist_ok=True)
    destino.write_bytes(datos)
    print('Cobertura original de5556:', len(datos), 'bytes ->', destino)


if __name__ == '__main__':
    main()
