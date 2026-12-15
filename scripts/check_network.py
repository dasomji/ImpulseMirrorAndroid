#!/usr/bin/env python3
"""Only SiteLookup may go online, and it must not be able to read what the user wrote (docs/adr/0006-website-icons.md)."""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "app/src/main/java"
GATE = SOURCE / "io/github/dasomji/impulsemirror/network/SiteLookup.kt"
# java.net.IDN and java.net.URI only handle text; android.net.Uri likewise.
NETWORK = re.compile(
    r"\bjava\.net\.(?!(?:IDN|URI)\b)|\bjavax\.net\b|\bjava\.nio\.channels\b|\bandroid\.net\.(?!Uri\b)|\bandroid\.webkit\b"
    r"|\bDownloadManager\b|\bMediaPlayer\b|\bopenConnection\b|\bokhttp3?\b|\bio\.ktor\b|\bcronet\b"
)
STRING = re.compile(r'"(?:\\.|[^"\\])*"')  # a class name in a string is only compared
GATE_IMPORTS = {"io.github.dasomji.impulsemirror.domain.SiteIconLinks"}

errors = []
for path in sorted(p for p in SOURCE.rglob("*") if p.suffix in {".kt", ".java"} and p != GATE):
    for number, line in enumerate(path.read_text().splitlines(), 1):
        if NETWORK.search(STRING.sub('""', line)):
            errors.append(f"{path.relative_to(ROOT)}:{number}: network access outside SiteLookup: {line.strip()}")
gate = GATE.read_text()
for name in re.findall(r"\bio\.github\.dasomji\.impulsemirror\.[\w.]+", gate.split("\n", 1)[1]):
    if name not in GATE_IMPORTS:
        errors.append(f"{GATE.relative_to(ROOT)}: must not use {name}")
if re.search(r"^import android", gate, re.M):
    errors.append(f"{GATE.relative_to(ROOT)}: must not use Android APIs")
print("\n".join(errors) or "Only SiteLookup uses the network")
sys.exit(bool(errors))
