#!/usr/bin/env python3
"""Guard the marketing site against leftover original-project branding."""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SITE = ROOT / "website"
FORBIDDEN = (
    "AIPOS",
    "aipos",
    "gininaba",
    "aipos.eu.cc",
    "com.aipos",
    "aipos_password",
)
REQUIRED = (
    "PasswordManager",
    "Kam3leoN",
    "com.kam.kampm",
    "KAMPM-",
    "github.com/Kam3leoN/PasswordManager",
    "Argon2id",
    "SQLCipher",
)


def main() -> None:
    files = [p for p in SITE.rglob("*") if p.suffix.lower() in {".html", ".css", ".js", ".txt", ".json", ".svg"}]
    if not files:
        raise SystemExit("website files missing")
    blob = "\n".join(p.read_text(encoding="utf-8") for p in files)
    for token in FORBIDDEN:
        if token in blob:
            raise SystemExit(f"forbidden token in website: {token}")
    html = (SITE / "index.html").read_text(encoding="utf-8")
    for token in REQUIRED:
        if token not in html:
            raise SystemExit(f"missing adapted token: {token}")
    print("OK website branding")


if __name__ == "__main__":
    main()
