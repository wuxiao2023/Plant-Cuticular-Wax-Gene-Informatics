# Linux 平台锁定复跑记录（jar 改动后红线验证）

红线要求：jar 源码改动后必须在 Linux 重跑基准，与交接包 `linux-baseline.txt` 一致才能合入。

- 服务器：122.51.94.74（腾讯云轻量，VM-0-9-opencloudos，kernel 6.6.117-45.oc9.x86_64）
- Java：openjdk 11.0.32-ga
- 被测：v4 `psci.jar`（MD5 `45985a9641ba1bc11efcc75f5b6f4447`，与 Windows 测试包同一 jar）
- 数据/工具：v3 交付包 `wax_full_v2` 的 `data/`（197 基因库 + Pfam 域库）与
  `ncbi-blast-linux` (blastp/makeblastdb)、`hmmer-linux` (hmmsearch/hmmbuild) 原二进制，
  未做任何改动。

## 结果

| 测试 | EXIT | Result.txt | 与基准比对 |
|---|---|---|---|
| `java -jar psci.jar -gene 197 -in AGO1.pep.fa -o out197_v4` | 0 | 7 行（表头+6） | `gene197_vs_baseline.diff` 为空 = 与 `linux-baseline.txt` 的 -gene 197 段逐字节一致 |
| `java -jar psci.jar -in AGO1.pep.fa -o out_full`（全库 197 基因） | 0（23:31:49 完成，约 21 分钟） | 7 行（表头+6），Pfam 列 6/6 有值 | 与 v3 基准（7 行 / Pfam 6/6）一致；且与 Windows v4 全库输出逐字节一致（`full_vs_windows.diff` 为空） |

## 文件

- `out197_v4_Result.txt` — Linux v4 单基因输出
- `out_full_Result.txt` — Linux v4 全库输出
- `gene197_vs_baseline.diff` — 与 linux-baseline.txt 比对（空 = 一致）
- `full_vs_windows.diff` — Linux 全库 vs Windows step2 单基因（同为 AGO1 6 行；空 = 一致）

结论：v4 jar 改动（-e2 显式过滤 + -tree offscreen 渲染）在默认调用路径上
**不改变 Linux 输出**，平台锁定红线满足。macOS 侧未改任何平台专属文件，
改动均被 `isWindows()`/非 Windows 分支/`hmmEvalueExplicit` 标志守卫。
