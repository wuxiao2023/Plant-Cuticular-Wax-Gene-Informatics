package cn.kite3.plantproject.config;

import cn.kite3.plantproject.utils.SystemUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Constant {
    public static String alignmentFileUrl = "";
    public static List<String> geneIds = new ArrayList<>();
    public static String blastEvalue = "";
    public static String hmmEvalue = "";
    /** 蜡质版 v4: 是否由用户显式指定了 -e2（默认 1e0 视为"未指定"）。
     *  仅在显式指定时，才把 -e2 当作"结构域证据过滤条件"使用，
     *  以保证不改变历史数据集（不传 -e2）的输出。 */
    public static Boolean hmmEvalueExplicit = false;
    // 是否输出日志   传1 就是保留输出日志
    public static Boolean isDebug = false;
    // 是否保留过程文件 传1 就是保留过程日志
    public static Boolean log = false;

    // 输出的目录
    public static String outFile = "";

    /** 蜡质版: 是否启用系统发育建树流水线(-tree 1) */
    public static Boolean tree = false;
    /** 蜡质版: mafft/iqtree 线程数(-threads, 默认 4) */
    public static int treeThreads = 4;

    /** 蜡质版 v6.2: 结构域最少出现次数要求（"需要有两个"）。
     *  来源：《基因结构域信息表格.xlsx》PF关系列（不用关注/蜡质相关基因鉴定软件/新软件结构域文件/）。
     *  外层 key = 基因名称(os_gene.name)，内层 key = PF号，value = 该结构域至少需要出现的次数。
     *  未列出的基因/结构域按"至少命中 1 次"处理。 */
    public static final Map<String, Map<String, Integer>> GENE_DOMAIN_MIN_COUNT = new HashMap<String, Map<String, Integer>>();
    static {
        putMinCount("RESURRECTION1", "PF12530", 2);
        putMinCount("WRI4",          "PF00847", 2);
        putMinCount("OsNAT1",        "PF13912", 2);
        putMinCount("OsPDA1",        "PF00005", 2);
        putMinCount("OsPDA1",        "PF01061", 2);
        putMinCount("OsDWA1",        "PF00550", 2);
        putMinCount("DCL4",          "PF00636", 2);
    }
    private static void putMinCount(String geneName, String pfam, int minCount) {
        Map<String, Integer> m = GENE_DOMAIN_MIN_COUNT.get(geneName);
        if (m == null) { m = new HashMap<String, Integer>(); GENE_DOMAIN_MIN_COUNT.put(geneName, m); }
        m.put(pfam, minCount);
    }

    public static String DRIVER_CLASS = "org.sqlite.JDBC";
    public static String DB_FILE_PATH = "";
    public static String JDBC_URL(Class mClass){
        return "jdbc:sqlite:"+ Constant.DB_FILE_PATH;
        //return "jdbc:sqlite:"+ SystemUtils.getPath(mClass) +"/data/os_parent.db";
    }
    public static String USER = "root";
    public static String PASSWORD = "root";

}
