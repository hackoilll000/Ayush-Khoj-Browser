#!/usr/bin/env python3
"""
Repository integrity & presentation verification script for Ayush Khoj Browser.
Checks Markdown relative links/images, JSON metadata files, version parity,
showcase screenshot parity between assets/screenshots and fastlane, and SHA256SUMS.
"""

import hashlib
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parent.parent
EXPECTED_SCREENSHOTS = [
    "01-home-liquid-glass.png",
    "02-all-20-color-themes.png",
    "03-ui-styles-bento-glass.png",
    "04-buttons-fonts-studio.png",
    "05-browsing-liquid-top-media-pill.png",
    "06-privacy-downloads-profiles.png",
    "07-tabs-devtools-offline-games.png",
    "08-about-creator-youtube.png",
]

LINK_PATTERN = re.compile(r'!?\[[^\]]*\]\(([^)]+)\)|(?:src|href)="([^"]+)"')


def check_markdown_links(errors: list[str]) -> None:
    md_files = [ROOT / "README.md"] + sorted((ROOT / "docs").glob("*.md")) + [ROOT / "assets/screenshots/README.md"]
    for md in md_files:
        text = md.read_text(encoding="utf-8")
        # Strip fenced code blocks before scanning links
        cleaned = re.sub(r"```.*?```", "", text, flags=re.S)
        for m in LINK_PATTERN.finditer(cleaned):
            target = (m.group(1) or m.group(2)).strip()
            if not target or target.startswith(("http://", "https://", "mailto:", "#")):
                continue
            target_no_anchor = target.split("#", 1)[0]
            if not target_no_anchor:
                continue
            resolved = (md.parent / target_no_anchor).resolve()
            if not resolved.exists():
                errors.append(f"Broken relative link in {md.relative_to(ROOT)}: {target}")


def check_json_files(errors: list[str]) -> None:
    for jpath in [ROOT / "metadata.json", ROOT / "metadata/app-metadata.json", ROOT / "metadata/orion-store-entry.json"]:
        try:
            data = json.loads(jpath.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid JSON in {jpath.relative_to(ROOT)}: {exc}")
            continue
        if jpath.name == "app-metadata.json":
            if data.get("versionName") != "2.5.1" or data.get("versionCode") != 6:
                errors.append(f"Version mismatch in metadata/app-metadata.json: {data.get('versionName')} / {data.get('versionCode')}")
        if jpath.name == "orion-store-entry.json":
            entry = data[0] if isinstance(data, list) else data
            if entry.get("latestVersion") != "2.5.1":
                errors.append(f"Version mismatch in metadata/orion-store-entry.json: {entry.get('latestVersion')}")
            if len(entry.get("screenshots", [])) != len(EXPECTED_SCREENSHOTS):
                errors.append("metadata/orion-store-entry.json must reference all 8 showcase screenshots.")


def check_gradle_version(errors: list[str]) -> None:
    gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    if 'versionCode = 6' not in gradle or 'versionName = "2.5.1"' not in gradle:
        errors.append("app/build.gradle.kts versionCode/versionName mismatch (expected 6 / 2.5.1).")
    if 'applicationId = "com.ayushkhoj.browser"' not in gradle:
        errors.append("app/build.gradle.kts package ID mismatch (expected com.ayushkhoj.browser).")


def check_screenshots(errors: list[str]) -> None:
    shots_dir = ROOT / "assets/screenshots"
    fastlane_dir = ROOT / "fastlane/metadata/android/en-US/images/phoneScreenshots"
    for fname in EXPECTED_SCREENSHOTS:
        if "onion" in fname.lower():
            errors.append(f"Forbidden Stealth Onion screenshot filename found: {fname}")
        s_file = shots_dir / fname
        f_file = fastlane_dir / fname
        if not s_file.is_file() or s_file.stat().st_size == 0:
            errors.append(f"Missing showcase screenshot: {s_file.relative_to(ROOT)}")
        if not f_file.is_file() or f_file.stat().st_size == 0:
            errors.append(f"Missing fastlane screenshot copy: {f_file.relative_to(ROOT)}")
        if s_file.is_file() and f_file.is_file() and s_file.read_bytes() != f_file.read_bytes():
            errors.append(f"Fastlane copy out of sync with showcase screenshot: {fname}")

    for asset in [
        ROOT / "assets/promotional/ui-showcase-overview.png",
        ROOT / "assets/diagrams/architecture-overview.png",
        ROOT / "assets/diagrams/safe-download-threat-flow.png",
    ]:
        if not asset.is_file() or asset.stat().st_size == 0:
            errors.append(f"Missing generated graphic: {asset.relative_to(ROOT)}")


def check_sha256sums(errors: list[str]) -> None:
    sums_file = ROOT / "SHA256SUMS.txt"
    if not sums_file.is_file():
        errors.append("Missing SHA256SUMS.txt")
        return
    for raw_line in sums_file.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) < 2:
            errors.append(f"Malformed SHA256SUMS line: {line}")
            continue
        expected_hash, target_rel = parts[0], parts[-1]
        target = ROOT / target_rel
        if not target.is_file():
            errors.append(f"SHA256SUMS target missing: {target_rel}")
            continue
        actual_hash = hashlib.sha256(target.read_bytes()).hexdigest()
        if actual_hash != expected_hash:
            errors.append(f"SHA-256 mismatch for {target_rel}: expected {expected_hash}, got {actual_hash}")


def main() -> int:
    errors: list[str] = []
    check_gradle_version(errors)
    check_json_files(errors)
    check_screenshots(errors)
    check_markdown_links(errors)
    check_sha256sums(errors)

    if errors:
        print("Repository verification FAILED:", file=sys.stderr)
        for err in errors:
            print(f" - {err}", file=sys.stderr)
        return 1

    print("Repository verification PASSED cleanly (links, JSON, version parity, 8 screenshots, diagrams, SHA256SUMS).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
