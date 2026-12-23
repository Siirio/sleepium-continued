"""What the two load-time render fixes (dev.lull.merged.renderfix) would change on the real mod jars. Offline, no game.

    python tools/render_fix_report.py [--mods DIR] [--vanilla JAR] [--only modid,modid] [--json OUT]

A. translucent -> cutout_mipped: a model whose effective render_type is translucent and whose every face texture has
   only alpha 0 or 255 in every pixel of the PNG (every animation frame is in the PNG strip) and is not an
   interpolated animation.
B. cullface: a face with no cullface (in a model that is not translucent, or that A turns cutout) that lies exactly on the block boundary plane it points out of, on an element that
   is not rotated, has an area, and whose extent along the other two axes stays inside the block, in a model without
   custom loader or root transform. Such a face is invisible next to a full opaque neighbour, and the game then skips it.

The rules are the same as in RenderFixRules.java / the two mixins; tools/render_fix_verify.py re-checks the output
(alpha from the PNGs again, face plane and winding from the corner positions).
Models counted: the ones the blockstates of a mod reference (blocks), parents followed across all jars and the
vanilla client jar. Resource packs in the instance are not read.
"""
import argparse
import io
import json
import os
import struct
import sys
import zipfile
from collections import Counter, defaultdict

from PIL import Image

DEFAULT_MODS = r"C:\Users\user\AppData\Roaming\.minecraft\versions\JustEnoughMods 2\mods"
DEFAULT_VANILLA = r"C:\Users\user\AppData\Roaming\.minecraft\versions\JustEnoughMods 2\JustEnoughMods 2.jar"

# face -> (axis index, corner that carries the plane, plane value, the two tangent axes)
FACES = {
    "down": (1, "from", 0.0, (0, 2)),
    "up": (1, "to", 16.0, (0, 2)),
    "north": (2, "from", 0.0, (0, 1)),
    "south": (2, "to", 16.0, (0, 1)),
    "west": (0, "from", 0.0, (1, 2)),
    "east": (0, "to", 16.0, (1, 2)),
}


class Resources:
    """All jars as one resource index; first mod jar (by file name) wins, the vanilla jar is last."""

    def __init__(self, mods_dir, vanilla):
        self.owner = {}
        self.zips = {}
        jars = sorted(os.path.join(mods_dir, n) for n in os.listdir(mods_dir) if n.endswith(".jar"))
        if vanilla and os.path.exists(vanilla):
            jars.append(vanilla)
        for jar in jars:
            try:
                zf = zipfile.ZipFile(jar)
            except zipfile.BadZipFile:
                continue
            self.zips[jar] = zf
            for name in zf.namelist():
                if name.startswith("assets/") and name not in self.owner:
                    self.owner[name] = jar
        self.jars = jars
        self.json_cache = {}
        self.alpha_cache = {}

    def has(self, name):
        return name in self.owner

    def read(self, name):
        return self.zips[self.owner[name]].read(name)

    def json(self, name):
        if name not in self.json_cache:
            data = None
            if name in self.owner:
                try:
                    data = json.loads(self.read(name).decode("utf-8-sig"))
                except ValueError:
                    data = None
            self.json_cache[name] = data
        return self.json_cache[name]

    def alpha(self, png):
        """'binary' (only 0 and 255), 'blended' (something in between), 'interpolated', 'missing' or 'unreadable'."""
        if png not in self.alpha_cache:
            self.alpha_cache[png] = self._alpha(png)
        return self.alpha_cache[png]

    def _alpha(self, png):
        if not self.has(png):
            return "missing"
        meta = self.json(png + ".mcmeta")
        if isinstance(meta, dict) and isinstance(meta.get("animation"), dict) and meta["animation"].get("interpolate") is True:
            return "interpolated"
        try:
            image = Image.open(io.BytesIO(self.read(png)))
            histogram = image.convert("RGBA").getchannel("A").histogram()
        except Exception:
            return "unreadable"
        return "blended" if sum(histogram[1:255]) else "binary"


def split(ref, default="minecraft"):
    namespace, sep, path = ref.rpartition(":")
    return (namespace if sep else default), path


def model_file(ref):
    namespace, path = split(ref)
    return f"assets/{namespace}/models/{path}.json"


def texture_file(ref):
    namespace, path = split(ref)
    return f"assets/{namespace}/textures/{path}.png"


def chain(res, ref):
    """The model and its parents, child first (each as parsed JSON). Stops at a missing parent."""
    out = []
    for _ in range(32):
        data = res.json(model_file(ref))
        if not isinstance(data, dict):
            break
        out.append(data)
        if not isinstance(data.get("parent"), str):
            break
        ref = data["parent"]
    return out


def model_refs(node):
    if isinstance(node, dict):
        if isinstance(node.get("model"), str):
            yield node["model"]
        for child in node.values():
            yield from model_refs(child)
    elif isinstance(node, list):
        for child in node:
            yield from model_refs(child)


def effective_elements(models):
    for m in models:
        if isinstance(m.get("elements"), list) and m["elements"]:
            return m["elements"]
    return []


def float32(value):
    """The game reads JSON numbers as 32-bit floats."""
    return struct.unpack("f", struct.pack("f", float(value)))[0]


def number3(value):
    if isinstance(value, list) and len(value) == 3 and all(isinstance(v, (int, float)) and not isinstance(v, bool) for v in value):
        return [float32(v) for v in value]
    return None


def unrotated(rotation):
    """A vanilla element rotation of angle 0 (anything else, including another mod's own rotation format, counts as rotated)."""
    return (isinstance(rotation, dict) and set(rotation) <= {"angle", "axis", "origin", "rescale"}
            and isinstance(rotation.get("angle"), (int, float)) and rotation["angle"] == 0)


def cullface_of(face):
    name = face.get("cullface", "")
    return name.lower() if isinstance(name, str) and name.lower() in FACES else None


def classify_face(element, face_name, face):
    """None when the face qualifies for a cullface, else the reason (a short word)."""
    if face_name not in FACES or not isinstance(face, dict):
        return "odd"
    if cullface_of(face) is not None:
        return "has cullface"
    rotation = element.get("rotation")
    if rotation is not None and not unrotated(rotation):
        return "rotated element"
    start, end = number3(element.get("from")), number3(element.get("to"))
    if start is None or end is None:
        return "odd"
    if any(start[a] > end[a] for a in range(3)):
        return "inverted extent"
    axis, corner, plane, tangents = FACES[face_name]
    if (start if corner == "from" else end)[axis] != plane:
        return "not on boundary plane"
    if any(start[t] < 0.0 or end[t] > 16.0 for t in tangents):
        return "sticks out of the block"
    if any(start[t] == end[t] for t in tangents):
        return "no area"
    return None


def face_textures(models, elements):
    """Texture references used by faces, resolved to a location (None where it cannot be resolved)."""
    table = {}
    for m in reversed(models):
        if isinstance(m.get("textures"), dict):
            table.update(m["textures"])
    result = set()
    for element in elements:
        for face in (element.get("faces") or {}).values():
            if not isinstance(face, dict) or not isinstance(face.get("texture"), str):
                continue
            ref, seen = face["texture"], set()
            while isinstance(ref, str) and ref.startswith("#"):
                if ref in seen or ref[1:] not in table:
                    ref = None
                    break
                seen.add(ref)
                ref = table[ref[1:]]
            result.add(ref if isinstance(ref, str) else None)
    return result


def render_hint(models):
    for m in models:
        hint = m.get("render_type")
        if isinstance(hint, str):
            return hint.split(":")[-1]
    return None


def analyse(res, only):
    stats = defaultdict(Counter)
    changed_translucent = []
    cull_models = {}
    cull_all = {}
    checked_textures = defaultdict(set)

    # models of every mod: those the blockstates reference (B), and all translucent ones (A)
    referenced = defaultdict(set)
    for name in res.owner:
        if "/blockstates/" in name and name.endswith(".json") and not name.startswith("assets/minecraft/"):
            namespace = name.split("/")[1]
            for ref in model_refs(res.json(name)):
                referenced[namespace].add(ref if ":" in ref else "minecraft:" + ref)
    models_by_ns = defaultdict(set)
    for name in res.owner:
        parts = name.split("/")
        if len(parts) > 3 and parts[2] == "models" and name.endswith(".json") and parts[1] != "minecraft":
            models_by_ns[parts[1]].add(f"{parts[1]}:" + "/".join(parts[3:])[:-5])

    for namespace in sorted(set(referenced) | set(models_by_ns)):
        if only and namespace not in only:
            continue
        s = stats[namespace]
        # ---- A: translucent models of this namespace (first: B leaves translucent models alone unless A converts them)
        converted = set()
        for ref in sorted(models_by_ns.get(namespace, ())):
            models = chain(res, ref)
            if not models or render_hint(models) != "translucent":
                continue
            if any("loader" in m for m in models):
                s["translucent: custom loader (skipped)"] += 1
                continue
            elements = effective_elements(models)
            textures = face_textures(models, elements)
            if not elements or not textures:
                s["translucent: abstract/no faces (not baked alone)"] += 1
                continue
            s["translucent models"] += 1
            verdicts = set()
            used = []
            for ref_tex in textures:
                if ref_tex is None:
                    verdicts.add("unresolved")
                    continue
                png = texture_file(ref_tex)
                verdicts.add(res.alpha(png))
                checked_textures[namespace].add(png)
                used.append(png)
            bad = verdicts - {"binary"}
            if not bad:
                s["models turned cutout_mipped (A)"] += 1
                changed_translucent.append({"model": ref, "textures": sorted(used)})
                converted.add(ref)
            else:
                s["translucent kept: " + "/".join(sorted(bad))] += 1
        # ---- B: cullface on referenced block models of this namespace
        for ref in sorted(referenced.get(namespace, ())):
            if split(ref)[0] != namespace:
                continue
            models = chain(res, ref)
            if not models:
                s["models: missing"] += 1
                continue
            s["models"] += 1
            if any("loader" in m for m in models):
                s["models: custom loader (skipped)"] += 1
                continue
            elements = effective_elements(models)
            if not elements:
                s["models: no own elements (skipped)"] += 1
                continue
            if any("transform" in m for m in models):
                s["models: root transform (skipped)"] += 1
                continue
            if render_hint(models) == "translucent" and ref not in converted:
                s["models: translucent (skipped)"] += 1
                cull_all[ref] = 0
                continue
            added = 0
            cull_all[ref] = 0
            for element in elements:
                for face_name, face in (element.get("faces") or {}).items():
                    s["faces"] += 1
                    why = classify_face(element, face_name, face)
                    if why is None:
                        added += 1
                    else:
                        s["faces kept: " + why] += 1
            cull_all[ref] = added
            if added:
                s["models changed (B)"] += 1
                s["faces gaining cullface"] += added
                cull_models[ref] = added
        s["textures checked"] = len(checked_textures[namespace])
    return stats, changed_translucent, cull_models, cull_all


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mods", default=DEFAULT_MODS)
    ap.add_argument("--vanilla", default=DEFAULT_VANILLA)
    ap.add_argument("--only", default="")
    ap.add_argument("--json", default="")
    args = ap.parse_args()
    only = {x for x in args.only.split(",") if x}
    res = Resources(args.mods, args.vanilla)
    stats, changed, cull_models, cull_all = analyse(res, only)

    columns = ["models", "models changed (B)", "faces", "faces gaining cullface", "translucent models",
               "models turned cutout_mipped (A)", "textures checked"]
    print(f"jars indexed: {len(res.jars)} ({os.path.basename(args.vanilla)} included for vanilla parents)")
    print(f"{'mod namespace':32}" + "".join(f"{c.split(' (')[0][:14]:>15}" for c in columns))
    total = Counter()
    for namespace in sorted(stats):
        s = stats[namespace]
        if not any(s[c] for c in columns[1:]) and not s["models"]:
            continue
        if not (s["faces gaining cullface"] or s["models turned cutout_mipped (A)"] or s["translucent models"]):
            continue
        print(f"{namespace[:32]:32}" + "".join(f"{s[c]:>15}" for c in columns))
        total.update({k: v for k, v in s.items()})
    print(f"{'TOTAL (mods with a change or a translucent model)':32}")
    print(f"{'':32}" + "".join(f"{total[c]:>15}" for c in columns))
    print()
    kept = Counter()
    for s in stats.values():
        for key, value in s.items():
            if key.startswith(("faces kept", "models:", "translucent kept", "translucent:")):
                kept[key] += value
    print("not changed, by reason (all mods):")
    for key, value in sorted(kept.items()):
        print(f"  {key:56} {value}")
    all_models = sum(s["models"] for s in stats.values())
    all_faces = sum(s["faces"] for s in stats.values())
    print(f"\nall mods: {all_models} blockstate-referenced models, {all_faces} faces read")
    if args.json:
        with open(args.json, "w", encoding="utf-8") as out:
            json.dump({"translucent_to_cutout": changed, "cullface_models": cull_models, "cullface_all": cull_all}, out, indent=1)
        print(f"wrote {args.json}")


if __name__ == "__main__":
    sys.exit(main())
