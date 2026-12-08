package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QcDeptPushParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaExamDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.TianfangdaQcData;
import com.hjk.init.hems.hemsinterface.mapper.tr.TianfangdaQcDataMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianfangda.TianfangdaViewMapper;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.tianfangda.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.QcDataServiceImpl;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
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

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 质控待办同步（MD5 判重）与质控回传转发测试。
 * <p>
 * 覆盖：无记录→插入+推送、MD5相同→跳过、MD5不同→先删旧再插入+推送、已质控完成→不在待办列表、转发成功/失败/地址变更。
 */
@RunWith(MockitoJUnitRunner.class)
public class TianfangdaQcDataSyncTest {

    private static final String PATIENT_CODE = "TJ202602280001";
    private static final String DEPT_ID = "11";
    /** 体检系统（体软系统）地址 */
    private static final String EXAM_API_URL = "http://172.17.1.37:8086";
    /** 主检服务地址（独立配置，与体检系统不同 IP） */
    private static final String MAIN_INSPECTION_URL = "http://10.20.4.98:9522";

    @Mock
    private TianfangdaViewMapper tianfangdaViewMapper;
    @Mock
    private TianfangdaQcDataMapper tianfangdaQcDataMapper;
    @Mock
    private ExamDataService examDataService;
    @Mock
    private TianfangdaApiProperties tianfangdaApiProperties;
    @Mock
    private HttpRequestUtil httpRequestUtil;

    private QcDataServiceImpl service;

    @Before
    public void setUp() {
        // 注册中间表实体元数据：Example 构建时需要（脱离 Spring 容器运行）
        EntityHelper.initEntityNameMap(TianfangdaQcData.class, new Config());

        service = new QcDataServiceImpl();
        ReflectionTestUtils.setField(service, "tianfangdaViewMapper", tianfangdaViewMapper);
        ReflectionTestUtils.setField(service, "tianfangdaQcDataMapper", tianfangdaQcDataMapper);
        ReflectionTestUtils.setField(service, "examDataService", examDataService);
        ReflectionTestUtils.setField(service, "tianfangdaApiProperties", tianfangdaApiProperties);
        ReflectionTestUtils.setField(service, "httpRequestUtil", httpRequestUtil);

        when(tianfangdaApiProperties.getApiHost()).thenReturn(EXAM_API_URL);
        when(tianfangdaApiProperties.getMainInspectionUrl()).thenReturn(MAIN_INSPECTION_URL);
        when(tianfangdaApiProperties.isIgnoreSslVerify()).thenReturn(false);

        // 第一步：v_hl_ai_djlsh 按【分科开始时间】近20天 → 体检号
        when(tianfangdaViewMapper.queryQcPatientCodesByTime(anyString(), anyString()))
                .thenReturn(Lists.newArrayList(PATIENT_CODE));

        // 第二步：分科明细查询【不带质控条件】，查出后由代码侧过滤 [质控]==0
        // 待办按 [科室代码编号] 分组（与推送报文 deptId 同值），故 deptCode 必须设置
        TianfangdaExamDetailDTO detail = new TianfangdaExamDetailDTO();
        detail.setPatientCode(PATIENT_CODE);
        detail.setDeptId(DEPT_ID);
        detail.setDeptCode(DEPT_ID);
        detail.setDeptName("内科");
        detail.setQcStatus(0);
        when(tianfangdaViewMapper.queryExamDetailByPatientCodes(anyList()))
                .thenReturn(Lists.newArrayList(detail));

        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptId(DEPT_ID);
        deptInfo.setDeptName("内科");
        deptInfo.setDepartId("33");
        deptInfo.setDepartName("内科");
        when(examDataService.convertToDeptInfoRequest(eq(DEPT_ID), any()))
                .thenReturn(deptInfo);
    }

    /** 本方法计算出的 MD5 即服务内部判断依据 */
    private String stableMd5() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptId(DEPT_ID);
        deptInfo.setDeptName("内科");
        deptInfo.setDepartId("33");
        deptInfo.setDepartName("内科");
        return PatientExamResultDataEntry.buildStableDeptInfoMd5(Lists.newArrayList(deptInfo));
    }

    private void mockPushSuccess() {
        ThirdApiResponse<String> ok = new ThirdApiResponse<>();
        ok.setCode(200);
        ok.setMessage("成功");
        when(httpRequestUtil.sendPost(anyString(), any(QcDeptPushParam.class),
                any(TypeReference.class), anyString(), anyBoolean())).thenReturn(ok);
    }

    /**
     * 分支1：中间表无记录 → 插入中间表 + 推送主检
     */
    @Test
    public void shouldInsertAndPushWhenNoExistingRecord() {
        when(tianfangdaQcDataMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        mockPushSuccess();

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("新增1"));

        ArgumentCaptor<TianfangdaQcData> captor = ArgumentCaptor.forClass(TianfangdaQcData.class);
        verify(tianfangdaQcDataMapper, times(1)).insertSelective(captor.capture());
        TianfangdaQcData saved = captor.getValue();
        assertEquals(PATIENT_CODE, saved.getPatientCode());
        assertEquals(DEPT_ID, saved.getIdDepart());
        assertEquals("内科", saved.getDepartName());
        assertEquals("0", saved.getQcStatus());
        assertEquals("1", saved.getPushState());
        assertEquals(stableMd5(), saved.getDeptMd5());
        assertTrue("分科JSON应可解析为DeptInfoRequest", saved.getDeptInfoJson().contains("\"deptId\""));
        verify(tianfangdaQcDataMapper, never()).deleteByExample(any(Example.class));

        // 推送报文结构
        ArgumentCaptor<QcDeptPushParam> pushCaptor = ArgumentCaptor.forClass(QcDeptPushParam.class);
        verify(httpRequestUtil).sendPost(eq(MAIN_INSPECTION_URL + ThirdConstant.API_INSERT_DEPT_DATA),
                pushCaptor.capture(), any(TypeReference.class), anyString(), anyBoolean());
        assertEquals(PATIENT_CODE, pushCaptor.getValue().getPatientCode());
        assertEquals(DEPT_ID, pushCaptor.getValue().getDeptInfo().getDeptId());
    }

    /**
     * 分支2：MD5 无变化 → 不处理（不插入、不删除、不推送）
     */
    @Test
    public void shouldSkipWhenMd5Unchanged() {
        TianfangdaQcData exists = new TianfangdaQcData();
        exists.setPatientCode(PATIENT_CODE);
        exists.setIdDepart(DEPT_ID);
        exists.setDeptMd5(stableMd5());
        when(tianfangdaQcDataMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(exists));
        mockPushSuccess();

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("无变化跳过1"));
        verify(tianfangdaQcDataMapper, never()).insertSelective(any(TianfangdaQcData.class));
        verify(tianfangdaQcDataMapper, never()).deleteByExample(any(Example.class));
        verify(httpRequestUtil, never()).sendPost(anyString(), any(), any(TypeReference.class), anyString(), anyBoolean());
    }

    /**
     * 分支3：MD5 有变化 → 先删旧数据，再插入新数据并推送
     */
    @Test
    public void shouldDeleteOldThenInsertAndPushWhenMd5Changed() {
        TianfangdaQcData exists = new TianfangdaQcData();
        exists.setPatientCode(PATIENT_CODE);
        exists.setIdDepart(DEPT_ID);
        exists.setDeptMd5("v2:00000000000000000000000000000000");
        when(tianfangdaQcDataMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList(exists));
        mockPushSuccess();

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("MD5变化重推1"));
        verify(tianfangdaQcDataMapper, times(1)).deleteByExample(any(Example.class));
        verify(tianfangdaQcDataMapper, times(1)).insertSelective(any(TianfangdaQcData.class));
        verify(httpRequestUtil, times(1)).sendPost(anyString(), any(), any(TypeReference.class), anyString(), anyBoolean());
    }

    /**
     * 分支4：视图无「质控未完成」数据 → 直接返回，不做任何处理
     */
    @Test
    public void shouldDoNothingWhenNoPendingData() {
        when(tianfangdaViewMapper.queryQcPatientCodesByTime(anyString(), anyString()))
                .thenReturn(Collections.emptyList());

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("无质控未完成数据"));
        verify(tianfangdaQcDataMapper, never()).insertSelective(any(TianfangdaQcData.class));
        verify(tianfangdaQcDataMapper, never()).deleteByExample(any(Example.class));
    }

    /**
     * 推送失败时仍写入中间表，推送状态记为 0
     */
    @Test
    public void shouldRecordFailStateWhenPushFails() {
        when(tianfangdaQcDataMapper.selectByExample(any(Example.class))).thenReturn(Collections.emptyList());
        ThirdApiResponse<String> fail = new ThirdApiResponse<>();
        fail.setCode(500);
        fail.setMessage("主检拒绝");
        when(httpRequestUtil.sendPost(anyString(), any(QcDeptPushParam.class),
                any(TypeReference.class), anyString(), anyBoolean())).thenReturn(fail);

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        ArgumentCaptor<TianfangdaQcData> captor = ArgumentCaptor.forClass(TianfangdaQcData.class);
        verify(tianfangdaQcDataMapper).insertSelective(captor.capture());
        assertEquals("0", captor.getValue().getPushState());
    }

    /**
     * 主检服务地址未配置 → 整轮快速失败：不回退到体检系统地址、不查库、不写中间表、不发起推送
     */
    @Test
    public void shouldFailFastWithoutFallbackWhenMainInspectionUrlBlank() {
        when(tianfangdaApiProperties.getMainInspectionUrl()).thenReturn("");

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(500), response.getCode());
        assertTrue(response.getMessage().contains("主检服务地址未配置"));
        // 入口即中止，不应触碰视图/中间表，也不应发起推送
        verify(tianfangdaViewMapper, never()).queryQcPatientCodesByTime(anyString(), anyString());
        verify(tianfangdaQcDataMapper, never()).selectByExample(any(Example.class));
        verify(tianfangdaQcDataMapper, never()).insertSelective(any(TianfangdaQcData.class));
        verify(httpRequestUtil, never()).sendPost(anyString(), any(QcDeptPushParam.class),
                any(TypeReference.class), anyString(), anyBoolean());
    }

    /**
     * 质控回传转发：原样转发到三方质控地址，成功返回 200
     */
    @Test
    public void shouldForwardRawBodyToThirdParty() {
        ThirdApiResponse<String> ok = new ThirdApiResponse<>();
        ok.setCode(200);
        when(httpRequestUtil.sendPostRaw(anyString(), anyString(), any(TypeReference.class), anyString(), anyBoolean()))
                .thenReturn(ok);

        String raw = "{\"patientCode\":\"TJ202602280001\",\"items\":[1,2]}";
        ApiResponse response = service.forwardQcData(raw);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("转发成功"));
        // 报文原样透传，不做二次包装
        verify(httpRequestUtil).sendPostRaw(
                eq(EXAM_API_URL + ThirdConstant.API_PUSH_QUALITY_CONTROL),
                eq(raw), any(TypeReference.class), anyString(), anyBoolean());
    }

    /**
     * 质控回传转发：三方失败时透出三方 message
     */
    @Test
    public void shouldReturnVendorMessageWhenForwardFails() {
        ThirdApiResponse<String> fail = new ThirdApiResponse<>();
        fail.setCode(500);
        fail.setMessage("质控数据格式错误");
        when(httpRequestUtil.sendPostRaw(anyString(), anyString(), any(TypeReference.class), anyString(), anyBoolean()))
                .thenReturn(fail);

        ApiResponse response = service.forwardQcData("{\"a\":1}");

        assertEquals(Integer.valueOf(500), response.getCode());
        assertTrue(response.getMessage().contains("质控数据格式错误"));
    }

    /**
     * 代码侧过滤：明细行 [质控]=1（已质控）应被跳过 —— 不插入中间表、不推送、不转换
     */
    @Test
    public void shouldSkipRowsAlreadyQcFinishedInCode() {
        TianfangdaExamDetailDTO finished = new TianfangdaExamDetailDTO();
        finished.setPatientCode(PATIENT_CODE);
        finished.setDeptId(DEPT_ID);
        finished.setDeptCode("D011");
        finished.setDeptName("内科");
        finished.setQcStatus(1);   // 已质控
        when(tianfangdaViewMapper.queryExamDetailByPatientCodes(anyList()))
                .thenReturn(Lists.newArrayList(finished));
        mockPushSuccess();

        ApiResponse response = service.syncQcPendingDepartData(20);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("无质控未完成数据"));
        verify(tianfangdaQcDataMapper, never()).insertSelective(any(TianfangdaQcData.class));
        verify(tianfangdaQcDataMapper, never()).deleteByExample(any(Example.class));
        verify(httpRequestUtil, never()).sendPost(anyString(), any(), any(TypeReference.class), anyString(), anyBoolean());
    }

    /**
     * 科室类型归一化：只保留 LIS/PACS/OTHER，除 LIS、PACS 外一律 OTHER
     */
    @Test
    public void shouldNormalizeDepartTypeToLisPacsOther() throws Exception {
        java.lang.reflect.Method m = QcDataServiceImpl.class.getDeclaredMethod("normalizeDepartType", String.class);
        m.setAccessible(true);

        // LIS / PACS 忽略大小写保留（统一大写）
        assertEquals("LIS",   m.invoke(null, "LIS"));
        assertEquals("LIS",   m.invoke(null, "lis"));
        assertEquals("LIS",   m.invoke(null, " Lis "));
        assertEquals("PACS",  m.invoke(null, "PACS"));
        assertEquals("PACS",  m.invoke(null, "pacs"));

        // 其余一律 OTHER
        assertEquals("OTHER", m.invoke(null, "OTHER"));
        assertEquals("OTHER", m.invoke(null, "other"));
        assertEquals("OTHER", m.invoke(null, "普通科室"));
        assertEquals("OTHER", m.invoke(null, ""));
        assertEquals("OTHER", m.invoke(null, "   "));
        assertEquals("OTHER", m.invoke(null, (String) null));
        assertEquals("OTHER", m.invoke(null, "LIS2"));
        assertEquals("OTHER", m.invoke(null, "PACS_X"));
    }

    /**
     * 质控回传报文 patientCode 解析（用于接口日志表落库）：驼峰/下划线兼容、异常容错
     */
    @Test
    public void shouldParsePatientCodeFromForwardBody() throws Exception {
        java.lang.reflect.Method m = QcDataServiceImpl.class.getDeclaredMethod("parsePatientCode", String.class);
        m.setAccessible(true);

        assertEquals("TJ202602280001", m.invoke(service, "{\"patientCode\":\"TJ202602280001\",\"qcItems\":[]}"));
        // 字段顺序不固定也能解析
        assertEquals("TJ202602280001", m.invoke(service, "{\"qcItems\":[],\"patientCode\":\"TJ202602280001\"}"));
        // 兼容下划线写法
        assertEquals("TJ202602280002", m.invoke(service, "{\"patient_code\":\"TJ202602280002\"}"));
        // 解析不到 / 非法报文 → null（不影响转发）
        assertEquals(null, m.invoke(service, "{\"qcItems\":[]}"));
        assertEquals(null, m.invoke(service, "not-a-json"));
        assertEquals(null, m.invoke(service, ""));
        assertEquals(null, m.invoke(service, (String) null));
    }

    /**
     * 定长列补位空格应被 trim：科室编码/医生id/排序号等（对齐用户反馈的报文带空白字符问题）
     */
    @Test
    public void shouldTrimPaddedFixedLengthColumns() throws Exception {
        TianfangdaExamDetailDTO row = new TianfangdaExamDetailDTO();
        // 模拟定长列读出：编码补到6位、医生id补到40位、排序号补到6位
        row.setDeptCode("05    ");
        row.setDeptId("05    ");
        row.setDeptName("耳鼻喉科");
        row.setDeptType(" LIS ");
        row.setGroupId("0501  ");
        row.setGroupName("耳鼻喉科");
        row.setExamItemId("050004");
        row.setExamItemOperateId("3103                                    ");
        row.setExamItemOperateName("赵菲                                    ");
        row.setExamItemSignId("3103");
        row.setExamItemSignName("赵菲                                    ");
        row.setPatientCode("2609240022");
        row.setDeptSortNo("07  ");
        row.setGroupSortNo("07005 ");
        row.setDetailSortNo("010017");
        // 正文类字段不应被误伤
        row.setExamResult("（1）鼻中隔偏曲　　\n");

        java.lang.reflect.Method m = QcDataServiceImpl.class.getDeclaredMethod("trimRow", TianfangdaExamDetailDTO.class);
        m.setAccessible(true);
        m.invoke(null, row);

        assertEquals("05", row.getDeptCode());
        assertEquals("05", row.getDeptId());
        assertEquals("LIS", row.getDeptType());
        assertEquals("0501", row.getGroupId());
        assertEquals("3103", row.getExamItemOperateId());
        assertEquals("赵菲", row.getExamItemOperateName());
        assertEquals("赵菲", row.getExamItemSignName());
        assertEquals("07", row.getDeptSortNo());
        assertEquals("07005", row.getGroupSortNo());
        assertEquals("010017", row.getDetailSortNo());
        // 正文保持原样（含全角空格与换行）
        assertEquals("（1）鼻中隔偏曲　　\n", row.getExamResult());
        // 名称类保持原值
        assertEquals("耳鼻喉科", row.getDeptName());
    }

    /**
     * 质控回传转发：报文为空 / 地址未配置 时快速失败
     */
    @Test
    public void shouldValidateForwardInput() {
        ApiResponse empty = service.forwardQcData("");
        assertEquals(Integer.valueOf(500), empty.getCode());
        assertTrue(empty.getMessage().contains("请求报文不能为空"));

        ThirdApiResponse<String> ok = new ThirdApiResponse<>();
        ok.setCode(200);
        when(httpRequestUtil.sendPostRaw(anyString(), anyString(), any(TypeReference.class), anyString(), anyBoolean()))
                .thenReturn(ok);
        ApiResponse normal = service.forwardQcData("{\"a\":1}");
        assertEquals("非空报文应正常转发", Integer.valueOf(200), normal.getCode());
        assertFalse(normal.getMessage().isEmpty());
    }
    /**
     * 按体检号重推：只拾取 PushState != 1 的记录（未推送/失败），成功后回写 PushState
     */
    @Test
    public void shouldRetryPushOnlyUnpushedOrFailedRecords() {
        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptId("D011");
        deptInfo.setDeptName("内科");
        String json = com.alibaba.fastjson.JSON.toJSONString(deptInfo);

        TianfangdaQcData failed = new TianfangdaQcData();
        failed.setIdTianfangdaQcData(1);
        failed.setPatientCode(PATIENT_CODE);
        failed.setIdDepart("D011");
        failed.setPushState("0");
        failed.setDeptInfoJson(json);
        TianfangdaQcData never = new TianfangdaQcData();
        never.setIdTianfangdaQcData(2);
        never.setPatientCode(PATIENT_CODE);
        never.setIdDepart("D012");
        never.setPushState(null);
        never.setDeptInfoJson(json);
        TianfangdaQcData success = new TianfangdaQcData();
        success.setIdTianfangdaQcData(3);
        success.setPatientCode(PATIENT_CODE);
        success.setIdDepart("D013");
        success.setPushState("1");
        success.setDeptInfoJson(json);

        when(tianfangdaQcDataMapper.selectByExample(any(Example.class)))
                .thenReturn(Lists.newArrayList(failed, never, success));
        mockPushSuccess();

        ApiResponse response = service.retryPushByPatientCode(PATIENT_CODE);

        assertEquals(Integer.valueOf(200), response.getCode());
        assertTrue(response.getMessage().contains("待重推2条"));
        assertTrue(response.getMessage().contains("成功2"));
        // 仅未推送/失败的 2 条被重推
        verify(httpRequestUtil, times(2)).sendPost(anyString(), any(QcDeptPushParam.class),
                any(TypeReference.class), anyString(), anyBoolean());
        // 重推后回写 PushState
        verify(tianfangdaQcDataMapper, times(2)).updateByPrimaryKeySelective(any(TianfangdaQcData.class));
    }

    /**
     * 按体检号重推：体检号为空 / 无待重推记录 / 主检地址未配置
     */
    @Test
    public void shouldHandleRetryEdgeCases() {
        ApiResponse blank = service.retryPushByPatientCode("");
        assertEquals(Integer.valueOf(500), blank.getCode());
        assertTrue(blank.getMessage().contains("体检号不能为空"));

        when(tianfangdaQcDataMapper.selectByExample(any(Example.class))).thenReturn(Lists.newArrayList());
        ApiResponse none = service.retryPushByPatientCode(PATIENT_CODE);
        assertEquals(Integer.valueOf(200), none.getCode());
        assertTrue(none.getMessage().contains("无待重推记录"));

        when(tianfangdaApiProperties.getMainInspectionUrl()).thenReturn("");
        ApiResponse noUrl = service.retryPushByPatientCode(PATIENT_CODE);
        assertEquals(Integer.valueOf(500), noUrl.getCode());
        assertTrue(noUrl.getMessage().contains("主检服务地址未配置"));
    }

}
