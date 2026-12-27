"""Prepare canonical HML inputs offline. This tool never takes a private key."""
import argparse
import hashlib
import json
import struct
import time
import zipfile
import zlib
from pathlib import Path

DOMAIN = b'BigMonCraft/HML/1.21.1/wing_01/v1\0'


def check(valid):
    if not valid:
        raise ValueError("Invalid HML input")


def sha(data):
    return hashlib.sha256(data).digest()


def chunk(name, body):
    return struct.pack(">I", len(body)) + name + body + struct.pack(">I", zlib.crc32(name + body))


def normalize(source):
    from PIL import Image
    check(source.stat().st_size <= 65536)
    with Image.open(source, formats=["PNG"]) as image:
        check(image.size == (40, 48) and image.n_frames == 1)
        pixels = image.convert("RGBA").tobytes()
    check(max(pixels[3::4]) >= 128)
    rows = b"".join(b"\0" + pixels[i:i+160] for i in range(0, len(pixels), 160))
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 40, 48, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))


def prepare(args):
    check(41 < args.sequence < 2**63 and (args.preset == "base") == (args.png is None))
    png = normalize(args.png) if args.png else b""
    model = json.dumps({"id": "wing_01", "preset": args.preset}, separators=(",", ":")).encode()
    body = model + png
    check(len(body) <= 8192)
    header = (DOMAIN + struct.pack(">qqii", args.sequence, int(time.time()) + 3600, len(model), len(png))
              + sha(model) + sha(png) + sha(body))
    args.out.mkdir()
    (args.out / "manifest.bin").write_bytes(header)
    (args.out / "body.bin").write_bytes(body)
    print("manifest SHA-256", sha(header).hex(), "body SHA-256", sha(body).hex())


def check_jar(path, pin):
    with zipfile.ZipFile(path) as jar:
        names = jar.namelist()
        check(len(names) == len(set(names)))
        meta = json.loads(jar.read("fabric.mod.json"))
        check(meta["id"] == "bigminecraftaddons" and meta["custom"]["bigminecraftaddons:wing_public_v1"] == pin)
        for name in ("content/WingRecovery", "content/WingCache$MissingHistory", "content/WingCache$Sync",
                     "content/WingSession", "content/WingSession$Approval", "content/WingRequests", "content/WingTransport", "content/WingTransport$Frame", "content/WingCache",
                     "content/WingRelease", "content/WingRelease$Offer", "content/WingRelease$Art",
                     "content/WingRelease$Verified", "content/WingCache$Plan", "client/wings/WingOverlay",
                     "client/wings/WingOverlay$Session", "client/wings/WingOverlay$1", "client/wings/WingLayer", "client/wings/WingMesh",
                     "wings/WingServer", "client/wings/WingClient"):
            code = jar.read("com/pedrodalben/bigminecraftaddons/" + name + ".class")
            if name.endswith("WingOverlay"):
                check(b"WingMesh" in code)
        check("com.pedrodalben.bigminecraftaddons.content.WingTransport" in meta["entrypoints"]["main"])
        check("com.pedrodalben.bigminecraftaddons.client.wings.WingOverlay" in meta["entrypoints"]["client"])
        print(path.name, meta["version"], sha(path.read_bytes()).hex())


def clean_release(path):
    with zipfile.ZipFile(path) as jar:
        names = jar.namelist()
        check(len(names) == len(set(names)))
        meta = jar.read("fabric.mod.json")
        for token in (b"WingOverlay", b"WingTransport", b"wing_public_v1"):
            check(token not in meta)
        check(not any("/bigminecraftaddons/content/" in n or "WingOverlay" in n for n in names))
        print("No pilot", path.name, sha(path.read_bytes()).hex())


def assemble(args):
    from cryptography.hazmat.primitives.serialization import load_der_public_key
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
    key = load_der_public_key(args.public_der.read_bytes())
    check(isinstance(key, Ed25519PublicKey))
    manifest = (args.directory / "manifest.bin").read_bytes()
    body = (args.directory / "body.bin").read_bytes()
    signature = args.signature.read_bytes()
    key.verify(signature, manifest)
    check(manifest.startswith(DOMAIN) and len(manifest) == len(DOMAIN) + 120)
    seq, expiry, size, image = struct.unpack_from(">qqii", manifest, len(DOMAIN))
    check(seq >= 42 and time.time() < expiry <= time.time()+3600)
    check(0 < size <= 64 and image >= 0 and size + image == len(body) <= 8192)
    check(manifest[-96:] == sha(body[:size]) + sha(body[size:]) + sha(body))
    data = manifest + signature + body
    with args.out.open("xb") as stream:
        stream.write(data)
    print("release SHA-256", sha(data).hex())


def main():
    p = argparse.ArgumentParser()
    commands = p.add_subparsers(dest="command", required=True)
    build = commands.add_parser("prepare")
    build.add_argument("out", type=Path)
    build.add_argument("sequence", type=int)
    build.add_argument("preset", choices=["thin", "normal", "thick", "base"])
    build.add_argument("png", type=Path, nargs="?")
    join = commands.add_parser("assemble")
    for name in ("directory", "public_der", "signature", "out"):
        join.add_argument(name, type=Path)
    verify = commands.add_parser("check-jars")
    verify.add_argument("public_der", type=Path)
    verify.add_argument("client", type=Path)
    verify.add_argument("server", type=Path)
    clean = commands.add_parser("check-release")
    clean.add_argument("jar", type=Path, nargs="+")
    args = p.parse_args()
    if args.command == "check-release":
        for jar in args.jar:
            clean_release(jar)
    elif args.command == "prepare":
        prepare(args)
    elif args.command == "assemble":
        assemble(args)
    else:
        pin = args.public_der.read_bytes()
        check(len(pin) == 44 and pin.hex().startswith("302a300506032b6570032100"))
        for jar in (args.client, args.server):
            check_jar(jar, pin.hex())


if __name__ == "__main__":
    main()
