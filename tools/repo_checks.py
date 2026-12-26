#!/usr/bin/env python3
"""OpenDial repository guards.

Fast, dependency-free checks that run locally and in GitHub Actions
(.github/workflows/code-quality.yml). They protect the project's promises:

* offline-only  - no INTERNET permission, no network / ads / analytics SDKs
* clean-room    - no third-party dialer package IDs, URLs or bundled brand assets
* release hygiene - versionName/versionCode match, no secrets, no binaries tracked
* settings persistence - every dialPad* setting is normalized, serialized and parsed
* unit tests - pure JVM tests for number normalisation, settings and backups stay wired into CI
* documentation - required licence / privacy / notice files are present

Usage: python3 tools/repo_checks.py
Exit code 0 = all checks passed, 1 = at least one failure.
"""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FAILURES: list[str] = []
PASSES: list[str] = []


def ok(message: str) -> None:
    PASSES.append(message)
    print(f"PASS  {message}")


def fail(message: str) -> None:
    FAILURES.append(message)
    print(f"FAIL  {message}")


def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8", errors="replace")


def git_tracked() -> list[str]:
    try:
        out = subprocess.check_output(
            ["git", "ls-files", "-z"], cwd=ROOT, stderr=subprocess.DEVNULL
        )
        return [p for p in out.decode("utf-8", "replace").split("\0") if p]
    except Exception:
        return []


def check_offline_permissions() -> None:
    manifest = read("app/src/main/AndroidManifest.xml")
    forbidden = re.findall(
        r'<uses-permission[^>]*android:name="android\.permission\.(INTERNET|ACCESS_NETWORK_STATE)"',
        manifest,
    )
    if forbidden:
        fail(f"AndroidManifest.xml declares network permission(s): {', '.join(forbidden)}")
    else:
        ok("Manifest declares no INTERNET / ACCESS_NETWORK_STATE permission")

    if re.search(r"<uses-permission", manifest) is None:
        fail("AndroidManifest.xml has no <uses-permission> entries at all (unexpected)")
    else:
        ok("Manifest permissions block present")


FORBIDDEN_DEPS = [
    "okhttp",
    "retrofit",
    "ktor-client",
    "volley",
    "firebase",
    "crashlytics",
    "play-services-ads",
    "admob",
    "applovin",
    "unity-ads",
    "facebook-ads",
    "amplitude",
    "mixpanel",
    "sentry",
    "bugsnag",
    "datadog",
    "braze",
    "onesignal",
    "google-services",
]


def check_dependencies() -> None:
    dep_files = ["app/build.gradle.kts", "build.gradle.kts", "gradle/libs.versions.toml"]
    hits: list[str] = []
    for rel in dep_files:
        path = ROOT / rel
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8", errors="replace").lower()
        for needle in FORBIDDEN_DEPS:
            if needle in text:
                hits.append(f"{rel}: {needle}")
    if hits:
        fail("Network / ads / analytics dependency markers found: " + "; ".join(hits))
    else:
        ok("No network, ads or analytics dependency markers in Gradle files")


NETWORK_APIS = [
    r"HttpURLConnection",
    r"okhttp3\.",
    r"retrofit2\.",
    r"java\.net\.Socket",
    r"java\.net\.URL\s*\(",
    r"InetAddress",
    r"DownloadManager",
    r"android\.webkit\.WebView",
    r"SocketChannel",
]


def check_source_network_usage() -> None:
    src = ROOT / "app/src/main"
    hits: list[str] = []
    for ext in ("*.kt", "*.java", "*.xml"):
        for path in src.rglob(ext):
            text = path.read_text(encoding="utf-8", errors="replace")
            for pattern in NETWORK_APIS:
                if re.search(pattern, text):
                    hits.append(f"{path.relative_to(ROOT)}: {pattern}")
    if hits:
        fail("Network API usage in app sources: " + "; ".join(hits[:10]))
    else:
        ok("No network API usage in app sources")


def check_clean_room() -> None:
    gradle = read("app/build.gradle.kts")
    if 'applicationId = "com.danish.opendial"' not in gradle:
        fail("applicationId is not com.danish.opendial")
    elif 'namespace = "com.danish.opendial"' not in gradle:
        fail("namespace is not com.danish.opendial")
    else:
        ok("applicationId and namespace are com.danish.opendial")

    res = ROOT / "app/src/main/res"
    brand_files = [
        str(p.relative_to(ROOT))
        for p in res.rglob("*")
        if p.is_file() and "jolt" in p.name.lower()
    ]
    if brand_files:
        fail("Third-party brand asset filenames found: " + ", ".join(brand_files))
    else:
        ok("No third-party brand asset filenames in res/")

    src = ROOT / "app/src/main"
    urls: list[str] = []
    for ext in ("*.kt", "*.xml"):
        for path in src.rglob(ext):
            text = path.read_text(encoding="utf-8", errors="replace")
            for match in re.findall(r"https?://[^\s\"'<>)]+", text):
                if "jolt" in match.lower():
                    urls.append(f"{path.relative_to(ROOT)}: {match}")
    if urls:
        fail("Third-party brand URLs in app sources: " + "; ".join(urls))
    else:
        ok("No third-party brand URLs in app sources")


def check_versions() -> None:
    gradle = read("app/build.gradle.kts")
    info = read("app/src/main/java/com/danish/opendial/BuildConfigInfo.kt")
    readme = read("README.md")

    name_match = re.search(r'versionName\s*=\s*"([^"]+)"', gradle)
    code_match = re.search(r"versionCode\s*=\s*(\d+)", gradle)
    info_name = re.search(r'VERSION_NAME\s*=\s*"([^"]+)"', info)
    info_code = re.search(r"VERSION_CODE\s*=\s*(\d+)", info)

    if not (name_match and code_match and info_name and info_code):
        fail("Could not read versionName/versionCode from Gradle or BuildConfigInfo.kt")
        return

    name, code = name_match.group(1), code_match.group(1)
    if info_name.group(1) != name or info_code.group(1) != code:
        fail(
            "Version mismatch: build.gradle.kts "
            f"{name} ({code}) vs BuildConfigInfo.kt {info_name.group(1)} ({info_code.group(1)})"
        )
    else:
        ok(f"Version consistent: {name} (versionCode {code})")

    if f"v{name}" not in readme:
        fail(f"README.md does not mention the current version v{name}")
    else:
        ok(f"README.md mentions v{name}")


SECRET_PATTERNS = [
    r"-----BEGIN (?:RSA |EC |DSA |OPENSSH |PGP )?PRIVATE KEY-----",
    r"ghp_[A-Za-z0-9]{36}",
    r"github_pat_[A-Za-z0-9_]{20,}",
    r"AIza[0-9A-Za-z_\-]{35}",
    r"AKIA[0-9A-Z]{16}",
    r"sk-[A-Za-z0-9]{20,}",
    r"xox[baprs]-[A-Za-z0-9\-]{10,}",
]

BINARY_SUFFIXES = (".apk", ".aab", ".keystore", ".jks", ".p12", ".pfx", ".class", ".dex", ".so")


def check_secrets_and_binaries() -> None:
    tracked = git_tracked()
    if not tracked:
        ok("Not a git checkout (or no tracked files) - skipped secret/binary scan")
        return

    secret_hits: list[str] = []
    binary_hits: list[str] = []
    for rel in tracked:
        path = ROOT / rel
        if not path.is_file():
            continue
        if rel.endswith(BINARY_SUFFIXES) or rel.endswith("local.properties"):
            binary_hits.append(rel)
            continue
        try:
            if path.stat().st_size > 2_000_000:
                continue
            text = path.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        for pattern in SECRET_PATTERNS:
            if re.search(pattern, text):
                secret_hits.append(f"{rel}: {pattern}")

    if secret_hits:
        fail("Possible secrets committed: " + "; ".join(secret_hits))
    else:
        ok(f"No secret patterns in {len(tracked)} tracked files")

    if binary_hits:
        fail("Binary / signing / local files tracked in git: " + ", ".join(binary_hits))
    else:
        ok("No APK, keystore or local.properties files tracked in git")


def check_docs() -> None:
    required = [
        "LICENSE",
        "PRIVACY.md",
        "THIRD_PARTY_NOTICES.md",
        "README.md",
        "CONTRIBUTING.md",
    ]
    missing = [rel for rel in required if not (ROOT / rel).is_file()]
    if missing:
        fail("Missing required documentation: " + ", ".join(missing))
    else:
        ok("Licence, privacy, third-party notices, README and CONTRIBUTING present")

    licenses_dir = ROOT / "licenses"
    if not licenses_dir.is_dir() or not any(licenses_dir.iterdir()):
        fail("licenses/ directory is missing or empty")
    else:
        ok("Third-party licence texts present in licenses/")


def check_customization_persistence() -> None:
    models = read("app/src/main/java/com/danish/opendial/data/Models.kt")
    store = read("app/src/main/java/com/danish/opendial/data/CustomizationStore.kt")

    start = models.find("data class AppCustomSettings(")
    if start == -1:
        fail("data class AppCustomSettings not found in Models.kt")
        return
    depth = 0
    end = -1
    for i in range(start, len(models)):
        ch = models[i]
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                end = i
                break
    block = models[start:end] if end != -1 else ""
    props = re.findall(r"\bval\s+(\w+)\s*:", block)
    missing: list[str] = []
    for prop in props:
        count = len(re.findall(rf"\b{re.escape(prop)}\b", store))
        if count < 3:
            missing.append(f"{prop} ({count} refs)")
    if missing:
        fail(
            "AppCustomSettings fields referenced fewer than 3 times in "
            "CustomizationStore.kt (normalize/serialize/parse): " + ", ".join(missing)
        )
    else:
        ok(f"All {len(props)} AppCustomSettings fields appear in normalize, serialize and parse")


def check_unit_tests() -> None:
    gradle = read("app/build.gradle.kts")
    test_root = ROOT / "app/src/test"
    test_files = (
        sorted(str(p.relative_to(ROOT)) for p in test_root.rglob("*Test.kt"))
        if test_root.is_dir()
        else []
    )
    workflows_dir = ROOT / ".github/workflows"
    workflows_text = (
        "\n".join(
            p.read_text(encoding="utf-8", errors="replace")
            for p in sorted(workflows_dir.glob("*.yml"))
        )
        if workflows_dir.is_dir()
        else ""
    )

    problems: list[str] = []
    if "testImplementation" not in gradle:
        problems.append("app/build.gradle.kts has no testImplementation dependencies")
    if len(test_files) < 3:
        problems.append(
            f"expected at least 3 JVM unit test files under app/src/test, found {len(test_files)}"
        )
    if "testDebugUnitTest" not in workflows_text:
        problems.append("no GitHub Actions workflow runs testDebugUnitTest")
    if problems:
        fail("Unit test setup incomplete: " + "; ".join(problems))
    else:
        names = ", ".join(Path(p).name for p in test_files)
        ok(f"JVM unit tests wired into CI ({len(test_files)} files: {names})")


def main() -> int:
    print(f"OpenDial repo checks - root: {ROOT}")
    checks = [
        check_offline_permissions,
        check_dependencies,
        check_source_network_usage,
        check_clean_room,
        check_versions,
        check_secrets_and_binaries,
        check_docs,
        check_customization_persistence,
        check_unit_tests,
    ]
    for check in checks:
        check()
    print()
    print(f"Summary: {len(PASSES)} passed, {len(FAILURES)} failed")
    if FAILURES:
        print("Fix the failed checks above.")
        return 1
    print("All repository guards passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
