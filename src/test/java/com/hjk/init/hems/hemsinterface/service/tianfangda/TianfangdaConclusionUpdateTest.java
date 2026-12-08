package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionSyncResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateBatchResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaConclusionViewDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianfangda.TianfangdaViewMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.DictDataServiceImpl;
import com.hjk.init.hems.hemsinterface.util.Py;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 天方达结论更新接口测试：按三方结论编码更新结论名与建议、旧名兜底、无变化跳过、未命中不新增、批量容错，
 * 以及视图同步「编码已存在但名称变了」时不重复新增。
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class TianfangdaConclusionUpdateTest {

    private static final String OPERATE_NAME = "天方达";

    @Mock
    private DictConclusionMapper dictConclusionMapper;
    @Mock
    private TianfangdaViewMapper tianfangdaViewMapper;
    @Mock
    private SqlSessionFactory trSqlSessionFactory;
    @Mock
    private SqlSession sqlSession;
    @Mock
    private DictConclusionMapper batchDictConclusionMapper;

    private DictDataServiceImpl service;

    @Before
    public void setUp() {
        // 脱离 Spring 容器构建 Example 时需要实体元数据
        EntityHelper.initEntityNameMap(DictConclusion.class, new Config());

        service = new DictDataServiceImpl();
        ReflectionTestUtils.setField(service, "dictConclusionMapper", dictConclusionMapper);
        ReflectionTestUtils.setField(service, "tianfangdaViewMapper", tianfangdaViewMapper);
        ReflectionTestUtils.setField(service, "trSqlSessionFactory", trSqlSessionFactory);
        ReflectionTestUtils.setField(service, "operateName", OPERATE_NAME);

        when(sqlSession.getMapper(DictConclusionMapper.class)).thenReturn(batchDictConclusionMapper);
        when(trSqlSessionFactory.openSession(ExecutorType.BATCH)).thenReturn(sqlSession);
    }

    @Test
    public void shouldRenameAndUpdateSuggestByCodeWhenNameNotFound() {
        DictConclusion target = conclusion(11, "高血压", "旧建议", "C001");
        // 名称优先：新名查不到 -> 再用编码兜底命中
        when(dictConclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Collections.emptyList())
                .thenReturn(Lists.newArrayList(target));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param("C001", "高血压病", "低盐低脂饮食", null));

        assertEquals(ConclusionUpdateResultDTO.ACTION_UPDATED, result.getAction());
        assertEquals(ConclusionUpdateResultDTO.MATCH_BY_CODE, result.getMatchedBy());
        assertEquals(Integer.valueOf(11), result.getIdConclusion());
        assertEquals(Integer.valueOf(1), result.getUpdateCount());
        assertEquals("高血压", result.getOldConclusionName());
        assertEquals("旧建议", result.getOldSuggest());
        assertTrue(result.getChangedFields().contains("conclusionName"));
        assertTrue(result.getChangedFields().contains("suggest"));

        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).updateSingle(captor.capture());
        DictConclusion patch = captor.getValue();
        assertEquals(Integer.valueOf(11), patch.getIdConclusion());
        assertEquals("高血压病", patch.getConclusionName());
        assertEquals(Py.codeOf("高血压病"), patch.getBriefcode());
        assertEquals("低盐低脂饮食", patch.getSuggest());
        assertEquals(Py.codeOf("低盐低脂饮食"), patch.getSuggestPinyin());
        assertEquals(OPERATE_NAME, patch.getOperatename());
        assertEquals("体软接口更新结论", patch.getNote());
        assertNotNull(patch.getOperatetime());
        assertNull("已落编码的词条不重复回填编码", patch.getThirdIdConclusion());
    }

    @Test
    public void shouldSkipWhenNameAndSuggestUnchanged() {
        DictConclusion target = conclusion(12, "高血压病", "低盐低脂饮食", "C002");
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(target));

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param("C002", "高血压病", "低盐低脂饮食", null));

        assertEquals(ConclusionUpdateResultDTO.ACTION_SKIPPED, result.getAction());
        assertEquals(Integer.valueOf(0), result.getUpdateCount());
        assertTrue("无变化不应写库", result.getChangedFields().isEmpty());
        verify(dictConclusionMapper, never()).updateSingle(any(DictConclusion.class));
    }

    @Test
    public void shouldPreferOldNameAndBackfillCode() {
        DictConclusion legacy = conclusion(13, "血脂异常", "旧建议", null);
        // 名称优先：按旧结论名直接命中，不再按编码查
        when(dictConclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(legacy));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param("C003", "血脂异常（高脂血症）", "复查血脂", "血脂异常"));

        assertEquals(ConclusionUpdateResultDTO.ACTION_UPDATED, result.getAction());
        assertEquals(ConclusionUpdateResultDTO.MATCH_BY_OLD_NAME, result.getMatchedBy());

        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).updateSingle(captor.capture());
        assertEquals("血脂异常（高脂血症）", captor.getValue().getConclusionName());
        assertEquals("历史词条无编码时借本次更新回填", "C003", captor.getValue().getThirdIdConclusion());
    }

    @Test
    public void shouldPreferNameOverCodeWhenBothMatch() {
        DictConclusion byName = conclusion(16, "高血压", "旧建议", "C016");
        DictConclusion byCode = conclusion(17, "高血压（旧）", "旧建议", "C999");
        // 第一次（旧名）命中；若按编码匹配会命中另一条
        when(dictConclusionMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(byName))
                .thenReturn(Lists.newArrayList(byCode));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param("C999", "高血压病", "新建议", "高血压"));

        assertEquals(ConclusionUpdateResultDTO.ACTION_UPDATED, result.getAction());
        assertEquals(ConclusionUpdateResultDTO.MATCH_BY_OLD_NAME, result.getMatchedBy());
        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).updateSingle(captor.capture());
        assertEquals("名称优先，应更新旧名命中的词条", Integer.valueOf(16), captor.getValue().getIdConclusion());
    }

    @Test
    public void shouldReturnNotFoundWhenNoMatchAndInsertNotAllowed() {
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param("C404", "不存在的结论", "建议", "也不存在"));

        assertEquals(ConclusionUpdateResultDTO.ACTION_NOT_FOUND, result.getAction());
        assertNull(result.getMatchedBy());
        verify(dictConclusionMapper, never()).updateSingle(any(DictConclusion.class));
        verify(dictConclusionMapper, never()).insertSelective(any(DictConclusion.class));
    }

    @Test
    public void shouldInsertWhenAllowInsert() {
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());

        ConclusionUpdateParam param = param("C500", "新结论", "新建议", null);
        param.setAllowInsert(true);
        ConclusionUpdateResultDTO result = service.updateConclusionDict(param);

        assertEquals(ConclusionUpdateResultDTO.ACTION_INSERTED, result.getAction());
        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).insertSelective(captor.capture());
        DictConclusion inserted = captor.getValue();
        assertEquals("新结论", inserted.getConclusionName());
        assertEquals("新建议", inserted.getSuggest());
        assertEquals("C500", inserted.getThirdIdConclusion());
        assertEquals(Py.codeOf("新结论"), inserted.getBriefcode());
        assertEquals(Py.codeOf("新建议"), inserted.getSuggestPinyin());
        assertEquals("体软接口新增结论", inserted.getNote());
    }

    @Test
    public void shouldRenameByOldNameWhenCodeAbsent() {
        DictConclusion legacy = conclusion(14, "高血压", "旧建议", null);
        // 不传编码：按旧结论名命中并改名
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(legacy));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param(null, "高血压病", "低盐低脂饮食", "高血压"));

        assertEquals(ConclusionUpdateResultDTO.ACTION_UPDATED, result.getAction());
        assertEquals(ConclusionUpdateResultDTO.MATCH_BY_OLD_NAME, result.getMatchedBy());
        assertNull(result.getConclusionCode());

        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).updateSingle(captor.capture());
        assertEquals("高血压病", captor.getValue().getConclusionName());
        assertEquals(Py.codeOf("高血压病"), captor.getValue().getBriefcode());
        assertNull("未传编码时不回填编码", captor.getValue().getThirdIdConclusion());
    }

    @Test
    public void shouldUpdateSuggestByNewNameWhenCodeAbsent() {
        DictConclusion target = conclusion(15, "高血压病", "旧建议", "C015");
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(target));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        ConclusionUpdateResultDTO result = service.updateConclusionDict(
                param(null, "高血压病", "新建议", null));

        assertEquals(ConclusionUpdateResultDTO.ACTION_UPDATED, result.getAction());
        assertEquals(ConclusionUpdateResultDTO.MATCH_BY_NEW_NAME, result.getMatchedBy());

        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(dictConclusionMapper).updateSingle(captor.capture());
        assertNull("名称未变化不更新名称", captor.getValue().getConclusionName());
        assertEquals("新建议", captor.getValue().getSuggest());
    }

    @Test
    public void shouldFailValidationWhenNameBlank() {
        try {
            service.updateConclusionDict(param(null, " ", "建议", "旧名"));
            fail("结论名为空应抛出业务异常");
        } catch (MyBusinessException e) {
            assertTrue(e.getMsg().contains("conclusionName"));
        }
    }

    @Test
    public void shouldContinueBatchWhenSingleItemFails() {
        DictConclusion target = conclusion(21, "高血压", "旧建议", "C101");
        when(dictConclusionMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(target));
        when(dictConclusionMapper.updateSingle(any(DictConclusion.class))).thenReturn(1);

        List<ConclusionUpdateParam> params = new ArrayList<>();
        params.add(param("C101", "高血压病", "新建议", null));
        params.add(param("C102", " ", "建议", null));

        ConclusionUpdateBatchResultDTO result = service.updateConclusionDictBatch(params);

        assertEquals(2, result.getTotal());
        assertEquals(1, result.getUpdated());
        assertEquals(1, result.getFailed());
        assertEquals(2, result.getDetails().size());
        assertEquals(ConclusionUpdateResultDTO.ACTION_FAILED, result.getDetails().get(1).getAction());
    }

    @Test
    public void shouldRenameByCodeInViewSyncInsteadOfInsert() {
        TianfangdaConclusionViewDTO view = new TianfangdaConclusionViewDTO();
        view.setConclusionCode("C900");
        view.setConclusionName("高血压病");
        view.setConclusionSuggest("低盐低脂饮食");
        when(tianfangdaViewMapper.queryConclusionListByUpdateTime(any(), any())).thenReturn(Lists.newArrayList(view));

        // 主检库里是旧名 + 同编码
        DictConclusion old = conclusion(31, "高血压", "旧建议", "C900");
        when(dictConclusionMapper.selectAll()).thenReturn(Lists.newArrayList(old));

        ConclusionSyncResultDTO result = service.syncConclusionDictFromView(null, null);

        assertEquals(1, result.getUpdateCount());
        assertEquals(0, result.getInsertCount());
        verify(dictConclusionMapper, never()).insertList(any());
        ArgumentCaptor<DictConclusion> captor = ArgumentCaptor.forClass(DictConclusion.class);
        verify(batchDictConclusionMapper).updateSingle(captor.capture());
        assertEquals("高血压病", captor.getValue().getConclusionName());
        assertEquals(Py.codeOf("高血压病"), captor.getValue().getBriefcode());
    }

    private DictConclusion conclusion(Integer id, String name, String suggest, String thirdIdConclusion) {
        DictConclusion conclusion = new DictConclusion();
        conclusion.setIdConclusion(id);
        conclusion.setConclusionName(name);
        conclusion.setSuggest(suggest);
        conclusion.setThirdIdConclusion(thirdIdConclusion);
        return conclusion;
    }

    private ConclusionUpdateParam param(String code, String name, String suggest, String oldName) {
        ConclusionUpdateParam param = new ConclusionUpdateParam();
        param.setConclusionCode(code);
        param.setConclusionName(name);
        param.setSuggest(suggest);
        param.setOldConclusionName(oldName);
        return param;
    }
}
