"""Merge the Skills shortcut into an offline copy while preserving other services."""
import json
from pathlib import Path
import sys

ENTRY = {"id":"skills", "kind":"button", "label":"Skills", "icon":"minecraft:diamond_pickaxe", "command":"skills"}

def merge(phone):
    pages = [page for page in phone["pages"] if page["id"] == "bigminecraftaddons:home"]
    if phone["schema"] != 1 or len(pages) != 1:
        raise ValueError("Expected one schema 1 phone home")
    rows = pages[0]["elements"]
    existing = [row for row in rows if row["id"] == "skills" or row.get("command", "").strip("/") == "skills"]
    if existing:
        if existing != [ENTRY]:
            raise ValueError("Review existing Skills shortcut")
        return phone
    if len(rows) >= 64:
        raise ValueError("Phone home full")
    index = next((i + 1 for i,row in enumerate(rows) if row["id"] == "journey"), len(rows))
    rows.insert(index, ENTRY)
    return phone

if __name__ == "__main__":
    source, target = map(Path, sys.argv[1:])
    data = merge(json.loads(source.read_text(encoding="utf-8")))
    result = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
    if len(result.encode()) > 256000:
        raise ValueError("Phone configuration exceeds server limit")
    with target.open("x", encoding="utf-8") as file:
        file.write(result)
