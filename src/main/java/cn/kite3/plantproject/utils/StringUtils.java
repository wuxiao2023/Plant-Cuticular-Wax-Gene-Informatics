package cn.kite3.plantproject.utils;

public class StringUtils {

    public static boolean isNotEmpty(String pfamAccession) {
        return pfamAccession != null && !pfamAccession.equals("");
    }


    public static String repeat(String str, int times, String delimiter) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < times; i++) {
            builder.append(str);
            if (i < times - 1) {
                builder.append(delimiter);
            }
        }
        return builder.toString();
    }
}
