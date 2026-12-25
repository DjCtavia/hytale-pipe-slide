"""Finds the version of the next release and writes the list of its changes.

The commits since the last release decide: a feature adds 1 to the second number, anything else adds 1 to the third.
The first number only changes on demand. A release is a tag such as 1.2.3.

Usage: python release.py <file to write the changes to> [--major]
Prints the version, or nothing when there is nothing to release.
"""
import re
import subprocess
import sys
from collections import namedtuple
from pathlib import Path

FIRST_VERSION = (1, 0, 0)
VERSION = re.compile(r"(\d+)\.(\d+)\.(\d+)")
# The types of the conventional commits.
TYPED_SUBJECT = re.compile(r"(feat|fix|refactor|docs|test|chore|perf|ci|build|style|revert)(?:\([^)]*\))?!?: *(.+)",
                           re.IGNORECASE)
OTHER_CHANGES = "Other changes"
TITLES = {"feat": "New", "fix": "Fixed"}

Commit = namedtuple("Commit", "hash type description")


def parse(line):
    """A commit from a line such as "abc1234 feat: add a pipe"."""
    commit_hash, subject = line.split(" ", 1)
    typed = TYPED_SUBJECT.fullmatch(subject)
    return Commit(commit_hash, typed.group(1).lower(), typed.group(2)) if typed else Commit(commit_hash, "", subject)


def previous_release(tags, is_major):
    """The release to list the changes from: the last one, or for a major release the last major one."""
    versions = [tuple(map(int, match.groups())) for match in map(VERSION.fullmatch, tags) if match]
    if is_major:
        versions = [version for version in versions if version[1:] == (0, 0)]
    return max(versions, default=None)


def next_version(last, commits, is_major):
    """The version after the last one, or None when nothing changed."""
    if last is None:
        return FIRST_VERSION
    major, minor, patch = last
    if is_major:
        return major + 1, 0, 0
    if not commits:
        return None
    if any(commit.type == "feat" for commit in commits):
        return major, minor + 1, 0
    return major, minor, patch + 1


def notes(commits):
    lines = []
    for title in [*TITLES.values(), OTHER_CHANGES]:
        group = [commit for commit in commits if TITLES.get(commit.type, OTHER_CHANGES) == title]
        if group:
            lines += [f"## {title}", ""]
            lines += [f"- {c.description[0].upper()}{c.description[1:]} ({c.hash})" for c in group]
            lines.append("")
    return "\n".join(lines)


def git(*arguments):
    result = subprocess.run(["git", *arguments], capture_output=True, text=True, encoding="utf-8", check=True)
    return result.stdout.splitlines()


def name_of(version):
    return ".".join(map(str, version))


def commits_since(version):
    revisions = f"{name_of(version)}..HEAD" if version else "HEAD"
    return [parse(line) for line in git("log", "--no-merges", "--format=%h %s", revisions)]


def main():
    notes_file, is_major = Path(sys.argv[1]), "--major" in sys.argv[2:]
    tags = git("tag", "--list")
    last = previous_release(tags, is_major=False)
    version = next_version(last, commits_since(last), is_major)
    if version is None:
        return
    # Every push makes a release, so a major one would have nothing new to show: it sums up the ones before it.
    notes_file.write_text(notes(commits_since(previous_release(tags, is_major))), encoding="utf-8")
    print(name_of(version))


if __name__ == "__main__":
    main()
