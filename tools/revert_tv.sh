#!/usr/bin/env bash
# Vraca TV u stanje sacuvano pre instalacije Maverick launchera (bez brisanja podataka drugih aplikacija).
# Upotreba: tools/revert_tv.sh <tv-ip> [backup-fajl] [--uninstall]
set -euo pipefail
IP="${1:?IP adresa TV-a}"; FILE="${2:-$(ls -t "$(dirname "$0")"/tv-backup/*.txt | head -1)}"
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"; S="-s $IP:5555"
source <(grep -E '^[A-Z_]+=' "$FILE" | sed -E 's/^([A-Z_]+)=(.*)$/\1="\2"/')
$ADB connect "$IP:5555" >/dev/null
# 1) Ponovo ukljuci sistemske launchere koji tada NISU bili iskljuceni.
for p in com.google.android.apps.tv.launcherx com.google.android.tvlauncher; do
  if [[ " $DISABLED " == *" $p "* ]]; then $ADB $S shell pm disable-user --user 0 "$p" >/dev/null || true
  else $ADB $S shell pm enable "$p" >/dev/null || true; fi
done
# 2) Servisi pristupacnosti kao ranije.
$ADB $S shell settings put secure enabled_accessibility_services "'$ACCESSIBILITY'"
$ADB $S shell settings put secure accessibility_enabled "$ACCESSIBILITY_ENABLED"
# 3) Prethodni launcher ponovo podrazumevani.
$ADB $S shell cmd role add-role-holder --user 0 android.app.role.HOME "$HOME_ROLE"
[[ "${3:-}" == "--uninstall" ]] && $ADB $S uninstall com.maverick.launcher || true
$ADB $S shell am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null
echo "Vraceno: launcher $HOME_ROLE"
