package com.hjk.init.hems.hemsinterface.service;

import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName AbstractSyncDictConclusion.java
 * @Description 同步字典结论
 * @createTime 2024年08月08日 08:46:00
 */
public abstract class AbstractSyncDictConclusion {

    @Resource(name = "trSqlSessionFactory")
    private SqlSessionFactory trSqlSessionFactory;

    /**
     * 使用 ExecutorType.BATCH 批量更新，不依赖 allowMultiQueries
     */
    protected void batchUpdateDictConclusions(List<DictConclusion> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        try (SqlSession sqlSession = trSqlSessionFactory.openSession(ExecutorType.BATCH)) {
            DictConclusionMapper mapper = sqlSession.getMapper(DictConclusionMapper.class);
            for (DictConclusion entity : list) {
                mapper.updateSingle(entity);
            }
            sqlSession.flushStatements();
            sqlSession.commit();
        }
    }

    /**
     * 批量更新结论重症级别，Mapper SQL只允许修改ID_SevereLevel。
     */
    protected void batchUpdateDictConclusionSevereLevels(List<DictConclusion> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        try (SqlSession sqlSession = trSqlSessionFactory.openSession(ExecutorType.BATCH)) {
            DictConclusionMapper mapper = sqlSession.getMapper(DictConclusionMapper.class);
            for (DictConclusion entity : list) {
                mapper.updateSevereLevel(entity);
            }
            sqlSession.flushStatements();
            sqlSession.commit();
        }
    }

    /**
     * 同步字典结论
     */
    public abstract void execute();
}
