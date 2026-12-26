"""Checks a subagent's Bash call. Reads the PreToolUse input from stdin.

Exit 3: it would start a build. Exit 4: it would open or merge a pull request.
"""

import json
import os
import re
import shlex
import sys

# integrate.sh is gone from main, but older branches still carry it.
BUILDERS = {"verify.sh", "integrate.sh", "gradlew", "gradle"}
SHELLS = {"bash", "sh", "zsh", "dash"}
# Words that may stand in front of the program that really runs.
PREFIXES = {
    "if", "then", "elif", "else", "while", "until", "do", "!", "{", "}",
    "env", "nohup", "time", "timeout", "exec", "command", "builtin", "xargs",
    "sudo", "nice", "caffeinate", "source", ".",
}


BUILD, PUBLISH = 3, 4


def builder(word):
    return os.path.basename(word) in BUILDERS


def publishes(args):
    """True for the arguments of gh that open or merge a pull request, also through its API."""
    words, value_next = [], False
    for arg in args:
        if value_next:
            value_next = False
        elif arg in ("-R", "--repo"):
            value_next = True
        elif not arg.startswith("-"):
            words.append(arg)
    if words[:1] == ["pr"]:
        return words[1:2] in (["create"], ["new"], ["merge"])
    if words[:1] == ["api"]:
        text = " ".join(args)
        writes = re.search(r"(^|\s)(-[fFX]|--(raw-)?field|--method|--input)", text)
        target = r"/pulls(/\d+/merge)?(\s|$)|(create|merge)PullRequest|enablePullRequestAutoMerge"
        return bool(writes and re.search(target, text))
    return False


def split_lines(text):
    """Turns unquoted newlines into ';', so each line is its own command."""
    out, quote, escaped = [], "", False
    for char in text:
        if escaped:
            escaped = False
            if char == "\n":
                out.pop()
                continue
        elif char == "\\" and quote != "'":
            escaped = True
        elif quote:
            if char == quote:
                quote = ""
        elif char in "'\"":
            quote = char
        elif char == "\n":
            char = ";"
        out.append(char)
    return "".join(out)


def refused(text, depth=0):
    """The exit code for a command line, 0 when it may run."""
    if depth > 4:
        return BUILD
    lexer = shlex.shlex(split_lines(text.replace("`", ";")), posix=True, punctuation_chars=True)
    lexer.whitespace_split = True
    lexer.commenters = ""
    try:
        tokens = list(lexer)
    except ValueError:
        if re.search(r"gradlew|gradle(\s|$)|verify\.sh|integrate\.sh", text):
            return BUILD
        return PUBLISH if re.search(r"\bgh\s[^\n;|&]*\bpr\s+(-\S+\s+\S+\s+)?(create|new|merge)\b", text) else 0
    commands = [[]]
    for token in tokens:
        if token and set(token) <= set(";&|()"):
            commands.append([])
            continue
        commands[-1].append(token)
        # Command substitution inside a quoted string.
        for inner in re.findall(r"\$\((.*)\)", token, re.S):
            if code := refused(inner, depth + 1):
                return code
    return next(filter(None, (command(words, depth) for words in commands)), 0)


def command(words, depth):
    index, wrapped = 0, False
    while index < len(words):
        word = words[index]
        assignment = re.match(r"[A-Za-z_]\w*=(.*)", word, re.S)
        if assignment:
            # V=path/verify.sh; "$V" quick
            if builder(assignment.group(1)):
                return BUILD
        elif os.path.basename(word) in PREFIXES:
            wrapped = True
        elif not (wrapped and re.match(r"-|\d+[smhd]?$", word)):
            break
        index += 1
    if index == len(words):
        return 0
    program, args = words[index], words[index + 1:]
    if builder(program):
        return BUILD
    name = os.path.basename(program)
    # G=gh; "$G" pr merge
    if (name == "gh" or name.startswith("$")) and publishes(args):
        return PUBLISH
    if name == "eval":
        return refused(" ".join(args), depth + 1)
    if name in SHELLS:
        for position, arg in enumerate(args):
            if re.match(r"-[a-z]*c[a-z]*$", arg):
                return refused(" ".join(args[position + 1:position + 2]), depth + 1)
            if not arg.startswith("-"):
                return BUILD if builder(arg) else 0
    if name == "find" and any(flag in ("-exec", "-execdir") and builder(arg) for flag, arg in zip(args, args[1:])):
        return BUILD
    return 0


call = json.load(sys.stdin)
# Only calls from inside a subagent carry agent_id.
if call.get("agent_id"):
    sys.exit(refused(call.get("tool_input", {}).get("command", "")))
