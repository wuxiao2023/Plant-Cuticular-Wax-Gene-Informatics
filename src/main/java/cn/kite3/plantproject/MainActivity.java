package cn.kite3.plantproject;

import cn.kite3.plantproject.config.Constant;
import cn.kite3.plantproject.database.SQLiteUtils;
import cn.kite3.plantproject.entity.*;
import cn.kite3.plantproject.utils.*;
import cn.kite3.plantproject.tree.TreeBuilder;
import org.apache.commons.io.FileUtils;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

public class MainActivity {

    /**
     * 结果汇总
     */
    public static List<PscgSearchResultCustom> allOutResult = new ArrayList<PscgSearchResultCustom>();

    public static SQLiteUtils sqLiteUtils;

    /**
     * 主函数入口，使用java -jar调用
     * java -jar plantproject.jar -in pep.fa -gene 981 -e1 1e-5 -e2 1e-5 -o /User
     * @param args
     */
    public static void main(String[] args) {

//        Constant.alignmentFileUrl = "/Users/gujie/Desktop/workspace/Plant-Stem-Cell-Informatics/Ipotri.pep.fa";
//        List geneids = new ArrayList();
//        geneids.add("970");
////        geneids.add("971");
//        Constant.geneIds = geneids;
//        Constant.blastEvalue = "1e-5";
//        Constant.hmmEvalue = "1e0";
//        Constant.outFile = "/Users/gujie/Desktop/workspace/Plant-Stem-Cell-Informatics/out";
//        Constant.isDebug = true;
//        Constant.log = true;
//        InputStream is = MainActivity.class.getResourceAsStream("/os_parent.db");
//        String fileName = "os_parent.db";
//        Constant.DB_FILE_PATH = Constant.outFile + File.separator + fileName;
//        File file = new File(Constant.DB_FILE_PATH);
//        try{
//            FileUtils.copyInputStreamToFile(is, file);
//            LogUtils.debugLog("DB copy to "+Constant.DB_FILE_PATH);
//            sqLiteUtils = new SQLiteUtils(MainActivity.class);
//        }catch (Exception e){}

        // 判断是是否是 -help
        if(args.length == 0){
            return;
        }else if(args[0].equals("-help")){
            LogUtils.logHelp();
            return;
        }

        Map<String,String> params = getParameters(args);
        if(params == null){
            return;
        }

        for (int i = 0; i < Constant.geneIds.size(); i++) {
            runCustomSearch(Constant.alignmentFileUrl,Constant.geneIds.get(i),Constant.blastEvalue,Constant.hmmEvalue);
        }
        // 生成 gene_list.txt 文件
        String filename = Constant.outFile + File.separator + "Protein_sequences.txt";
        WriterUtils.writeToGeneListFile(filename,allOutResult,Constant.alignmentFileUrl);

        // 蜡质版: -tree 1 时按 Shortname 建树(mafft + IQ-TREE2 + ete3), 旧流程不受影响
        if(Constant.tree){
            LogUtils.log("Start building phylogenetic trees..."); // v6.3(客户反馈): 删去 (-tree 1) 后缀
            try{
                TreeBuilder treeBuilder = new TreeBuilder(sqLiteUtils);
                Map<String, Gene> geneSeqCache = new HashMap<>();
                List<Gene> allGenes = sqLiteUtils.gene_selectById(null);
                if(allGenes != null){
                    String resBase = SystemUtils.getPath(MainActivity.class);
                    for(Gene g : allGenes){
                        // DB 里 sequence_url 是 "/gene/X.pep" 形式的相对路径, 与 runCustomSearch 一致无条件拼 base
                        if(g.getSequenceUrl() != null && !g.getSequenceUrl().startsWith(resBase)){
                            Gene gc = new Gene();
                            gc.setData(g.getId(), g.getName(), g.getGeneId(), g.getProteinId(),
                                    resBase + File.separator + "data" + File.separator + "plantdev" + g.getSequenceUrl(),
                                    g.getRelation(), g.getDomainTypes(), g.getSort());
                            geneSeqCache.put(g.getProteinId(), gc);
                        }else{
                            geneSeqCache.put(g.getProteinId(), g);
                        }
                    }
                }
                treeBuilder.buildAll(allOutResult, geneSeqCache);
                LogUtils.log("Phylogenetic trees done.");
            }catch(Exception e){
                LogUtils.log("tree: failed - " + e.getMessage());
                e.printStackTrace();
            }
        }

        LogUtils.log("Result path : "+Constant.outFile);
        // 关闭数据库连接
        sqLiteUtils.close();

        //删除数据库文件
        File dbFile = new File(Constant.DB_FILE_PATH);
        dbFile.delete();
    }

    /**
     * 解析参数
     * @param args
     */
    public static Map<String,String> getParameters(String[] args){
        if(args.length % 2 != 0){
            return  null;
        }
        Map<String,String> params = new HashMap<>();

        String[] param = new String[]{"-debug","-o","-in","-gene","-e1","-e2","-log","-tree","-threads"};
        List<String> listparam = Arrays.asList(param);

        try{
            for (int i = 0; i < args.length; i += 2) {
                if(!listparam.contains(args[i])){
                    // 存在非常参数
                    LogUtils.log("Error: No such option \""+args[i]+"\"");
                    LogUtils.log("Use '-help' to see more help on available options");
                    return null;
                }
                params.put(args[i],args[i+1]);
                LogUtils.debugLog(args[i] +":"+ args[i+1]);
            }

            if(!params.containsKey("-debug")){
                Constant.isDebug = false;
            }else{
                Constant.isDebug = params.get("-debug").equals("1");
            }

            // java -jar plantproject.jar -in url -gene gid -e1 bv -e2 hv -hmmerPath /usr/local/bin
            if(!params.containsKey("-in")){
                LogUtils.debugLog("-in不能为空!");
                return null;
            }else{
                String inFilePath = params.get("-in");
                if(FileUtil.isAbsolutePath(inFilePath)){
                    //绝对路径
                    Constant.alignmentFileUrl = inFilePath;
                }else{
                    //相对路径
                    String pathSplit = System.getProperty("user.dir");
                    Constant.alignmentFileUrl = pathSplit + File.separator + inFilePath;
                }
            }
            LogUtils.debugLog(Constant.alignmentFileUrl);

            if(!params.containsKey("-e1")){
                Constant.blastEvalue = "1e-5";
            }else{
                Constant.blastEvalue = params.get("-e1");
            }

            if(!params.containsKey("-e2")){
                Constant.hmmEvalue = "1e0";
                Constant.hmmEvalueExplicit = false;
            }else{
                Constant.hmmEvalue = params.get("-e2");
                Constant.hmmEvalueExplicit = true;
            }

            if(!params.containsKey("-log")){
                Constant.log = false;
            }else{
                Constant.log = params.get("-log").equals("1");
            }

            // v5(客户反馈#3): 建树默认开启; 运行慢时用 -tree 0 关闭
            if(!params.containsKey("-tree")){
                Constant.tree = true;
            }else{
                Constant.tree = !params.get("-tree").equals("0");
            }

            if(params.containsKey("-threads")){
                try{
                    int th = Integer.parseInt(params.get("-threads").trim());
                    if(th > 0){ Constant.treeThreads = th; }
                }catch(Exception e){
                    LogUtils.log("Warning: invalid -threads value, use default 4");
                }
            }

            if(!params.containsKey("-o")){
                String pathSplit = System.getProperty("user.dir");
                String outFilePath = pathSplit + File.separator + "out" + File.separator + System.currentTimeMillis();
                Constant.outFile = outFilePath;
            }else{
                String outFilePath = params.get("-o");
                if(FileUtil.isAbsolutePath(outFilePath)){
                    //绝对路径
                    Constant.outFile = outFilePath + File.separator;// + System.currentTimeMillis();
                }else{
                    //相对路径
                    String pathSplit = System.getProperty("user.dir");
                    Constant.outFile = pathSplit + File.separator + params.get("-o");// + File.separator + System.currentTimeMillis();
                }
            }
            LogUtils.debugLog(Constant.outFile);

            /**
             * 数据库文件拷贝到输出目录
             */
            InputStream is = MainActivity.class.getResourceAsStream("/os_parent.db");
            String fileName = "os_parent.db";
            Constant.DB_FILE_PATH = Constant.outFile + File.separator + fileName;
            File file = new File(Constant.DB_FILE_PATH);
//            if(file.exists()){
//                // 数据库文件已经存在了
//                LogUtils.log();
//            }
            FileUtils.copyInputStreamToFile(is, file);
            LogUtils.debugLog("DB copy to "+Constant.DB_FILE_PATH);

            /**
             * 初始化数据库
             */
            sqLiteUtils = new SQLiteUtils(MainActivity.class);

            if(!params.containsKey("-gene")){
                Constant.geneIds = sqLiteUtils.selectGeneAllIdList(MainActivity.class);
            }else{
                Constant.geneIds = Arrays.asList(params.get("-gene").split(","));
            }

            LogUtils.debugLog(Constant.geneIds.toString());


        }catch (Exception e){
            LogUtils.logHelp();
            params = null;
        }


        return params;
    }

    /**
     * 基于搜索条件进行blast、hmmsearch的搜索，返回搜索结果。
     *
     * @param geneId 基因id
     * @param blastEvalue blast搜索的evalue值
     * @param hmmEvalue hmmsearch搜索的evalue值
     * @return
     */
    private static void runCustomSearch(String alignmentFileUrl, String geneId, String blastEvalue, String hmmEvalue) {
        // 当前搜索过程中产生的所有结果临时文件的存放位置
        String resourcesFilePath = SystemUtils.getPath(MainActivity.class);

        File file = new File(Constant.outFile);
        try{
            file.mkdirs();
        }catch (Exception e){}

        // 构造用户上传的植物对象
        Plant plant = new Plant();
        plant.setScientificName(FileUtil.getName(alignmentFileUrl));
        plant.setSequenceUrl(alignmentFileUrl);//baseFilePath + File.separator +

        // 用户选择的基因
         List<Gene> geneList = sqLiteUtils.gene_selectById(geneId);
         Gene gene;
         if(geneList != null && geneList.size()>0){
            gene = geneList.get(0);
            try{
//                ClassLoader classLoader = MainActivity.class.getClassLoader();
                // 获取资源文件夹的URL
//                URL resourceFolderUrl = classLoader.getResource("data/plantdev" +gene.getSequenceUrl());
//                String resourceFolderPath = resourceFolderUrl.getPath();
                String resourceFolderPath = resourcesFilePath + File.separator + "data" + File.separator + "plantdev" + gene.getSequenceUrl();
                // LogUtils.debugLog("获取资源文件目录:"+resourceFolderPath);
                gene.setSequenceUrl(resourceFolderPath);
            }catch (Exception e){
                e.printStackTrace();
                return;
            }

         }else{
             LogUtils.debugLog("Please select gene information.");
             return;
         }

        try {

            //------------------------------------blast和hmmsearch的结果进行对比 start----------------------------

            // 缓存临时目录
            // v5(客户反馈#8): 中间文件目录与建树目录合并为基因名(如 AGO1), 不再用数字编号(197)
            String dirName = gene.getName() == null ? geneId : gene.getName().replaceAll("[^A-Za-z0-9_.;-]", "_");
            String logPath = Constant.outFile + File.separator + dirName;
            File logFile = new File(logPath);
            logFile.mkdirs();

            //2、获取blast的搜索结果
            Long blastOutId = blastSearch(plant, gene, blastEvalue, logPath);
            List<BlastOutContentVO> blastOutContentVOList = getBlastSearchContent(blastOutId, new BigDecimal(blastEvalue).toPlainString());

            //3、获取hmm的搜索结果
            Map<String, List<Long>> hmmOutIDMap = hmmSearch(plant, gene, hmmEvalue, logPath);
            Map<String, HmmOutContentVO> hmmsearchResult = getHmmSearchContent(hmmOutIDMap, gene.getDomainTypes().split(","), gene.getRelation(), new BigDecimal(hmmEvalue).toPlainString(), gene.getName());

            //4、包装搜索记录对象
            PscgSearchCustom pscgSearch = new PscgSearchCustom();
            pscgSearch.setGeneId(gene.getId());
            pscgSearch.setPlantId(plant.getId());
            pscgSearch.setBlastEvalue(blastEvalue.toString());
            pscgSearch.setHmmEvalue(hmmEvalue);
            pscgSearch.setBlastOutId(blastOutId);
            if(hmmOutIDMap != null && !hmmOutIDMap.isEmpty())
            {
                List<Long> mmOutIDs = new ArrayList<>();
                for (List<Long> value : hmmOutIDMap.values()) {
                    mmOutIDs.addAll(value);
                }

                String hmmOutIds = mmOutIDs.stream()
                        .map(Object::toString)
                        .collect(Collectors.joining(","));;

                pscgSearch.setHmmOutIds(hmmOutIds);
            }

            LogUtils.debugLog("pscgSearch:"+pscgSearch.toString());

            // 4、保存结果
            // v6.2: 传入 relation, 用于区分"只用BLAST"(0)与"BLAST+HMMER"(1)基因的行输出策略
            Long searchResultID = saveSearchResult(pscgSearch, blastOutContentVOList, hmmsearchResult,Constant.outFile, gene.getRelation());

            // 删除.db文件
            if(Constant.log){
                // 保留日志文件
                FileUtil.deleteMatchingFiles(logFile,".fa.db.");
            }else{
                //删除全部日志文件
                FileUtil.deleteFolder(logFile);
            }

            //------------------------------blast和hmmsearch的结果进行对比 end------------------------------------
            LogUtils.debugLog("Success!!!");//+"\nResult id："+searchResultID
        }
        catch (Exception e) {
            e.printStackTrace();

            LogUtils.debugLog("Error!!!");
        }
    }

    private static List<BlastOutContentVO> getBlastSearchContent(Long blastOutId, String blastEvalue)
    {
        //blast的search结果
        List<Long> blastOutIDS = new ArrayList<Long>();
        blastOutIDS.add(blastOutId);

        List<BlastOutContentVO> blastOutContentVOList = sqLiteUtils.selectBlastOutContentUnionList(blastOutIDS, blastEvalue);
        return blastOutContentVOList;
    }


    /**
     *
     * @param plant 搜索条件：物种信息
     * @param gene 搜索条件：基因信息
     * @param blastEvalue 搜索条件：blast的evalue
     * @param outFilePath 搜索过程中产生的所有结果临时文件的存放位置
     * @return
     * @throws Exception
     */
    /** 2026-10-26(问题报告#3): blast二进制只认ASCII参数路径(实测矩阵: 中文目录+ASCII参数OK,
     *  任何参数含非ASCII即失败)。策略: 输入拷到ASCII临时目录跑, 产物拷回中文输出目录。 */
    private static boolean isPureAscii(String s) {
        for (int i = 0; i < s.length(); i++) { if (s.charAt(i) > 127) return false; }
        return true;
    }

    private static File asciiWorkDir() throws IOException {
        String base = System.getProperty("java.io.tmpdir", "/tmp");
        boolean win = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (!isPureAscii(base)) { base = win ? "C:\\Windows\\Temp" : "/tmp"; }
        if (!isPureAscii(base)) { base = win ? "C:\\Temp" : "/var/tmp"; }
        File root = new File(base);
        File d = File.createTempFile("waxblast", "", root);
        d.delete();
        d.mkdirs();
        return d;
    }

    private static Long blastSearch(Plant plant, Gene gene, String blastEvalue, String outFilePath) throws Exception {

        String blastPath = SystemUtils.getBlastPath(MainActivity.class) + "bin" + File.separator;
        File work = null;
        try
        {
            work = asciiWorkDir();
            File inPlant = new File(work, "in.fa");
            File inGene = new File(work, "query.fa");
            FileUtils.copyFile(new File(plant.getSequenceUrl()), inPlant);
            FileUtils.copyFile(new File(gene.getSequenceUrl()), inGene);

            String dbRel = "prot.db";
            String dbAbs = new File(work, dbRel).getAbsolutePath();
            //-----------------------makeblastdb -in in.fa -dbtype prot -out prot.db
            List<String> cmd = new ArrayList<>(Arrays.asList(
                    blastPath + "makeblastdb", "-in", inPlant.getAbsolutePath(),
                    "-dbtype", "prot", "-out", dbAbs));
            LogUtils.debugLog("run cmd1:" + cmd);
            Process proc = new ProcessBuilder(cmd).directory(work).start();

            //等到程序运行结束
            int rc1 = proc.waitFor();
            if (rc1 == 0 || new File(dbAbs + ".pin").exists()) {

                String blastout6Rel = plant.getScientificName() + "_" + gene.getName() + ".blastout6";
                String blastout6FileName = outFilePath + "/" + blastout6Rel;
                File out6 = new File(work, "r6.txt");

                //-----------------------blastp -query query.fa -db prot.db -out r6.txt -outfmt 6
                List<String> cmd2 = new ArrayList<>(Arrays.asList(
                        blastPath + "blastp", "-query", inGene.getAbsolutePath(),
                        "-db", dbAbs, "-out", out6.getAbsolutePath(),
                        "-outfmt", "6", "-evalue", blastEvalue,
                        "-max_hsps", "1", "-max_target_seqs", "1000000"));
                LogUtils.debugLog("run cmd2:" + cmd2);
                Process proc2 = new ProcessBuilder(cmd2).directory(work).start();

                //等到程序运行结束
                if(proc2.waitFor()==0){

                    String blastout0Rel = plant.getScientificName() + "_" + gene.getName() + ".blastout0";
                    String blastout0FileName = outFilePath + "/" + blastout0Rel;
                    File out0 = new File(work, "r0.txt");

                    //-----------------------blastp -outfmt 0 全量对齐报告
                    List<String> cmd3 = new ArrayList<>(Arrays.asList(
                            blastPath + "blastp", "-query", inGene.getAbsolutePath(),
                            "-db", dbAbs, "-out", out0.getAbsolutePath(),
                            "-outfmt", "0", "-evalue", blastEvalue,
                            "-num_alignments", "1000000"));
                    LogUtils.debugLog("run cmd3:" + cmd3);
                    Process proc3 = new ProcessBuilder(cmd3).directory(work).start();

                    //等到程序运行结束
                    if(proc3.waitFor()==0){
                        // 产物拷回输出目录(Java IO对中文路径无碍), DB记录仍存绝对路径
                        FileUtils.copyFile(out6, new File(blastout6FileName));
                        FileUtils.copyFile(out0, new File(blastout0FileName));

                        //***********************对blast搜索的结果进行存储操作************************************//
                        BlastOut blastOut = new BlastOut();
                        blastOut.setGeneId(gene.getId());
                        blastOut.setPlantId(plant.getId());
                        blastOut.seteValue(blastEvalue.toString());
                        blastOut.setOutUrl6(blastout6FileName);
                        blastOut.setOutUrl0(blastout0FileName);
                        Long blastOutId = saveBlastOut(blastOut);

                        return blastOutId;
                    }
                }

            }
        }catch (Exception e) {

            LogUtils.debugLog("blastsearch --> plantId:" + plant.getId() + ",geneId:" + gene.getId() + ",blastevalue:" + blastEvalue + ",outFilePath:" + outFilePath + "\n" + e.getMessage());
            throw e;
        } finally {
            if (work != null) {
                try { FileUtils.deleteDirectory(work); } catch (Exception ignore) {}
            }
        }

        return null;
    }


    private static Long saveBlastOut(BlastOut blastOut)
    {
        //11111111111111111 blastOutService.insert(blastOut);
        Long blastOut_id = sqLiteUtils.blastOut_insert(blastOut);
        if(blastOut_id != null){
            blastOut.setId(blastOut_id);
        }

        //2222222222222222222
        BufferedReader br = null;

        try
        {
            FileInputStream fileInputStream = new FileInputStream(blastOut.getOutUrl6());
            br = new BufferedReader(new InputStreamReader(fileInputStream,"UTF-8"));

            List<BlastOutContent> BlastOutContentList = new ArrayList<BlastOutContent>();
            String s = null;
            while ((s = br.readLine()) != null) {// 使用readLine方法，一次读一行
                try
                {
                    String[] values = s.split("\\s+");

                    BlastOutContent blastOutContent = new BlastOutContent();
                    blastOutContent.setValue1(values[0]);
                    blastOutContent.setValue2(values[1]);
                    blastOutContent.setValue3(values[2]);
                    blastOutContent.setValue4(values[3]);
                    blastOutContent.setValue5(values[4]);
                    blastOutContent.setValue6(values[5]);
                    blastOutContent.setValue7(values[6]);
                    blastOutContent.setValue8(values[7]);
                    blastOutContent.setValue9(values[8]);
                    blastOutContent.setValue10(values[9]);
                    blastOutContent.setValue11(values[10]);
                    blastOutContent.setStrValue11(new BigDecimal(values[10]).toPlainString());
                    blastOutContent.setValue12(values[11]);
                    blastOutContent.setBlastOutId(blastOut.getId());

                    BlastOutContentList.add(blastOutContent);
                }
                catch (Exception e) {
                    // TODO: handle exception
                }
            }

            if(BlastOutContentList.size() > 0)
            {
                // blastOutContentService.insertBatch(BlastOutContentList);
                sqLiteUtils.blastOutContent_insert(BlastOutContentList);
            }
        }
        catch (Exception e) {
            // TODO: handle exception
            e.printStackTrace();
        }
        finally {
            if(br != null)
            {
                try {
                    br.close();
                } catch (IOException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        }

        return blastOut.getId();
    }


    /**
     *
     * @param plant 搜索条件：物种信息
     * @param gene 搜索条件：基因信息
     * @param hmmEvalue 搜索条件：hmm的evalue
     * @param outFilePath 搜索过程中产生的所有结果临时文件的存放位置
     * @return
     * @throws Exception
     */
    private static Map<String, List<Long>> hmmSearch(Plant plant, Gene gene, String hmmEvalue, String outFilePath) throws Exception
    {
        String hmmPath = SystemUtils.getHmmPath(MainActivity.class);// + "src" + File.separator;
        //存放所有hmm的运行结果
        Map<String, List<Long>> hmmOutIDMap = new HashMap<String, List<Long>>();

        String[] domainTypes = gene.getDomainTypes().split(",");
        for(String domainType : domainTypes)
        {
            List<Long> hmmOutIdList = new ArrayList<>();//临时存放每一个结构域分类下的所有结构域id集合

            GeneDomain domain = new GeneDomain();
            domain.setDomainType(Integer.parseInt(domainType));
            domain.setGeneId(gene.getId());
            //EntityWrapper<GeneDomain> wrapper = new EntityWrapper<GeneDomain>(domain);
            List<GeneDomain> geneDomains = sqLiteUtils.selectGeneDomainList(domain);
            LogUtils.debugLog(geneDomains.size()+"");

            if(geneDomains == null || geneDomains.size() == 0)
            {
                continue;
            }

            for(GeneDomain geneDomain : geneDomains)
            {
                //hmmsearch需要输出的文件名称
                String outFileName_domtblout = outFilePath + "/" + plant.getScientificName() + "_" + geneDomain.getDomain() + ".domtblout";
                String outFileName_out = outFilePath + "/" + plant.getScientificName() + "_" + geneDomain.getDomain() + ".out";

                try{
//                    ClassLoader classLoader = MainActivity.class.getClassLoader();
                    // 获取资源文件夹的URL

                    String baseFilePath = SystemUtils.getPath(MainActivity.class);
                    String hmm_file_path = baseFilePath + File.separator + "data" + File.separator + "plantdev" + geneDomain.getDomainUrl();
                    File hmm_file_url = new File(hmm_file_path);

                    String txt_file_path = baseFilePath + File.separator + "data" + File.separator + "plantdev" + geneDomain.getDomainTxtUrl();
                    File txt_file_url = new File(txt_file_path);

//                    URL hmm_file_url = classLoader.getResource("data/plantdev" +geneDomain.getDomainUrl());
//                    URL txt_file_url = classLoader.getResource("data/plantdev" +geneDomain.getDomainTxtUrl());
                    // LogUtils.debugLog("获取资源文件目录:"+resourceFolderPath);

                    //如果存在hmm文件或者生成hmm文件对应的txt文件，才需要进行hmmsearch搜索，如果两个都不存在，说明不需要hmmsearch搜索
                    if(!hmm_file_url.exists() && !txt_file_url.exists())
                    {
                        continue;
                    }

                    String fa_file_path = plant.getSequenceUrl();

                    //如果hmm文件不存在并且对应的txt文件存在时，需要通过txt文件生成结构域对应的hmm文件
                    if(!hmm_file_url.exists()) {
                        LogUtils.debugLog("Error: the text file corresponding to hmm is missing!");
                        //hmmsearch的输入条件
//                        String hmm_file_path = hmm_file_url.getPath();
//                        String txt_file_path = txt_file_url.getPath();
                        List<String> cmd3 = new ArrayList<>(Arrays.asList(
                                hmmPath + "hmmbuild" + SystemUtils.hmmExe(),
                                hmm_file_path, txt_file_path));
                        LogUtils.debugLog("run cmd3:" + cmd3);
                        Process proc3 = new ProcessBuilder(cmd3).start();
                        //等到程序运行结束
                        if(proc3.waitFor()==0){
                            //---------------------hmmsearch –domtblout Abialb_PF00319.domtblout -o Abialb_PF00319.out PF00319.hmm Abialb.pep.fa
                            List<String> cmd4 = new ArrayList<>(Arrays.asList(
                                    hmmPath + "hmmsearch" + SystemUtils.hmmExe(),
                                    "-E", hmmEvalue, "--domtblout", outFileName_domtblout,
                                    "-o", outFileName_out, hmm_file_path, fa_file_path));
                            LogUtils.debugLog("run cmd4:" + cmd4);
                            Process proc4 = new ProcessBuilder(cmd4).start();
                            //等到程序运行结束
                            if(proc4.waitFor()==0){

                                //***********************对hmmsearch搜索的结果进行存储操作************************************//
                                HmmOut hmmOut = new HmmOut();
                                hmmOut.setGeneId(gene.getId());
                                hmmOut.setPlantId(plant.getId());
                                hmmOut.seteValue(hmmEvalue.toString());
                                hmmOut.setDomainType(Integer.parseInt(domainType));
                                hmmOut.setDomainId(geneDomain.getId());
                                hmmOut.setDomainName(geneDomain.getDomain());
                                hmmOut.setOutUrl1(outFileName_domtblout);
                                hmmOut.setOutUrl2(outFileName_out);
                                Long hmmOutId = saveHmmOut(hmmOut);

                                hmmOutIdList.add(hmmOutId);
                                //***********************对hmmsearch搜索的结果进行存储操作************************************//
                            }
                        }
                    }
                    else
                    {
                        //---------------------hmmsearch –domtblout Abialb_PF00319.domtblout -o Abialb_PF00319.out PF00319.hmm Abialb.pep.fa
                        List<String> cmd4 = new ArrayList<>(Arrays.asList(
                                hmmPath + "hmmsearch" + SystemUtils.hmmExe(),
                                "-E", hmmEvalue, "--domtblout", outFileName_domtblout,
                                "-o", outFileName_out, hmm_file_path, fa_file_path));
                        LogUtils.debugLog("run cmd4:" + cmd4);
                        Process proc4 = new ProcessBuilder(cmd4).start();
                        //等到程序运行结束
                        if(proc4.waitFor()==0){

                            //***********************对hmmsearch搜索的结果进行存储操作************************************//
                            HmmOut hmmOut = new HmmOut();
                            hmmOut.setGeneId(gene.getId());
                            hmmOut.setPlantId(plant.getId());
                            hmmOut.seteValue(hmmEvalue.toString());
                            hmmOut.setDomainType(Integer.parseInt(domainType));
                            hmmOut.setDomainId(geneDomain.getId());
                            hmmOut.setDomainName(geneDomain.getDomain());
                            hmmOut.setOutUrl1(outFileName_domtblout);
                            hmmOut.setOutUrl2(outFileName_out);
                            Long hmmOutId = saveHmmOut(hmmOut);

                            hmmOutIdList.add(hmmOutId);
                            //***********************对hmmsearch搜索的结果进行存储操作************************************//
                        }

                        LogUtils.debugLog("cmd4执行结果"+hmmOutIdList.size());
                    }




                }catch (Exception e){
                    e.printStackTrace();
                }


            }//end geneDomains

            hmmOutIDMap.put(domainType, hmmOutIdList);
        }//end geneDomainTypes

        return hmmOutIDMap;
    }

    private static Long saveHmmOut(HmmOut hmmOut)
    {
        Long hmmOutId = sqLiteUtils.hmmOut_insert(hmmOut);
        if(hmmOutId != null){
            hmmOut.setId(hmmOutId);
        }

        //2222222222222222222
        BufferedReader br = null;

        try
        {
            br = new BufferedReader(new InputStreamReader(new FileInputStream(hmmOut.getOutUrl1()),"UTF-8"));

            List<HmmOutContent> hmmOutContentList = new ArrayList<HmmOutContent>();
            String s = null;
            while ((s = br.readLine()) != null) {// 使用readLine方法，一次读一行
                try
                {
                    if(!s.startsWith("#"))
                    {
                        String[] values = s.split("\\s+");

                        HmmOutContent hmmOutContent = new HmmOutContent();
                        hmmOutContent.setValue1(values[0]);
                        hmmOutContent.setValue2(values[1]);
                        hmmOutContent.setValue3(values[2]);
                        hmmOutContent.setValue4(values[3]);
                        hmmOutContent.setValue5(values[4]);
                        hmmOutContent.setValue6(values[5]);
                        hmmOutContent.setValue7(values[6]);
                        hmmOutContent.setStrValue7(new BigDecimal(values[6]).toPlainString());
                        hmmOutContent.setValue8(values[7]);
                        hmmOutContent.setValue9(values[8]);
                        hmmOutContent.setValue10(values[9]);
                        hmmOutContent.setValue11(values[10]);
                        hmmOutContent.setValue12(values[11]);
                        hmmOutContent.setValue13(values[12]);
                        hmmOutContent.setValue14(values[13]);
                        hmmOutContent.setValue15(values[14]);
                        hmmOutContent.setValue16(values[15]);
                        hmmOutContent.setValue17(values[16]);
                        hmmOutContent.setValue18(values[17]);
                        hmmOutContent.setValue19(values[18]);
                        hmmOutContent.setValue20(values[19]);
                        hmmOutContent.setValue21(values[20]);
                        hmmOutContent.setValue22(values[21]);
                        hmmOutContent.setValue23(values[22]);
                        hmmOutContent.setHmmOutId(hmmOut.getId());

                        hmmOutContentList.add(hmmOutContent);
                    }
                }
                catch (Exception e) {
                    // TODO: handle exception
                    e.printStackTrace();
                }
            }

            LogUtils.debugLog("cmd4执行结果"+hmmOutContentList.size());

            if(hmmOutContentList.size() > 0)
            {
                sqLiteUtils.hmmOutContent_insert(hmmOutContentList);
            }
        }
        catch (Exception e) {
            // TODO: handle exception
            e.printStackTrace();
        }
        finally {
            if(br != null)
            {
                try {
                    br.close();
                } catch (IOException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        }

        return hmmOut.getId();
    }


    /**
     *
     * @param hmmEvalue 搜索条件：hmm的evalue
     * @return
     * @throws Exception
     */
    private static Map<String, HmmOutContentVO> getHmmSearchContent(Map<String, List<Long>> hmmOutIDMap, String[] domainTypes, int relation, String hmmEvalue, String geneName) throws Exception
    {
        //2、hmmsearch的搜索结果
        //存放匹配结构的容器
        Map<String, HmmOutContentVO> hmmsearchResult = new HashMap<String, HmmOutContentVO>();

        if(domainTypes.length == 1)//结构域不存在分类，或 和 并 的关系是针对结构域
        {
            LogUtils.debugLog("结构域不存在分类，或 和 并 的关系是针对结构域");
            List<Long> hmmOutIDS = hmmOutIDMap.get(domainTypes[0]);
            if(hmmOutIDS != null && hmmOutIDS.size() > 0)
            {
                // v6.2 修订(客户复核反馈): v5把"和"关系改成OR是规则理解反了, 撤销。
                // 规则权威来源《基因结构域信息表格.xlsx》: BLAST+HMMER 多PF基因"关系为和"=必须含**所有**结构域,
                // 缺失任一结构域的蛋白不得出现在结果文件中(客户原话: AGO1有6个结构域, 只有6域齐全的需要保留)。
                // 客户反馈#6(结果文件Pfam列全null)的真正根因是当时 data/plantdev 与内嵌DB脱节、
                // hmmsearch 拿不到证据, 而非AND过严; v6.1 已对齐数据, AND 恢复后 null 行自然消失。
                // relation语义: 0=或(并集; 实际对应"只用BLAST"的基因, 无hmm文件时自然走不到); 1=和(AND, 全部结构域命中)
                if(relation == 0)
                {
                    List<HmmOutContentVO> hmmOutContentVOList = sqLiteUtils.selectHmmOutContentUnionList(hmmOutIDS, hmmEvalue);

                    for(HmmOutContentVO hmmOutContentVO : hmmOutContentVOList)
                    {
                        hmmsearchResult.put(hmmOutContentVO.getValue1(), hmmOutContentVO);
                    }
                }
                else //表示并的关系
                {
                    List<HmmOutContent> hmmOutContentList = sqLiteUtils.selectHmmOutContentList(hmmOutIDS.get(0), "", hmmEvalue);//第一个作为基准
                    for(HmmOutContent hmmOutContent : hmmOutContentList)
                    {
                        HmmOutContentVO vo = new HmmOutContentVO();
                        vo.setValue1(hmmOutContent.getValue1());
                        vo.setMaxValue7(hmmOutContent.getValue7());
                        vo.setMinValue7(hmmOutContent.getValue7());
                        vo.setMaxValue8(hmmOutContent.getValue8());
                        vo.setMinValue8(hmmOutContent.getValue8());

                        int count = 0;
                        for(Long hmmOutId : hmmOutIDS)
                        {
                            List<HmmOutContent> sameHmmOutContentList = sqLiteUtils.selectHmmOutContentList(hmmOutId, hmmOutContent.getValue1(), hmmEvalue);//第一个作为基准
                            // v6.2: domtblout 按"结构域比对次数"逐行入库, 行数 = 该蛋白命中此结构域的次数;
                            // 《基因结构域信息表格.xlsx》标注"xx需要有两个"的基因, 要求该结构域出现次数 >= 2
                            int minCount = 1;
                            if(sameHmmOutContentList != null && !sameHmmOutContentList.isEmpty())
                            {
                                Map<String, Integer> needMap = Constant.GENE_DOMAIN_MIN_COUNT.get(geneName);
                                if(needMap != null)
                                {
                                    String pf = sameHmmOutContentList.get(0).getValue4();
                                    if(pf != null)
                                    {
                                        pf = pf.replace("_seed", "");
                                        Integer need = needMap.get(pf);
                                        if(need != null) { minCount = need.intValue(); }
                                    }
                                }
                            }
                            if(sameHmmOutContentList != null && sameHmmOutContentList.size() >= minCount)
                            {
                                count++;

                                for(HmmOutContent content : sameHmmOutContentList)
                                {
                                    if(StringUtils.isNotEmpty(vo.getPfamAccession()))
                                    {
                                        if(!(vo.getPfamAccession().contains(content.getValue4())))
                                        {
                                            vo.setPfamAccession(vo.getPfamAccession() + ", " + content.getValue4());
                                        }
                                    }
                                    else
                                    {
                                        vo.setPfamAccession(content.getValue4());
                                    }

                                    try
                                    {
                                        vo.setMaxValue7(new BigDecimal(content.getValue7()).max(new BigDecimal(vo.getMaxValue7())).toString());
                                        vo.setMinValue7(new BigDecimal(content.getValue7()).min(new BigDecimal(vo.getMinValue7())).toString());
                                        vo.setMaxValue8(new BigDecimal(content.getValue8()).max(new BigDecimal(vo.getMaxValue8())).toString());
                                        vo.setMinValue8(new BigDecimal(content.getValue8()).min(new BigDecimal(vo.getMinValue8())).toString());
                                    }
                                    catch (Exception e) {
                                        // TODO: handle exception
                                    }
                                }
                            }
                        }

                        if(count == hmmOutIDS.size())
                        {
                            hmmsearchResult.put(vo.getValue1(), vo);
                        }
                    }
                }
            }

        }
        else//结构域存在分类，或 和 并 的关系是针对结构域的分类层面
        {
            LogUtils.debugLog("构造每一个结构域的并集数据");
            //构造每一个结构域的并集数据
            Map<String, List<HmmOutContentVO>> hmmOutContentVOMap = new HashMap<String, List<HmmOutContentVO>>();
            for(String domainType : domainTypes)
            {
                List<Long> hmmOutIDS = hmmOutIDMap.get(domainType);

                //获取每一个结构域分类的并集
                List<HmmOutContentVO> hmmOutContentVOList = sqLiteUtils.selectHmmOutContentUnionList(hmmOutIDS, hmmEvalue);

                hmmOutContentVOMap.put(domainType, hmmOutContentVOList);
            }

            /////////////////////////////////////////////////////////////////////////////////////////////////////////////

            //按照关系进行数据整理
            // v6.2: 与单分类分支一致, 恢复"和"=AND语义(v5改成OR属规则理解错误)
            if(relation == 0)
            {
                LogUtils.debugLog("表示或的关系");
                Set set = hmmOutContentVOMap.keySet();
                for(Object o : set)
                {
                    List<HmmOutContentVO> hmmOutContentVOList = hmmOutContentVOMap.get(o);

                    for(HmmOutContentVO hmmOutContentVO : hmmOutContentVOList)
                    {
                        HmmOutContentVO vo = hmmsearchResult.get(hmmOutContentVO.getValue1());
                        if(vo != null)
                        {
                            if(StringUtils.isNotEmpty(vo.getPfamAccession()))
                            {
                                if(!(vo.getPfamAccession().contains(hmmOutContentVO.getPfamAccession())))
                                {
                                    vo.setPfamAccession(vo.getPfamAccession() + ", " + hmmOutContentVO.getPfamAccession());
                                }
                            }
                            else
                            {
                                vo.setPfamAccession(hmmOutContentVO.getPfamAccession());
                            }

                            try
                            {
                                vo.setMaxValue7(new BigDecimal(hmmOutContentVO.getMaxValue7()).max(new BigDecimal(vo.getMaxValue7())).toString());
                                vo.setMinValue7(new BigDecimal(hmmOutContentVO.getMinValue7()).min(new BigDecimal(vo.getMinValue7())).toString());
                                vo.setMaxValue8(new BigDecimal(hmmOutContentVO.getMaxValue8()).max(new BigDecimal(vo.getMaxValue8())).toString());
                                vo.setMinValue8(new BigDecimal(hmmOutContentVO.getMinValue8()).min(new BigDecimal(vo.getMinValue8())).toString());
                            }
                            catch (Exception e) {
                                // TODO: handle exception
                            }
                        }
                        else
                        {
                            hmmsearchResult.put(hmmOutContentVO.getValue1(), hmmOutContentVO);
                        }
                    }
                }
            }
            else //表示并的关系
            {
                LogUtils.debugLog("表示并的关系");
                List<HmmOutContentVO> base_hmmOutContentVOList = hmmOutContentVOMap.get(domainTypes[0]);//取容器中第一组数据作为基准

                LogUtils.debugLog("base_hmmOutContentVOList.Size():"+base_hmmOutContentVOList.size());

                for(HmmOutContentVO vo : base_hmmOutContentVOList)
                {
                    int count = 0;
                    Set set = hmmOutContentVOMap.keySet();
                    for(Object o : set)
                    {
                        List<HmmOutContentVO> hmmOutContentVOList = hmmOutContentVOMap.get(o);

                        boolean isHas = false;
                        for(HmmOutContentVO hmmOutContentVO : hmmOutContentVOList)
                        {
                            if(hmmOutContentVO.getValue1().equals(vo.getValue1()))
                            {
                                if(StringUtils.isNotEmpty(vo.getPfamAccession()))
                                {
                                    if(!(vo.getPfamAccession().contains(hmmOutContentVO.getPfamAccession())))
                                    {
                                        vo.setPfamAccession(vo.getPfamAccession() + ", " + hmmOutContentVO.getPfamAccession());
                                    }
                                }
                                else
                                {
                                    vo.setPfamAccession(hmmOutContentVO.getPfamAccession());
                                }

                                try
                                {
                                    vo.setMaxValue7(new BigDecimal(hmmOutContentVO.getMaxValue7()).max(new BigDecimal(vo.getMaxValue7())).toString());
                                    vo.setMinValue7(new BigDecimal(hmmOutContentVO.getMinValue7()).min(new BigDecimal(vo.getMinValue7())).toString());
                                    vo.setMaxValue8(new BigDecimal(hmmOutContentVO.getMaxValue8()).max(new BigDecimal(vo.getMaxValue8())).toString());
                                    vo.setMinValue8(new BigDecimal(hmmOutContentVO.getMinValue8()).min(new BigDecimal(vo.getMinValue8())).toString());

                                }
                                catch (Exception e) {
                                    // 值的有无，不影响结果
                                }

                                isHas = true;
                            }
                        }

                        if(isHas)
                        {
                            count++;
                        }
                    }

                    if(count == hmmOutContentVOMap.size())
                    {
                        hmmsearchResult.put(vo.getValue1(), vo);
                    }
                }
            }
        }

        return hmmsearchResult;
    }


    private static Long saveSearchResult(PscgSearchCustom pscgSearch, List<BlastOutContentVO> blastOutContentVOList, Map<String, HmmOutContentVO> hmmsearchResult,String outFilePath, int relation)
    {
        LogUtils.debugLog(blastOutContentVOList.toString());
        LogUtils.debugLog(hmmsearchResult.toString());

        sqLiteUtils.pscgSearchCustom_insert(pscgSearch);

        //构造基因名称对应的容器map
        Map<String, String> arabidopsisNameMap = new HashMap<>();
        List<Gene> geneList = sqLiteUtils.gene_selectById(null);
        if(geneList != null && geneList.size() > 0)
        {
            for(Gene gene : geneList)
            {
                arabidopsisNameMap.put(gene.getProteinId(), gene.getName());
            }
        }

        List<PscgSearchResultCustom> outResult = new ArrayList<PscgSearchResultCustom>();
        if(blastOutContentVOList != null && blastOutContentVOList.size() > 0)
        {
            for(BlastOutContentVO blastOutContentVO : blastOutContentVOList)
            {

                // v5(客户反馈#6): 左连接语义——BLAST命中行全保留, 有结构域证据则填Pfam/Hmm列
                HmmOutContentVO hmmOutContentVO = (hmmsearchResult != null && blastOutContentVO.getValue2() != null) ? hmmsearchResult.get(blastOutContentVO.getValue2()) : null;
                if(hmmOutContentVO != null)
                {
                            PscgSearchResultCustom pscgSearchResult = new PscgSearchResultCustom();
                            pscgSearchResult.setProtein(blastOutContentVO.getValue2());
                            pscgSearchResult.setArabidopsis(blastOutContentVO.getArabidopsis());
                            pscgSearchResult.setArabidopsisShortName(arabidopsisNameMap.get(blastOutContentVO.getArabidopsis()));
                            pscgSearchResult.setBlastIdentity(blastOutContentVO.getMinValue3().toString());
                            if(blastOutContentVO.getMinValue11().equals(blastOutContentVO.getMaxValue11()))
                            {
//                                pscgSearchResult.setBlastEvalue(blastOutContentVO.getValue11());
                                pscgSearchResult.setBlastEvalue(formatBigDecimal(new BigDecimal(blastOutContentVO.getMinValue11()), 2));
                            }
                            else
                            {
                                pscgSearchResult.setBlastEvalue(formatBigDecimal(new BigDecimal(blastOutContentVO.getMinValue11()), 2) + "~" + formatBigDecimal(new BigDecimal(blastOutContentVO.getMaxValue11()), 2));
                            }

                            if(blastOutContentVO.getMinValue12().equals(blastOutContentVO.getMaxValue12()))
                            {
                                pscgSearchResult.setBlastBitScore(blastOutContentVO.getMinValue12().toString());
                            }
                            else
                            {
                                pscgSearchResult.setBlastBitScore(blastOutContentVO.getMinValue12() + "~" + blastOutContentVO.getMaxValue12());
                            }

                            if(StringUtils.isNotEmpty(hmmOutContentVO.getPfamAccession()))
                            {
                                // v5: 统一分隔符为", "(SQL group_concat默认","), 与历史输出格式一致
                                pscgSearchResult.setHmmPfamAccession(hmmOutContentVO.getPfamAccession().replace("_seed", "").replaceAll(",\\s*", ", "));
                            }

                            if(hmmOutContentVO.getMinValue7().equals(hmmOutContentVO.getMaxValue7()))
                            {
//                                pscgSearchResult.setHmmEvalue(hmmOutContentVO.getMinValue7().toString());
                                pscgSearchResult.setHmmEvalue(formatBigDecimal(new BigDecimal(hmmOutContentVO.getMinValue7()), 2));
                            }
                            else
                            {
//                                pscgSearchResult.setHmmEvalue(hmmOutContentVO.getMinValue7() + "~" + hmmOutContentVO.getMaxValue7());
                                pscgSearchResult.setHmmEvalue(formatBigDecimal(new BigDecimal(hmmOutContentVO.getMinValue7()), 2) + "~" + formatBigDecimal(new BigDecimal(hmmOutContentVO.getMaxValue7()), 2));
                            }

                            if(hmmOutContentVO.getMinValue8().equals(hmmOutContentVO.getMaxValue8()))
                            {
                                pscgSearchResult.setHmmScore(hmmOutContentVO.getMinValue8().toString());
                            }
                            else
                            {
                                pscgSearchResult.setHmmScore(hmmOutContentVO.getMinValue8() + "~" + hmmOutContentVO.getMaxValue8());
                            }

                            pscgSearchResult.setPscgSearchId(pscgSearch.getId());

                            outResult.add(pscgSearchResult);
                }
                else if(relation == 0)//v6.2: 无结构域证据的BLAST行仅在"只用BLAST"基因(relation=0)时保留;
                {//                  BLAST+HMMER基因(关系为"和")缺失结构域的蛋白不得出现在结果文件中,
                    //                  直接丢弃该行(客户原话: 只有第一个/结构域齐全的需要保留, 其他缺失的不应该在结果文件里)
                    PscgSearchResultCustom pscgSearchResult = new PscgSearchResultCustom();
                    pscgSearchResult.setProtein(blastOutContentVO.getValue2());
                    pscgSearchResult.setArabidopsis(blastOutContentVO.getArabidopsis());
                    pscgSearchResult.setArabidopsisShortName(arabidopsisNameMap.get(blastOutContentVO.getArabidopsis()));
                    pscgSearchResult.setBlastIdentity(blastOutContentVO.getMinValue3().toString());

                    if(blastOutContentVO.getMinValue11().equals(blastOutContentVO.getMaxValue11()))
                    {
                        pscgSearchResult.setBlastEvalue(formatBigDecimal(new BigDecimal(blastOutContentVO.getMinValue11()), 2));
                    }
                    else
                    {
                        pscgSearchResult.setBlastEvalue(formatBigDecimal(new BigDecimal(blastOutContentVO.getMinValue11()), 2) + "~" + formatBigDecimal(new BigDecimal(blastOutContentVO.getMaxValue11()), 2));
                    }

                    if(blastOutContentVO.getMinValue12().equals(blastOutContentVO.getMaxValue12()))
                    {
                        pscgSearchResult.setBlastBitScore(blastOutContentVO.getMinValue12().toString());
                    }
                    else
                    {
                        pscgSearchResult.setBlastBitScore(blastOutContentVO.getMinValue12() + "~" + blastOutContentVO.getMaxValue12());
                    }

                    pscgSearchResult.setPscgSearchId(pscgSearch.getId());

                    outResult.add(pscgSearchResult);
                }
            }
        }

        // v6.2: 撤销 v4 的"-e2 显式时按 Pfam 证据过滤行"补丁块。
        // 该块是为掩盖"HMM基因无结构域证据时回退输出BLAST行"的历史缺陷打的补丁；
        // v6.2 已在行构建处按 relation 正确处理（HMM基因证据不足的行不再生成，
        // "只用BLAST"基因不受 -e2 影响），该块失去意义且会误删"只用BLAST"基因的行，故整体移除。
        // -e2 的语义回归纯粹：作为 hmmsearch 的 E-value 阈值参与"和"关系判定。

        if(outResult.size() > 0)
        {
            if(pscgSearch.getGeneId() <= 980)
            {
                if(outResult.size() > 0){
                    sqLiteUtils.pscgSearchResultCustom_insert(outResult);
                }
            }
            else
            {
                List<PscgSearchResultCustom> insertList = new ArrayList<>();
                for(PscgSearchResultCustom pscgSearchResult : outResult)
                {
                    if(StringUtils.isNotEmpty(pscgSearchResult.getHmmPfamAccession()))
                    {
                        insertList.add(pscgSearchResult);
                    }
                }

                outResult = insertList;

                if(outResult.size() > 0){
                    sqLiteUtils.pscgSearchResultCustom_insert(insertList);
                }
            }
        }

        /**
         * 输出最终结果
         */
        String filename = outFilePath + File.separator + "Result.txt";
        WriterUtils.writeToFile(filename,outResult);

        // 汇总结果
        allOutResult.addAll(outResult);

        return pscgSearch.getId();
    }



    private static String formatBigDecimal(BigDecimal x, int scale) {
        if(x.compareTo(new BigDecimal(0)) == 0){
            return  "0";
        }
        NumberFormat formatter = new DecimalFormat("0.0E0");
        formatter.setRoundingMode(RoundingMode.HALF_UP);
        formatter.setMinimumFractionDigits(scale);
        return formatter.format(x);
    }

}
