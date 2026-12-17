#!/usr/bin/env bash
set -euo pipefail

nohup appium --address 127.0.0.1 --port 4723 > appium.log 2>&1 &
APPIUM_PID=$!
trap 'kill "$APPIUM_PID" 2>/dev/null || true' EXIT

for i in $(seq 1 30); do
  if curl -sf http://127.0.0.1:4723/status > /dev/null; then
    echo "Appium server is ready."
    break
  fi
  if [ "$i" -eq 30 ]; then
    echo "Appium server failed to start:"
    cat appium.log || true
    exit 1
  fi
  sleep 1
done

APK_PATH="$(pwd)/app/build/outputs/apk/debug/app-debug.apk" pytest e2e/appium_test.py -v
