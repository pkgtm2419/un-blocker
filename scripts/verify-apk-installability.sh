#!/usr/bin/env bash
# Diagnoses Android 12-14+ installability blockers on an APK.
# Usage: verify-apk-installability.sh <apk-path> [--allow-unsigned]
# Needs: aapt2, zipalign, apksigner (from Android SDK build-tools or PATH).
# Env:   AAPT2, ZIPALIGN, APKSIGNER (optional binary path overrides),
#        ANDROID_HOME, ANDROID_SDK_ROOT (optional SDK roots; falls back to ~/Android/Sdk).
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: verify-apk-installability.sh <apk-path> [--allow-unsigned]

Diagnoses Android 12-14+ APK installability blockers using aapt2, zipalign,
and apksigner:
  - targetSdkVersion >= 23 (INSTALL_FAILED_DEPRECATED_SDK_VERSION)
  - testOnly flag absent (INSTALL_FAILED_TEST_ONLY)
  - arm64-v8a included when native libraries exist (INSTALL_FAILED_NO_MATCHING_ABIS)
  - 16 KiB zipalign check (zipalign -c -P 16 -v 4)
  - APK Signature Scheme v2 or v3 verification and SHA-256 signer digest

Options:
  --allow-unsigned  Do not fail if the APK is unsigned or lacks v2/v3 signing
  -h, --help        Show this help message and exit
EOF
}

fatal() { echo "FAIL: $*" >&2; exit 1; }
ok() { echo "ok:   $*"; }

failures=0
record_fail() {
  echo "FAIL: $*" >&2
  failures=$((failures + 1))
}

APK=""
ALLOW_UNSIGNED=false

while [ "$#" -gt 0 ]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --allow-unsigned)
      ALLOW_UNSIGNED=true
      shift
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 2
      ;;
    *)
      if [ -n "${APK}" ]; then
        echo "Unexpected extra argument: $1" >&2
        usage >&2
        exit 2
      fi
      APK="$1"
      shift
      ;;
  esac
done

if [ -z "${APK}" ]; then
  usage >&2
  exit 2
fi

[ -f "${APK}" ] || fatal "APK not found: ${APK}"

find_tool() { # name, env override
  local name="$1" override="${2:-}"
  if [ -n "${override}" ]; then
    printf '%s' "${override}"
    return
  fi
  local root candidate
  for root in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "${HOME:-}/Android/Sdk"; do
    [ -n "${root}" ] && [ -d "${root}/build-tools" ] || continue
    if [ -x "${root}/build-tools/35.0.0/${name}" ]; then
      printf '%s' "${root}/build-tools/35.0.0/${name}"
      return
    fi
    candidate="$(find "${root}/build-tools" -name "${name}" -type f 2>/dev/null | sort -V | tail -n 1 || true)"
    if [ -n "${candidate}" ]; then
      printf '%s' "${candidate}"
      return
    fi
  done
  command -v "${name}" 2>/dev/null || true
}

check_tool() { # label, bin_path, env_var
  local label="$1" bin="$2" env_var="$3"
  [ -n "${bin}" ] || fatal "${label} not found (set ${env_var}, ANDROID_HOME, ANDROID_SDK_ROOT, or install under ~/Android/Sdk/build-tools)"
  if [[ "${bin}" == */* ]] && [ ! -x "${bin}" ]; then
    fatal "${label} is not executable: ${bin}"
  fi
}

AAPT2_BIN="$(find_tool aapt2 "${AAPT2:-}")"
ZIPALIGN_BIN="$(find_tool zipalign "${ZIPALIGN:-}")"
APKSIGNER_BIN="$(find_tool apksigner "${APKSIGNER:-}")"

check_tool "aapt2" "${AAPT2_BIN}" "AAPT2"
check_tool "zipalign" "${ZIPALIGN_BIN}" "ZIPALIGN"
check_tool "apksigner" "${APKSIGNER_BIN}" "APKSIGNER"

badging="$("${AAPT2_BIN}" dump badging "${APK}" 2>&1)" || fatal "aapt2 could not read APK (${APK}): ${badging}"

pkg_line="$(printf '%s\n' "${badging}" | grep -E '^package:' | head -n 1 || true)"
[ -n "${pkg_line}" ] || fatal "aapt2 dump badging output missing package line"

pkg_name="$(grep -oE "(^|[[:space:]])name='[^']*'" <<<"${pkg_line}" | head -n 1 | sed -E "s/.*name='([^']*)'/\1/" || true)"
version_code="$(grep -oE "(^|[[:space:]])versionCode='[^']*'" <<<"${pkg_line}" | head -n 1 | sed -E "s/.*versionCode='([^']*)'/\1/" || true)"
version_name="$(grep -oE "(^|[[:space:]])versionName='[^']*'" <<<"${pkg_line}" | head -n 1 | sed -E "s/.*versionName='([^']*)'/\1/" || true)"
min_sdk="$(printf '%s\n' "${badging}" | sed -n -E "s/^(minSdkVersion|sdkVersion):'([^']*)'.*/\2/p" | head -n 1)"
target_sdk="$(printf '%s\n' "${badging}" | sed -n -E "s/^targetSdkVersion:'([^']*)'.*/\1/p" | head -n 1)"

has_native=false
native_abis=""
if grep -qE '^(alt-)?native-code:' <<<"${badging}"; then
  has_native=true
  native_abis="$(printf '%s\n' "${badging}" \
    | grep -E '^(alt-)?native-code:' \
    | sed -E "s/^(alt-)?native-code:[[:space:]]*//; s/'//g" \
    | tr '\n' ' ' \
    | xargs)"
fi

debuggable=false
if grep -qE '^application-debuggable([[:space:]:]|$)' <<<"${badging}"; then
  debuggable=true
fi

test_only=false
if grep -qE '^testOnly(=|$)' <<<"${badging}"; then
  test_only_val="$(printf '%s\n' "${badging}" | sed -n -E "s/^testOnly='?([^']*)'?.*/\1/p" | head -n 1)"
  if [ "${test_only_val}" != "0" ] && [ "${test_only_val}" != "false" ]; then
    test_only=true
  fi
fi

echo "APK:               ${APK}"
echo "package:           ${pkg_name:-unknown}"
echo "versionCode:       ${version_code:-unknown}"
echo "versionName:       ${version_name:-unknown}"
echo "minSdkVersion:     ${min_sdk:-unknown}"
echo "targetSdkVersion:  ${target_sdk:-unknown}"
echo "native-code:       ${native_abis:-none}"
echo "application-debuggable: ${debuggable}"
echo "testOnly:          ${test_only}"

if ! [[ "${target_sdk}" =~ ^[0-9]+$ ]]; then
  record_fail "targetSdkVersion missing or non-numeric ('${target_sdk}')"
elif [ "${target_sdk}" -lt 23 ]; then
  record_fail "targetSdkVersion=${target_sdk} < 23 (Android 14 blocks with INSTALL_FAILED_DEPRECATED_SDK_VERSION)"
else
  ok "targetSdkVersion=${target_sdk} (>= 23)"
fi

if [ "${test_only}" = true ]; then
  record_fail "testOnly is set (standard installation fails with INSTALL_FAILED_TEST_ONLY)"
else
  ok "testOnly is not set"
fi

if [ "${has_native}" = true ]; then
  if [[ " ${native_abis} " == *" arm64-v8a "* ]]; then
    ok "native ABIs include arm64-v8a (${native_abis})"
  else
    record_fail "native libraries declared (${native_abis}) without arm64-v8a (64-bit Android 14 devices fail with INSTALL_FAILED_NO_MATCHING_ABIS)"
  fi
else
  ok "no native libraries declared (ABI-independent)"
fi

zipalign_out=""
zipalign_code=0
zipalign_out="$("${ZIPALIGN_BIN}" -c -P 16 -v 4 "${APK}" 2>&1)" || zipalign_code=$?
if [ "${zipalign_code}" -ne 0 ]; then
  record_fail "zipalign 16 KiB alignment check failed (zipalign -c -P 16 -v 4 exited ${zipalign_code})"
  printf '%s\n' "${zipalign_out}" | tail -n 20 >&2
else
  ok "zipalign 16 KiB alignment verified (-P 16 4)"
fi

apksigner_out=""
apksigner_code=0
apksigner_out="$("${APKSIGNER_BIN}" verify --verbose --print-certs "${APK}" 2>&1)" || apksigner_code=$?

signer_sha256="$(printf '%s\n' "${apksigner_out}" \
  | sed -n -E 's/^[[:space:]]*Signer #1 certificate SHA-256 digest:[[:space:]]*([0-9a-fA-F:]+).*/\1/p' \
  | head -n 1 \
  | tr '[:upper:]' '[:lower:]' \
  | tr -d ':[:space:]')"
if [ -z "${signer_sha256}" ]; then
  signer_sha256="$(printf '%s\n' "${apksigner_out}" \
    | sed -n -E 's/.*SHA-256 digest:[[:space:]]*([0-9a-fA-F:]+).*/\1/p' \
    | head -n 1 \
    | tr '[:upper:]' '[:lower:]' \
    | tr -d ':[:space:]')"
fi

if [ -n "${signer_sha256}" ]; then
  echo "signer SHA-256:    ${signer_sha256}"
  echo "note: compare against 'adb shell dumpsys package ${pkg_name:-com.unblocker.app}' to catch INSTALL_FAILED_UPDATE_INCOMPATIBLE"
else
  echo "signer SHA-256:    none"
fi

if [ "${apksigner_code}" -ne 0 ]; then
  if [ "${ALLOW_UNSIGNED}" = true ]; then
    echo "warn: apksigner verification failed or APK is unsigned (allowed by --allow-unsigned)"
  else
    record_fail "apksigner verify failed (exited ${apksigner_code}; Android blocks unsigned/invalid APKs)"
    printf '%s\n' "${apksigner_out}" | tail -n 20 >&2
  fi
else
  v2_ok=false
  v3_ok=false
  grep -qiE 'Verified using v2 scheme.*:[[:space:]]*true' <<<"${apksigner_out}" && v2_ok=true
  grep -qiE 'Verified using v3(\.1)? scheme.*:[[:space:]]*true' <<<"${apksigner_out}" && v3_ok=true
  if [ "${v2_ok}" = true ] || [ "${v3_ok}" = true ]; then
    ok "apksigner verified (v2=${v2_ok}, v3=${v3_ok})"
  elif [ "${ALLOW_UNSIGNED}" = true ]; then
    echo "warn: neither v2 nor v3 signature verified (allowed by --allow-unsigned)"
  else
    record_fail "neither APK Signature Scheme v2 nor v3 verified (v2=${v2_ok}, v3=${v3_ok})"
  fi
fi

if [ "${failures}" -gt 0 ]; then
  echo "NOT INSTALLABLE: ${failures} blocker(s) detected for ${APK}" >&2
  exit 1
fi
echo "INSTALLABLE: ${APK}"
