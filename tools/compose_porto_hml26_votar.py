#!/usr/bin/env python3
"""Add /votar to the pinned HML26 Porto menu-only server without replacing the client."""

import argparse
import hashlib
import json
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

from compose_porto_hml26_menu import CLIENT_SHA, MOD_JSON, VOTE, VOTES4_SHA, entries, sha256

VERSION = "0.8.22+porto.galeria.votes.5"
MENU_SHA = "4e25768f0bafe16e64b4eb99745afc02b31853e20b85f30c55c24ed9248a8c87"
ALIAS_CLASS = VOTE + "Votes.class"
ALIAS_CLASS_SHA = "48d955619d2205f91a0e9591c6d6e2896df809280408548c4fc21d9ed4b181ab"


def differences(before, after):
    return {name for name in before.keys() | after.keys() if before.get(name) != after.get(name)}


def compose(menu_path, generic_path, alias_build, client_path, output):
    menu = entries(menu_path, MENU_SHA)
    generic = entries(generic_path, VOTES4_SHA)
    alias = entries(alias_build, sha256(alias_build))
    client = entries(client_path, CLIENT_SHA)

    if differences(generic, alias) != {ALIAS_CLASS} or menu[ALIAS_CLASS] != generic[ALIAS_CLASS]:
        raise ValueError("A origem do alias diverge do menu de consulta")
    if hashlib.sha256(alias[ALIAS_CLASS]).hexdigest() != ALIAS_CLASS_SHA or ALIAS_CLASS in client:
        raise ValueError("Classe do alias inesperada ou presente no cliente congelado")

    meta = json.loads(menu[MOD_JSON])
    meta["version"] = VERSION
    result = {**menu, ALIAS_CLASS: alias[ALIAS_CLASS], MOD_JSON: (json.dumps(meta, indent=2) + "\n").encode()}
    with TemporaryDirectory(prefix=".porto-votar-", dir=output.parent) as work:
        assembled = Path(work) / output.name
        with ZipFile(assembled, "x") as archive:
            for name, data in sorted(result.items()):
                archive.writestr(ZipInfo(name), data, ZIP_DEFLATED, 6)
        result_sha = sha256(assembled)
        stored = entries(assembled, result_sha)
        if differences(menu, stored) != {ALIAS_CLASS, MOD_JSON} or stored != result:
            raise ValueError("O Porto montado mudou fora do alias e da versão")
        if sha256(client_path) != CLIENT_SHA:
            raise ValueError("O cliente congelado mudou durante a composição")
        output.hardlink_to(assembled)

    return {
        "version": VERSION,
        "sha256": result_sha,
        "menu_sha256": MENU_SHA,
        "client_sha256": CLIENT_SHA,
        "changed_entries": sorted(differences(menu, result)),
        "unchanged_entries": len(result) - 2,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for argument in ("menu", "generic", "alias-build", "client", "output"):
        parser.add_argument(f"--{argument}", type=Path, required=True)
    args = parser.parse_args()
    try:
        report = compose(args.menu, args.generic, args.alias_build, args.client, args.output)
    except (OSError, KeyError, ValueError) as error:
        parser.exit(1, f"Montagem recusada: {error}\n")
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
