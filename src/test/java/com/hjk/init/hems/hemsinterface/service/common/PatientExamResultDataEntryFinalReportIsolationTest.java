package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * 单条患者失败不得中断 state=6/8/9 的整批拉取。
 *
 * <p>背景：绵阳现网 state=8 遇到基础资料缺失的患者抛 MyBusinessException，循环只 catch
 * InterruptedException，异常冒泡导致整任务中断、state=9 从未执行。</p>
 */
public class PatientExamResultDataEntryFinalReportIsolationTest {

    @Test
    public void singlePatientFailureShouldNotAbortRemainingPatients() {
        SyncExamDataMapper mapper = mock(SyncExamDataMapper.class);
        doReturn(Arrays.asList(code("CODE_A"), code("CODE_B"), code("CODE_C")))
                .when(mapper).queryPatientCodes(any(QueryPatientCodeRequest.class));
        doReturn(Arrays.asList(row("CODE_A", 1), row("CODE_B", 2), row("CODE_C", 3)))
                .when(mapper).queryExamResultDataByPatientCodes(anyList(), nullable(String.class), nullable(String.class));
        doReturn(Collections.emptyList())
                .when(mapper).queryExamConclusionDataByPatientCodes(anyList());

        final List<String> imported = new ArrayList<>();
        PatientExamResultDataEntry dataEntry = new PatientExamResultDataEntry() {
            @Override
            public com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient importPatientResultWithState(
                    PatientInfoRequest request, int newState) {
                if ("CODE_B".equals(request.getPatientCode())) {
                    throw new MyBusinessException(-1, "体检人年龄不能为空");
                }
                imported.add(request.getPatientCode());
                return null;
            }
        };
        ReflectionTestUtils.setField(dataEntry, "syncExamDataMapper", mapper);

        dataEntry.executeFinalReport();

        // CODE_B 抛异常不能影响 CODE_A / CODE_C，且三个状态都要跑完
        assertTrue(imported.contains("CODE_A"));
        assertTrue(imported.contains("CODE_C"));
        assertFalse(imported.contains("CODE_B"));
        assertEquals(6, imported.size()); // 2 患者 × 3 状态
    }

    @Test
    public void executeStateShouldAlsoIsolateSinglePatientFailure() {
        // 纯单测没有 Spring 上下文，tk.mybatis 的实体元数据需显式初始化，否则 new Example 抛 MapperException
        EntityHelper.initEntityNameMap(VocaPatient.class, new Config());

        SyncExamDataMapper mapper = mock(SyncExamDataMapper.class);
        doReturn(Arrays.asList(code("CODE_A"), code("CODE_B"), code("CODE_C")))
                .when(mapper).queryCanPullPatientCodes(any(QueryPatientCodeRequest.class));
        doReturn(Arrays.asList(row("CODE_A", 1), row("CODE_B", 2), row("CODE_C", 3)))
                .when(mapper).queryExamResultDataByPatientCodes(anyList(), nullable(String.class), nullable(String.class));
        doReturn(Collections.emptyList())
                .when(mapper).queryExamConclusionDataByPatientCodes(anyList());

        // tr 库查不到该患者 → shouldSyncPatientResult 放行（新患者，无MD5）
        VocapatientMapper vocapatientMapper = mock(VocapatientMapper.class);
        doReturn(null).when(vocapatientMapper).selectOneByExample(any(Example.class));

        final List<String> imported = new ArrayList<>();
        PatientExamResultDataEntry dataEntry = new PatientExamResultDataEntry() {
            @Override
            public com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient importPatientResult(
                    PatientInfoRequest request) throws InterruptedException {
                if ("CODE_B".equals(request.getPatientCode())) {
                    throw new MyBusinessException(-1, "体检人年龄不能为空");
                }
                imported.add(request.getPatientCode());
                return null;
            }
        };
        ReflectionTestUtils.setField(dataEntry, "syncExamDataMapper", mapper);
        ReflectionTestUtils.setField(dataEntry, "vocapatientMapper", vocapatientMapper);

        dataEntry.execute(4);

        assertTrue(imported.contains("CODE_A"));
        assertTrue(imported.contains("CODE_C"));
        assertFalse(imported.contains("CODE_B"));
        assertEquals(2, imported.size());
    }

    @Test
    public void businessExceptionMessageShouldBeReadable() {
        assertEquals("体检人年龄不能为空", new MyBusinessException(-1, "体检人年龄不能为空").getMessage());
    }

    private static PatientCodeResponse code(String patientCode) {
        PatientCodeResponse response = new PatientCodeResponse();
        response.setPatientCode(patientCode);
        return response;
    }

    /** patientId/科室/收费项/检查项编码在下游都按数字转换。 */
    private static ReportViewExamData row(String patientCode, int index) {
        ReportViewExamData row = new ReportViewExamData();
        row.setPatientId(String.valueOf(1000 + index));
        row.setPatientCode(patientCode);
        row.setPatientName("张三" + index);
        row.setAge("30");
        row.setSex("1");
        row.setDeptCode("101");
        row.setFeeItemCode("201");
        row.setExamItemCode("301");
        row.setExamItemValue("1.0");
        row.setIdPatientExamItem(1000 + index);
        return row;
    }
}
