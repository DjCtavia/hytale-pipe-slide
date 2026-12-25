"""Draws the test results by category: an SVG for the README, and a Markdown table on the standard output.

The category of a test class is its JUnit tag, such as @Tag("Path").

Usage: python test_table.py <folder of the XML results> <folder of the test sources> <SVG to write> <commit>
"""
import re
import sys
import xml.etree.ElementTree as ET
from collections import namedtuple
from datetime import datetime, timezone
from html import escape
from pathlib import Path

NO_CATEGORY = "Other"
TAG = re.compile(r'^@Tag\("([^"]+)"\)', re.MULTILINE)

Row = namedtuple("Row", "name tests passed failed skipped")

# Sizes in pixels.
WIDTH = 720
ROW_HEIGHT = 34
TITLE_HEIGHT = 56
HEADER_HEIGHT = 92
FOOTER_HEIGHT = 40
MARGIN = 24
NUMBER_COLUMNS = {"Tests": 270, "Passed": 345, "Failed": 415, "Skipped": 495}
BAR_START, BAR_LENGTH = 535, 100

STYLE = """
  svg { font: 14px -apple-system, "Segoe UI", "Noto Sans", Helvetica, Arial, sans-serif; }
  .card { fill: #ffffff; stroke: #d1d9e0; } .line { stroke: #d1d9e0; } .track { fill: #d1d9e0; }
  .text { fill: #1f2328; } .soft { fill: #59636e; font-size: 12px; } .title { font-size: 17px; font-weight: 600; }
  .strong { font-weight: 600; } .good { fill: #1a7f37; } .bad { fill: #cf222e; }
  @media (prefers-color-scheme: dark) {
    .card { fill: #0d1117; stroke: #3d444d; } .line { stroke: #3d444d; } .track { fill: #3d444d; }
    .text { fill: #f0f6fc; } .soft { fill: #9198a1; } .good { fill: #3fb950; } .bad { fill: #f85149; }
  }
"""


def categories(sources):
    """The category of each test class, by its name."""
    tags = {source.stem: TAG.search(source.read_text(encoding="utf-8")) for source in sources.rglob("*.java")}
    return {name: tag.group(1) if tag else NO_CATEGORY for name, tag in tags.items()}


def rows_by_category(results, category_of):
    """One row per category, the ones with the most tests first."""
    rows = {}
    for file in results.glob("*.xml"):
        suite = ET.parse(file).getroot()
        class_name = suite.get("name").split(".")[-1].split("$")[0]
        name = category_of.get(class_name, NO_CATEGORY)
        tests, skipped = int(suite.get("tests")), int(suite.get("skipped"))
        failed = int(suite.get("failures")) + int(suite.get("errors"))
        rows[name] = add(rows.get(name, Row(name, 0, 0, 0, 0)),
                         Row(name, tests, tests - failed - skipped, failed, skipped))
    return sorted(rows.values(), key=lambda row: (-row.tests, row.name))


def add(row, other):
    return Row(row.name, *(a + b for a, b in zip(row[1:], other[1:])))


def total_of(rows):
    total = Row("Total", 0, 0, 0, 0)
    for row in rows:
        total = add(total, row)
    return total


def percent(row):
    # Rounded down: 100% is only for when every test passed.
    return row.passed * 100 // row.tests if row.tests else 0


def headline(total):
    if not total.tests:
        return "The tests could not run"
    if total.failed:
        return f"{total.failed} of {total.tests} tests failed"
    return f"{total.passed} of {total.tests} tests passed"


def markdown(rows, total):
    lines = [f"### {headline(total)}", ""]
    if total.tests:
        lines += ["| Category | Tests | Passed | Failed | Skipped | Success |", "|---|--:|--:|--:|--:|--:|"]
        lines += [f"| {r.name} | {r.tests} | {r.passed} | {r.failed} | {r.skipped} | {percent(r)}% |" for r in rows]
        lines += [f"| **Total** | **{total.tests}** | **{total.passed}** | **{total.failed}** | "
                  f"**{total.skipped}** | **{percent(total)}%** |"]
    return "\n".join(lines) + "\n"


def text(x, y, content, style, anchor="start"):
    return f'<text x="{x}" y="{y}" class="{style}" text-anchor="{anchor}">{escape(str(content))}</text>'


def svg_row(row, y, weight=""):
    middle = y + ROW_HEIGHT / 2
    baseline = middle + 5
    colour = "bad" if row.failed else "good"
    filled = BAR_LENGTH * row.passed / row.tests
    failed_colour = "bad" if row.failed else "text"
    return [
        text(MARGIN, baseline, row.name, f"text {weight}"),
        text(NUMBER_COLUMNS["Tests"], baseline, row.tests, f"text {weight}", "end"),
        text(NUMBER_COLUMNS["Passed"], baseline, row.passed, f"text {weight}", "end"),
        text(NUMBER_COLUMNS["Failed"], baseline, row.failed, f"{failed_colour} {weight}", "end"),
        text(NUMBER_COLUMNS["Skipped"], baseline, row.skipped, f"text {weight}", "end"),
        f'<rect x="{BAR_START}" y="{middle - 4}" width="{BAR_LENGTH}" height="8" rx="4" class="track"/>',
        f'<rect x="{BAR_START}" y="{middle - 4}" width="{filled:.1f}" height="8" rx="4" class="{colour}"/>',
        text(WIDTH - MARGIN, baseline, f"{percent(row)}%", f"{colour} {weight}", "end"),
    ]


def svg(rows, total, commit):
    table_height = HEADER_HEIGHT + ROW_HEIGHT * (len(rows) + 1) if rows else TITLE_HEIGHT
    height = table_height + FOOTER_HEIGHT
    everything_passed = total.tests and not total.failed
    parts = [
        f'<rect x="0.5" y="0.5" width="{WIDTH - 1}" height="{height - 1}" rx="8" class="card"/>',
        f'<circle cx="{MARGIN + 6}" cy="32" r="6" class="{"good" if everything_passed else "bad"}"/>',
        text(MARGIN + 22, 38, headline(total), "text title"),
    ]
    if rows:
        parts.append(text(MARGIN, HEADER_HEIGHT - 12, "Category", "soft"))
        parts += [text(x, HEADER_HEIGHT - 12, name, "soft", "end") for name, x in NUMBER_COLUMNS.items()]
        parts.append(text(BAR_START, HEADER_HEIGHT - 12, "Success", "soft"))
    for i, row in enumerate([*rows, total] if rows else []):
        y = HEADER_HEIGHT + i * ROW_HEIGHT
        parts.append(f'<line x1="{MARGIN}" y1="{y}" x2="{WIDTH - MARGIN}" y2="{y}" class="line"/>')
        parts += svg_row(row, y, "strong" if row is total else "")
    now = datetime.now(timezone.utc)
    parts.append(text(MARGIN, height - 15, f"Commit {commit[:7]}, {now.day} {now:%B %Y}", "soft"))
    body = "\n".join(parts)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height}" '
            f'viewBox="0 0 {WIDTH} {height}" role="img" aria-label="{escape(headline(total))}">\n'
            f"<style>{STYLE}</style>\n{body}\n</svg>\n")


def main():
    results, sources, svg_file, commit = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3]), sys.argv[4]
    rows = rows_by_category(results, categories(sources))
    total = total_of(rows)
    svg_file.parent.mkdir(parents=True, exist_ok=True)
    svg_file.write_text(svg(rows, total, commit), encoding="utf-8")
    print(markdown(rows, total))


if __name__ == "__main__":
    main()
