from pathlib import Path
import json
import re

root = Path(__file__).resolve().parents[1]
src = root / "app/src/main/java"
found = set()
pattern = re.compile(r'\btr\(\s*"((?:\\.|[^"\\])*)"\s*\)')
title_pat = re.compile(r'(?:title|subtitle|badgeText)\s*=\s*(?:tr\()?"((?:\\.|[^"\\])*)"')

for path in src.rglob("*.kt"):
    text = path.read_text(encoding="utf-8")
    for match in pattern.finditer(text):
        found.add(match.group(1))
    if "SettingsScreen" in path.name or "SettingsComponents" in path.name:
        for match in title_pat.finditer(text):
            found.add(match.group(1))

# Keep useful UI strings only
clean = []
for item in sorted(found):
    if "${" in item or item.startswith("$"):
        continue
    if len(item.strip()) < 2:
        continue
    clean.append(item)

out = root / "scripts/i18n_english_strings.json"
out.write_text(json.dumps(clean, ensure_ascii=False, indent=2), encoding="utf-8")
print(len(clean))
