package com.hjk.init.hems.hemsinterface.service.mianyang;

import com.hjk.init.hems.hemsinterface.domain.dto.mianyang.QualityCrisisRecord;
import com.hjk.init.hems.hemsinterface.mapper.wj.mianyang.QualityCrisisMapper;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

public class QualityCrisisServiceTest {
    private QualityCrisisMapper mapper;
    private QualityCrisisService service;

    @Before
    public void setUp() {
        mapper = mock(QualityCrisisMapper.class);
        service = new QualityCrisisService();
        ReflectionTestUtils.setField(service, "qualityCrisisMapper", mapper);
    }

    @Test
    public void rejectsInvalidPatientId() {
        for (Integer id : Arrays.asList(null, 0, -1)) {
            assertThatThrownBy(() -> service.list(id)).isInstanceOf(IllegalArgumentException.class);
        }
        verifyZeroInteractions(mapper);
    }

    @Test
    public void preservesEachDetailAndItsActionIdentity() {
        QualityCrisisRecord first = new QualityCrisisRecord();
        first.setIdCheckDetail(1);
        first.setIdWarning(11);
        first.setAbnormalWarning("相同结果");
        QualityCrisisRecord second = new QualityCrisisRecord();
        second.setIdCheckDetail(2);
        second.setIdWarning(12);
        second.setAbnormalWarning("相同结果");
        List<QualityCrisisRecord> rows = Arrays.asList(first, second);
        when(mapper.selectByPatientId(99)).thenReturn(rows);
        assertThat(service.list(99)).containsExactly(first, second);
        assertThat(service.list(99).get(0).getIdWarning()).isEqualTo(11);
    }

    @Test
    public void returnsEmptyListAndPropagatesDatabaseErrors() {
        when(mapper.selectByPatientId(99)).thenReturn(Collections.emptyList());
        assertThat(service.list(99)).isEmpty();
        when(mapper.selectByPatientId(98)).thenThrow(new IllegalStateException("数据库不可用"));
        assertThatThrownBy(() -> service.list(98)).isInstanceOf(IllegalStateException.class);
    }
}
