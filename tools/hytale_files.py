"""Finds the files of Hytale that Gradle downloaded, so that no tool needs a path of its own."""
from pathlib import Path

GRADLE_CACHE = Path.home() / ".gradle" / "caches"
PROJECT = Path(__file__).resolve().parent.parent
RESOURCES = PROJECT / "src" / "main" / "resources"
# What the tools make and nobody commits.
WORK = PROJECT / "build" / "tools"


def server_jar():
    return newest("modules-2/files-2.1/com.hypixel.hytale/Server/*/*/Server-*.jar", ignored="sources")


def assets_zip():
    return newest("hytale-assets/*-Assets.zip")


def newest(pattern, ignored=None):
    found = [path for path in GRADLE_CACHE.glob(pattern) if not ignored or ignored not in path.name]
    if not found:
        raise SystemExit(f"Nothing like {GRADLE_CACHE / pattern}: run ./gradlew runServer once, to download it.")
    return max(found, key=lambda path: path.stat().st_mtime)
