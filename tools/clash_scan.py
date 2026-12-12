"""Shows where this mod's mixins and another mod's mixins change the same game code, read from the Java sources.

    python -I tools/clash_scan.py <emberbium source> <emberlens source> [--out build/clash.tsv]

One row per mixin that a mixin config of this mod lists (the test configs are left out):
    mixin  config  targets  level  detail
level, strongest first:
    overwrite  a method that one side replaces whole (@Overwrite) is also changed by the other side
    method     both sides change the same method
    missing    a target class of this mod's mixin is not part of the game and is not found in the other sources
    class      both sides mix into the same class, in different methods
    none       the other sources do not mix into any target class
This is static evidence only. It does not show that the other mod replaces a code path so that a method no longer runs,
and it does not show that two changes in different methods are safe together.
"""
import argparse
import glob
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
INJECTORS = ("Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyConstant", "ModifyReturnValue",
             "ModifyExpressionValue", "WrapOperation", "WrapMethod", "WrapWithCondition", "ModifyReceiver")
LEVELS = ("overwrite", "method", "missing", "class", "none")


def strip_comments(text):
    return re.sub(r'("(?:\\.|[^"\\\n])*")|//[^\n]*|/\*.*?\*/', lambda m: m.group(1) or " ", text, flags=re.S)


def balanced(text, start):
    """The content of the parentheses that open at text[start], and the index after them."""
    depth, i, quoted = 0, start, False
    while i < len(text):
        c = text[i]
        if quoted:
            if c == "\\":
                i += 1
            elif c == '"':
                quoted = False
        elif c == '"':
            quoted = True
        elif c == "(":
            depth += 1
        elif c == ")":
            depth -= 1
            if depth == 0:
                return text[start + 1:i], i + 1
        i += 1
    return text[start + 1:], len(text)


def strings(expr):
    return ["".join(re.findall(r'"((?:\\.|[^"\\])*)"', part)) for part in re.split(r",", expr) if '"' in part]


def parse(path):
    """(targets, {method name: set of annotation kinds}) of one mixin source, or None."""
    with open(path, encoding="utf-8", errors="replace") as f:
        text = strip_comments(f.read())
    at = re.search(r"@Mixin\s*\(", text)
    if not at:
        return None
    args, _ = balanced(text, at.end() - 1)
    imports = {n.rsplit(".", 1)[-1]: n for n in re.findall(r"^import\s+([\w.]+)\s*;", text, re.M)}
    package = re.search(r"^package\s+([\w.]+)\s*;", text, re.M).group(1)
    targets = []
    for name in re.findall(r"([\w.]+)\.class", args):
        head, _, rest = name.partition(".")
        if head in imports:
            targets.append(imports[head] + ("$" + rest.replace(".", "$") if rest else ""))
        elif head[:1].islower():
            targets.append(name)
        else:
            targets.append(f"{package}.{name}")
    named = re.search(r"targets\s*=\s*(\{[^}]*\}|\"[^\"]*\")", args)
    if named:
        targets += [s.replace("/", ".") for s in strings(named.group(1))]

    methods = {}
    for a in re.finditer(r"@(?:[\w.]+\.)?(" + "|".join(INJECTORS) + r")\s*\(", text):
        body, _ = balanced(text, a.end() - 1)
        m = re.search(r"\bmethod\s*=\s*(\{[^}]*\}|\"(?:\\.|[^\"\\])*\"(?:\s*\+\s*\"(?:\\.|[^\"\\])*\")*)", body)
        for s in strings(m.group(1)) if m else []:
            name = s.split("(")[0].split(";")[-1]
            if name:
                methods.setdefault(name, set()).add(a.group(1))
    for a in re.finditer(r"@Overwrite\b(\s*\([^)]*\))?", text):
        rest = re.sub(r"^(\s*@[\w.]+(\s*\([^)]*\))?)*", "", text[a.end():])
        m = re.search(r"([\w$]+)\s*\(", rest)
        if m:
            methods.setdefault(m.group(1), set()).add("Overwrite")
    return targets, methods


def scan(root):
    """mixin source files under root, and the simple names of all classes there."""
    mixins, classes = [], set()
    for folder, _, files in os.walk(root):
        if "build" in folder.split(os.sep) or "testmods" in folder.split(os.sep):
            continue
        for name in sorted(files):
            if not name.endswith(".java"):
                continue
            path = os.path.join(folder, name)
            rel = path.replace(os.sep, "/")
            if "/java/" in rel:
                classes.add(rel.split("/java/", 1)[1][:-5].replace("/", "."))
            parsed = parse(path)
            if parsed:
                mixins.append((name[:-5], path, *parsed))
    return mixins, classes


def listed():
    """The mixin classes that the mod's own configs apply: sources left out of the compile are not listed there."""
    names = set()
    for path in glob.glob(os.path.join(ROOT, "src", "main", "resources", "*.mixins.json")):
        if path.endswith("-test.mixins.json"):
            continue
        with open(path, encoding="utf-8") as f:
            config = json.load(f)
        for side in ("mixins", "client", "server"):
            names |= {f"{config['package']}.{m}" for m in config.get(side, [])}
    return names


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("others", nargs="+", help="source folders of the other mods")
    ap.add_argument("--out", default=os.path.join(ROOT, "build", "clash.tsv"))
    args = ap.parse_args()

    java = os.path.join(ROOT, "src", "main", "java")
    applied = listed()
    ours = [m for m in scan(java)[0]
            if os.path.relpath(m[1], java)[:-5].replace(os.sep, ".") in applied]
    absent = sorted(applied - {os.path.relpath(m[1], java)[:-5].replace(os.sep, ".") for m in ours})
    print(f"listed in a config but not parsed: {absent}")
    theirs, their_classes = {}, set()   # target class -> [(label, methods)]
    for root in args.others:
        label = os.path.basename(os.path.normpath(root))
        mixins, classes = scan(root)
        if not mixins:
            raise SystemExit(f"{root}: no mixin sources found")
        their_classes |= classes
        for name, _, targets, methods in mixins:
            for t in targets:
                theirs.setdefault(t, []).append((f"{label}:{name}", methods))

    rows = []
    for name, path, targets, methods in ours:
        level, detail = "none", []
        for t in targets:
            outer = t.split("$")[0]
            game = outer.startswith(("net.minecraft.", "com.mojang.", "net.minecraftforge.", "java.", "it.unimi."))
            if not game and re.search(r"\.(sodium|embeddium|iris|oculus)\.", outer) and outer not in their_classes:
                level = min(level, "missing", key=LEVELS.index)
                detail.append(f"{t} not found")
            for label, other in theirs.get(t, []):
                shared = sorted((set(methods) & set(other)) - {"<init>", "<clinit>"})
                if not shared:
                    level = min(level, "class", key=LEVELS.index)
                    detail.append(f"{label} on {t.rsplit('.', 1)[-1]}")
                    continue
                hard = any("Overwrite" in methods[m] | other[m] for m in shared)
                level = min(level, "overwrite" if hard else "method", key=LEVELS.index)
                detail.append(f"{label} {t.rsplit('.', 1)[-1]}#{','.join(shared)}")
        config = os.path.relpath(path, os.path.join(ROOT, "src", "main", "java")).replace(os.sep, "/").rsplit("/", 1)[0]
        rows.append((name, config, ",".join(targets), level, "; ".join(dict.fromkeys(detail))))

    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    with open(args.out, "w", encoding="utf-8", newline="\n") as f:
        f.write("mixin\tconfig\ttargets\tlevel\tdetail\n")
        for row in sorted(rows, key=lambda r: (LEVELS.index(r[3]), r[1], r[0])):
            f.write("\t".join(row) + "\n")
    print(f"{len(rows)} mixins: " + ", ".join(f"{level} {sum(r[3] == level for r in rows)}" for level in LEVELS))
    print(f"mixins without a parsed target: {[r[0] for r in rows if not r[2]]}")
    print(args.out)


if __name__ == "__main__":
    main()
