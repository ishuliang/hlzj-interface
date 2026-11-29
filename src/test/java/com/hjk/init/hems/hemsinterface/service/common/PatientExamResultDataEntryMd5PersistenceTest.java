package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItemSign;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExtend;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.Vocapatientconclusion;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemPictureMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExamItemSignMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExtendMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientconclusionMapper;
import com.hjk.init.hems.hemsinterface.util.RedisUtil;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PatientExamResultDataEntryMd5PersistenceTest {

    @Before
    public void setUpEntityMetadata() {
        Config config = new Config();
        EntityHelper.initEntityNameMap(VocaPatient.class, config);
        EntityHelper.initEntityNameMap(VocaPatientDepart.class, config);
        EntityHelper.initEntityNameMap(VocaPatientExamItem.class, config);
        EntityHelper.initEntityNameMap(VocaPatientFeeItem.class, config);
        EntityHelper.initEntityNameMap(VocaPatientExamItemPicture.class, config);
        EntityHelper.initEntityNameMap(VocaPatientExamItemSign.class, config);
        EntityHelper.initEntityNameMap(VocaPatientExtend.class, config);
        EntityHelper.initEntityNameMap(Vocapatientconclusion.class, config);
    }

    @Test
    public void reimportShouldPersistPrefixedBusinessMd5() throws InterruptedException {
        PatientInfoRequest request = new PatientInfoRequest();
        request.setPatientCode("2609030010");
        request.setPatientName("测试人员");
        request.setDeptInfos(Collections.emptyList());
        request.setIsCalendarData(0);

        VocaPatient existingPatient = new VocaPatient();
        existingPatient.setIdPatient(5187);
        existingPatient.setPatientCode(request.getPatientCode());
        existingPatient.setPatientThirdCode(request.getPatientCode());
        existingPatient.setThirdReportMd5("v2:outdated");
        existingPatient.setCanPushReport(0);
        existingPatient.setIsRunning(0);

        VocapatientMapper vocapatientMapper = mock(VocapatientMapper.class);
        when(vocapatientMapper.selectOneByExample(any())).thenReturn(existingPatient);

        PatientExamResultDataEntry dataEntry = spy(new PatientExamResultDataEntry());
        ReflectionTestUtils.setField(dataEntry, "vocapatientMapper", vocapatientMapper);
        ReflectionTestUtils.setField(dataEntry, "vocaPatientDepartMapper", mock(VocaPatientDepartMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocaPatientExamItemMapper", mock(VocaPatientExamItemMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocaPatientFeeItemMapper", mock(VocaPatientFeeItemMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocaPatientExtendMapper", mock(VocaPatientExtendMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocaPatientExamItemPictureMapper", mock(VocaPatientExamItemPictureMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocaPatientExamItemSignMapper", mock(VocaPatientExamItemSignMapper.class));
        ReflectionTestUtils.setField(dataEntry, "vocapatientconclusionMapper", mock(VocapatientconclusionMapper.class));
        ReflectionTestUtils.setField(dataEntry, "redisUtil", redisUtil());
        doReturn(Collections.emptySet()).when(dataEntry).saveDepartInfo(eq(5187), eq(request));
        doNothing().when(dataEntry).syncQuestionnaireFromWj(existingPatient);

        dataEntry.importPatientResult(request);

        ArgumentCaptor<VocaPatient> updateCaptor = ArgumentCaptor.forClass(VocaPatient.class);
        verify(vocapatientMapper, atLeastOnce()).updateByPrimaryKeySelective(updateCaptor.capture());
        VocaPatient finalUpdate = updateCaptor.getAllValues().get(updateCaptor.getAllValues().size() - 1);
        assertEquals(
                PatientExamResultDataEntry.prefixedMd5(
                        PatientExamResultDataEntry.buildStableDeptInfoMd5(request.getDeptInfos())),
                finalUpdate.getThirdReportMd5());
    }

    @SuppressWarnings("unchecked")
    private static RedisUtil redisUtil() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        RedisUtil redisUtil = new RedisUtil();
        ReflectionTestUtils.setField(redisUtil, "redisTemplate", redisTemplate);
        return redisUtil;
    }
}
