#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
script="${here}/../verify-apk-installability.sh"
work="$(mktemp -d)"
trap 'rm -rf "${work}"' EXIT
stubs="${work}/stubs"; mkdir -p "${stubs}"
failures=0

cat > "${stubs}/aapt2" <<'STUB'
#!/usr/bin/env bash
if [ "${STUB_AAPT2_FAIL:-0}" = 1 ]; then
  echo "ERROR: dump failed" >&2
  exit 1
fi
echo "package: name='com.unblocker.app' versionCode='39' versionName='3.0.0' platformBuildVersionName='17' platformBuildVersionCode='37'"
echo "minSdkVersion:'26'"
echo "targetSdkVersion:'${STUB_TARGET_SDK:-36}'"
if [ "${STUB_DEBUGGABLE:-0}" = 1 ]; then
  echo "application-debuggable"
fi
if [ "${STUB_TEST_ONLY:-0}" = 1 ]; then
  echo "testOnly='-1'"
fi
if [ -n "${STUB_NATIVE_ABIS+x}" ]; then
  echo "native-code: ${STUB_NATIVE_ABIS}"
fi
STUB

cat > "${stubs}/zipalign" <<'STUB'
#!/usr/bin/env bash
if [ "${STUB_ZIPALIGN_FAIL:-0}" = 1 ]; then
  echo "Verification FAILED"
  exit 1
fi
echo "Verification succesful"
STUB

cat > "${stubs}/apksigner" <<'STUB'
#!/usr/bin/env bash
if [ "${STUB_UNSIGNED:-0}" = 1 ]; then
  echo "DOES NOT VERIFY" >&2
  echo "ERROR: Missing META-INF/MANIFEST.MF" >&2
  exit 1
fi
echo "Verifies"
echo "Verified using v1 scheme (JAR signing): false"
echo "Verified using v2 scheme (APK Signature Scheme v2): ${STUB_V2:-true}"
echo "Verified using v3 scheme (APK Signature Scheme v3): ${STUB_V3:-false}"
echo "Signer #1 certificate SHA-256 digest: ${STUB_SIGNER:-aa:bb:cc:dd}"
STUB

chmod +x "${stubs}/aapt2" "${stubs}/zipalign" "${stubs}/apksigner"

apk="${work}/sample.apk"
printf 'PK\x03\x04dummy' > "${apk}"

expect_exit() { # name expected cmd...
  local name="$1" expected="$2" code=0
  shift 2
  "$@" >/dev/null 2>&1 || code=$?
  if [ "${code}" -eq "${expected}" ]; then
    echo "ok:   ${name}"
  else
    echo "FAIL: ${name} (exit ${code}, expected ${expected})"
    failures=$((failures + 1))
  fi
}

expect_output() { # name expected_exit needle cmd...
  local name="$1" expected="$2" needle="$3" out="" code=0
  shift 3
  out="$("$@" 2>&1)" || code=$?
  if [ "${code}" -eq "${expected}" ] && grep -qF "${needle}" <<<"${out}"; then
    echo "ok:   ${name}"
  else
    echo "FAIL: ${name} (exit ${code}, expected ${expected}, needle '${needle}')"
    failures=$((failures + 1))
  fi
}

# CLI usage & error handling (no SDK tools required)
expect_exit "--help exits 0" 0 bash "${script}" --help
expect_exit "no args exits 2" 2 bash "${script}"
expect_exit "unknown option exits 2" 2 bash "${script}" --bogus
expect_exit "extra positional arg exits 2" 2 bash "${script}" "${apk}" extra.apk
expect_exit "missing APK exits 1" 1 bash "${script}" "${work}/does-not-exist.apk"
expect_output "missing aapt2 fails cleanly" 1 "aapt2 not found" \
  env -u ANDROID_HOME -u ANDROID_SDK_ROOT HOME="${work}/empty-home" PATH="/bin:/usr/bin" \
  AAPT2="" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" bash "${script}" "${apk}"

# Installability diagnostics with stubbed SDK tools
expect_output "valid v2 signed APK passes and prints package name" 0 "package:           com.unblocker.app" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_NATIVE_ABIS="'arm64-v8a' 'armeabi-v7a'" bash "${script}" "${apk}"

expect_output "valid v2 signed APK passes and prints normalized SHA-256" 0 "signer SHA-256:    aabbccdd" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_NATIVE_ABIS="'arm64-v8a' 'armeabi-v7a'" bash "${script}" "${apk}"

expect_exit "v3-only signed APK passes" 0 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_V2=false STUB_V3=true bash "${script}" "${apk}"

expect_output "targetSdkVersion < 23 fails" 1 "INSTALL_FAILED_DEPRECATED_SDK_VERSION" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_TARGET_SDK=22 bash "${script}" "${apk}"

expect_output "testOnly flag fails" 1 "INSTALL_FAILED_TEST_ONLY" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_TEST_ONLY=1 bash "${script}" "${apk}"

expect_output "native libs without arm64-v8a fails" 1 "INSTALL_FAILED_NO_MATCHING_ABIS" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_NATIVE_ABIS="'armeabi-v7a' 'x86'" bash "${script}" "${apk}"

expect_exit "no native-code line passes" 0 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  bash "${script}" "${apk}"

expect_output "zipalign failure fails" 1 "zipalign 16 KiB alignment check failed" \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_ZIPALIGN_FAIL=1 bash "${script}" "${apk}"

expect_exit "unsigned APK fails by default" 1 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_UNSIGNED=1 bash "${script}" "${apk}"

expect_exit "unsigned APK passes with --allow-unsigned" 0 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_UNSIGNED=1 bash "${script}" "${apk}" --allow-unsigned

expect_exit "v1-only APK (v2=false, v3=false) fails" 1 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_V2=false STUB_V3=false bash "${script}" "${apk}"

expect_exit "aapt2 dump failure exits 1" 1 \
  env AAPT2="${stubs}/aapt2" ZIPALIGN="${stubs}/zipalign" APKSIGNER="${stubs}/apksigner" \
  STUB_AAPT2_FAIL=1 bash "${script}" "${apk}"

# Optional real SDK smoke check if build-tools and a debug APK exist locally
if [ -d "${HOME:-}/Android/Sdk/build-tools" ] && [ -f "${here}/../../app/build/outputs/apk/debug/ub-blocker-3.0.0.apk" ]; then
  expect_output "real debug APK passes with local SDK tools" 0 "INSTALLABLE:" \
    bash "${script}" "${here}/../../app/build/outputs/apk/debug/ub-blocker-3.0.0.apk"
fi

exit "${failures}"
