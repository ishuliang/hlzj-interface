package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.ConclusionSevereLevelSyncDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class SyncConclusionSevereLevelTest {

    @Mock
    private SyncExamDataMapper syncExamDataMapper;

    @Mock
    private DictConclusionMapper dictConclusionMapper;

    private TestableSyncConclusionSevereLevel service;

    @Before
    public void setUp() {
        service = new TestableSyncConclusionSevereLevel();
        ReflectionTestUtils.setField(service, "syncExamDataMapper", syncExamDataMapper);
        ReflectionTestUtils.setField(service, "dictConclusionMapper", dictConclusionMapper);
    }

    @Test
    public void shouldUseMaximumPhysicalLevelAndUpdateAllChangedTrDuplicates() {
        when(syncExamDataMapper.queryConclusionSevereLevelList()).thenReturn(Arrays.asList(
                source("高血压", 2),
                source("高血压", 5),
                source(" 糖尿病 ", 6),
                source("无匹配结论", 4)
        ));
        when(dictConclusionMapper.selectAll()).thenReturn(Arrays.asList(
                trConclusion(1, "高血压", 2),
                trConclusion(2, "高血压", 4),
                trConclusion(3, "糖尿病", 3)
        ));

        service.execute();

        // 高血压体软最大等级为5，转换后为2：第一条无需更新，第二条更新为2。
        // 糖尿病体软等级为6，转换后为1。
        assertEquals(2, service.updated.size());
        assertUpdate(service.updated.get(0), 2, 2);
        assertUpdate(service.updated.get(1), 3, 1);
    }

    @Test
    public void shouldSkipInvalidSourceLevelsWithoutOverwritingTr() {
        when(syncExamDataMapper.queryConclusionSevereLevelList()).thenReturn(Arrays.asList(
                source("空等级", null),
                source("零等级", 0),
                source("超范围等级", 7)
        ));

        service.execute();

        assertEquals(Collections.emptyList(), service.updated);
    }

    private void assertUpdate(DictConclusion update, int idConclusion, int idSevereLevel) {
        assertEquals(Integer.valueOf(idConclusion), update.getIdConclusion());
        assertEquals(Integer.valueOf(idSevereLevel), update.getIdSeverelevel());
        assertNull(update.getConclusionName());
        assertNull(update.getSuggest());
        assertNull(update.getAnalysis());
    }

    private ConclusionSevereLevelSyncDTO source(String conclusionName, Integer level) {
        ConclusionSevereLevelSyncDTO dto = new ConclusionSevereLevelSyncDTO();
        dto.setConclusionName(conclusionName);
        dto.setPhysicalSevereLevel(level);
        return dto;
    }

    private DictConclusion trConclusion(int id, String conclusionName, int level) {
        DictConclusion conclusion = new DictConclusion();
        conclusion.setIdConclusion(id);
        conclusion.setConclusionName(conclusionName);
        conclusion.setIdSeverelevel(level);
        return conclusion;
    }

    private static class TestableSyncConclusionSevereLevel extends SyncConclusionSevereLevel {

        private List<DictConclusion> updated = new ArrayList<>();

        @Override
        protected void batchUpdateDictConclusionSevereLevels(List<DictConclusion> list) {
            updated = new ArrayList<>(list);
        }
    }
}
