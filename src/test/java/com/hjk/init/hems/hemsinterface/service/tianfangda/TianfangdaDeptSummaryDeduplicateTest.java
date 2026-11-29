package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaExamDetailDTO;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 天方达科室小结组装去重测试：
 * 视图数据中多个收费项（组合）小结相同时（如"未见异常"），科室小结拼接只保留一次。
 */
public class TianfangdaDeptSummaryDeduplicateTest {

    private ExamDataServiceImpl service;
    private Method convertMethod;

    @Before
    public void setUp() throws Exception {
        service = new ExamDataServiceImpl();
        convertMethod = ExamDataServiceImpl.class.getDeclaredMethod(
                "convertToDeptInfoRequest", String.class, List.class);
        convertMethod.setAccessible(true);
    }

    @Test
    public void shouldDeduplicateIdenticalFeeItemSummaries() throws Exception {
        List<TianfangdaExamDetailDTO> details = Arrays.asList(
                detail("D001", "内科", "G1", "血常规", "未见异常"),
                detail("D001", "内科", "G2", "尿常规", "未见异常"),
                detail("D001", "内科", "G3", "心电图", "未见异常"));

        DeptInfoRequest deptInfo = (DeptInfoRequest) convertMethod.invoke(service, "D001", details);

        assertEquals("多个收费项相同小结应只保留一次", "未见异常", deptInfo.getSummary());
    }

    @Test
    public void shouldKeepDistinctSummariesInFeeItemOrder() throws Exception {
        List<TianfangdaExamDetailDTO> details = Arrays.asList(
                detail("D001", "内科", "G1", "血常规", "未见异常"),
                detail("D001", "内科", "G2", "B超", "肝内钙化灶"),
                detail("D001", "内科", "G3", "尿常规", "未见异常"));

        DeptInfoRequest deptInfo = (DeptInfoRequest) convertMethod.invoke(service, "D001", details);

        assertEquals("不同小结保留且顺序不被打乱", "未见异常\n肝内钙化灶", deptInfo.getSummary());
    }

    @Test
    public void shouldFilterBlankSummariesBeforeDeduplicate() throws Exception {
        List<TianfangdaExamDetailDTO> details = Arrays.asList(
                detail("D001", "内科", "G1", "血常规", "未见异常"),
                detail("D001", "内科", "G2", "尿常规", ""),
                detail("D001", "内科", "G3", "B超", null));

        DeptInfoRequest deptInfo = (DeptInfoRequest) convertMethod.invoke(service, "D001", details);

        assertEquals("空白小结应被过滤", "未见异常", deptInfo.getSummary());
    }

    @Test
    public void shouldNotContainDuplicatedConcatenationWhenMultipleFeesShareSameSummary() throws Exception {
        List<TianfangdaExamDetailDTO> details = Arrays.asList(
                detail("D001", "内科", "G1", "血常规", "未见异常"),
                detail("D001", "内科", "G2", "尿常规", "未见异常"));

        DeptInfoRequest deptInfo = (DeptInfoRequest) convertMethod.invoke(service, "D001", details);

        String summary = deptInfo.getSummary();
        assertFalse("科室小结不应出现重复拼接（未见异常\\n未见异常）", summary.contains("未见异常\n未见异常"));
        assertTrue(summary.startsWith("未见异常"));
    }

    private static TianfangdaExamDetailDTO detail(String deptCode, String deptName, String groupId,
                                                  String groupName, String groupSummary) {
        TianfangdaExamDetailDTO dto = new TianfangdaExamDetailDTO();
        dto.setPatientCode("TJ20260817001");
        dto.setDeptCode(deptCode);
        dto.setDeptName(deptName);
        dto.setGroupId(groupId);
        dto.setGroupName(groupName);
        dto.setGroupSummary(groupSummary);
        dto.setExamItemId(groupId + "-ITEM");
        dto.setExamItemName(groupName + "-项目");
        return dto;
    }
}
