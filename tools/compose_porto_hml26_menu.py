#!/usr/bin/env python3
"""Build the HML26 Porto menu-only server artifact from verified inputs."""

import argparse
import hashlib
import json
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


VERSION = "0.8.22+porto.galeria.votes.4"
MOD_JSON = "fabric.mod.json"
ADDONS = "com/pedrodalben/bigminecraftaddons/"
VOTE = ADDONS + "vote/"
SERVER = "mods/big-minecraft-addons-0.8.22+porto.galeria.votes.3-server.jar"
CLIENT = "cliente/bigminecraftaddons-0.8.22+porto.galeria47.lab1.jar"
SERVER_SHA = "292fdb8e0d8f5469b2ca3f718eef895a5f66b2667ebc6b3d3e45ade42ab9a8c8"
CLIENT_SHA = "83cdcd354e55b8b39372609939df53898023063fd3e59d1faf2bfb7083295a36"
VOTES3_SHA = "9ddb564b69d9d48a9536674b58155e1a098391d24a39ab1a41424fb28c77b4e6"
VOTES4_SHA = "9c55242027c4c79f8b069a5ceb47b649a61fd497449cdb9a6074b3ec51c74ba5"
PORTO_CLASSES = {
    ADDONS + name + ".class"
    for name in (
        "mission/MissionPackets$LegacyMapGuide",
        "mixin/pokecard/PokeCardBattleMixin",
        "pokecard/PokeCardBattles",
        "pokecard/PokeCardBattles$Snapshot",
        "pokecard/PokeCardCurve",
        "pokecard/PokeCardCurve$Band",
        "pokecard/PokeCardCurve$Candidate",
        "pokecard/PokeCardCurve$Settings",
    )
}
DELTAS = {"VoteConfig", "VoteLedger", "VoteMenu", "VoteReceiver", "Votes"}


def sha256(path):
    with path.open("rb") as content:
        return hashlib.file_digest(content, "sha256").hexdigest()


def entries(path, expected_hash):
    if sha256(path) != expected_hash:
        raise ValueError(f"SHA-256 incorreto: {path.name}")
    with ZipFile(path) as archive:
        names = archive.namelist()
        if len(names) != len(set(names)):
            raise ValueError(f"Entradas ZIP duplicadas: {path.name}")
        return {name: archive.read(name) for name in names if not name.endswith("/")}


def vote_classes(jar):
    return {name: data for name, data in jar.items() if name.startswith(VOTE) and name.endswith(".class")}


def version_only(before, after, source):
    old = json.loads(before[MOD_JSON])
    new = json.loads(after[MOD_JSON])
    if old.pop("version") == new.pop("version") or old != new:
        raise ValueError(f"Metadados fora da mudança de versão: {source}")


def compose(frozen, baseline, menu_build, output):
    server = entries(frozen / SERVER, SERVER_SHA)
    client = entries(frozen / CLIENT, CLIENT_SHA)
    votes3 = entries(baseline, VOTES3_SHA)
    votes4 = entries(menu_build, VOTES4_SHA)
    version_only(votes3, votes4, "fonte do menu")

    if vote_classes(server) != vote_classes(votes3):
        raise ValueError("Classes de votação do HML26 divergem da fonte Votes.3")
    exclusive = {name for name in server.keys() - votes3.keys() if name.endswith(".class")}
    if exclusive != PORTO_CLASSES:
        raise ValueError("Classes exclusivas do Porto divergentes")

    removed = votes3.keys() - votes4.keys()
    changed = {name for name, data in votes4.items() if votes3.get(name) != data}
    changed.remove(MOD_JSON)
    if removed or len(changed) != 19 or not all(
        name.startswith(VOTE) and name.endswith(".class")
        and name.removeprefix(VOTE).removesuffix(".class").split("$", 1)[0] in DELTAS
        for name in changed
    ):
        raise ValueError("O build de origem contém alterações fora do menu de votação")

    for name in (
        ADDONS + "mission/JourneyRewards.class",
        ADDONS + "phone/PhoneMenus.class",
        VOTE + "VoteFiles.class",
        VOTE + "VoteRewards.class",
    ):
        if server[name] != votes4[name]:
            raise ValueError(f"Dependência do menu diverge no Porto: {name}")
    if any(name in client for name in changed):
        raise ValueError("O delta tocaria uma classe presente no cliente congelado")

    meta = json.loads(server[MOD_JSON])
    if meta["version"] != "0.8.22+porto.galeria.votes.3":
        raise ValueError("Versão de base inesperada")
    meta["version"] = VERSION
    result = {**server, **{name: votes4[name] for name in changed}}
    result[MOD_JSON] = (json.dumps(meta, indent=2) + "\n").encode()

    output.parent.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(prefix=".porto-menu-", dir=output.parent) as work:
        assembled = Path(work) / output.name
        with ZipFile(assembled, "x") as archive:
            for name, data in sorted(result.items()):
                archive.writestr(ZipInfo(name), data, ZIP_DEFLATED, 6)

        output_sha = sha256(assembled)
        stored = entries(assembled, output_sha)
        version_only(server, stored, "servidor integrado")
        if stored != result or server.keys() - stored.keys():
            raise ValueError("O arquivo montado difere das entradas verificadas")
        if {name for name, data in stored.items() if server.get(name) != data} != changed | {MOD_JSON}:
            raise ValueError("Mudança no Porto fora do módulo de votação e da versão")
        if sha256(frozen / CLIENT) != CLIENT_SHA:
            raise ValueError("Cliente congelado divergiu durante a composição")
        output.hardlink_to(assembled)

    return {
        "version": VERSION,
        "sha256": output_sha,
        "unchanged_entries": sum(server.get(name) == data for name, data in stored.items()),
        "replaced_vote_classes": sorted(changed & server.keys()),
        "added_vote_classes": sorted(changed - server.keys()),
        "preserved_porto_classes": sorted(PORTO_CLASSES),
        "original_server_sha256": SERVER_SHA,
        "client_sha256": CLIENT_SHA,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--frozen", type=Path, required=True)
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--menu-build", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        report = compose(args.frozen, args.baseline, args.menu_build, args.output)
    except (OSError, KeyError, ValueError) as error:
        parser.exit(1, f"Montagem recusada: {error}\n")
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
