#!/usr/bin/env python3
"""Makes changelog.html from CHANGELOG.md: a section for each version, with the day of its tag and a
link to it on GitHub. deploy.sh runs it. The header and the footer are those of index.html.

    www/build-changelog.py               writes www/changelog.html
    www/build-changelog.py --notes 4.0   prints what a version says, for its release

It understands the Markdown that CHANGELOG.md uses: "## VERSION", "- " items (the lines that follow,
indented, go on the same item), paragraphs, `code`, **bold** and [links](url).
"""
import html, pathlib, re, subprocess, sys

NAME = "Noventa"
SITE = "https://noventa.qtx.es/info/"
REPO = "https://github.com/qtx-es/noventa"
ABOUT = "a workout diary"

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent


def inline(text):
    parts = re.split(r"`([^`]+)`", text)  # the odd ones are code, where nothing is Markdown
    for i, part in enumerate(parts):
        part = html.escape(part, quote=False)
        if i % 2:
            parts[i] = f"<code>{part}</code>"
        else:
            part = re.sub(r"\[([^\]]+)\]\(([^)\s]+)\)", r'<a href="\2">\1</a>', part)
            parts[i] = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", part)
    return "".join(parts)


def body(text):
    out, items = [], []

    def close():
        if items:
            out.append("<ul>" + "".join(f"<li>{inline(i)}</li>" for i in items) + "</ul>")
            items.clear()

    for block in re.split(r"\n(?=- )|\n\s*\n", text.strip()):
        block = " ".join(line.strip() for line in block.splitlines())
        if block.startswith("- "):
            items.append(block[2:])
        elif block:
            close()
            out.append(f"<p>{inline(block)}</p>")
    close()
    return "".join(out)


def days():
    out = subprocess.run(["git", "-C", ROOT, "for-each-ref", "refs/tags", "--format=%(refname:short) %(creatordate:short)"],
                         capture_output=True, text=True, check=True).stdout
    return {tag.removeprefix("v"): day for tag, day in (line.split() for line in out.splitlines())}


def human(day):
    y, m, d = day.split("-")
    return f"{int(d)} {'Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec'.split()[int(m) - 1]} {y}"


def main():
    parts = re.split(r"^## +(\S+)\s*$", (ROOT / "CHANGELOG.md").read_text(encoding="utf-8"), flags=re.M)
    versions = list(zip(parts[1::2], parts[2::2]))
    if not versions:
        sys.exit("CHANGELOG.md has no ## VERSION headings")
    if sys.argv[1:2] == ["--notes"]:
        found = dict(versions).get(sys.argv[2])
        if not found:
            sys.exit(f"CHANGELOG.md says nothing of {sys.argv[2]}")
        print(found.strip())
        return
    index = (HERE / "index.html").read_text(encoding="utf-8")
    style = re.search(r'<link rel="stylesheet"[^>]*>', index).group()
    icons = "\n".join(re.findall(r'<link rel="(?:icon|apple-touch-icon|preload)"[^>]*>', index))
    header = re.search(r'<header class="nav">.*?</header>', index, re.S).group().replace('href="#', 'href="./#')
    header = header.replace('href="changelog.html"', 'href="changelog.html" aria-current="page"')
    footer = re.search(r'<footer class="foot">.*?</footer>', index, re.S).group()
    tagged, entries = days(), []
    for n, (version, text) in enumerate(versions):
        day = tagged.get(version)
        if not day:
            sys.exit(f"{version} is in CHANGELOG.md and has no tag v{version}")
        latest = '<span class="cl-latest">latest</span>' if n == 0 else ""
        entries.append(f"""
<article class="cl-entry" id="v{version}">
  <header class="cl-head">
    <h2><a href="#v{version}">v{version}</a></h2>{latest}
    <time class="cl-meta" datetime="{day}">{human(day)}</time>
    <a class="cl-rel" href="{REPO}/releases/tag/v{version}">on GitHub</a>
  </header>
  <div class="cl-body">{body(text)}</div>
</article>""")
    links = "".join(f'<a href="#v{v}">{v}</a>' for v, _ in versions)
    count = f"{len(versions)} versions, newest first" if len(versions) > 1 else "One version so far"
    (HERE / "changelog.html").write_text(f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Changelog · {NAME}</title>
<meta name="description" content="What changed in each version of {NAME}, {ABOUT}.">
<link rel="canonical" href="{SITE}changelog.html">
<meta name="theme-color" content="#0b0e14">
<meta name="color-scheme" content="dark">
<meta property="og:site_name" content="{NAME}">
<meta property="og:title" content="{NAME} · changelog">
<meta property="og:description" content="What changed in each version of {NAME}.">
<meta property="og:type" content="website">
<meta property="og:url" content="{SITE}changelog.html">
<meta property="og:image" content="{SITE}img/og.png">
<meta name="twitter:card" content="summary_large_image">
{icons}
{style}
</head>
<body>

{header}

<main id="top">
<section class="cl-hero">
  <div class="glow" aria-hidden="true"></div>
  <div class="wrap">
    <p class="kicker">Changelog</p>
    <h1>What is new in {NAME}.</h1>
    <p class="sub">{count}. Also as <a href="{REPO}/blob/main/CHANGELOG.md">CHANGELOG.md</a>.</p>
  </div>
</section>

<div class="wrap cl-layout">
  <nav class="cl-index" aria-label="Versions">
    <p>Versions</p>
    <div>{links}</div>
  </nav>
  <div class="cl-list">{"".join(entries)}
  </div>
</div>
</main>

{footer}

</body>
</html>
""", encoding="utf-8")


if __name__ == "__main__":
    main()
