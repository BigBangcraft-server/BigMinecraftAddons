"""Run with python3 tools/test_compose_benefits_client.py SKINS.jar DONOR.jar SHA256."""
import sys
from compose_benefits_client import (MANIFEST, NEW_CLIENT, Path, compose, entries, sha256,
                                     extend_manifest, ui)


def listing(raw):
    header = b"Fabric-Loom-Client-Only-Entries: "
    line, = [s for s in raw.replace(b"\r\n ", b"").splitlines() if s.startswith(header)]
    return line[len(header):].decode().split(";")


def check(skins, donor, digest):
    result = compose(skins, donor, digest)
    assert result == compose(skins, donor, digest)
    before, after, compiled = map(entries, (skins, result, donor))
    old, new = before[MANIFEST], after[MANIFEST]
    assert listing(new) == listing(old) + sorted(NEW_CLIENT)
    assert all(len(line) <= 72 for line in new.split(b"\r\n"))
    assert b"\n" not in new.replace(b"\r\n", b"")
    assert new.endswith(b"\r\n\r\n")
    prefix = next(i for i, (x, y) in enumerate(zip(old, new)) if x != y)
    assert new[:prefix] + new[prefix+len(new)-len(old):] == old
    updates = {k for k in compiled if ui(k)}
    assert all(after[k] == compiled[k] for k in updates)
    assert all(after[k] == v for k, v in before.items()
               if k not in updates and k not in (MANIFEST, "fabric.mod.json"))
    try:
        extend_manifest(old, old, updates)
    except ValueError:
        pass
    else:
        raise AssertionError("Donor incompleto aceito")
    print("OK", sha256(result).hexdigest())


if __name__ == "__main__":
    check(Path(sys.argv[1]).read_bytes(), Path(sys.argv[2]).read_bytes(), sys.argv[3])
