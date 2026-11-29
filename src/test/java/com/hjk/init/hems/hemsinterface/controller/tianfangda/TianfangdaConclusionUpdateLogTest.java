package com.hjk.init.hems.hemsinterface.controller.tianfangda;

import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateBatchResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateResultDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.tianfangda.DictDataService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 结论更新接口调用日志测试：单条/批量接口的入参、出参、成功失败都要落到 sys_interface_log。
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class TianfangdaConclusionUpdateLogTest {

    private static final String URI = "/tianfangda/general/updateConclusion";

    @Mock
    private DictDataService dictDataService;
    @Mock
    private SysInterfaceLogService sysInterfaceLogService;
    @Mock
    private HttpServletRequest request;

    private GeneralController controller;

    @Before
    public void setUp() {
        controller = new GeneralController();
        ReflectionTestUtils.setField(controller, "dictDataService", dictDataService);
        ReflectionTestUtils.setField(controller, "sysInterfaceLogService", sysInterfaceLogService);
        when(request.getRequestURI()).thenReturn(URI);
    }

    @Test
    public void shouldWriteRequestAndResponseWhenUpdated() {
        ConclusionUpdateResultDTO result = new ConclusionUpdateResultDTO();
        result.setConclusionCode("C001");
        result.setAction(ConclusionUpdateResultDTO.ACTION_UPDATED);
        result.setMatchedBy(ConclusionUpdateResultDTO.MATCH_BY_CODE);
        result.setIdConclusion(11);
        result.setUpdateCount(1);
        result.setMessage("更新成功（匹配方式=CODE，更新字段=[conclusionName, suggest]）");
        when(dictDataService.updateConclusionDict(any(ConclusionUpdateParam.class))).thenReturn(result);

        ApiResponse response = controller.updateConclusion(param("C001", "高血压病"), request);

        assertEquals(Integer.valueOf(200), response.getCode());
        SysInterfaceLog log = captureLog();
        assertEquals("updateConclusion", log.getInterfaceName());
        assertTrue("interface_desc 应为中文业务描述", log.getInterfaceDesc().contains("结论更新"));
        assertEquals(URI, log.getThirdUrl());
        assertTrue("send_param 应为入参", log.getSendParam().contains("C001") && log.getSendParam().contains("高血压病"));
        assertTrue("return_msg 应为出参", log.getReturnMsg().contains("UPDATED"));
        assertEquals(Integer.valueOf(1), log.getIsState());
        assertNotNull(log.getCreateTime());
        assertNotNull(log.getEndTime());
    }

    @Test
    public void shouldMarkFailedWhenNotFound() {
        ConclusionUpdateResultDTO result = new ConclusionUpdateResultDTO();
        result.setConclusionCode("C404");
        result.setAction(ConclusionUpdateResultDTO.ACTION_NOT_FOUND);
        result.setMessage("未找到对应词条，未更新");
        when(dictDataService.updateConclusionDict(any(ConclusionUpdateParam.class))).thenReturn(result);

        ApiResponse response = controller.updateConclusion(param("C404", "不存在"), request);

        assertEquals(Integer.valueOf(500), response.getCode());
        SysInterfaceLog log = captureLog();
        assertEquals(Integer.valueOf(3), log.getIsState());
        assertTrue("error_msg 应记录失败原因", log.getErrorMsg().contains("未找到"));
        assertTrue(log.getReturnMsg().contains("NOT_FOUND"));
    }

    @Test
    public void shouldWriteLogWhenRequestInvalid() {
        ApiResponse response = controller.updateConclusion(param("C001", " "), request);

        assertEquals(Integer.valueOf(500), response.getCode());
        SysInterfaceLog log = captureLog();
        assertEquals(Integer.valueOf(3), log.getIsState());
        assertTrue(log.getSendParam().contains("C001"));
        assertTrue(log.getErrorMsg().contains("conclusionName"));
    }

    @Test
    public void shouldWriteBatchLog() {
        ConclusionUpdateBatchResultDTO batch = new ConclusionUpdateBatchResultDTO();
        batch.setTotal(1);
        batch.setUpdated(1);
        List<ConclusionUpdateResultDTO> details = new ArrayList<>();
        ConclusionUpdateResultDTO item = new ConclusionUpdateResultDTO();
        item.setConclusionCode("C001");
        item.setAction(ConclusionUpdateResultDTO.ACTION_UPDATED);
        details.add(item);
        batch.setDetails(details);
        when(dictDataService.updateConclusionDictBatch(any())).thenReturn(batch);

        ApiResponse response = controller.updateConclusionBatch(Lists.newArrayList(param("C001", "高血压病")), request);

        assertEquals(Integer.valueOf(200), response.getCode());
        SysInterfaceLog log = captureLog();
        assertEquals("updateConclusionBatch", log.getInterfaceName());
        assertTrue(log.getSendParam().trim().startsWith("["));
        assertTrue(log.getReturnMsg().contains("updated"));
        assertEquals(Integer.valueOf(1), log.getIsState());
    }

    private SysInterfaceLog captureLog() {
        ArgumentCaptor<SysInterfaceLog> captor = ArgumentCaptor.forClass(SysInterfaceLog.class);
        verify(sysInterfaceLogService).insertLogEntity(captor.capture());
        return captor.getValue();
    }

    private ConclusionUpdateParam param(String code, String name) {
        ConclusionUpdateParam param = new ConclusionUpdateParam();
        param.setConclusionCode(code);
        param.setConclusionName(name);
        return param;
    }
}
