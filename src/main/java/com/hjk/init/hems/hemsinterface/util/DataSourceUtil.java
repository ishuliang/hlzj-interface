package com.hjk.init.hems.hemsinterface.util;

import java.sql.*;

/**
 * @description
 * @Author shiminghui
 * @date 2023/8/7 23:31
 */
public class DataSourceUtil {

    final static Connection con;

    static {
        Connection connection = null;
        try {
            // 数据库连接参数
            final String JDBC_URL = "jdbc:sqlserver://172.16.0.40:1433;DatabaseName=hjwpeis";
            final String DB_USER_NAME = "tjpdf";
            final String DB_USER_PASS = "tjpdf";

            // 注册驱动
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver").newInstance();

            // 获取连接
            connection = DriverManager.getConnection(JDBC_URL, DB_USER_NAME, DB_USER_PASS);
        } catch (Exception e) {
            System.out.println(">>>>>>>>>>>>>>>>>>>>>获取数据库连接失败>>>>>>>>>>>>>>>>>>>>>>>>");
        }
        con = connection;
    }

    /**
     * 根据报告id查询pdf
     *
     * @param reportId
     * @return
     * @throws SQLException
     */
    public static String getPdfPath(String reportId) throws SQLException {
        // 执行SQL
        String sql = "SELECT  pdf_path FROM dbo.view_report_pdf where exam_num = '" + reportId + "'";
        System.out.println(sql);

        // 创建Statement数据库操作对象，执行sql
        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery(sql);

        // 如果rs.next()方法的返回值为true，代表存在下一行数据
        while (rs.next()) {
            // rs则移动游标（指向标），操作下一行，rs.getXXX()方法，则开始读取游标只读取游标指向的行
            return rs.getString(1);
        }
        return null;
    }
}
