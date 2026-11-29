package com.hjk.init.hems.hemsinterface.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceBuilder;
import com.github.pagehelper.PageInterceptor;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import tk.mybatis.spring.annotation.MapperScan;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Properties;

/**
 * @description 医院体软数据源
 * @Author:shiminghui
 * @date:2024/5/10 14:30
 */
// 启动时需要加上这个
@ConditionalOnExpression("'${spring.datasource.wj.enabled:true}' == 'true' && !'${spring.profiles.active}'.equals('dev') && ('${hospital.name}'.equals('xiangYa') || '${hospital.name}'.equals('dongfang') || '${hospital.name}'.equals('tongRenRenMin') || '${hospital.name}'.equals('xinJiangBingTuan') || '${hospital.name}'.equals('heNanShengRenMin') || '${hospital.name}'.equals('zhouShan') || '${hospital.name}'.equals('common') || '${hospital.name}'.equals('tiaoding') || '${hospital.name}'.equals('tianfangda'))")
@MapperScan(basePackages = "com.hjk.init.**.mapper.wj",sqlSessionFactoryRef = "wjSqlSessionFactory" )
@Configuration
public class WjDataSourceConfig {

    /**
     * 返回数据库的数据源
     *
     * @return
     */
    @Bean(name = "wjDatasource")
    @ConfigurationProperties(prefix = "spring.datasource.wj")
    public DruidDataSource dataSource() {

        DruidDataSource ds = DruidDataSourceBuilder.create().build();
        /* 关键：连接属性 */
        Properties p = new Properties();
        p.setProperty("oracle.jdbc.ReadTimeout", "30000"); // 30 秒
        ds.setConnectProperties(p);
        return ds;
    }

    /**
     * 返回数据库的会话工厂
     *
     * @param ds
     * @return
     * @throws Exception
     */
    @Bean(name = "wjSqlSessionFactory")
    public SqlSessionFactory sqlSessionFactory(@Qualifier("wjDatasource") DataSource ds) throws Exception {
        SqlSessionFactoryBean bean = new SqlSessionFactoryBean();
        bean.setDataSource(ds);
        bean.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:/mapper/wj/**/*.xml"));
        bean.setPlugins(new Interceptor[]{this.getPageHelper()});
        return bean.getObject();
    }


    /**
     * 返回数据库的事务管理器
     *
     * @param ds
     * @return
     */
    @Bean(name = "wjTransactionManager")
    public DataSourceTransactionManager wjTransactionManager(@Qualifier("wjDatasource") DataSource ds) {
        return new DataSourceTransactionManager(ds);
    }

    /**
     * 分页插件
     *
     * @return
     */
    private PageInterceptor getPageHelper() {
        PageInterceptor pageHelper = new PageInterceptor();
        Properties properties = new Properties();
        //分页合理化参数，默认值为false。当该参数设置为 true 时，pageNum<=0 时会查询第一页， pageNum>pages（超过总数时），会查询最后一页。默认false 时，直接根据参数进行查询
        properties.setProperty("reasonable", "true");
        //支持通过 Mapper 接口参数来传递分页参数，默认值false，分页插件会从查询方法的参数值中，自动根据上面 params 配置的字段中取值，查找到合适的值时就会自动分页
        properties.setProperty("supportMethodsArguments", "true");
        //为了支持startPage(Object params)方法，增加了该参数来配置参数映射，用于从对象中根据属性名取值， 可以配置 pageNum,pageSize,count,pageSizeZero,reasonable，不配置映射的用默认值， 默认值为pageNum=pageNum;pageSize=pageSize;count=countSql;reasonable=reasonable;pageSizeZero=pageSizeZero
        properties.setProperty("params", "count=countSql");
        //默认值为 false，该参数对使用 RowBounds 作为分页参数时有效。 当该参数设置为 true 时，会将 RowBounds 中的 offset 参数当成 pageNum 使用，可以用页码和页面大小两个参数进行分页
        // properties.setProperty("offsetAsPageNum", "true");
        //默认值为false，该参数对使用 RowBounds 作为分页参数时有效。 当该参数设置为true时，使用 RowBounds 分页会进行 count 查询
        // properties.setProperty("rowBoundsWithCount", "false");
        //默认值为 false，当该参数设置为 true 时，如果 pageSize=0 或者 RowBounds.limit = 0 就会查询出全部的结果（相当于没有执行分页查询，但是返回结果仍然是 Page 类型
        // properties.setProperty("pageSizeZero", "true");
        pageHelper.setProperties(properties);
        return pageHelper;
    }
}