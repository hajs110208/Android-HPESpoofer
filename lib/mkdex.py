#!/usr/bin/env python3
"""Writes classes.dex for the app-inputmapping shared library (no d8 needed).

Mirrors the API that Google's Input SDK 1.1.1-beta compiles against:
com.google.android.libraries.play.hpe.{InputMappingManager,InputMappingSharedLib}
v1 behaviour: every call is accepted and ignored; version() returns 2.
"""
import struct, hashlib, zlib, sys, zipfile

P = "com/google/android/libraries/play/hpe/"
MGR, MP, RL, LIB = (f"L{P}{n};" for n in
    ("InputMappingManager", "InputMappingManager$MappingProvider",
     "InputMappingManager$RemappingListener", "InputMappingSharedLib"))
OBJ, CTX, BYTES = "Ljava/lang/Object;", "Landroid/content/Context;", "[B"

PUBLIC, STATIC, ABSTRACT, INTERFACE, CTOR = 0x1, 0x8, 0x400, 0x200, 0x10000
VERSION = 2  # SDK needs >=2 for remapping listener + setInputContext

# method: (class, name, return, params, access, kind)   kind: noop|ctor|version|abstract
M = [
    (MGR, "<init>", "V", [CTX], PUBLIC | CTOR, "ctor"),
    (MGR, "register", "V", [MP], PUBLIC, "noop"),
    (MGR, "unregister", "V", [MP], PUBLIC, "noop"),
    (MGR, "registerRemappingListener", "V", [RL], PUBLIC, "noop"),
    (MGR, "unregisterRemappingListener", "V", [RL], PUBLIC, "noop"),
    (MGR, "setInputContext", "V", [BYTES], PUBLIC, "noop"),
    (MP, "getInputMap", BYTES, [], PUBLIC | ABSTRACT, "abstract"),
    (RL, "onInputMapRemapped", "V", [BYTES], PUBLIC | ABSTRACT, "abstract"),
    (LIB, "<init>", "V", [], PUBLIC | CTOR, "ctor"),
    (LIB, "version", "I", [], PUBLIC | STATIC, "version"),
]
OBJ_INIT = (OBJ, "<init>", "V", [])
CLASSES = [  # (type, access, interfaces)
    (MP, PUBLIC | INTERFACE | ABSTRACT, []),
    (RL, PUBLIC | INTERFACE | ABSTRACT, []),
    (MGR, PUBLIC, []),
    (LIB, PUBLIC, []),
]

def uleb(n):
    out = bytearray()
    while True:
        b = n & 0x7f; n >>= 7
        if n: out.append(b | 0x80)
        else: out.append(b); return bytes(out)

def shorty(ret, params):
    f = lambda t: t if len(t) == 1 else "L"
    return f(ret) + "".join(f(p) for p in params)

def build():
    # ---- tables
    types = {OBJ, CTX, BYTES, "V", "I"} | {c for c, _, _ in CLASSES}
    protos = {(m[2], tuple(m[3])) for m in M} | {("V", ())}
    strings = set(types) | {"<init>"} | {m[1] for m in M} | {shorty(r, list(p)) for r, p in protos}
    S = sorted(strings); sidx = {s: i for i, s in enumerate(S)}
    T = sorted(types, key=lambda t: sidx[t]); tidx = {t: i for i, t in enumerate(T)}
    PR = sorted(protos, key=lambda p: (tidx[p[0]], [tidx[x] for x in p[1]]))
    pidx = {p: i for i, p in enumerate(PR)}
    allm = [(c, n, r, tuple(p)) for c, n, r, p, *_ in M] + [(OBJ_INIT[0], OBJ_INIT[1], OBJ_INIT[2], ())]
    MT = sorted(set(allm), key=lambda m: (tidx[m[0]], sidx[m[1]], pidx[(m[2], m[3])]))
    midx = {m: i for i, m in enumerate(MT)}

    # ---- layout
    hdr = 0x70
    off_str = hdr; off_type = off_str + 4 * len(S); off_proto = off_type + 4 * len(T)
    off_meth = off_proto + 12 * len(PR); off_cls = off_meth + 8 * len(MT)
    data = off_cls + 32 * len(CLASSES)
    blob = bytearray()
    def here(): return data + len(blob)
    def align(n=4):
        while (data + len(blob)) % n: blob.append(0)

    # type lists
    tl_off = {}
    for r, p in PR:
        if p and p not in tl_off:
            align(); tl_off[p] = here()
            blob += struct.pack("<I", len(p)) + b"".join(struct.pack("<H", tidx[x]) for x in p)
    tl_start = data; tl_end = here()

    # code items
    code_off = {}
    off_code0 = None
    for c, n, r, p, acc, kind in M:
        if kind == "abstract": continue
        align()
        if off_code0 is None: off_code0 = here()
        key = (c, n, r, tuple(p))
        nargs = len(p) + (0 if kind == "version" else 1)
        if kind == "ctor":
            insns = [0x1070, midx[(OBJ, "<init>", "V", ())], 0x0000, 0x000e]; regs, outs = max(nargs, 1), 1
        elif kind == "version":
            insns = [0x0012 | (VERSION << 12), 0x000f]; regs, outs = 1, 0
        else:
            insns = [0x000e]; regs, outs = nargs, 0
        code_off[key] = here()
        blob += struct.pack("<HHHHII", regs, nargs, outs, 0, 0, len(insns))
        blob += b"".join(struct.pack("<H", u) for u in insns)
    code_end = here()

    # string data
    str_off = []
    for s in S:
        str_off.append(here())
        blob += uleb(len(s)) + s.encode() + b"\0"
    str_end = here()

    # class data
    cd_off = {}
    cd_start = here()
    for c, acc, ifs in CLASSES:
        ms = [(midx[(mc, n, r, tuple(p))], a, (mc, n, r, tuple(p)), k) for mc, n, r, p, a, k in M if mc == c]
        direct = sorted([m for m in ms if m[1] & (STATIC | CTOR)])
        virt = sorted([m for m in ms if not m[1] & (STATIC | CTOR)])
        cd_off[c] = here()
        blob += uleb(0) + uleb(0) + uleb(len(direct)) + uleb(len(virt))
        for lst in (direct, virt):
            prev = 0
            for idx, a, key, kind in lst:
                blob += uleb(idx - prev) + uleb(a) + uleb(code_off.get(key, 0)); prev = idx
    cd_end = here()

    # map list
    align(); map_off = here()
    items = [(0x0000, 1, 0), (0x0001, len(S), off_str), (0x0002, len(T), off_type),
             (0x0003, len(PR), off_proto), (0x0005, len(MT), off_meth), (0x0006, len(CLASSES), off_cls)]
    if tl_off: items.append((0x1001, len(tl_off), tl_start))
    items += [(0x2001, sum(1 for m in M if m[5] != "abstract"), off_code0),
              (0x2002, len(S), str_off[0]), (0x2000, len(CLASSES), cd_start), (0x1000, 1, map_off)]
    blob += struct.pack("<I", len(items)) + b"".join(struct.pack("<HHII", t, 0, n, o) for t, n, o in items)
    size = data + len(blob)

    # ---- fixed sections
    out = bytearray(size)
    out[data:] = blob
    for i, o in enumerate(str_off): struct.pack_into("<I", out, off_str + 4 * i, o)
    for i, t in enumerate(T): struct.pack_into("<I", out, off_type + 4 * i, sidx[t])
    for i, (r, p) in enumerate(PR):
        struct.pack_into("<III", out, off_proto + 12 * i, sidx[shorty(r, list(p))], tidx[r], tl_off.get(p, 0))
    for i, (c, n, r, p) in enumerate(MT):
        struct.pack_into("<HHI", out, off_meth + 8 * i, tidx[c], pidx[(r, p)], sidx[n])
    for i, (c, acc, ifs) in enumerate(CLASSES):
        struct.pack_into("<IIIIIIII", out, off_cls + 32 * i, tidx[c], acc, tidx[OBJ], 0, 0xFFFFFFFF, 0, cd_off[c], 0)
    struct.pack_into("<8s", out, 0, b"dex\n035\0")
    struct.pack_into("<IIIIII", out, 32, size, hdr, 0x12345678, 0, 0, map_off)
    struct.pack_into("<IIIIIIIIIIII", out, 56, len(S), off_str, len(T), off_type, len(PR), off_proto,
                     0, 0, len(MT), off_meth, len(CLASSES), off_cls)
    struct.pack_into("<II", out, 104, size - data, data)
    out[12:32] = hashlib.sha1(out[32:]).digest()
    struct.pack_into("<I", out, 8, zlib.adler32(bytes(out[12:])) & 0xffffffff)
    return bytes(out)

if __name__ == "__main__":
    dex = build()
    with zipfile.ZipFile(sys.argv[1], "w", zipfile.ZIP_STORED) as z:
        zi = zipfile.ZipInfo("classes.dex", (2008, 1, 1, 0, 0, 0)); zi.external_attr = 0o644 << 16
        z.writestr(zi, dex)
    print("wrote", sys.argv[1], len(dex), "bytes")
