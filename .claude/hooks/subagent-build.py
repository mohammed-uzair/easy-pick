"""Exit 3 when a subagent's Bash call would start a build. Reads the PreToolUse input from stdin."""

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


def builder(word):
    return os.path.basename(word) in BUILDERS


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


def builds(text, depth=0):
    if depth > 4:
        return True
    lexer = shlex.shlex(split_lines(text.replace("`", ";")), posix=True, punctuation_chars=True)
    lexer.whitespace_split = True
    lexer.commenters = ""
    try:
        tokens = list(lexer)
    except ValueError:
        return bool(re.search(r"gradlew|gradle(\s|$)|verify\.sh|integrate\.sh", text))
    commands = [[]]
    for token in tokens:
        if token and set(token) <= set(";&|()"):
            commands.append([])
            continue
        commands[-1].append(token)
        # Command substitution inside a quoted string.
        if any(builds(inner, depth + 1) for inner in re.findall(r"\$\((.*)\)", token, re.S)):
            return True
    return any(runs_builder(words, depth) for words in commands)


def runs_builder(words, depth):
    index, wrapped = 0, False
    while index < len(words):
        word = words[index]
        assignment = re.match(r"[A-Za-z_]\w*=(.*)", word, re.S)
        if assignment:
            # V=path/verify.sh; "$V" quick
            if builder(assignment.group(1)):
                return True
        elif os.path.basename(word) in PREFIXES:
            wrapped = True
        elif not (wrapped and re.match(r"-|\d+[smhd]?$", word)):
            break
        index += 1
    if index == len(words):
        return False
    program, args = words[index], words[index + 1:]
    if builder(program):
        return True
    name = os.path.basename(program)
    if name == "eval":
        return builds(" ".join(args), depth + 1)
    if name in SHELLS:
        for position, arg in enumerate(args):
            if re.match(r"-[a-z]*c[a-z]*$", arg):
                return builds(" ".join(args[position + 1:position + 2]), depth + 1)
            if not arg.startswith("-"):
                return builder(arg)
    if name == "find":
        return any(flag in ("-exec", "-execdir") and builder(arg) for flag, arg in zip(args, args[1:]))
    return False


call = json.load(sys.stdin)
# Only calls from inside a subagent carry agent_id.
if call.get("agent_id") and builds(call.get("tool_input", {}).get("command", "")):
    sys.exit(3)
