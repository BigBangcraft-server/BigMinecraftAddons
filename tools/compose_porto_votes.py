#!/usr/bin/env python3
"""Compose the server-only vote delta against the December 31 Porto baseline."""

import argparse
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED, BadZipFile, ZipFile, ZipInfo

PORTO = "8193dc2a5c73096b690be740adcff1da24381fbe55919375a52046850350476d"
SKILLS = "30a89712c704e1cbebdfbae841218e2862c8439e59892d932910effe04ab24c8"
GYMS = "0e8a42da21d3ea14ddb0f0c9f8426b947e86b589f0cb4b3bf479df2bb3a7e728"
CLIENT = "3423f6e234a691f14c39849ec96f50ad0dcdfb77becd6127081f2a577a3dbf8d"
DONOR = "3d6f5cf6394c057806723ee05b5ebed5bb61fda5ace9e80da48da88859b9c305"
VERSION = "0.8.22+porto.galeria.votes.7.avisos.1.caixa.1.integracao.1"
METADATA = "fabric.mod.json"
VOTE = "com/pedrodalben/bigminecraftaddons/vote/"
FAMILIES = {"VoteConfig", "VoteMenu", "Votes"}
ENTRYPOINTS = {VOTE + name + ".class" for name in FAMILIES}
ADDED_CLASS = VOTE + "Votes$PublicSiteView.class"


def digest(data):
    return hashlib.sha256(data).hexdigest()


def pinned(path, expected):
    data = path.read_bytes()
    if digest(data) != expected:
        raise ValueError(f"SHA-256 divergente: {path.name}")
    return data


def entries(data):
    with ZipFile(io.BytesIO(data)) as archive:
        names = archive.namelist()
        if len(names) != len(set(names)):
            raise ValueError("Entradas ZIP duplicadas")
        return {name: archive.read(name) for name in names if not name.endswith("/")}


def donor_jar(build):
    files = entries(build)
    jars = [data for name, data in files.items() if name.endswith(".jar") and
            not name.endswith(("-sources.jar", "-phone-api.jar", "-dev.jar"))]
    if len(jars) != 1:
        raise ValueError("O ZIP do CI deve conter um único JAR remapeado de execução")
    return entries(jars[0])


def delta_family(name):
    if not name.startswith(VOTE) or not name.endswith(".class"):
        return False
    return name[len(VOTE):-6].split("$", 1)[0] in FAMILIES


def differences(before, after):
    return {name for name in before.keys() | after.keys() if before.get(name) != after.get(name)}


def compose(base, donor, client):
    vote = {name for name in base.keys() | donor.keys() if name.startswith(VOTE) and name.endswith(".class")}
    changed = {name for name in vote if base.get(name) != donor.get(name)}
    if not ENTRYPOINTS <= changed or not all(delta_family(name) for name in changed):
        raise ValueError("O delta de votação não corresponde às três famílias autorizadas")
    if (changed - base.keys()) != {ADDED_CLASS} or changed - donor.keys():
        raise ValueError("Conjunto de classes novas ou removidas inesperado")
    if changed & client.keys():
        raise ValueError("O cliente possui classes alteradas por este delta")

    metadata = json.loads(base[METADATA])
    if metadata["id"] != "bigminecraftaddons" or metadata["version"] != VERSION.removesuffix(".integracao.1"):
        raise ValueError("O JAR de origem não é o Porto caixa.1")
    metadata["version"] = VERSION
    final = {**base, **{name: donor[name] for name in changed},
             METADATA: (json.dumps(metadata, indent=2) + "\n").encode()}
    stream = io.BytesIO()
    with ZipFile(stream, "w") as archive:
        for name, data in sorted(final.items()):
            archive.writestr(ZipInfo(name), data, ZIP_DEFLATED, 6)
    candidate = stream.getvalue()
    checked = entries(candidate)
    if checked != final or differences(base, checked) != changed | {METADATA}:
        raise ValueError("Verificação do delta ZIP falhou")
    return candidate, sorted(changed | {METADATA})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("porto", "skills", "gyms", "client", "ci"):
        parser.add_argument(f"--{name}", type=Path, required=True)
    parser.add_argument("--output", type=Path, help="Novo JAR. Sem este argumento, verifica em memória.")
    args = parser.parse_args()
    try:
        for name, pin in (("skills", SKILLS), ("gyms", GYMS)):
            pinned(getattr(args, name), pin)
        candidate, changed = compose(entries(pinned(args.porto, PORTO)), donor_jar(pinned(args.ci, DONOR)),
                                     entries(pinned(args.client, CLIENT)))
        if args.output is not None:
            with args.output.open("xb") as stream:
                stream.write(candidate)
    except (OSError, ValueError, KeyError, BadZipFile) as error:
        parser.exit(1, f"Composição recusada: {error}\n")
    print(json.dumps({
        "version": VERSION, "candidate_sha256": digest(candidate), "changed_entries": changed,
        "base_porto_sha256": PORTO, "rollback_porto_sha256": PORTO, "donor_zip_sha256": DONOR,
        "skills_sha256": SKILLS, "gyms_sha256": GYMS, "client_sha256": CLIENT,
    }, indent=2))


if __name__ == "__main__":
    main()
