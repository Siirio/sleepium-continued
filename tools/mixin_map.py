"""Lists the mixins of a mods folder (jar-in-jar included) that change given classes, from their bytecode.

    python -I tools/mixin_map.py <mods folder> <class simple name> [...]

One line per mixin method: class | method= | annotation | at | priority | mixin | jar. Reads class files only: it runs
nothing and knows nothing of config plugins, so a listed mixin may be switched off at run time. Names are as written
(a reobfuscated @Overwrite shows its SRG name).
"""
import io
import os
import struct
import sys
import zipfile

MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;"


def parse(data):
    """(class name, class annotations, [(method name, desc, annotations)])"""
    s = io.BytesIO(data)

    def u(n):
        return int.from_bytes(s.read(n), "big")

    s.read(8)
    count, pool, i = u(2), {}, 1
    while i < count:
        tag = u(1)
        if tag == 1:
            pool[i] = s.read(u(2)).decode("utf-8", "replace")
        elif tag in (3, 4):
            pool[i] = struct.unpack(">i", s.read(4))[0]
        elif tag in (5, 6):
            s.read(8)
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            pool[i] = ("ref", u(2))
        elif tag == 15:
            s.read(3)
        else:
            s.read(4)
        i += 1

    def element():
        tag = chr(u(1))
        if tag in "BCDFIJSZs":
            return pool.get(u(2))
        if tag == "e":
            u(2)
            return pool[u(2)]
        if tag == "c":
            return pool[u(2)]
        if tag == "@":
            return annotation()
        if tag == "[":
            return [element() for _ in range(u(2))]
        raise ValueError(tag)

    def annotation():
        kind = pool[u(2)]
        values = {}
        for _ in range(u(2)):
            key = pool[u(2)]
            values[key] = element()
        return (kind, values)

    def attributes():
        found = []
        for _ in range(u(2)):
            name, length = pool[u(2)], u(4)
            end = s.tell() + length
            if name in ("RuntimeVisibleAnnotations", "RuntimeInvisibleAnnotations"):
                found += [annotation() for _ in range(u(2))]
            s.seek(end)
        return found

    u(2)
    this = pool[pool[u(2)][1]]
    u(2)
    for _ in range(u(2)):
        u(2)
    for _ in range(u(2)):
        s.read(6)
        attributes()
    methods = []
    for _ in range(u(2)):
        u(2)
        name, desc = pool[u(2)], pool[u(2)]
        methods.append((name, desc, attributes()))
    return this, attributes(), methods


def mixins(folder):
    """(jar label, class name, targets, priority, methods) of every @Mixin class"""
    def walk(zf, label):
        for n in zf.namelist():
            if n.endswith(".jar"):
                try:
                    yield from walk(zipfile.ZipFile(io.BytesIO(zf.read(n))), label + "!" + os.path.basename(n))
                except zipfile.BadZipFile:
                    pass
            elif n.endswith(".class"):
                data = zf.read(n)
                if b"org/spongepowered/asm/mixin/Mixin;" not in data:
                    continue
                try:
                    name, annotations, methods = parse(data)
                except Exception as e:  # a class this small parser cannot read is named, not skipped silently
                    print("unread:", label, n, e, file=sys.stderr)
                    continue
                for kind, values in annotations:
                    if kind == MIXIN:
                        targets = [v[1:-1] for v in values.get("value", [])]
                        targets += [v.replace(".", "/") for v in values.get("targets", [])]
                        yield label, name, targets, values.get("priority", 1000), methods

    for jar in sorted(os.listdir(folder)):
        if jar.endswith(".jar"):
            try:
                yield from walk(zipfile.ZipFile(os.path.join(folder, jar)), jar)
            except zipfile.BadZipFile as e:
                print("unread:", jar, e, file=sys.stderr)


def changes(methods):
    """(method= targets, annotation simple name, at description) of a mixin's methods that change code"""
    for name, _, annotations in methods:
        for kind, values in annotations:
            short = kind.rsplit("/", 1)[-1].rstrip(";")
            if short == "Overwrite":
                yield name, short, ""
            elif "method" in values:
                at = values.get("at")
                ats = at if isinstance(at, list) else [at] if at else []
                text = " ".join(f"{a[1].get('value', '')}:{a[1].get('target', '')}" for a in ats)
                for m in values["method"]:
                    yield m, short, text


def main():
    folder, wanted = sys.argv[1], set(sys.argv[2:])
    for label, name, targets, priority, methods in mixins(folder):
        for target in targets:
            simple = target.rsplit("/", 1)[-1]
            if simple not in wanted:
                continue
            for method, kind, at in changes(methods):
                print(f"{simple} | {method.split('(')[0]} | {kind} | {at[:150]} | {priority} | {name.rsplit('/', 1)[-1]} | {label[:60]}")


if __name__ == "__main__":
    main()
