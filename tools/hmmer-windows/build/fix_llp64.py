#!/usr/bin/env python3
"""Fix HMMER 3.4's LP64-assumption in the 16-byte alignment idiom.

Idiom:  p = (T *) (((unsigned long int) mem + 15) & (~0xf));
On LP64 (Linux/macOS) unsigned long is 64-bit -> fine.
On LLP64 (Windows x64)  unsigned long is 32-bit -> the heap pointer is
silently truncated to 32 bits. With ASLR enabled the heap lives above 4 GB,
so every subsequent SIMD store hits a wild address -> 0xC0000005 (EXIT 139).

Replace the cast with uintptr_t, which is exactly 64-bit wide on LLP64 and
identical to unsigned long on LP64, so behaviour on Linux/macOS is unchanged
bit-for-bit.
"""
import io, os, re, sys

ROOT = sys.argv[1]
IDIOM = re.compile(r'\(unsigned long int\)')

changed = []
for dirpath, dirnames, filenames in os.walk(ROOT):
    if '/build' in dirpath or dirpath.endswith('/easel'):
        pass
    for fn in filenames:
        if not fn.endswith(('.c', '.h')):
            continue
        path = os.path.join(dirpath, fn)
        try:
            src = io.open(path, encoding='utf-8', errors='surrogateescape').read()
        except OSError:
            continue
        lines = src.splitlines(True)
        out = []
        hit = 0
        for ln in lines:
            # only touch alignment casts: same line must contain the 16-byte mask
            if IDIOM.search(ln) and ('(~0xf)' in ln or '~0xf' in ln):
                new = IDIOM.sub('(uintptr_t)', ln)
                if new != ln:
                    hit += 1
                    ln = new
            out.append(ln)
        if hit:
            io.open(path, 'w', encoding='utf-8', errors='surrogateescape', newline='').write(''.join(out))
            changed.append((os.path.relpath(path, ROOT), hit))

for p, n in changed:
    print(f"patched {n:2d}  {p}")
print(f"total files: {len(changed)}, total sites: {sum(n for _, n in changed)}")
