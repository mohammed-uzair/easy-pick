#!/usr/bin/env python3
"""Checks the harness: every skill and agent for the required model and effort, every skill against Anthropic's authoring checklist and this project's stricter limits, and every harness page for paths and code samples that no longer match the repository.
Usage: skill-check.py [skill-name ...]      exit 1 if anything fails
Source: https://platform.claude.com/docs/en/agents-and-tools/agent-skills/best-practices
"""
import re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SKILLS = ROOT / ".claude/skills"
REGISTER = ROOT / ".claude/docs/skills-register.md"
MAX_LINES = 120          # official limit is 500; ours is lower because implementers preload skills next to a ticket
MAX_REFERENCE_LINES = 300
# owner decision: every skill and agent; full model ID so the alias can't resolve to another version
REQUIRED = {"model": "claude-sonnet-5-6", "effort": "medium"}
BUILT_IN = {"status", "review", "init", "help", "clear", "model", "config", "agents", "skills", "run", "loop",
            "simplify", "code-review", "security-review", "ship", "steward", "schedule"}

def frontmatter(text):
    m = re.match(r"---\n(.*?)\n---\n(.*)", text, re.S)
    if not m: return {}, text
    return dict(re.findall(r"^([\w-]+): *(.*)$", m.group(1), re.M)), m.group(2)

def runtime(meta):
    return [f"frontmatter '{k}' must be '{v}'" for k, v in REQUIRED.items() if meta.get(k, "").strip() != v]

def check(folder):
    bad = []
    file = folder / "SKILL.md"
    if not file.exists(): return ["no SKILL.md"]
    meta, body = frontmatter(file.read_text())
    name, desc = meta.get("name", ""), meta.get("description", "")
    bad += runtime(meta)
    if "disable-model-invocation" in meta: bad.append("'disable-model-invocation' hides the skill from Claude; remove it")
    if name != folder.name: bad.append(f"name '{name}' differs from folder")
    if not re.fullmatch(r"[a-z0-9]+(-[a-z0-9]+)*", name) or len(name) > 64: bad.append("name format")
    if re.search("claude|anthropic", name): bad.append("reserved word in name")
    if name in BUILT_IN: bad.append("name collides with a built-in command")
    if not desc or len(desc) > 1024 or "<" in desc: bad.append("description missing, too long, or has tags")
    if "Use when" not in desc: bad.append("description doesn't say when to use it ('Use when ...')")
    if re.match(r"(I |You |We )", desc): bad.append("description must be in third person")
    lines = body.count("\n")
    if lines > MAX_LINES: bad.append(f"body has {lines} lines, limit {MAX_LINES}")
    if re.search(r"\b(TODO|TBD|FIXME)\b", body): bad.append("placeholder text")
    if re.search(r"\b(as of|before|after|until) (January|February|March|April|May|June|July|August|September|October|November|December)? ?20\d\d", body): bad.append("time-sensitive text")
    if re.search(r"\w\\\w+\.(md|sh|py)", body): bad.append("backslash path")
    # every file it points to must exist, otherwise the skill can't run the same way twice
    for link in re.findall(r"\]\(([^)#:]+)\)", body):
        if not (folder / link).exists(): bad.append(f"broken link {link}")
    for agent in re.findall(r"`(\w+)` agent|start `(\w+)`", body):
        a = agent[0] or agent[1]
        if not (ROOT / f".claude/agents/{a}.md").exists(): bad.append(f"unknown agent {a}")
    refs = [f for f in folder.rglob("*.md") if f.name != "SKILL.md" and "evals" not in f.parts]
    for f in refs:
        rel, text = f.relative_to(folder).as_posix(), f.read_text()
        n = text.count("\n")
        if rel not in body: bad.append(f"{rel} is not linked from SKILL.md")
        if n > MAX_REFERENCE_LINES: bad.append(f"{rel} has {n} lines, limit {MAX_REFERENCE_LINES}")
        if n > 100 and "## Contents" not in text: bad.append(f"{rel} needs a '## Contents' list")
        if re.search(r"\]\([^):]+\.md\)", text): bad.append(f"{rel} links to further files; keep references one level deep")
    if f"| `{name}` |" not in (REGISTER.read_text() if REGISTER.exists() else ""): bad.append("not justified in skills-register.md")
    return bad

def missing_paths(text):
    """Repository paths a page names in backticks or above a sample. A page that points nowhere sends an agent off track."""
    paths = re.findall(r"`(?:\$H/)?((?:\.claude|\.github|app|build-logic|config|core|docs|feature|gradle|mock-api)/[\w./-]+)(?=[`\s,:])", text)
    # Untracked by design, so absent in a worktree.
    local = ("app/google-services.json", ".claude/local", ".claude/secrets")
    return sorted({p for p in paths if "..." not in p and not p.startswith(local) and not (ROOT / p).exists()})

def stale_samples(text):
    """A sample is a path in backticks with a Kotlin block under it. Each of its lines must still be in that file."""
    flat = lambda code: [line for line in (re.sub(r"\s+", "", l) for l in code.splitlines()) if line]
    for path, code in re.findall(r"`([\w./-]+\.kts?)`\n```kotlin\n(.*?)```", text, re.S):
        file = ROOT / path
        source = set(flat(file.read_text())) if file.exists() else set()
        gone = [line for line in flat(code) if line != "//..." and line not in source]
        if gone: yield f"sample differs from {path}: {gone[0][:80]}"

names = sys.argv[1:] or sorted(p.name for p in SKILLS.iterdir() if p.is_dir())
failed = False
for n in names:
    problems = check(SKILLS / n)
    failed |= bool(problems)
    print(f"{'FAIL' if problems else 'ok  '} {n}" + "".join(f"\n       - {p}" for p in problems))
for agent in sorted((ROOT / ".claude/agents").glob("*.md")):
    meta = frontmatter(agent.read_text())[0]
    problems = runtime(meta)
    if problems and not sys.argv[1:]:
        failed = True
        print(f"FAIL agent {agent.stem}" + "".join(f"\n       - {p}" for p in problems))
    wanted = re.findall(r"[\w-]+", meta.get("skills", ""))
    for s in wanted:
        if not (SKILLS / s / "SKILL.md").exists(): print(f"note agent {agent.stem} preloads '{s}', which doesn't exist yet")
if not sys.argv[1:]:
    for page in [ROOT / "CLAUDE.md", *sorted((ROOT / ".claude").rglob("*.md"))]:
        if not page.exists() or {"local", "secrets"} & set(page.relative_to(ROOT).parts): continue
        text = page.read_text()
        problems = [f"missing file {p}" for p in missing_paths(text)] + list(stale_samples(text))
        if problems:
            failed = True
            print(f"FAIL {page.relative_to(ROOT)}" + "".join(f"\n       - {p}" for p in problems))
sys.exit(failed)
