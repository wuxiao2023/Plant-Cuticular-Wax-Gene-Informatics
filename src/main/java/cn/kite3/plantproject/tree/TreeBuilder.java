package cn.kite3.plantproject.tree;

import cn.kite3.plantproject.config.Constant;
import cn.kite3.plantproject.entity.Gene;
import cn.kite3.plantproject.entity.GeneDomain;
import cn.kite3.plantproject.entity.HmmOutContent;
import cn.kite3.plantproject.entity.PscgSearchResultCustom;
import cn.kite3.plantproject.database.SQLiteUtils;
import cn.kite3.plantproject.utils.LogUtils;
import cn.kite3.plantproject.utils.SystemUtils;
import cn.kite3.plantproject.utils.WriterUtils;

import java.io.*;
import java.math.BigDecimal;
import java.util.*;

/**
 * 建树流水线（蜡质版新增，-tree 1 时启用；旧流程完全不受影响）
 *
 * 流程（需求文档 2~5 步）：
 *  1. 按 Shortname 从结果中提取命中序列 + Query 参考序列(Query 在第一个) => X.pep.fa
 *  2. mafft --auto --thread N  => X.pep.aln.fa (日志 X.mafft.log)
 *  3. iqtree2 -m MFP -B 1000   => X.ML.treefile / X.ML.*
 *  4. python + ete3 render_tree.py => X.ML.tree.pdf (同时输出 png)
 *  5. 整理：pdf 放结果根目录，其余中间文件放基因文件夹
 */
public class TreeBuilder {

    private SQLiteUtils sqLiteUtils;
    private String baseDir;   // jar 所在目录（data/tools 的父级）

    public TreeBuilder(SQLiteUtils sqLiteUtils) {
        this.sqLiteUtils = sqLiteUtils;
        this.baseDir = SystemUtils.getPath(getClass());
    }

    /**
     * 对所有基因结果执行建树。results 为全局汇总结果（含 Shortname）。
     * @param results 全部基因的命中结果行
     * @param geneSeqCache 运行期 geneId -> 基因实体（取 Query pep 路径用），可为 null
     */
    public void buildAll(List<PscgSearchResultCustom> results, Map<String, Gene> geneSeqCache) {
        if (results == null || results.isEmpty()) {
            LogUtils.debugLog("tree: no results, skip");
            return;
        }

        // Step1: 按 Shortname 分组；同一 Shortname 可能对应多个 geneId（蜡质版一对一，防御性合并）
        Map<String, List<PscgSearchResultCustom>> byShort = new LinkedHashMap<>();
        for (PscgSearchResultCustom r : results) {
            String sn = r.getArabidopsisShortName();
            if (sn == null || sn.trim().isEmpty()) continue;
            List<PscgSearchResultCustom> list = byShort.get(sn);
            if (list == null) { list = new ArrayList<>(); byShort.put(sn, list); }
            list.add(r);
        }

        for (Map.Entry<String, List<PscgSearchResultCustom>> e : byShort.entrySet()) {
            try {
                buildOne(e.getKey(), e.getValue(), geneSeqCache);
            } catch (Exception ex) {
                LogUtils.log("tree: build failed for " + e.getKey() + " : " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    private void buildOne(String shortName, List<PscgSearchResultCustom> rows, Map<String, Gene> geneSeqCache) throws Exception {

        String geneWorkDir = Constant.outFile + File.separator + safeName(shortName);
        File workDirFile = new File(geneWorkDir);
        workDirFile.mkdirs();

        // ---- 1. 收集 Query 集合与命中序列 ----
        // Query（参考序列）保持输入顺序且排最前；同一 Query 只放一次
        LinkedHashSet<String> queryIds = new LinkedHashSet<>();
        LinkedHashSet<String> hitIds = new LinkedHashSet<>();
        for (PscgSearchResultCustom r : rows) {
            if (r.getArabidopsis() != null) queryIds.add(r.getArabidopsis());
            if (r.getProtein() != null) hitIds.add(r.getProtein());
        }

        // 汇总全部序列来源：用户上传 fa（命中序列） + 基因 pep 文件/Ath.wax/Os.wax（Query 序列）
        Map<String, String> inputFa = WriterUtils.getDataMapFromFile(Constant.alignmentFileUrl);
        Map<String, String> queryFa = loadQuerySequences(queryIds, geneSeqCache);

        // 写 X.pep.fa：Query 在前，然后命中序列
        String pepFa = geneWorkDir + File.separator + safeName(shortName) + ".pep.fa";
        PrintWriter pw = new PrintWriter(new FileWriter(pepFa));
        int n = 0;
        for (String q : queryIds) {
            String seq = queryFa.get(q);
            if (seq != null) { pw.println(">" + q); pw.println(seq); n++; }
            else LogUtils.debugLog("tree: query seq missing " + q);
        }
        for (String h : hitIds) {
            // 2026-10-26 修复: 输入文件含参考序列本身时(如AGO1.pep.fa自带AT1G48410),
            // 命中集与Query集重叠会让IQ-TREE报"Duplicated sequence name"建树中断。
            if (queryIds.contains(h)) continue;
            String seq = inputFa.get(h);
            if (seq == null) seq = inputFa.get(">" + h);
            if (seq != null) { pw.println(">" + h); pw.println(seq); n++; }
            else LogUtils.debugLog("tree: hit seq missing " + h);
        }
        pw.flush(); pw.close();
        if (n < 2) {
            LogUtils.log("tree: skip " + shortName + " (sequences < 2)");
            return;
        }

        // ---- 2. mafft ----
        String alnFa = geneWorkDir + File.separator + safeName(shortName) + ".pep.aln.fa";
        String mafftBin = SystemUtils.getMafftPath(baseDir) + SystemUtils.getMafftExe();
        // v5(客户反馈#3连锁修复): 建树默认开启后, 线程数必须钳制到实际CPU核数以内(iqtree超核数直接报错退出)
        final int threads = Math.max(1, Math.min(Constant.treeThreads, Runtime.getRuntime().availableProcessors()));
        // v6 修复(4/4): Windows 的 mafft.bat 用未加引号的 %* 转发参数(且不传递退出码),
        // 一旦输入路径含空格就退化成打印用法、仍然 exit 0 —— 表现为 "mafft failed (rc=0)" 且零字节产物。
        // 解决方式: 工作目录切到基因文件夹, 只传 safeName 生成的无空格相对文件名(基因文件夹名本身已过滤空格)。
        String sn = safeName(shortName);
        String pepName = sn + ".pep.fa";
        String alnName = sn + ".pep.aln.fa";
        String cmdMafft = q(mafftBin) + " --auto --thread " + threads + " " + pepName
                + " > " + alnName + " 2> " + sn + ".mafft.log";
        LogUtils.debugLog("tree cmd mafft: " + cmdMafft);
        int rc = runShell(cmdMafft, geneWorkDir);
        if (rc != 0 || !new File(alnFa).exists() || new File(alnFa).length() == 0) {
            LogUtils.log("tree: mafft failed for " + shortName + " (rc=" + rc + ")");
            return;
        }

        // ---- 3. iqtree ----
        String prefix = geneWorkDir + File.separator + sn + ".ML";
        String iqBin = SystemUtils.getIqtreePath(baseDir) + SystemUtils.getIqtreeExe(baseDir);
        String cmdIq = q(iqBin) + " -s " + alnName + " -m MFP -B 1000 -nt " + threads
                + " --prefix " + sn + ".ML -redo -quiet"
                + " > " + sn + ".iqtree.out"
                + " 2> " + sn + ".iqtree.err";
        LogUtils.debugLog("tree cmd iqtree: " + cmdIq);
        rc = runShell(cmdIq, geneWorkDir);
        String treefile = prefix + ".treefile";
        if (!new File(treefile).exists()) {
            LogUtils.log("tree: iqtree failed for " + shortName + " (rc=" + rc + ")");
            return;
        }

        // ---- 4. ete3 可视化 ----
        String pdf = safeName(shortName) + ".ML.tree.pdf"; // 根目录交付物
        String pdfPath = Constant.outFile + File.separator + pdf;
        String pngPath = geneWorkDir + File.separator + safeName(shortName) + ".ML.tree.png";
        // v5(客户反馈#5/#7): 渲染脚本固定放 tools/ 下(不再放根目录); 修复旧拼接 tools//render_tree.py 双斜杠导致的 No such file;
        // 兼容: 若 tools/ 下不存在则回退根目录旧位置
        String renderPy = SystemUtils.getToolRoot(baseDir) + "render_tree.py";
        if (!new File(renderPy).exists()) {
            String legacy = baseDir + File.separator + "render_tree.py";
            if (new File(legacy).exists()) renderPy = legacy;
        }
        // v6 修复(客户反馈#3): Windows 发行包此前不打 python-win, 且客户机通常没有 python,
        // 于是渲染步 rc=9009(命令不存在)且没有任何提示 -> "永远没有树图"。
        // 现在: 内置 python 缺失时按 PATH 实际探测, 彻底找不到就明确跳过并打印可执行的处理提示,
        // 不再伪装成 "render failed"。
        String pythonBin = resolvePython();
        if (pythonBin == null) {
            LogUtils.log("tree: render skipped for " + shortName
                    + " (no python found; put a standalone python at "
                    + SystemUtils.getPythonPath(baseDir) + "python" + SystemUtils.exeSuffix()
                    + " or add python to PATH)");
            if (!Constant.log) cleanGeneDir(geneWorkDir, safeName(shortName));
            return;
        }
        StringBuilder cmdPy = new StringBuilder();
        // v4 修复（无头 Linux 建树渲染失败）：服务器/容器没有 X11 DISPLAY 时，Qt 默认的
        // xcb 平台插件加载失败，PyQt5 在 import 阶段直接 abort，render_tree.py 只留下
        // "render failed (rc=2)"。非 Windows 分支显式注入 offscreen 平台插件。
        // Windows 有桌面会话，保持原行为不变（平台锁定红线）。
        if (!SystemUtils.isWindows()) {
            cmdPy.append("QT_QPA_PLATFORM=offscreen ");
        }
        cmdPy.append(q(pythonBin)).append(" ").append(q(renderPy))
                .append(" --tree ").append(q(treefile))
                .append(" --pdf ").append(q(pdfPath))
                .append(" --png ").append(q(pngPath))
                .append(" --queries ").append(q(String.join(",", queryIds)))
                // v6.3(客户反馈): 标题只留 "基因名 ML tree", 删去括号里的算法参数
                .append(" --title ").append(q(shortName + " ML tree"))
                .append(" > ").append(q(geneWorkDir + File.separator + safeName(shortName) + ".render.log")).append(" 2>&1");
        LogUtils.debugLog("tree cmd render: " + cmdPy);
        rc = runShell(cmdPy.toString());
        if (rc != 0 || !new File(pdfPath).exists()) {
            LogUtils.log("tree: render failed for " + shortName + " (rc=" + rc + ")");
        }

        // ---- 5. 目录整理：未开 -log 时清理 geneId 中间大文件（建树产物 pep.fa/treefile/pdf/png 保留）----
        if (!Constant.log) {
            cleanGeneDir(geneWorkDir, safeName(shortName));
            // 旧流程每个 geneId 一个文件夹的清理逻辑仍由原代码处理，此处不越界
        }
    }

    /** Query 参考序列来源：优先 wax 全集文件，再回退基因 pep 文件（兼容旧干细胞数据集） */
    private Map<String, String> loadQuerySequences(LinkedHashSet<String> queryIds, Map<String, Gene> geneSeqCache) {
        Map<String, String> all = new HashMap<>();
        // wax 版 Query 全集（若存在）
        String[] waxFiles = new String[] {
                baseDir + File.separator + "data" + File.separator + "Ath.wax.pep.fa",
                baseDir + File.separator + "data" + File.separator + "Os.wax.pep.fa"
        };
        for (String f : waxFiles) {
            File ff = new File(f);
            if (ff.exists()) {
                Map<String, String> m = WriterUtils.getDataMapFromFile(f);
                for (Map.Entry<String, String> e : m.entrySet()) {
                    all.put(trimAcc(e.getKey()), e.getValue());
                }
                // 兼容带 '>' 前缀的键
                for (String qid : queryIds) {
                    if (!all.containsKey(qid)) {
                        String v = m.get(">" + qid);
                        if (v != null) all.put(qid, v);
                    }
                }
            }
        }
        // 旧版/通用：从每个基因的 pep 文件补
        if (geneSeqCache != null) {
            for (Gene g : geneSeqCache.values()) {
                if (g.getSequenceUrl() != null) {
                    File gf = new File(g.getSequenceUrl());
                    if (gf.exists()) {
                        Map<String, String> m = WriterUtils.getDataMapFromFile(g.getSequenceUrl());
                        for (Map.Entry<String, String> e : m.entrySet()) {
                            String acc = trimAcc(e.getKey());
                            if (queryIds.contains(acc) && !all.containsKey(acc)) {
                                all.put(acc, e.getValue());
                            }
                        }
                    }
                }
            }
        }
        return all;
    }

    /** ">AT5G35750 xxx" -> "AT5G35750" */
    private String trimAcc(String header) {
        if (header == null) return "";
        String s = header.startsWith(">") ? header.substring(1) : header;
        int sp = s.indexOf(' ');
        return sp > 0 ? s.substring(0, sp) : s;
    }

    /** 命中次数校验：按 i-Evalue <= e2 计有效次数, 达到该 PF 的 min_count 才算命中 */
    public Map<String, Integer> countDomains(String domtblout, String pfamAcc, String evalue, String targetName) {
        Map<String, Integer> counts = new HashMap<>();
        File f = new File(domtblout);
        if (!f.exists()) return counts;
        BufferedReader br = null;
        try {
            BigDecimal threshold = new BigDecimal(evalue);
            br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("#")) continue;
                String[] v = line.trim().split("\\s+");
                if (v.length < 13) continue;
                if (!v[0].equals(targetName)) continue;
                // v[0]=target v[3]=query(PFxxxxx.VER) v[12]=i-Evalue
                String pf = v[3].contains(".") ? v[3].substring(0, v[3].indexOf('.')) : v[3];
                if (!pf.equalsIgnoreCase(pfamAcc)) continue;
                try {
                    if (new BigDecimal(v[12]).compareTo(threshold) <= 0) {
                        Integer c = counts.get(pf);
                        counts.put(pf, c == null ? 1 : c + 1);
                    }
                } catch (Exception ignore) {}
            }
        } catch (Exception e) {
            LogUtils.debugLog("tree: countDomains error " + e);
        } finally {
            if (br != null) try { br.close(); } catch (Exception ignore) {}
        }
        return counts;
    }

    private void cleanGeneDir(String dir, String sn) {
        File[] fs = new File(dir).listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String name = f.getName();
            boolean keep = name.equals(sn + ".pep.fa")
                    || name.equals(sn + ".ML.treefile")
                    || name.equals(sn + ".ML.tree.png")
                    || name.endsWith(".tree.pdf");
            if (!keep && f.isFile()) {
                // 只清理 mafft/iqtree 的过程产物
                if (name.contains(".ML.") || name.endsWith(".mafft.log") || name.endsWith(".aln.fa")
                        || name.endsWith(".iqtree.out") || name.endsWith(".iqtree.err")
                        || name.endsWith(".render.log")) {
                    f.delete();
                }
            }
        }
    }

    private static String safeName(String s) {
        return s.replaceAll("[^A-Za-z0-9_.;-]", "_");
    }

    private static String q(String p) {
        return "\"" + p + "\"";
    }

    /**
     * 解析可用的 python 解释器：
     *  1) 包内自带 tools/python-<platform>（Windows 目前为 embeddable python，随包分发）；
     *  2) 系统 PATH 里的 python/python3（仅作兜底，客户机不一定有）。
     * 都没有返回 null，由调用方明确跳过并给出提示（v6 修复，见客户反馈#3）。
     */
    private String resolvePython() {
        String bundled = SystemUtils.getPythonPath(baseDir) + "python" + SystemUtils.exeSuffix();
        if (new File(bundled).isFile()) return bundled;
        boolean win = SystemUtils.isWindows();
        for (String c : (win ? new String[]{"python", "python3", "py"} : new String[]{"python3", "python"})) {
            if (isOnPath(c)) {
                LogUtils.debugLog("tree: bundled python missing, fallback to system " + c);
                return c;
            }
        }
        return null;
    }

    /** 在 PATH 中查找可执行文件（Windows 上补 .exe / .bat / .cmd 后缀） */
    private boolean isOnPath(String name) {
        String path = System.getenv("PATH");
        if (path == null) return false;
        boolean win = SystemUtils.isWindows();
        String[] exts = win ? new String[]{".exe", ".bat", ".cmd", ""} : new String[]{""};
        for (String dir : path.split(File.pathSeparator)) {
            if (dir.trim().isEmpty()) continue;
            for (String ext : exts) {
                File f = new File(dir, name + ext);
                if (f.isFile()) return true;
            }
        }
        return false;
    }

    /** 通过 shell 执行（支持重定向） */
    private int runShell(String cmd) throws IOException, InterruptedException {
        return runShell(cmd, null);
    }

    /** 通过 shell 执行，可指定工作目录（v6: mafft.bat 的 %* 转发不容忍空格，改用相对文件名） */
    private int runShell(String cmd, String workDir) throws IOException, InterruptedException {
        String os = System.getProperty("os.name", "");
        String[] wrap;
        if (os.contains("Windows")) {
            // v6 修复(客户反馈#3, 最关键一处): 原实现 cmd /c <无引号包裹的整串>。
            // ProcessBuilder 把整串当作一个含空格的参数, 会再套一层引号, 于是 cmd 看到
            // ""mafft.bat" --auto ..." 这种畸形命令行, 直接报 "文件名、目录名或卷标语法不正确",
            // rc=1 且连重定向的日志文件都不创建 —— 建树第一步(mafft) 100% 失败。
            // 加 /s 并自行把整串包成一对引号: cmd 剥掉最外层引号后按原样执行, 内部引号与 > 重定向都保留。
            wrap = new String[]{"cmd", "/s", "/c", "\"" + cmd + "\""};
        } else {
            wrap = new String[]{"/bin/sh", "-c", cmd};
        }
        ProcessBuilder pb = new ProcessBuilder(wrap);
        if (workDir != null) {
            File wd = new File(workDir);
            if (wd.isDirectory()) pb.directory(wd);
        }
        Process p = pb.start();
        // 消费输出防止阻塞（已重定向到文件，这里读掉 stderr 兜底）
        final InputStream eis = p.getErrorStream();
        Thread t = new Thread(new Runnable() { public void run() { try { while (eis.read() != -1) ; } catch (Exception ignore) {} } });
        t.setDaemon(true); t.start();
        p.getInputStream().close();
        return p.waitFor();
    }
}
