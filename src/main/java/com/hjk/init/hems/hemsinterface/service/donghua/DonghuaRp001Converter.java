package com.hjk.init.hems.hemsinterface.service.donghua;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 东华 PUB0132 RP001（查询分科结果）响应 → 模块 PatientInfoRequest 转换器。
 * <p>
 * 先按实体类解析（Rp001Result/Rp001Pe/Rp001Detail/...），再映射，分组规则（用户确认）：
 * - peList.stationCode 作为科室分组 → deptInfos
 * - peList.itemId 作为收费项分组（同一科室下按 itemId 归并）→ feeItemInfos
 * - detailList 为对应收费项下的检查项 → examItemInfos
 * - summaryList → conclusionAndSuggest
 * <p>
 * 字段规则（用户确认）：
 * - 异常标识 exceptionTip（N=正常/H=偏高/L=偏低）→ 转换 ↑/↓ 放入 examItemLisTag（H→↑、L→↓、N/空→空）
 * - examItemValue：PACS 类型（reportFormat 含 RF_RIS/RF_EKG/RF_PIS）取 ZDYJ(诊断意见)，其他类型取 itemResult
 * <p>
 *
 *
 * @author zlp
 * @description RP001 → PatientInfoRequest
 */
@Slf4j
@Component("donghuaRp001Converter")
public class DonghuaRp001Converter {

    /**
     * 解析推送/应答报文，取出 RP001 的 ResultList 数据对象。
     * <p>约定：接入方直接推送 RP001 的 ResultList（<b>无外层嵌套</b>）；
     * 同时兼容历史包装格式 {@code {ResultCode,ResultDesc,ResultList:{...}}}。</p>
     *
     * @param root 报文根对象
     * @return 数据对象；root 为空或 ResultList 为数组（如 RP007 列表）时返回 null
     */
    public static JSONObject resolveResultList(JSONObject root) {
        if (root == null) {
            return null;
        }
        Object resultList = root.get("ResultList");
        if (resultList instanceof JSONObject) {
            return (JSONObject) resultList;
        }
        if (resultList instanceof JSONArray) {
            return null;
        }
        // 无外层嵌套：报文本身即 ResultList
        return root;
    }

    /**
     * 顶层转换（RP001 ResultList → PatientInfoRequest）
     */
    public PatientInfoRequest convert(JSONObject rl) {
        if (rl == null) {
            return null;
        }
        Rp001Result result = JSON.parseObject(rl.toJSONString(), Rp001Result.class);
        if (result == null) {
            return null;
        }
        PatientInfoRequest p = new PatientInfoRequest();
        p.setPatientCode(result.getHpNo());
        p.setPatientName(result.getName());
        // sex 男/女 → 编码：1=男、2=女（PatientInfoRequest.gender 约定 1:男 2:女；未知/空留空由证件号推导）
        p.setGender(sexToCode(result.getSex()));
        p.setAge(result.getAge());
        p.setIdCard(result.getIdCard());
        p.setPhone(result.getTelephone());
        p.setUniquePatientNumber(result.getRegNo()); // 三方唯一体检号 ← 登记号 regNo
        OrgInfoRequest orgInfoRequest = new OrgInfoRequest();
        if (!StrUtil.equals(result.getCompany(), "个人")){
            orgInfoRequest.setOrgName(result.getCompany());
        }
        p.setOrgInfo(orgInfoRequest);
        p.setCheckFinishTime(result.getCheckDate()); // TODO[东华] checkDate 语义(检查完成日期?)待确认
        // TODO[东华] summaryDoctor/summaryDate、auditDoctor/auditDate 与 firstInspection*/finalInspection* 角色映射待确认

        // summaryList → conclusionAndSuggest（item=结论, itemDesc=建议内容）
        if (result.getSummaryList() != null && !result.getSummaryList().isEmpty()) {
            List<ConclusionAndSuggest> conclusions = new ArrayList<>();
            for (Rp001Summary summary : result.getSummaryList()) {
                if (summary == null) {
                    continue;
                }
                ConclusionAndSuggest c = new ConclusionAndSuggest();
                c.setConclusionName(summary.getItem());
                c.setSuggest(summary.getItemDesc());
                conclusions.add(c);
            }
            if (!conclusions.isEmpty()) {
                p.setConclusionAndSuggest(conclusions);
            }
        }

        // peList → deptInfos（科室→收费项→检查项）
        if (result.getPeList() != null && !result.getPeList().isEmpty()) {
            p.setDeptInfos(groupPeToDeptInfos(result.getPeList()));
        }
        return p;
    }

    /**
     * peList 按 stationCode 分科室，科室内按 itemId 分收费项，detailList 转检查项
     */
    private List<DeptInfoRequest> groupPeToDeptInfos(List<Rp001Pe> peList) {
        Map<String, DeptInfoRequest> deptMap = new LinkedHashMap<>();
        Map<String, Map<String, FeeItemInfoRequest>> deptFeeMap = new LinkedHashMap<>();

        for (Rp001Pe pe : peList) {
            if (pe == null || blank(pe.getStationCode())) {
                continue;
            }
            String stationCode = pe.getStationCode();
            DeptInfoRequest dept = deptMap.get(stationCode);
            if (dept == null) {
                dept = new DeptInfoRequest();
                dept.setDeptId(stationCode);
                dept.setDeptCode(stationCode);
                dept.setDeptName(pe.getStationName());
                dept.setDepartType(deriveDepartType(pe.getReportFormat()));
                deptMap.put(stationCode, dept);
                deptFeeMap.put(stationCode, new LinkedHashMap<>());
            }
            Map<String, FeeItemInfoRequest> feeMap = deptFeeMap.get(stationCode);

            String itemId = pe.getItemId();
            FeeItemInfoRequest feeItem = feeMap.get(itemId);
            if (feeItem == null) {
                feeItem = new FeeItemInfoRequest();
                feeItem.setFeeItemId(itemId);
                feeItem.setFeeItemName(pe.getItemDesc());
                feeItem.setSummary(pe.getDiagnosis());
                feeItem.setCheckDoctorName(pe.getDoctorName());
                feeItem.setReviewDoctorName(pe.getAuditDoctorName());
                feeItem.setCheckDate(pe.getExamDate());
                feeMap.put(itemId, feeItem);
            }
            if (pe.getDetailList() != null) {
                List<ExamItemInfoRequest> examItems = feeItem.getExamItemInfos();
                if (examItems == null) {
                    examItems = new ArrayList<>();
                    feeItem.setExamItemInfos(examItems);
                }
                for (Rp001Detail detail : pe.getDetailList()) {
                    ExamItemInfoRequest item = toExamItem(detail, pe);
                    if (item != null) {
                        examItems.add(item);
                    }
                }
            }
        }

        List<DeptInfoRequest> result = new ArrayList<>();
        for (Map.Entry<String, DeptInfoRequest> e : deptMap.entrySet()) {
            DeptInfoRequest dept = e.getValue();
            Map<String, FeeItemInfoRequest> feeMap = deptFeeMap.get(e.getKey());
            if (!feeMap.isEmpty()) {
                List<FeeItemInfoRequest> feeItems = new ArrayList<>(feeMap.values());
                dept.setFeeItemInfos(feeItems);
                // 科室小结 = 各收费项小结去重拼接（如多个"未见异常"只保留一个）
                dept.setSummary(joinDistinctSummary(feeItems));
            }
            result.add(dept);
        }
        return result;
    }

    /**
     * 科室小结（summary）：由科室内各收费项小结拼接，按去重后顺序保留（多个"未见异常"仅保留一个）
     */
    private String joinDistinctSummary(List<FeeItemInfoRequest> feeItems) {
        if (feeItems == null || feeItems.isEmpty()) {
            return null;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (FeeItemInfoRequest feeItem : feeItems) {
            if (feeItem == null || feeItem.getSummary() == null) {
                continue;
            }
            String summary = feeItem.getSummary().trim();
            if (!summary.isEmpty()) {
                distinct.add(summary);
            }
        }
        if (distinct.isEmpty()) {
            return null;
        }
        return String.join("\n", distinct);
    }

    private ExamItemInfoRequest toExamItem(Rp001Detail detail, Rp001Pe pe) {
        if (detail == null) {
            return null;
        }
        ExamItemInfoRequest item = new ExamItemInfoRequest();
        item.setExamItemId(detail.getItemId());
        item.setExamItemName(detail.getItemDesc());
        // 异常标识 N/H/L → ↑/↓ 放入 examItemLisTag（H→↑、L→↓、N/空→空）
        item.setExamItemLisTag(tipToArrow(detail.getExceptionTip()));
        // examItemValue：PACS 类型取 ZDYJ(诊断意见)，其他取 itemResult
        boolean pacs = isPacs(pe == null ? null : pe.getReportFormat());
        if (pacs) {
            item.setExamItemValue(detail.getZDYJ());// 影像诊断（诊断意见）
            item.setExamItemView(StrUtil.isBlank(detail.getJCSJ()) ? detail.getZDYJ() : detail.getJCSJ())   ; // 影像描述（检查所见）
        } else {
            item.setExamItemValue(detail.getItemResult());
        }
        item.setUnit(detail.getItemUom());
        item.setRangeValue(detail.getReferenceRange());
        // 操作医生/时间暂取 pe(收费项) 维度
        item.setExamItemOperateName(pe == null ? null : pe.getDoctorName());
        item.setCheckDoctorName(pe == null ? null : pe.getDoctorName());
        item.setCheckDate(pe == null ? null : pe.getExamDate());
        // imgList → 图片
        if (detail.getImgList() != null && !detail.getImgList().isEmpty()) {
            List<ExamItemCheckUrl> urls = new ArrayList<>();
            for (Rp001Img img : detail.getImgList()) {
                if (img == null) {
                    continue;
                }
                ExamItemCheckUrl url = new ExamItemCheckUrl();
                url.setExamCheckFileUrl(img.getImgpath_str1());
                urls.add(url);
            }
            item.setExamItemCheckUrls(urls);
        }
        return item;
    }

    /**
     * sex 男/女 → 编码：男→"1"、女→"2"；其他/空→null（留空由证件号推导）
     */
    private String sexToCode(String sex) {
        if (sex == null) {
            return null;
        }
        String v = sex.trim();
        if ("男".equals(v) || "1".equals(v) || "M".equalsIgnoreCase(v)) {
            return "1";
        }
        if ("女".equals(v) || "2".equals(v) || "F".equalsIgnoreCase(v)) {
            return "2";
        }
        return null;
    }

    /**
     * exceptionTip(N/H/L) → ↑/↓；H=偏高→↑、L=偏低→↓、N/空→空
     */
    private String tipToArrow(String exceptionTip) {
        if (exceptionTip == null) {
            return null;
        }
        if ("H".equalsIgnoreCase(exceptionTip.trim())) {
            return "↑";
        }
        if ("L".equalsIgnoreCase(exceptionTip.trim())) {
            return "↓";
        }
        return null;
    }

    /**
     * reportFormat 是否影像类(PACS)：RF_RIS/RF_EKG/RF_PIS
     */
    private boolean isPacs(String reportFormat) {
        if (reportFormat == null) {
            return false;
        }
        String rf = reportFormat.toUpperCase();
        return rf.contains("RF_RIS") || rf.contains("RF_EKG") || rf.contains("RF_PIS");
    }

    /**
     * reportFormat 推导科室类型：RF_LIS→LIS；RF_RIS/RF_EKG/RF_PIS→dept.picture(PACS)；其他→null(默认 OTHER)
     */
    private String deriveDepartType(String reportFormat) {
        if (reportFormat == null) {
            return null;
        }
        String rf = reportFormat.toUpperCase();
        if (rf.contains("RF_LIS")) {
            return "LIS";
        }
        if (isPacs(rf)) {
            return "dept.picture";
        }
        return null;
    }

    private static boolean blank(String value) {
        return value == null || value.trim().length() == 0;
    }
}
