# Windows 版 HMMER 3.4 重建说明（v4）

产出（本目录上一级）：
- hmmsearch.exe  83,232 B   MD5 80d8abeac80bc88752dae3ba351fff17
- hmmbuild.exe   832,000 B  MD5 5941ed8a456c061fe0a6faeebdb4a4e1

## 为什么 v3 会崩（0xC0000005）

HMMER 3.4 源码中的 16 字节 SIMD 对齐惯用法：

```c
p = (T *)(((unsigned long int) mem + 15) & (~0xf));
```

在 Linux/macOS（LP64）`unsigned long` 是 64 位，而在 Windows x64（LLP64）只有
**32 位**：堆地址高于 4GB 时（开 ASLR 的现代 Windows 必然如此）指针在参与对齐
运算前就被截断，随后的 `movups` 访存落到野地址 → 0xC0000005。这也解释了
Wine（堆地址低）能"通过"而真机崩溃。

## 修复

`fix_llp64.py`：把全部对齐行（同时含 `~0xf` 的行）上的 `(unsigned long int)`
替换为 `(uintptr_t)`。x86_64 Linux/macOS 上 `uintptr_t` 就是 `unsigned long` 的
typedef，**逐位等价**，因此本补丁不影响 LP64 平台（已由 Linux 重跑基准
逐字节一致证实）。

## 重建步骤（MSYS2 UCRT64）

```bash
pacman -S mingw-w64-ucrt-x86_64-gcc make
# 1. 应用补丁:  python fix_llp64.py <hmmer-3.4 源码根>/src
# 2. 构建:      bash build_final.sh   （需把 BUILD 变量指向源码根）
```

`build_final.sh` 要点：
- `CFLAGS="-O2 -I<stub> -include wax_win_compat.h"`, `LDFLAGS="-static"`
  （stub/syslog.h + wax_win_compat.h 补齐 mingw-w64 缺失的 POSIX 接口：
  syslog/getuid/getppid/mmap/ctime_r 等，均为失败关闭式实现）
- `src/Makefile` 用 sed 剔除 hmmdmstr/hmmdwrkr/hmmwmstr/hmmpgmd/…/nhmmer
  （服务器模式与 POSIX 专用目标，Windows 交付不需要）
- 仅构建 `libeasel.a + libdivsufsort + src/impl_sse + hmmsearch + hmmbuild`，strip

## 验收

真实 Windows cmd（非 Wine/WSL）：
`hmmsearch PF02170.hmm AGO1.pep.fa` → EXIT=0，6 hits，8,824 B（见仓库
`verify-evidence/step1_engine/`）。
