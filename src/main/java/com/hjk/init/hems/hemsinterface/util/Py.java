package com.hjk.init.hems.hemsinterface.util;

import org.apache.commons.lang3.StringUtils;

/**
 * @author lan
 * @date 2020/9/18
 */
public final class Py {


    private static final char[] CHAR_TABLE = {'啊', '芭', '擦', '搭', '蛾', '发', '噶', '哈', '哈', '击', '喀', '垃', '妈', '拿', '哦', '啪', '期', '然', '撒', '塌', '塌', '塌', '挖', '昔', '压', '匝',};

    private static final int[] TABLE = new int[27];

    private static final char[] INITIAL_TABLE = {'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'h', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't', 't', 't', 'w', 'x', 'y', 'z',};

    static {
        for (int i = 0; i < 26; i++) {
            TABLE[i] = gbValue(CHAR_TABLE[i]);
        }
        TABLE[26] = 63486;
    }


    public static String codeOf(String sourceStr) {
        if(StringUtils.isBlank(sourceStr)){
          return null;
        }
        StringBuilder r = new StringBuilder();
        int len = sourceStr.length();
        int i;
        try {
            for (i = 0; i < len; i++) {
                r.append(char2Initial(sourceStr.charAt(i)));
            }
        } catch (Exception e) {
            r = new StringBuilder();
            e.printStackTrace();
        }
        return r.toString().toUpperCase();
    }

    private static char char2Initial(char ch) {
        if (ch >= 'a' && ch <= 'z') {
            return (char) (ch - 'a' + 'A');
        }
        if (ch >= 'A' && ch <= 'Z') {
            return ch;
        }
        int gb = gbValue(ch);
        if ((gb < 45217) || (gb > 63486)) {
            return ch;
        }
        int i;
        for (i = 0; i < 26; i++) {
            if ((gb >= TABLE[i]) && (gb < TABLE[i + 1])) {
                break;
            }
        }
        if (gb == 63486) {
            i = 25;
        }
        return INITIAL_TABLE[i];
    }

    private static int gbValue(char ch) {
        String str = "";
        str += ch;
        try {
            byte[] bytes = str.getBytes("GB2312");
            if (bytes.length < 2) {
                return 0;
            }
            return (bytes[0] << 8 & 0xff00) + (bytes[1] & 0xff);
        } catch (Exception e) {
            return 0;
        }
    }

}
