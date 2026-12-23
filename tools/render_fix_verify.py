"""Second, independent check of tools/render_fix_report.py's output (it shares no code with it).

    python tools/render_fix_verify.py REPORT.json [--mods DIR] [--vanilla JAR]

A. Every model listed as 'turned cutout_mipped': the model JSON chain is read again, each texture a face uses is
   resolved again, and the PNG is decoded again; the set of distinct alpha values of every pixel must be inside
   {0, 255}, and the texture must not be an interpolated animation.
B. Every model listed with gained cullfaces: the four corner positions of each face are built the way
   net.minecraft.client.renderer.FaceInfo / FaceBakery do (vertex order from FaceInfo), the normal is computed from
   the corner winding, and a face counts only when all four corners lie on the block boundary plane of the face's
   direction, the winding normal points out of the block along that direction, and every corner lies inside the 16^3
   block. The number per model must equal the report's.
Prints a per-mod table and exits 1 on any mismatch.
"""
import argparse
import io
import json
import os
import sys
import zipfile
from collections import defaultdict

from PIL import Image

# FaceInfo: per face, the 4 corners as (x source, y source, z source), each 'f' = from or 't' = to
CORNERS = {
    "down": [("f", "f", "t"), ("f", "f", "f"), ("t", "f", "f"), ("t", "f", "t")],
    "up": [("f", "t", "f"), ("f", "t", "t"), ("t", "t", "t"), ("t", "t", "f")],
    "north": [("t", "t", "f"), ("t", "f", "f"), ("f", "f", "f"), ("f", "t", "f")],
    "south": [("f", "t", "t"), ("f", "f", "t"), ("t", "f", "t"), ("t", "t", "t")],
    "west": [("f", "t", "f"), ("f", "f", "f"), ("f", "f", "t"), ("f", "t", "t")],
    "east": [("t", "t", "t"), ("t", "f", "t"), ("t", "f", "f"), ("t", "t", "f")],
}
OUT = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}


def corners(face, start, end):
    pick = {"f": start, "t": end}
    return [(pick[a][0], pick[b][1], pick[c][2]) for a, b, c in CORNERS[face]]


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def qualifies(element, face, data):
    """Face qualifies for a cullface in direction `face`, decided from corner positions and winding."""
    if str(data.get("cullface", "")).lower() in OUT:
        return False
    rot = element.get("rotation")
    if rot is not None and not (isinstance(rot, dict) and set(rot) <= {"angle", "axis", "origin", "rescale"}
                                and isinstance(rot.get("angle"), (int, float)) and rot["angle"] == 0):
        return False
    start, end = element.get("from"), element.get("to")
    if not (isinstance(start, list) and isinstance(end, list) and len(start) == 3 and len(end) == 3):
        return False
    start, end = [float(v) for v in start], [float(v) for v in end]
    pts = corners(face, start, end)
    direction = OUT[face]
    axis = [i for i in range(3) if direction[i]][0]
    plane = 16.0 if direction[axis] > 0 else 0.0
    if any(p[axis] != plane for p in pts):
        return False
    if any(c < 0.0 or c > 16.0 for p in pts for c in p):
        return False
    normal = cross(sub(pts[1], pts[0]), sub(pts[2], pts[1]))
    if all(abs(n) < 1e-9 for n in normal):          # zero area: nothing to see, nothing to cull
        return False
    return all((n > 0) == (d > 0) and (n == 0) == (d == 0) for n, d in zip(normal, direction)) and \
        start[0] <= end[0] and start[1] <= end[1] and start[2] <= end[2]


class Jars:
    def __init__(self, mods, vanilla):
        self.files = {}
        paths = sorted(os.path.join(mods, n) for n in os.listdir(mods) if n.endswith(".jar"))
        if os.path.exists(vanilla):
            paths.append(vanilla)
        for path in paths:
            with zipfile.ZipFile(path) as zf:
                for name in zf.namelist():
                    if name.startswith("assets/") and name not in self.files:
                        self.files[name] = path
        self.open = {}

    def get(self, name):
        path = self.files.get(name)
        if path is None:
            return None
        if path not in self.open:
            self.open[path] = zipfile.ZipFile(path)
        return self.open[path].read(name)

    def json(self, name):
        raw = self.get(name)
        try:
            return None if raw is None else json.loads(raw.decode("utf-8-sig"))
        except ValueError:
            return None


def loc(ref, kind, ext):
    ns, _, path = ref.rpartition(":")
    return f"assets/{ns or 'minecraft'}/{kind}/{path}{ext}"


def check_translucent(jars, entries):
    failures, per_mod, textures = [], defaultdict(lambda: [0, set()]), 0
    for entry in entries:
        ref = entry["model"]
        chain, cur = [], ref
        for _ in range(32):
            data = jars.json(loc(cur, "models", ".json"))
            if not isinstance(data, dict):
                break
            chain.append(data)
            if not isinstance(data.get("parent"), str):
                break
            cur = data["parent"]
        hint = next((m["render_type"] for m in chain if isinstance(m.get("render_type"), str)), None)
        if hint is None or hint.split(":")[-1] != "translucent":
            failures.append((ref, "no translucent render_type in the chain"))
            continue
        table = {}
        for m in reversed(chain):
            table.update(m.get("textures", {}) if isinstance(m.get("textures"), dict) else {})
        elements = next((m["elements"] for m in chain if m.get("elements")), [])
        names = {f["texture"] for e in elements for f in e.get("faces", {}).values() if isinstance(f, dict) and "texture" in f}
        if not names:
            failures.append((ref, "no face textures"))
            continue
        ok = True
        for name in names:
            seen = 0
            while name.startswith("#") and seen < 32:
                name, seen = table.get(name[1:], "?"), seen + 1
            if name.startswith("#") or name == "?":
                failures.append((ref, "unresolved texture reference"))
                ok = False
                continue
            png = loc(name, "textures", ".png")
            raw = jars.get(png)
            if raw is None:
                failures.append((ref, f"texture missing: {png}"))
                ok = False
                continue
            meta = jars.json(png + ".mcmeta")
            if isinstance(meta, dict) and isinstance(meta.get("animation"), dict) and meta["animation"].get("interpolate") is True:
                failures.append((ref, f"interpolated animation: {png}"))
                ok = False
            alphas = set(Image.open(io.BytesIO(raw)).convert("RGBA").getchannel("A").tobytes())
            textures += 1
            per_mod[ref.split(":")[0]][1].add(png)
            if not alphas <= {0, 255}:
                failures.append((ref, f"{png} has alpha values {sorted(alphas - {0, 255})[:5]}"))
                ok = False
        if ok:
            per_mod[ref.split(":")[0]][0] += 1
    return failures, per_mod, textures


def check_cullface(jars, models):
    failures, per_mod = [], defaultdict(lambda: [0, 0])
    for ref, expected in models.items():
        chain, cur = [], ref
        for _ in range(32):
            data = jars.json(loc(cur, "models", ".json"))
            if not isinstance(data, dict):
                break
            chain.append(data)
            if not isinstance(data.get("parent"), str):
                break
            cur = data["parent"]
        elements = next((m["elements"] for m in chain if m.get("elements")), [])
        got = sum(qualifies(e, face, data) for e in elements for face, data in e.get("faces", {}).items()
                  if face in OUT and isinstance(data, dict))
        if got != expected:
            failures.append((ref, f"report says {expected} faces, corner check says {got}"))
        per_mod[ref.split(":")[0]][0] += 1
        per_mod[ref.split(":")[0]][1] += got
    return failures, per_mod


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("report")
    ap.add_argument("--mods", default=r"C:\Users\user\AppData\Roaming\.minecraft\versions\JustEnoughMods 2\mods")
    ap.add_argument("--vanilla", default=r"C:\Users\user\AppData\Roaming\.minecraft\versions\JustEnoughMods 2\JustEnoughMods 2.jar")
    args = ap.parse_args()
    report = json.load(open(args.report, encoding="utf-8"))
    jars = Jars(args.mods, args.vanilla)

    # the corner formulation must reproduce vanilla's own winding on a full cube (guards the table above)
    for face in OUT:
        pts = corners(face, (0.0, 0.0, 0.0), (16.0, 16.0, 16.0))
        normal = cross(sub(pts[1], pts[0]), sub(pts[2], pts[1]))
        assert all((n > 0) == (d > 0) and (n < 0) == (d < 0) for n, d in zip(normal, OUT[face])), face

    bad_a, a_mods, pngs = check_translucent(jars, report["translucent_to_cutout"])
    print("A. translucent models turned cutout_mipped, alpha re-derived from the PNG pixels")
    print(f"   {'mod':28}{'models verified':>16}{'distinct PNGs':>15}")
    for mod, (count, tex) in sorted(a_mods.items()):
        print(f"   {mod[:28]:28}{count:>16}{len(tex):>15}")
    print(f"   listed {len(report['translucent_to_cutout'])}, PNG decodes {pngs}, failures {len(bad_a)}")
    for ref, why in bad_a[:30]:
        print("   FAIL", ref, why)

    bad_b, b_mods = check_cullface(jars, report["cullface_models"])
    print("B. cullface: faces re-derived from corner positions and winding")
    print(f"   {'mod':28}{'models':>10}{'faces':>10}")
    for mod, (models, faces) in sorted(b_mods.items(), key=lambda kv: -kv[1][1]):
        print(f"   {mod[:28]:28}{models:>10}{faces:>10}")
    print(f"   models {len(report['cullface_models'])}, faces {sum(v[1] for v in b_mods.values())}, mismatches {len(bad_b)}")
    for ref, why in bad_b[:30]:
        print("   FAIL", ref, why)
    return 1 if bad_a or bad_b else 0


if __name__ == "__main__":
    sys.exit(main())
