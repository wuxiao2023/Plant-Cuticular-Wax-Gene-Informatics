package cn.kite3.plantproject.utils;

import cn.kite3.plantproject.MainActivity;

import java.io.File;
import java.net.URL;

public class SystemUtils {
    /**
     * 判断操作系统是否是 Windows
     *
     * @return true：操作系统是 Windows
     *         false：其它操作系统
     */
    public static boolean isWindows() {
        String osName = getOsName();
        return osName != null && osName.startsWith("Windows");
    }

    /**
     * 判断操作系统是否是 MacOS
     *
     * @return true：操作系统是 MacOS
     *         false：其它操作系统
     */
    public static boolean isMacOs() {
        String osName = getOsName();

        return osName != null && osName.startsWith("Mac");
    }

    /**
     * 判断操作系统是否是 Linux
     *
     * @return true：操作系统是 Linux
     *         false：其它操作系统
     */
    public static boolean isLinux() {
        String osName = getOsName();

        return (osName != null && osName.startsWith("Linux")) || (!isWindows() && !isMacOs());
    }

    /**
     * 获取操作系统名称
     * @return os.name 属性值
     */
    public static String getOsName() {
        return System.getProperty("os.name");
    }


    /**
     * 获取当前jar包所在目录
     * @return
     */
    public static String getPath(Class mClass) {
        // 2026-10-25 修复(客户问题报告#3): getLocation().getPath() 返回URL编码路径(中文/空格目录变%XX)，
        // Windows CreateProcess 报 error=2。改用 File(URI) 取解码后的原生路径。
        String path;
        try {
            path = new java.io.File(mClass.getProtectionDomain().getCodeSource().getLocation().toURI()).getAbsolutePath();
        } catch (Exception e) {
            path = mClass.getProtectionDomain().getCodeSource().getLocation().getPath();
            if (System.getProperty("os.name").contains("dows")) {
                path = path.substring(1, path.length());
            }
        }
        if (path.contains(".jar")) {
            path = path.substring(0, path.lastIndexOf("."));
            int sep = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
            return sep > 0 ? path.substring(0, sep) : path;
        }
        return path.replace("target/classes/", "").replace("target" + java.io.File.separator + "classes" + java.io.File.separator, "");
    }

    /**
     * 获取Blast工具包所在目录
     * @return
     */
    public static String getBlastPath(Class mClass) {
        String path = getPath(mClass);
        if(isMacOs()){
            path += (File.separator + "tools" + File.separator + "ncbi-blast-macosx" + File.separator);
        }else if(isLinux()){
            String arch = System.getProperty("os.arch");
            if (arch.contains("arm") || arch.contains("aarch64")) {
                // System.out.println("当前操作系统是arm架构");
                path += (File.separator + "tools" + File.separator + "ncbi-blast-linux-arm" + File.separator);
            } else {
                // System.out.println("当前操作系统不是arm架构");
                path += (File.separator + "tools" + File.separator + "ncbi-blast-linux" + File.separator);
            }
        }else if(isWindows()){
            path += (File.separator + "tools" + File.separator + "ncbi-blast-win" + File.separator);
        }
        return path;
    }

    /**
     * 获取Hmm工具包所在目录
     * @return
     */
    public static String getHmmPath(Class mClass) {
        String path = getPath(mClass);
        if(isMacOs()){
            path += (File.separator + "tools" + File.separator + "hmmer" + File.separator + "src" + File.separator);
        }else if(isLinux()){
            path += (File.separator + "tools" + File.separator + "hmmer-linux" + File.separator + "src" + File.separator);
        }else{
            path += (File.separator + "tools" + File.separator + "hmmer-windows" + File.separator);
        }
        return path;
    }
    public static String hmmExe() {
        return isWindows() ? ".exe" : "";
    }

    /** 可执行文件后缀（win=.exe 其它=空） */
    public static String exeSuffix() {
        return isWindows() ? ".exe" : "";
    }

    /** tools 根目录（render_tree.py 等共享脚本放这里） */
    public static String getToolRoot(String basePath) {
        return basePath + File.separator + "tools" + File.separator;
    }

    /**
     * 获取 mafft 工具包所在目录（多平台，与 blast/hmmer 同套路）
     * tools/mafft-macosx | mafft-linux | mafft-win
     */
    public static String getMafftPath(String basePath) {
        String dir;
        if (isMacOs()) {
            dir = "mafft-macosx";
        } else if (isWindows()) {
            dir = "mafft-win";
        } else {
            dir = "mafft-linux";
        }
        return getToolRoot(basePath) + dir + File.separator;
    }

    /**
     * 获取 iqtree 工具包所在目录
     * tools/iqtree-macosx | iqtree-linux | iqtree-win
     */
    public static String getIqtreePath(String basePath) {
        String dir;
        if (isMacOs()) {
            dir = "iqtree-macosx";
        } else if (isWindows()) {
            dir = "iqtree-win";
        } else {
            dir = "iqtree-linux";
        }
        return getToolRoot(basePath) + dir + File.separator;
    }

    /** mafft 可执行文件名（win 官方包入口为 mafft.bat, 内部调自带 bash.exe） */
    public static String getMafftExe() {
        return isWindows() ? "mafft.bat" : "mafft";
    }

    /** iqtree 可执行文件名（官方 mac 版带后缀 iqtree-<ver>-macos-seq/univ; linux=iqtree/iqtree2; win=iqtree2.exe） */
    public static String getIqtreeExe(String basePath) {
        String dir = getIqtreePath(basePath);
        if (isWindows()) {
            // v6 修复(客户反馈#3): 旧代码在 Windows 上硬编码 "iqtree.exe", 而发行包 tools/iqtree-win/
            // 里只有 iqtree2.exe -> 调用必然 "不是内部或外部命令"(rc=9009), 建树在 iqtree 步中断。
            // 改为按目录实际文件探测(与 mac/linux 分支同思路), 探测不到再退回 iqtree2.exe。
            File wd = new File(dir);
            if (wd.isDirectory()) {
                File[] wfs = wd.listFiles();
                if (wfs != null) {
                    for (String name : new String[]{"iqtree2.exe", "iqtree.exe"}) {
                        for (File f : wfs) {
                            if (f.isFile() && f.getName().equalsIgnoreCase(name)) return f.getName();
                        }
                    }
                    for (File f : wfs) {
                        String n = f.getName().toLowerCase();
                        // 排除 iqtree2-click.exe(图形界面版, 不接受命令行参数)
                        if (f.isFile() && n.startsWith("iqtree") && n.endsWith(".exe") && !n.contains("-click")) {
                            return f.getName();
                        }
                    }
                }
            }
            return "iqtree2.exe";
        }
        File d = new File(dir);
        if (d.isDirectory()) {
            File[] fs = d.listFiles();
            if (fs != null) {
                // 优先精确名 iqtree / iqtree2
                for (String name : new String[]{"iqtree2", "iqtree"}) {
                    for (File f : fs) {
                        if (f.isFile() && f.getName().equals(name) && f.canExecute()) return name;
                    }
                }
                // 再按前缀匹配 (iqtree-*-macos-seq 等)
                for (File f : fs) {
                    String n = f.getName();
                    if (f.isFile() && f.canExecute() && (n.startsWith("iqtree-") || n.startsWith("iqtree2"))) {
                        return n;
                    }
                }
            }
        }
        return "iqtree";
    }

    /**
     * 获取内置 Python 目录（ete3 渲染脚本用；win 用 python-win\python.exe，mac/linux 用 venv 的 bin/python）
     */
    public static String getPythonPath(String basePath) {
        if (isWindows()) {
            return getToolRoot(basePath) + "python-win" + File.separator;
        } else if (isMacOs()) {
            return getToolRoot(basePath) + "python-macosx" + File.separator + "bin" + File.separator;
        } else {
            return getToolRoot(basePath) + "python-linux" + File.separator + "bin" + File.separator;
        }
    }

}