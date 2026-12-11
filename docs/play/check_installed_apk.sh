#!/usr/bin/env bash
# Run inside the production emulator job after installation.
set -euo pipefail
base_apk="$(sed -n 's/^package:\(.*\/base\.apk\)$/\1/p' installed-splits.txt | head -n 1)"
test -n "$base_apk"
apk="$RUNNER_TEMP/production-base.apk"
adb pull "$base_apk" "$apk"
analyzer="$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer"
"$analyzer" manifest print "$apk" > installed-manifest.xml
"$analyzer" resources xml --file /res/xml/lilyly_legacy_backup_rules.xml "$apk" > installed-legacy-backup.xml
"$analyzer" resources xml --file /res/xml/lilyly_data_extraction_rules.xml "$apk" > installed-data-extraction.xml
"$ANDROID_HOME/build-tools/36.0.0/aapt2" dump resources "$apk" > "$RUNNER_TEMP/resource-dump.txt"
python3 docs/play/check_packaged_backup.py installed-manifest.xml "$RUNNER_TEMP/resource-dump.txt" installed-legacy-backup.xml installed-data-extraction.xml
