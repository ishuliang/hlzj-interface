package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlDataParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlPushParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientCheckDepartConflict;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientFeeItem;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientCheckDepartConflictMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.QualityControlService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import com.hjk.init.hems.hemsinterface.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 质控数据服务实现：数据来源 tr 库表 vocapatientcheckdepartconflict。
 * <p>
 * 按体检号定位体检人（IdPatient），再按 科室ID + IdPatient 查询该科室的质控数据，推送三方。
 * <p>
 * 推送三方的 idDepart、idFeeItem 已转换为三方编码：
 * idDepart 取本次体检科室 vpd.thirdIdDepart，idFeeItem 取本次体检收费项 vpfi.thirdFeeCode。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Slf4j
@Service("tianfangdaQualityControlService")
public class QualityControlServiceImpl implements QualityControlService {

    @Resource
    private VocaPatientCheckDepartConflictMapper vocaPatientCheckDepartConflictMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;
    @Resource
    private HttpRequestUtil httpRequestUtil;

    @Override
    public ApiResponse pushQualityControlData(String patientCode, Integer idDepart) {
        if (StrUtil.isBlank(patientCode)) {
            return ApiResponse.fail("体检号不能为空");
        }
        if (idDepart == null) {
            return ApiResponse.fail("科室ID不能为空");
        }
        // 三方质控接收地址（常量配置，待定）
        if (StrUtil.isBlank(ThirdConstant.API_PUSH_QUALITY_CONTROL)) {
            return ApiResponse.fail("体软质控接收地址未配置");
        }

        // 1) 按体检号查询体检人
        Example patientExample = new Example(VocaPatient.class);
        patientExample.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(patientExample);
        if (vocaPatient == null || vocaPatient.getIdPatient() == null) {
            return ApiResponse.fail("未查询到体检人信息，体检号：" + patientCode);
        }
        Integer idPatient = vocaPatient.getIdPatient();

        // 2) 本次体检的收费项与科室（用于把内部ID转换为三方编码）
        Map<Integer, String> thirdFeeCodeMap = new HashMap<>();
        Map<Integer, String> thirdIdDepartMap = new HashMap<>();
        try {
            Example feeItemExample = new Example(VocaPatientFeeItem.class);
            feeItemExample.createCriteria().andEqualTo("idPatient", idPatient);
            List<VocaPatientFeeItem> feeItems = vocaPatientFeeItemMapper.selectByExample(feeItemExample);
            if (CollUtil.isNotEmpty(feeItems)) {
                for (VocaPatientFeeItem feeItem : feeItems) {
                    if (feeItem.getIdFeeItem() != null && StrUtil.isNotBlank(feeItem.getThirdFeeCode())) {
                        // 同一收费项可能存在多条，取第一条有编码的
                        thirdFeeCodeMap.putIfAbsent(feeItem.getIdFeeItem(), feeItem.getThirdFeeCode());
                    }
                }
            }
            Example departExample = new Example(VocaPatientDepart.class);
            departExample.createCriteria().andEqualTo("idPatient", idPatient);
            List<VocaPatientDepart> departs = vocaPatientDepartMapper.selectByExample(departExample);
            if (CollUtil.isNotEmpty(departs)) {
                for (VocaPatientDepart depart : departs) {
                    if (depart.getIdDepart() != null && StrUtil.isNotBlank(depart.getThirdIdDepart())) {
                        thirdIdDepartMap.putIfAbsent(depart.getIdDepart(), depart.getThirdIdDepart());
                    }
                }
            }
        } catch (Exception e) {
            log.error("查询本次体检收费项/科室异常, patientCode:{}, idPatient:{}", patientCode, idPatient, e);
            return ApiResponse.fail("查询本次体检收费项或科室异常：" + e.getMessage());
        }

        // 3) 按 体检人 + 科室 查询质控数据，并转换为三方编码
        List<QualityControlDataParam> dataList;
        try {
            Example example = new Example(VocaPatientCheckDepartConflict.class);
            example.createCriteria()
                    .andEqualTo("idPatient", idPatient)
                    .andEqualTo("idDepart", idDepart);
            // 按记录ID升序，保证推送顺序稳定
            example.orderBy("idPatientDepartConflict").asc();
            List<VocaPatientCheckDepartConflict> conflicts = vocaPatientCheckDepartConflictMapper.selectByExample(example);
            dataList = convert(conflicts, thirdFeeCodeMap, thirdIdDepartMap);
        } catch (Exception e) {
            log.error("查询质控数据异常, patientCode:{}, idDepart:{}", patientCode, idDepart, e);
            return ApiResponse.fail("查询质控数据异常：" + e.getMessage());
        }
        if (CollUtil.isEmpty(dataList)) {
            return ApiResponse.fail("未查询到该科室的质控数据，体检号：" + patientCode + "，科室ID：" + idDepart);
        }

        // 4) 推送三方（idDepart 改为三方科室编码）
        QualityControlPushParam pushParam = new QualityControlPushParam();
        pushParam.setPatientCode(patientCode);
        pushParam.setIdDepart(thirdIdDepartMap.get(idDepart));
        pushParam.setDepartName(dataList.get(0).getDepartName());
        pushParam.setQualityControlData(dataList);

        String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_PUSH_QUALITY_CONTROL;
        try {
            log.info("质控数据推送三方，patientCode:{}, idDepart:{}(三方编码:{}), 数据{}条, url:{}",
                    patientCode, idDepart, pushParam.getIdDepart(), dataList.size(), url);
            // 写入接口日志表时 patientCode 取自 ThreadLocal（SysInterfaceLogServiceImpl#insertLog）
            ThreadLocalUtil.setMsg(patientCode);
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, pushParam,
                    new TypeReference<ThirdApiResponse<String>>() {}, "质控数据推送", tianfangdaApiProperties.isIgnoreSslVerify());
            if (response != null && Integer.valueOf(200).equals(response.getCode())) {
                return ApiResponse.ok("质控数据推送成功");
            }
            String message = response == null ? "无响应" : response.getMessage();
            log.error("质控数据推送失败，url:{}, 响应:{}", url, message);
            return ApiResponse.fail("质控数据推送失败：" + message);
        } catch (Exception e) {
            log.error("质控数据推送异常，url:{}", url, e);
            return ApiResponse.fail("质控数据推送异常：" + e.getMessage());
        } finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    /**
     * 实体转推送 DTO（字段与推送结论接口的 qualityControlData 节点保持一致）
     * <p>
     * idFeeItem 从 ConflictData 中解析第一个非空值；idDepart/idFeeItem 附带三方编码。
     *
     * @param conflicts         质控问题记录
     * @param thirdFeeCodeMap   收费项ID -> 三方收费项编码
     * @param thirdIdDepartMap  科室ID -> 三方科室编码
     * @return 推送用质控数据列表
     */
    private List<QualityControlDataParam> convert(List<VocaPatientCheckDepartConflict> conflicts,
                                                 Map<Integer, String> thirdFeeCodeMap,
                                                 Map<Integer, String> thirdIdDepartMap) {
        List<QualityControlDataParam> dataList = Lists.newArrayList();
        if (CollUtil.isEmpty(conflicts)) {
            return dataList;
        }
        return conflicts.stream().map(conflict -> {
            QualityControlDataParam param = new QualityControlDataParam();
            param.setIdPatientDepartConflict(conflict.getIdPatientDepartConflict());
            param.setIdPatient(conflict.getIdPatient());
            param.setIdDepart(thirdIdDepartMap.get(conflict.getIdDepart()));
            param.setDepartName(conflict.getDepartName());
            param.setConflictType(conflict.getConflictType());
            param.setConflictTypeName(conflict.getConflictTypeName());
            param.setConflictContent(conflict.getConflictContent());
            param.setConflictExamItem(conflict.getConflictExamItem());
            param.setConflictSummary(conflict.getConflictSummary());
            param.setExamItemName(conflict.getExamItemName());
            param.setConfidenceScore(conflict.getConfidenceScore());
            param.setOperateTime(conflict.getOperateTime());
            // idFeeItem：从 ConflictData 解析第一个非空值
            Integer idFeeItem = parseFirstIdFeeItem(conflict.getConflictData());
            param.setIdFeeItem(idFeeItem == null ? null : thirdFeeCodeMap.get(idFeeItem));
            return param;
        }).collect(Collectors.toList());
    }

    /**
     * 从 ConflictData JSON 数组中解析第一个非空的 idFeeItem
     *
     * @param conflictData JSON 数组字符串，元素含 idFeeItem（可能为 null）
     * @return 第一个非空 idFeeItem，解析不到返回 null
     */
    private Integer parseFirstIdFeeItem(String conflictData) {
        if (StrUtil.isBlank(conflictData)) {
            return null;
        }
        try {
            cn.hutool.json.JSONArray array = cn.hutool.json.JSONUtil.parseArray(conflictData);
            if (array == null || array.isEmpty()) {
                return null;
            }
            for (Object item : array) {
                if (item == null) {
                    continue;
                }
                Integer idFeeItem = ((cn.hutool.json.JSONObject) item).getInt("idFeeItem");
                if (idFeeItem != null) {
                    return idFeeItem;
                }
            }
        } catch (Exception e) {
            log.warn("解析ConflictData中的idFeeItem失败，conflictData:{}", conflictData, e);
        }
        return null;
    }
}
