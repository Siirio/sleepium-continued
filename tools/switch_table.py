"""Writes docs/switches.md: every switch with keep / off / check / later and the reason.

    python -I tools/clash_scan.py <embium source> <emberlens source>
    python -I tools/switch_table.py --log docs/evidence/2026-12-07-giveway-embeddium-c2me.txt

--log takes a game log with Sleepium (.log or .log.gz) or the saved give-way lines of one.

Evidence, strongest first: the lines of a real game log, the static overlap scan (build/clash.tsv), the switch's own
description. The hand-made groups below are decisions of this project; change them here, not in the generated file.
"""
import argparse
import gzip
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# (decision, reason, switch name pattern): the first match wins
GROUPS = [
    ("off", "Own GPU terrain. Embium draws the terrain", r"lab\.voxel\."),
    ("off", "Works on the vanilla terrain drawing or meshing that Embium replaces",
     r"(ChunkMultiDraw|ChunkSection|ChunkUpload|UploadBind|LazyChunkBuffer|SectionLists|SectionLayerMask|FrustumRegion"
     r"|BlockMesh|ShaderLight|LightRecipe|VertexSortRadix|lab\.chunkmd|lab\.tintBlend|lab\.viewAreaStrips)"),
    ("keep", "Measurement tool, changes nothing", r"(LightScout|LightTiming|FrameProfile|DrawStats|ClientTickProfile)"),
    ("later", "Moves drawing to another thread. Not on by default. Needs its own test next to Embium",
     r"(FrameThread|TickAsync|lab\.decoupled|lab\.frameThread)"),
    ("keep", "Draws entities on worker threads. On next to Embium: the workers write through their own recorders",
     r"(ParallelEntitiesMixin|ParallelReload|RenderCallJournal|TextureIdWorker|TextureRegisterWorker|SkullSetShare"
     r"|ItemRendererSetBewlr|GeoParallel|GeoModelWorker|GeoTextureDims|MolangActor|MolangVariable|KeyframeJournal|lab\.prender)"),
    ("own", "Own drawing of entities, items or particles. On; stands aside while a shader pack is on",
     r"(PartBatch|PartDraw|PartType|PartFrame|ItemGpu|QuadGpu|ParticleGpu|ParticleLightMemo|EntityBatch|RenderCache"
     r"|GeoParts|GeoCubes|ChunkShaderPatch|HoldEntityBuffering|lab\.partbatch)"),
]


def read_switches():
    """{switch: (group, default on, description, parents)}; options.tsv first, then defaults.txt extras."""
    out = {}
    with open(os.path.join(ROOT, "src/main/resources/assets/sleepium/options.tsv"), encoding="utf-8") as f:
        for line in f:
            if line.strip():
                key, group, default, text, parents = (line.rstrip("\r\n").split("\t") + [""] * 5)[:5]
                out[key] = (group, default == "true", text, [p for p in parents.split(",") if p])
    with open(os.path.join(ROOT, "defaults.txt"), encoding="utf-8") as f:
        for line in f:
            m = re.match(r"-D([\w.]+)=(\S+)", line.strip())
            if m and m.group(1) not in out:
                out[m.group(1)] = ("other", m.group(2) != "false", "", [])
    return out


def read_gates():
    """{mixin simple name pattern: flags} as OptMixinPlugin.sleep$decide renames them."""
    with open(os.path.join(ROOT, "src/main/java/dev/lull/opt/OptMixinPlugin.java"), encoding="utf-8") as f:
        body = f.read().split("private boolean sleep$decide", 1)[1]
    body = re.sub(r"//[^\n]*", "", body)
    gates = []
    for cond, expr in re.findall(r"if \((simple\.[^\n]*?)\)\s*(?:\{)?\s*on \|?= ([^;]+);", body):
        names = [("^" + re.escape(n) + ("$" if kind == "equals" else ""))
                 for kind, n in re.findall(r'simple\.(equals|startsWith)\("(\w+)"\)', cond)]
        flags = [x for x in re.findall(r'getBoolean\("([\w.]+)"\)', expr) if x != "lab.opt.all"]
        flags += ["lab.merged." + x for x in re.findall(r'sleep\$merged\("(\w+)"', expr)]
        if names and flags:
            gates.append(("|".join(names), flags))
    return gates


def flags_of(mixin, gates):
    for pattern, flags in gates:
        if re.search(pattern, mixin):
            return flags
    return [f"lab.opt.{mixin}"]


def read_log(path):
    """{mixin: why it was not applied}"""
    if not path:
        return {}
    opener = gzip.open if path.endswith(".gz") else open
    out = {}
    with opener(path, "rt", encoding="utf-8", errors="replace") as f:
        for line in f:
            m = re.search(r"\[sleep/opt\] (\w+) not applied: (.*)", line)
            if m:
                out.setdefault(m.group(1), m.group(2).strip())
    return out


def why_off(line):
    """A game log's give-way line as: next to <mods> (<class#method>)."""
    tail = line.partition(" - by ")[2]
    mods = list(dict.fromkeys(re.findall(r"(?:^|\), |, )([a-z][a-z0-9_]+)", tail)))
    at = re.search(r"([\w/.$]+#\w+)", line)
    where = at.group(1).replace("/", ".").rsplit(".", 1)[-1] if at else ""
    return f"next to {', '.join(mods) or 'another mod'}" + (f" ({where})" if where else "")


def not_compiled():
    """Class names of the single sources that port-pending.txt leaves out of this build (folder rules are skipped)."""
    with open(os.path.join(ROOT, "port-pending.txt"), encoding="utf-8") as f:
        return {os.path.basename(s.strip()).removesuffix(".java") for s in f
                if s.strip().endswith(".java") and "*" not in s and not s.startswith("#")}


def java_text():
    parts = []
    for folder, _, files in os.walk(os.path.join(ROOT, "src/main/java")):
        for n in files:
            if n.endswith(".java"):
                with open(os.path.join(folder, n), encoding="utf-8", errors="replace") as f:
                    parts.append(f.read())
    return chr(10).join(parts)


def short(text, size=170):
    text = text.replace("|", "/")
    return text if len(text) <= size else text[:size].rsplit(" ", 1)[0] + " ..."


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--log")
    args = ap.parse_args()

    switches, gates, log = read_switches(), read_gates(), read_log(args.log)
    with open(os.path.join(ROOT, "build/clash.tsv"), encoding="utf-8") as f:
        next(f)
        clash = {r[0]: r for r in (line.rstrip("\n").split("\t") for line in f)}
    members = {}
    for mixin in clash:
        for flag in flags_of(mixin, gates):
            members.setdefault(flag, []).append(mixin)

    pending, source = not_compiled(), java_text()
    children = {}
    for key, value in switches.items():
        for parent in value[3]:
            children.setdefault(parent, []).append(key.removeprefix("lab.opt."))
    rows = []
    for key, (group, default, _, parents) in switches.items():
        name = key.removeprefix("lab.opt.")
        mine = members.get(key) or ([name] if name in clash else [])
        mine = mine or [m for m in children.get(key, []) if m in clash]
        gave = [m for m in mine if m in log]
        hard = [m for m in mine if m in clash and clash[m][3] == "overwrite"]
        shared = [m for m in mine if m in clash and clash[m][3] == "method"]
        names = [name] + [p.removeprefix("lab.opt.") for p in parents]
        hit = next((g for n in names for g in GROUPS if re.search(g[2], n)), None)
        if hit:
            decision, reason = hit[0], hit[1]
            evidence = "game log: gave way" if gave else "scan: replaced method" if hard else "description"
        else:
            if gave:
                decision = "off" if len(gave) == len(mine) else "check"
                lead = "Switches itself off" if decision == "off" else f"{len(gave)} of its {len(mine)} parts switch off"
                reason = f"{lead} {why_off(log[gave[0]])}"
                evidence = "game log"
            elif hard:
                decision, reason, evidence = "off", f"Same method replaced: {clash[hard[0]][4]}", "scan"
            elif shared:
                decision, reason, evidence = "check", f"Changes the same method: {clash[shared[0]][4]}", "scan"
            elif mine:
                decision, reason, evidence = "keep", "No method shared with Embium or Emberlens", "scan"
            elif parents:
                decision, reason, evidence = "follows", "Setting of " + ", ".join(p.removeprefix("lab.opt.") for p in parents), "list"
            elif name in pending or not re.search(r'"(?:lab\.opt\.)?' + re.escape(name) + '"', source):
                decision, reason, evidence = "absent", "No code of the 1.20.1 build reads this name", "source"
            else:
                decision, reason, evidence = "check", "A setting without its own mixin, so the scan says nothing", "source"
        rows.append((decision, group, name, "on" if default else "off", short(reason), evidence))

    order = ["off", "own", "later", "check", "keep", "follows", "absent"]
    rows.sort(key=lambda r: (order.index(r[0]), r[1], r[2]))
    counts = {d: sum(r[0] == d for r in rows) for d in order}
    shader = sum(r[1] == "dev/lull/shadermixin" for r in clash.values())
    lines = [
        "# Switches of Sleepium Continued",
        "",
        "Generated by `tools/switch_table.py`. Do not edit by hand.",
        "",
        "**This is a first sort from static evidence and one game log. No row is proven in game with Embium and "
        "Emberlens.**",
        "",
        "Limits of the evidence:",
        "",
        "- The scan compares sources: Sleepium 1.4.20 against the Embium (../embium/src) and local Emberlens checkouts",
        f"- Game log used: {os.path.basename(args.log) if args.log else 'none'}. It shows only what the mods of that "
        "session did. A row that gave way to ModernFix can change once ModernFix is merged",
        "- The saved log of 2026-12-07 is from Sleepium 1.4.16 with Embeddium 0.3.31 and C2ME, not Embium",
        "- Conflicts with Distant Horizons and Turbo for Distant Horizons are **not checked**",
        "- Evidence `description` means the decision rests on Sleepium's own description of the switch, not on its code",
        "- The frame thread (`lab.opt.FrameThreadMixin`) is not a row: it is off in `defaults.txt`. It belongs to the "
        "later plan",
        "",
        "| Decision | Rows | Meaning |",
        "|---|---|---|",
        f"| off | {counts['off']} | Switched off: competes with or cannot run next to the new renderer |",
        f"| own | {counts['own']} | Sleepium's own drawing, without a shader pack |",
        f"| later | {counts['later']} | Later plan: works in a basically different way or needs its own test |",
        f"| check | {counts['check']} | Touches shared code or has no evidence: read the code before a decision |",
        f"| keep | {counts['keep']} | No shared method found |",
        f"| follows | {counts['follows']} | A setting of another switch |",
        f"| absent | {counts['absent']} | Listed by Sleepium but not in this build |",
        "",
        f"Not switches: the {shader} mixins of Sleepium's own shaderpack loader. Their plugin applies none of them when "
        "a mod with the id `oculus` or `iris` is present, and Emberlens has the id `oculus`.",
        "",
        "| Decision | Switch | Group | Default | Reason | Evidence |",
        "|---|---|---|---|---|---|",
    ]
    lines += [f"| {d} | `{n}` | {g} | {v} | {why} | {ev} |" for d, g, n, v, why, ev in rows]
    # the switches of the hand-made groups start off next to Embium (dev.lull.optsupport.RendererRules)
    keys = {key.removeprefix("lab.opt."): key for key in switches}
    off = sorted(keys[r[2]] for r in rows if r[0] not in ("keep", "own") and any(re.search(g[2], r[2]) for g in GROUPS))
    os.makedirs(os.path.join(ROOT, "src/main/resources/sleepium"), exist_ok=True)
    with open(os.path.join(ROOT, "src/main/resources/sleepium/renderer-off.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Generated by tools/switch_table.py: switches that start off next to Embium\n" + "\n".join(off) + "\n")
    print(f"renderer-off: {len(off)}")
    # the first two groups work on drawing Embium replaces: not offered in the settings screen
    gone = sorted(keys[r[2]] for r in rows if r[2] in keys and any(re.search(g[2], r[2]) for g in GROUPS[:2]))
    with open(os.path.join(ROOT, "src/main/resources/sleepium/renderer-replaced.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Generated by tools/switch_table.py: switches whose work Embium replaces\n" + "\n".join(gone) + "\n")
    print(f"renderer-replaced: {len(gone)}")

    out = os.path.join(ROOT, "docs/switches.md")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(f"{len(rows)} switches: " + ", ".join(f"{k} {v}" for k, v in counts.items()))
    print(f"gate rules parsed: {len(gates)}, log lines used: {len(log)}")


if __name__ == "__main__":
    main()
