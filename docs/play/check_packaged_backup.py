#!/usr/bin/env python3
"""Check the installed base APK's manifest and decoded Android backup rules."""
import argparse
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
DOMAINS = {
    "root", "file", "database", "sharedpref", "external",
    "device_root", "device_file", "device_database", "device_sharedpref",
}
NAMES = {
    "dataExtractionRules": "lilyly_data_extraction_rules",
    "fullBackupContent": "lilyly_legacy_backup_rules",
}


def require(condition, error):
    if not condition:
        raise ValueError(error)


def check_manifest(manifest, resources):
    require(manifest.get("package") == "com.lilyly.app", "Unexpected production package")
    app = manifest.find("application")
    require(app is not None, "Missing application manifest")
    require(app.get(ANDROID + "debuggable", "false") == "false", "Production app is debuggable")
    require(app.get(ANDROID + "allowBackup") == "false", "Android backup is not disabled")
    require(all(node.get(ANDROID + "name") != "android.permission.INTERNET"
                for node in manifest if node.tag.startswith("uses-permission")),
            "Unexpected Internet permission")
    for attribute, name in NAMES.items():
        ref = app.get(ANDROID + attribute, "")
        if ref in {f"@xml/{name}", f"@com.lilyly.app:xml/{name}"}:
            continue
        # APK Analyzer versions may print numeric references. Resolve from the same APK.
        ids = re.findall(rf"(?m)^\s*resource\s+(0x[0-9a-fA-F]+)\s+(?:[\w.]+:)?xml/{name}(?:\s|$)", resources)
        candidates = {int(i, 16) for i in ids}
        numeric = re.fullmatch(r"@(?:ref/)?(?:0x)?([a-fA-F0-9]{8})", ref)
        require(numeric and int(numeric.group(1), 16) in candidates,
                f"Unexpected manifest resource for {attribute}: {ref or '(missing)'}")


def check_exclusions(node, scope):
    children = list(node)
    require(len(children) == len(DOMAINS), f"{scope}: wrong number of exclusions")
    require(all(child.tag == "exclude" and child.get("path") == "." for child in children),
            f"{scope}: includes or partial-path exclusions found")
    require({child.get("domain") for child in children} == DOMAINS,
            f"{scope}: missing or unexpected storage domain")


def check_rules(legacy, modern):
    require(legacy.tag == "full-backup-content", "Unexpected legacy backup root")
    check_exclusions(legacy, "Legacy Android backup")
    require(modern.tag == "data-extraction-rules", "Unexpected data extraction root")
    require(sorted(node.tag for node in modern) == ["cloud-backup", "device-transfer"],
            "Missing or duplicate modern backup section")
    check_exclusions(modern.find("cloud-backup"), "Cloud backup")
    check_exclusions(modern.find("device-transfer"), "Android device transfer")


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("manifest", type=Path)
    ap.add_argument("resource_dump", type=Path)
    ap.add_argument("legacy_rules", type=Path)
    ap.add_argument("modern_rules", type=Path)
    arg = ap.parse_args()
    check_manifest(ET.parse(arg.manifest).getroot(), arg.resource_dump.read_text())
    check_rules(ET.parse(arg.legacy_rules).getroot(), ET.parse(arg.modern_rules).getroot())
    print("Packaged backup gate: offline manifest and all storage exclusions verified")


if __name__ == "__main__":
    main()
