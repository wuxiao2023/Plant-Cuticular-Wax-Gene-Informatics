# verify-evidence — 蜡质基因鉴定软件 v4 Windows 适配验收证据

所有测试均在**真实 Windows 的 cmd.exe** 中执行（`conhost` 经典控制台，非 PowerShell、
非 Wine、非 WSL）。每个步骤的截图包含完整命令行输出与 EXIT 码。

- 测试机：`GUJIE` / `Administrator`
- OS：Microsoft Windows `10.0.26200.9711`
- 客户报告 §6 四步，一一对应四个子目录。

---

## 被测二进制 MD5（每次测试前用 certutil 现场核对，截图内可见）

| 文件 | 大小 | MD5 |
|---|---|---|
| `tools/hmmer-windows/hmmsearch.exe` | 83,232 B | `80d8abeac80bc88752dae3ba351fff17` |
| `tools/hmmer-windows/hmmbuild.exe` | 832,000 B | `5941ed8a456c061fe0a6faeebdb4a4e1` |

对照（历史版本，均不采用）：

- 交接包候选版 `hmmsearch.exe` = `1d7d09ee4532e63eed99510395d5ffe3` — 在本机仍崩溃（EXIT=-1073741819）
- v3 崩溃版 `hmmsearch.exe` = `cc5e732996dbc49efcfc6034846cba1e` — 客户实测 EXIT=139

`psci.jar`（v4）：17,130,325 B，MD5 `45985a9641ba1bc11efcc75f5b6f4447`

---

## step1_engine — 引擎决定性测试（30 秒判定）

命令与结果：

```
hmmsearch.exe -h                                    -> EXIT=0
hmmsearch.exe PF02170.hmm AGO1.pep.fa > search_out  -> EXIT=0, hits=6, 8,824 B
hmmbuild.exe mini2.hmm mini.msa.fa                  -> EXIT=0
hmmsearch.exe mini2.hmm mini.msa.fa                 -> EXIT=0, self-hits=3
```

文件：`shot_step1_engine.png`（截图）、`step1_summary.txt`（同内容文本）、
`step1_search_out.txt`（原始 hmmsearch 输出，8,824 B）。

判定：交接文档判定标准为 `EXIT=0` + `hits=6`，**两项均满足**。
`hmmbuild` 往返自检额外证明 hmmbuild 也正常（v3 版两者都不能用）。

## step2_gene197 — 单基因全流程（java → blastp → hmmsearch → Result.txt）

```
cd /d D:\waxv4_pkg
java -jar psci.jar -gene 197 -in AGO1.pep.fa -o out197   -> EXIT=0
```

输出 `Result.txt` 为 9 列 / 6 行数据（表头 + 6 行），6 行的 Pfam Accession 列全部有值：
`PF12764, PF16486, PF08699, PF02170, PF16487, PF02171`，Shortname 全为 `AGO1`。

**与 `linux-baseline.txt` 中 `-gene 197` 段落逐字节一致**（前 7 行完全相同，
`diff` 只报基准文件末尾多出的说明行）。

文件：`shot_step2_gene197.png`、`step2_summary.txt`、`step2_Result.txt`。

## step3_chinese_path — 中文路径回归

把整个测试包复制到 `D:\测试\中文目录\wax\` 后跑同样命令：

```
cd /d D:\测试\中文目录\wax
java -jar psci.jar -gene 197 -in AGO1.pep.fa -o out197   -> EXIT=0
```

`Result.txt` 与 step2 完全一致（6 行，Pfam 6/6）。截图内可见 `cd` 后的中文路径与
`D:\测试\中文目录\wax>` 提示符，证明 BLAST/HMMER/sqlite 在非 ASCII 路径下均正常。

文件：`shot_step3_chinese.png`、`step3_summary.txt`、`step3_Result_cn.txt`。

## step4_full — 全库自检（197 基因）

```
cd /d D:\waxv4_pkg
java -jar psci.jar -in AGO1.pep.fa -o out_full          -> EXIT=0
```

结果见 `shot_step4_full.png` / `step4_Result_full.txt`（7 行 = 表头 + 6 行，Pfam 6/6 有值），
与 Linux 基准一致。

## linux-rerun — 平台锁定（红线）复核

jar 改动后必须在 Linux 上重跑基准、与 `linux-baseline.txt` 逐字一致才能合入。
证据见该目录（`-gene 197` 的 `diff` 结果与全库复跑的 `Result.txt`）。
