package cn.kite3.plantproject.utils;

import cn.kite3.plantproject.entity.PscgSearchResultCustom;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WriterUtils {
    private static String nz(String s) { return s == null ? "" : s; }

    public static void writeToFile(String filename, List<PscgSearchResultCustom> outResult) {

        boolean isAppend = true;
        File file = new File(filename);
        try{
            if(!file.exists()){
                isAppend = false;
                // 创建新文件
                if (file.createNewFile()) {
                    LogUtils.debugLog("Result file created!");
                } else {
                    LogUtils.debugLog("Result file already exists.");
                }
            }

            FileWriter fileWriter = new FileWriter(filename,isAppend);
            BufferedWriter writer = new BufferedWriter(fileWriter);

            if(!isAppend){
                String header = "Protein ID\t" +
                        "Query (Arabidopsis)\t" +
                        "%identity\t" +
                        "Blast E-value\t" +
                        "Blast Bit Score\t" +
                        "Pfam Accession\t" +
                        "Hmm E-value\t" +
                        "Hmm Score\t" +
                        "Shortname";
                writer.write(header + "\n");
            }

            for (PscgSearchResultCustom item : outResult) {
                // v5: 空值列统一输出空串, 避免字符串拼接出字面量"null"
                String row = nz(item.getProtein()) + "\t" +
                        nz(item.getArabidopsis()) + "\t" +
                        nz(item.getBlastIdentity()) + "\t" +
                        nz(item.getBlastEvalue()) + "\t" +
                        nz(item.getBlastBitScore()) + "\t" +
                        nz(replaceKeywordsWithHMM(item.getHmmPfamAccession())) + "\t" +
                        nz(item.getHmmEvalue()) + "\t" +
                        nz(item.getHmmScore()) + "\t" +
                        nz(item.getArabidopsisShortName());
                writer.write(row + "\n");
            }

            LogUtils.debugLog("Done writing to file ："+filename);

            writer.close();
            fileWriter.close();


        }catch (Exception e){
            e.printStackTrace();
        }

    }

    public static String replaceKeywordsWithHMM(String hmmPfamAccess) {
        if(StringUtils.isNotEmpty(hmmPfamAccess)){
            String[] keywords = {"CLV3.mafft", "CLE1.maft", "CLE2.maft", "CLE3.mafft", "CLE4.mafft", "CLE5.mafft", "CLE6.mafft", "CLE7.mafft", "CLE17.mafft", "CLE19.mafft", "CLE40.mafft", "CLE41.maft", "CLE44.maft"};
            String selfConstructedHMM = "Self-constructed HMM";

            for (String keyword : keywords) {
                hmmPfamAccess = hmmPfamAccess.replace(keyword, selfConstructedHMM);
            }

            return hmmPfamAccess;
        }

        // v5(客户反馈#6连带): 无结构域证据的BLAST命中行, 该列输出空串而不是字面量"null"
        return "";
    }


    public static void writeToGeneListFile(String filename, List<PscgSearchResultCustom> outResult,String faFilePath) {

        Map<String, String> faMap = getDataMapFromFile(faFilePath);


        File file = new File(filename);
        try{
            // 创建新文件
            if (file.createNewFile()) {
                LogUtils.debugLog("Result file created!");
            } else {
                LogUtils.debugLog("Result file already exists.");
            }

            FileWriter fileWriter = new FileWriter(filename);
            BufferedWriter writer = new BufferedWriter(fileWriter);

            for (PscgSearchResultCustom item : outResult) {
                String row = ">"+item.getProtein() + "\n" + faMap.get(">"+item.getProtein());
                writer.write(row + "\n");
            }

            LogUtils.debugLog("Done writing to file ："+filename);

            writer.close();
            fileWriter.close();


        }catch (Exception e){
            e.printStackTrace();
        }

    }

    /**
     * 读取fa文件
     * @param filePath
     * @return
     */
    public static Map<String, String> getDataMapFromFile(String filePath) {
        Map<String, String> dataMap = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            String key = null;
            StringBuilder valueBuilder = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                if (line.startsWith(">")) {
                    // 将上一行的 key-value 存入 map 中
                    if (key != null) {
                        dataMap.put(key, valueBuilder.toString());
                    }
                    // 开始新的 key-value 对
                    key = line;
                    valueBuilder = new StringBuilder();
                } else {
                    // 拼接 value
                    valueBuilder.append(line);
                }
            }
            // 将最后一组 key-value 存入 map 中
            if (key != null) {
                dataMap.put(key, valueBuilder.toString());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return dataMap;
    }

}
