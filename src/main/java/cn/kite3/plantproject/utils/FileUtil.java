package cn.kite3.plantproject.utils;

import java.io.File;

public class FileUtil {

    public static String getName(String filePath) {
        if (null == filePath) {
            return null;
        } else {
            int len = filePath.length();
            if (0 == len) {
                return filePath;
            } else {
                if (isFileSeparator(filePath.charAt(len - 1))) {
                    --len;
                }

                int begin = 0;

                for(int i = len - 1; i > -1; --i) {
                    char c = filePath.charAt(i);
                    if (isFileSeparator(c)) {
                        begin = i + 1;
                        break;
                    }
                }

                return filePath.substring(begin, len);
            }
        }
    }

    public static boolean isFileSeparator(char c) {
        return '/' == c || '\\' == c;
    }

    /**
     * 传入路径，返回是否是绝对路径，是绝对路径返回true，反之
     */
    public static boolean isAbsolutePath(String path) {
        if (path.startsWith("/") || path.indexOf(":") > 0) {
            return true;
        }
        return false;
    }

    public static void deleteFolder(File folder) {
        if (folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteFolder(file);
                }
            }
        }
        folder.delete(); //删除空文件夹或文件
    }

    public static void deleteMatchingFiles(File folder, String matchString) {
        if (folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteMatchingFiles(file, matchString);
                }
            }
        } else {
            String fileName = folder.getName();
            if (fileName.contains(matchString)) {
                folder.delete();
            }
        }
    }

}
