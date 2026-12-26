"""Starts a real Hytale server in a temporary folder, to check the mod without a player or a world of yours.

    python tools/throwaway_server.py validate      checks every asset of the mod
    python tools/throwaway_server.py record-land   writes the land of the photos in build/tools/land

Build the jars first: ./gradlew build screenshotsJar
"""
import argparse
import os
import shutil
import subprocess
import tempfile
import time
from pathlib import Path

from hytale_files import PROJECT, WORK, assets_zip, server_jar

MOD = PROJECT / "build" / "libs" / "PipeSlide-0.0.0.jar"
SCREENSHOTS = WORK / "PipeSlideScreenshots.jar"
LAND = WORK / "land"
LONGEST_RUN_SECONDS = 240
SHOWN_LINES = 40


def command(*options):
    java = Path(os.environ["JAVA_HOME"]) / "bin" / "java" if "JAVA_HOME" in os.environ else "java"
    # Offline, and on any free port of this computer only: nobody can join, and no account is needed.
    return [str(java), "-Xmx3g", "-cp", str(server_jar()), "com.hypixel.hytale.Main", "--assets", str(assets_zip()),
            "--disable-sentry", "--disable-file-watcher", "--auth-mode", "offline", "--bind", "127.0.0.1:0", *options]


def folder_with(*mods):
    folder = tempfile.TemporaryDirectory(prefix="pipe-slide-server-", ignore_cleanup_errors=True)
    (Path(folder.name) / "mods").mkdir()
    for mod in mods:
        if not mod.exists():
            raise SystemExit(f"{mod} is missing: run ./gradlew build screenshotsJar")
        shutil.copy(mod, Path(folder.name) / "mods")
    return folder


def show_problems(folder):
    """The end of the log, from the last error."""
    for log in Path(folder).glob("logs/*.log"):
        lines = [line for line in log.read_text(encoding="utf-8", errors="replace").splitlines()
                 if "Reallocate" not in line]
        errors = [number for number, line in enumerate(lines) if "SEVERE" in line]
        print("\n".join(lines[errors[-1] if errors else 0:][-SHOWN_LINES:]))


def validate():
    """The server stops by itself, with code 0 when every asset is valid."""
    with folder_with(MOD) as folder:
        server = subprocess.run(command("--validate-assets", "--shutdown-after-validate"), cwd=folder,
                                stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=LONGEST_RUN_SECONDS)
        if server.returncode != 0:
            show_problems(folder)
    print("The assets are valid" if server.returncode == 0 else f"Not valid, code {server.returncode}")
    return server.returncode


def record_land():
    with folder_with(MOD, SCREENSHOTS) as folder:
        server = subprocess.Popen(command("--boot-command", "recordland"), cwd=folder,
                                  stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            # Written last, so the other file is whole once this one is there.
            wait_for(Path(folder) / "land" / "land.json", server)
        except TimeoutError as problem:
            show_problems(folder)
            raise SystemExit(str(problem))
        finally:
            server.terminate()
            server.wait()
        shutil.copytree(Path(folder) / "land", LAND, dirs_exist_ok=True)
    print("Written in", LAND)
    return 0


def wait_for(file, server):
    end = time.monotonic() + LONGEST_RUN_SECONDS
    while not file.exists():
        if server.poll() is not None or time.monotonic() > end:
            raise TimeoutError(f"The server did not write {file.name}")
        time.sleep(0.5)


if __name__ == "__main__":
    jobs = {"validate": validate, "record-land": record_land}
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("job", choices=jobs)
    raise SystemExit(jobs[parser.parse_args().job]())
