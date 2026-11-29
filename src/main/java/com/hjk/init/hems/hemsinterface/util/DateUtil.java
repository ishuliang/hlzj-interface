package com.hjk.init.hems.hemsinterface.util;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * java1.8 的新特性，解决SimpleDateFormat的线程问题<br>
 * <li>Instant代替 Date，</li>
 * <li>LocalDateTime代替 Calendar，</li>
 * <li>DateTimeFormatter 代替 SimpleDateFormat.</li> 注意：如果是共享变量，则可能会出现线程问题。<br>
 *
 * @Actor : Jixiaohu
 * @Date : 2020/2/22.
 * @Time : 19:15.
 * @Description :
 */
public class DateUtil {


    private final static SimpleDateFormat sdf = new SimpleDateFormat(
            "yyyy/MM/dd");
    public final static SimpleDateFormat yyyyMMdd = new SimpleDateFormat(
            "yyyyMMdd");
    private final static SimpleDateFormat yyyy_MM_dd = new SimpleDateFormat(
            "yyyy-MM-dd");
    private final static SimpleDateFormat yyyyMMddHHmm = new SimpleDateFormat(
            "yyyyMMddHHmm");
    private final static SimpleDateFormat yyMMddHHmm = new SimpleDateFormat(
            "yyMMddHHmm");
    private final static SimpleDateFormat HHmm = new SimpleDateFormat(
            "HHmm");

    private final static SimpleDateFormat sdf1 = new SimpleDateFormat(
            "yyyy-MM-dd HH:mm");

    private final static SimpleDateFormat sdf2 = new SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss");

    private final static SimpleDateFormat sdf3 = new SimpleDateFormat(
            "HHmm");

    private final static SimpleDateFormat yyyyMMddhhmmssSSS = new SimpleDateFormat(
            "yyyyMMddhhmmssSSS");
    /**
     * yyyy年MM月dd日HH时
     */
    public static final SimpleDateFormat yyyyMMdd_CN1 = new SimpleDateFormat("yyyy年MM月dd日");

    public static final DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");


    /**
     * yyyy-MM-dd HH:mm:ss
     */
    public static final DateTimeFormatter yyyyMMddHHmmss = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");


    /**
     * 获取当前日期
     *
     * @return 字符串yyyy-MM-dd HH:mm:ss
     * @author zero 2019/03/30
     */
    public static String getNowTime() {
        return LocalDateTime.now().format(yyyyMMddHHmmss);
    }


    /**
     * String
     * 获取当前时间yyyy-MM-dd HH:mm:ss
     * @return
     */
    public static String getCurrentDateTime() {
        return dateToString4(getCurrentDate());
    }

    public static String dateToString4(Date date) {
        try {
            return sdf2.format(date);
        } catch(Exception e) {}
        return null;
    }


    public static Date getCurrentDate() {
        return new Date(System.currentTimeMillis());
    }

    public static String lastDay(String time,SimpleDateFormat sdf) {
        return cn.hutool.core.date.DateUtil.format(cn.hutool.core.date.DateUtil.offsetDay(cn.hutool.core.date.DateUtil.parse(time, sdf), -1), sdf);
    }
}
