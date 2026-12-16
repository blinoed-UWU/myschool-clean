#!/usr/bin/env bash
set -euo pipefail

ADB="${ADB:-/home/mark/Android/Sdk/platform-tools/adb}"
SERIAL="${1:-}"
AUTH_FILE="${HOME}/.config/myschool-clean-desktop/auth.json"

if [ ! -f "$AUTH_FILE" ]; then
  echo "Не найден файл сессии ПК-версии: $AUTH_FILE" >&2
  echo "Сначала войди в MySchool Clean на ПК." >&2
  exit 1
fi

if [ -z "$SERIAL" ]; then
  SERIAL=$("$ADB" devices | awk 'NR>1 && $2=="device" {print $1; exit}')
fi

if [ -z "$SERIAL" ]; then
  echo "Часы не подключены по ADB. Подключи их: adb connect <IP_ЧАСОВ>:5555" >&2
  exit 1
fi

"$ADB" -s "$SERIAL" logcat -c

python3 - "$ADB" "$SERIAL" "$AUTH_FILE" <<'PY'
import json, pathlib, re, subprocess, sys, urllib.parse

adb, serial, auth_file = sys.argv[1], sys.argv[2], sys.argv[3]
data = json.loads(pathlib.Path(auth_file).read_text(encoding="utf-8"))
token = str(data.get("token") or "").strip()
raw_diary = str(data.get("diary") or "mosreg").strip().lower()
diary = "mes" if raw_diary in ("mes", "mos", "mosru") else "myschool"

if not token or token.startswith("enc:") or len(token.split(".")) != 3:
    print("В auth.json нет открытого JWT-токена (возможно, вход в демо или зашифровано).", file=sys.stderr)
    sys.exit(1)

uri = f"myschoolwatch://auth?diary={diary}&token={urllib.parse.quote(token, safe='.-_')}"
remote_cmd = f"am start -W -a android.intent.action.VIEW -n ru.myschool.clean.wear/org.bxkr.octodiary.MainActivity -d '{uri}'"

proc = subprocess.run([adb, "-s", serial, "shell", remote_cmd], capture_output=True, text=True)
out = re.sub(r"token=[^'\"&\s}]+", "token=[REDACTED]", (proc.stdout or "") + (proc.stderr or ""))
print(out.strip())
sys.exit(proc.returncode)
PY
