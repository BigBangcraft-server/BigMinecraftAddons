#!/usr/bin/env python3
"""Stage one pinned Porto update and apply it under the backend launcher's lock."""

import argparse
import difflib
import fcntl
import hashlib
import json
import os
from pathlib import Path
import shutil
import stat
import subprocess
from tempfile import NamedTemporaryFile, TemporaryDirectory

ADDON = Path("mods/big-minecraft-addons-0.8.8-server.jar")
SKILLS = Path("mods/bigbangskills-fabric-0.1.0-hml.16-public.jar")
GYMS = Path("mods/bigbanggyms-0.5.4.jar")
LAUNCHER = Path("startserver.sh")
LOCK = Path("ops/servidor.lock")
PROFILE = Path("config/bigbangvotes/votes.json")
STAGE = Path("ops/votos-next-start")
PENDING = STAGE / "pending"
APPLIED = STAGE / "applied"
CANDIDATE = STAGE / "porto-candidato.jar"
BACKUP = STAGE / "porto-anterior.jar"
BASE = "8193dc2a5c73096b690be740adcff1da24381fbe55919375a52046850350476d"
TARGET = "88653fc1dd8f41510a9ae5f877feeadfe8c6c7331fb6c2ee2e089bf58f5248d3"
SKILLS_PIN = "30a89712c704e1cbebdfbae841218e2862c8439e59892d932910effe04ab24c8"
GYMS_PIN = "0e8a42da21d3ea14ddb0f0c9f8426b947e86b589f0cb4b3bf479df2bb3a7e728"
LOCK_LINE = b"flock -n 9 || { echo 'Servidor em execu\xc3\xa7\xc3\xa3o.' >&2; exit 1; }\n"
ANCHOR = b"  inicio=$SECONDS\n  touch ops/inicio-jvm\n"
HOOK = b"""  if [[ -f ops/votos-next-start/pending ]]; then
    python3 ops/votos-next-start/apply.py --apply-next-start <&- >>ops/votos-next-start/apply.log 2>&1 ||
      printf '%s\\n' 'Votos: aplicacao pendente recusada. Confira a supervisao.' >&2
  fi
"""


def read_file(path):
    if not stat.S_ISREG(path.lstat().st_mode):
        raise ValueError(f"Arquivo regular esperado: {path}")
    return path.read_bytes()


def digest(data):
    return hashlib.sha256(data).hexdigest()


def pinned(path, expected):
    data = read_file(path)
    if digest(data) != expected:
        raise ValueError(f"SHA-256 divergente: {path}")
    return data


def sync_directory(path):
    fd = os.open(path, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


def atomic_write(path, data, mode):
    with NamedTemporaryFile(dir=path.parent, prefix=f".{path.name}.", delete=False) as file:
        temporary = Path(file.name)
        try:
            os.fchmod(file.fileno(), mode)
            file.write(data)
            file.flush()
            os.fsync(file.fileno())
            os.replace(temporary, path)
            sync_directory(path.parent)
        finally:
            temporary.unlink(missing_ok=True)


def with_hook(source):
    if source.count(LOCK_LINE) != 1 or source.count(ANCHOR) != 1 or HOOK in source:
        raise ValueError("O launcher não corresponde à estrutura verificada")
    if source.index(LOCK_LINE) > source.index(ANCHOR):
        raise ValueError("A guarda de lançamento deve preceder o hook")
    return source.replace(ANCHOR, HOOK + ANCHOR)


def production_profile():
    data = read_file(PROFILE)
    profile = json.loads(data)
    expected = {"enabled": False, "menuOnly": True, "publicLinks": True, "minecraftMpApi": True}
    sites = profile.get("sites", [])
    if any(profile.get(key) is not value for key, value in expected.items()):
        raise ValueError("O perfil não é o piloto Minecraft-MP sem callbacks")
    if (len(sites) != 4 or {site["id"] for site in sites} !=
            {"minevotes", "minecraftmp", "minecraftserversorg", "ceugg"}
            or any(site.get("enabled") is not False for site in sites)):
        raise ValueError("Lista de provedores ou callbacks divergentes")
    token = PROFILE.parent / "tokens/minecraftmp-api.secret"
    mode = token.lstat().st_mode
    if not stat.S_ISREG(mode) or stat.S_IMODE(mode) not in {0o400, 0o600}:
        raise ValueError("Permissões inválidas no arquivo privado do piloto")
    return data


def pinned_runtime():
    pinned(SKILLS, SKILLS_PIN)
    pinned(GYMS, GYMS_PIN)
    return production_profile()


def verify_network_manifest():
    manifest = Path("ops/rede.sha256")
    for line in read_file(manifest).decode().splitlines():
        parts = line.split(maxsplit=1)
        if len(parts) == 2 and Path(parts[1].lstrip("*")) in {ADDON, LAUNCHER}:
            raise ValueError("O manifesto de rede referencia o launcher ou o Porto. Repin necessário")
    subprocess.run(["sha256sum", "--quiet", "-c", str(manifest)], check=True)


def existing_backend():
    root = Path.cwd()
    for process in Path("/proc").iterdir():
        if not process.name.isdecimal():
            continue
        try:
            if process.stat().st_uid != os.getuid():
                continue
            if (process / "comm").read_text().strip() != "java":
                continue
            if (process / "cwd").readlink() == root:
                return True
        except (FileNotFoundError, ProcessLookupError):
            continue
    return False


def launcher_locked():
    lock_stat = LOCK.lstat()
    held_stat = os.fstat(9)
    if not stat.S_ISREG(lock_stat.st_mode) or not os.path.samestat(lock_stat, held_stat):
        raise ValueError("O descritor 9 deve ser a trava do launcher")
    fcntl.flock(9, fcntl.LOCK_EX | fcntl.LOCK_NB)
    with LOCK.open("rb") as probe:
        try:
            fcntl.flock(probe, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            pass
        else:
            raise ValueError("A trava do launcher não está efetiva")
    if existing_backend():
        raise ValueError("A JVM do backend continua ativa")


def stage(candidate, launcher_hash, dry_run):
    with Path("ops/reinicio-agendado.lock").open("rb") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        if any(Path("ops", name).exists() for name in ("watchdog-pausado", "parada-intencional")):
            raise ValueError("Outra manutenção está em curso")
        if STAGE.exists() or STAGE.is_symlink():
            raise ValueError("Já existe uma atualização pendente ou histórico neste caminho")
        launcher = pinned(LAUNCHER, launcher_hash)
        updated = with_hook(launcher)
        subprocess.run(["bash", "-n"], input=updated, check=True)
        verify_network_manifest()
        profile = pinned_runtime()
        original = pinned(ADDON, BASE)
        incoming = pinned(candidate, TARGET)
        if dry_run:
            print("".join(difflib.unified_diff(launcher.decode().splitlines(keepends=True),
                                             updated.decode().splitlines(keepends=True),
                                             "startserver.sh", "startserver.sh (próximo start)")), end="")
            print("PORTO_VOTOS_STAGE_CHECK_OK")
            return

        with TemporaryDirectory(dir=STAGE.parent, prefix=".votos-next-start-") as directory:
            prepared = Path(directory) / "payload"
            prepared.mkdir(mode=0o700)
            for name, data in {
                "apply.py": read_file(Path(__file__)),
                CANDIDATE.name: incoming, BACKUP.name: original,
                "votes-anterior.json": profile, "startserver-anterior.sh": launcher,
                PENDING.name: (digest(profile) + "\n").encode(),
            }.items():
                atomic_write(prepared / name, data, 0o600)
            pinned(LAUNCHER, launcher_hash)
            pinned(ADDON, BASE)
            if production_profile() != profile:
                raise ValueError("O perfil mudou durante o staging")
            os.rename(prepared, STAGE)
            sync_directory(STAGE.parent)
            atomic_write(LAUNCHER, updated, stat.S_IMODE(LAUNCHER.stat().st_mode))
        print("PORTO_VOTOS_STAGED: JAR ativo preservado. Próximo start do launcher autorizado.")


def apply_next_start():
    launcher_locked()
    expected_profile = read_file(PENDING).decode().strip()
    if digest(pinned_runtime()) != expected_profile:
        raise ValueError("O perfil piloto mudou após o staging")
    verify_network_manifest()
    candidate = pinned(CANDIDATE, TARGET)
    original = pinned(BACKUP, BASE)
    current = digest(read_file(ADDON))
    if current not in {BASE, TARGET}:
        raise ValueError("O Porto ativo não é a base nem o candidato esperado")
    mode = stat.S_IMODE(ADDON.stat().st_mode)
    try:
        if current == BASE:
            atomic_write(ADDON, candidate, mode)
        pinned(ADDON, TARGET)
        verify_network_manifest()
    except (OSError, ValueError, subprocess.CalledProcessError):
        if digest(read_file(ADDON)) == TARGET:
            atomic_write(ADDON, original, mode)
            pinned(ADDON, BASE)
        raise
    os.replace(PENDING, APPLIED)
    sync_directory(STAGE)
    print(f"PORTO_VOTOS_NEXT_START_APPLIED {TARGET}", flush=True)


def rollback_offline():
    launcher_locked()
    if PENDING.exists():
        raise ValueError("A atualização ainda está pendente. Cancele o marcador antes da reversão")
    pinned(ADDON, TARGET)
    original = pinned(BACKUP, BASE)
    verify_network_manifest()
    atomic_write(ADDON, original, stat.S_IMODE(ADDON.stat().st_mode))
    pinned(ADDON, BASE)
    print(f"PORTO_VOTOS_ROLLBACK_OK {BASE}", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_mutually_exclusive_group(required=True)
    modes.add_argument("--stage", type=Path, metavar="CANDIDATO")
    modes.add_argument("--apply-next-start", action="store_true")
    modes.add_argument("--rollback-offline", action="store_true")
    parser.add_argument("--launcher-sha256")
    parser.add_argument("--dry-run", action="store_true", help="Confere os insumos e mostra o diff de --stage")
    args = parser.parse_args()
    if args.dry_run and args.stage is None:
        parser.error("--dry-run requer --stage")
    try:
        if args.stage is not None:
            if args.launcher_sha256 is None:
                parser.error("--stage requer --launcher-sha256 conferido no backend")
            stage(args.stage, args.launcher_sha256, args.dry_run)
        elif args.apply_next_start:
            apply_next_start()
        else:
            rollback_offline()
    except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"Votos: {error}\n")


if __name__ == "__main__":
    main()
