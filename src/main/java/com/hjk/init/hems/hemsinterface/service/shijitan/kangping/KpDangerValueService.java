package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.config.KpWeiningApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KpThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.dto.KpVocaPatientDangerValueDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralDictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.vo.KpDangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.KpDangerValueRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.KpDangerValueVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralDictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientDangerValueMapper;
import cn.hutool.core.date.DateUtil;
import com.hjk.init.hems.hemsinterface.util.KpHttpRequestUtil;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tk.mybatis.mapper.entity.Example;
import javax.annotation.Resource;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@Profile({"shijitan", "shijitan-dev"})
public class KpDangerValueService {
    @Resource
    private KpVocaPatientDangerValueMapper vocaPatientDangerValueMapper;

    @Resource
    private KpGeneralVocaPatientMapper vocapatientMapper;

    @Resource
    private KpGeneralDictDepartMapper dictDepartMapper;

    @Resource
    private KpGeneralDictExamItemMapper dictExamItemMapper;

    @Resource
    private KpHttpRequestUtil httpRequestUtil;

    @Resource
    private KpWeiningApiProperties weiningApiProperties;

    public ApiResponse getDangerValueByPatientId(KpDangerValueRequestVO requestVO) {
        String patientId = requestVO.getPatientId();
        if (!StringUtils.hasText(patientId)) {
            return ApiResponse.fail("体检编号不能为空");
        }
        return queryDangerValues(vocapatientMapper.selectByPrimaryKey(patientId), requestVO);
    }

    public ApiResponse getDangerValueByPatientCode(String patientCode) {
        if (!StringUtils.hasText(patientCode)) {
            return ApiResponse.fail("patientCode 必须为非空字符串");
        }
        Example example = new Example(KpGeneralVocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientCode);
        return queryDangerValues(vocapatientMapper.selectOneByExample(example), new KpDangerValueRequestVO());
    }

    private ApiResponse queryDangerValues(KpGeneralVocaPatient vocaPatient, KpDangerValueRequestVO requestVO) {
        if (vocaPatient == null){
            log.info("体检人为空");
            return ApiResponse.fail("体检人为空");
        }
        KpThirdApiResponse<KpDangerValueRspVO> response = null;
        try {
            String url = weiningApiProperties.getApiHost() + KpThirdConstant.API_DANGER_VALUE;
            requestVO.setPatientId(vocaPatient.getPatientCode());
            response = httpRequestUtil.sendPost(url, requestVO, new TypeReference<KpThirdApiResponse<KpDangerValueRspVO>>(){}, "危机值查询", weiningApiProperties.isIgnoreSslVerify());
            if (!Objects.equals(response.getCode(), 200)){
                return ApiResponse.fail("危机值查询失败");
            }
        }catch (Exception e){
            log.info("危机值查询异常");
            return ApiResponse.fail("危机值查询异常");
        }
        KpDangerValueRspVO rsp = response.getRsp();
        if (CollectionUtils.isEmpty(rsp.getDangerValues())){
            return ApiResponse.fail("危机值为空");
        }
        // 提取需要查询的科室ID和检查项目ID（去重、过滤空值）
        Set<String> departIds = rsp.getDangerValues().stream()
                .map(KpDangerValueVO::getDepartId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());
        Set<String> examItemIds = rsp.getDangerValues().stream()
                .map(KpDangerValueVO::getExamItemId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());
        // 按ID集合查询字典
        Map<String, KpGeneralDictDepart> departMap = new HashMap<>();
        if (!departIds.isEmpty()) {
            Example departExample = new Example(KpGeneralDictDepart.class);
            departExample.createCriteria().andIn("thirdIdDepart", departIds);
            departMap = dictDepartMapper.selectByExample(departExample).stream()
                    .collect(Collectors.toMap(KpGeneralDictDepart::getThirdIdDepart, Function.identity(), (v1, v2) -> v1));
        }
        Map<String, KpGeneralDictExamItem> examItemMap = new HashMap<>();
        if (!examItemIds.isEmpty()) {
            Example examItemExample = new Example(KpGeneralDictExamItem.class);
            examItemExample.createCriteria().andIn("interfaceCode1", examItemIds);
            examItemMap = dictExamItemMapper.selectByExample(examItemExample).stream()
                    .collect(Collectors.toMap(KpGeneralDictExamItem::getInterfaceCode1, Function.identity(), (v1, v2) -> v1));
        }
        List<KpVocaPatientDangerValueDTO> dtos = Lists.newArrayList();
        for (KpDangerValueVO dangerValue : rsp.getDangerValues()) {
            // 科室名称：查到字典用名称，查不到用id填充
            KpGeneralDictDepart dictDepart = departMap.get(dangerValue.getDepartId());
            String departName = dictDepart != null ? dictDepart.getDepartName() : dangerValue.getDepartId();
            // 检查项目名称：查到字典用名称，查不到用id填充
            KpGeneralDictExamItem dictExamItem = examItemMap.get(dangerValue.getExamItemId());
            String examItemName = dictExamItem != null ? dictExamItem.getExamItemName() : dangerValue.getExamItemId();

            dtos.add(KpVocaPatientDangerValueDTO.builder()
                    .idPatient(vocaPatient.getIdPatient())
                    .departName(departName)
                    .examItemName(examItemName)
                    .dangerDescription(dangerValue.getValue())
                    .suggest("")
                    .dangerValue(1)
                    .creator("sync")
                    .createTime(DateUtil.now())
                    .updater("sync")
                    .updateTime(DateUtil.now())
                    .isDeleted(0)
                    .build());
        }
        if (!CollectionUtils.isEmpty(dtos)) {
            List<KpVocaPatientDangerValue> entities = KpVocaPatientDangerValue.dtos2Entities(dtos);
            for (KpVocaPatientDangerValue entity : entities) {
                entity.setCreator("管理员");
                entity.setCreateTime(DateUtil.now());
            }
            for (List<KpVocaPatientDangerValue> each : Lists.partition(entities, 30)) {
                try {
                    vocaPatientDangerValueMapper.batchInsert(each);
                } catch (Exception e) {
                    log.error("批量插入危急值失败", e);
                }
            }
        }
        return ApiResponse.ok("危机值查询成功", rsp);
    }

    public ApiResponse dangerValueSync(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + KpThirdConstant.API_DANGER_VALUE_SYNC;
            KpThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<KpThirdApiResponse<Object>>(){}, "危急值同步", weiningApiProperties.isIgnoreSslVerify());
            if (response != null && response.getCode() != null && response.getCode() == 200) {
                return ApiResponse.ok("危急值同步成功", response.getRsp());
            } else {
                String msg = response != null ? response.getMessage() : "三方无响应";
                return ApiResponse.fail("危急值同步失败: " + msg);
            }
        } catch (Exception e) {
            log.error("危急值同步异常: ", e);
            return ApiResponse.fail("危急值同步异常");
        }
    }

    public ApiResponse dangerValueCancel(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + KpThirdConstant.API_DANGER_VALUE_CANCEL;
            KpThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<KpThirdApiResponse<Object>>(){}, "危急值撤销", weiningApiProperties.isIgnoreSslVerify());
            if (response != null && response.getCode() != null && response.getCode() == 200) {
                return ApiResponse.ok("危急值撤销成功", response.getRsp());
            } else {
                String msg = response != null ? response.getMessage() : "三方无响应";
                return ApiResponse.fail("危急值撤销失败: " + msg);
            }
        } catch (Exception e) {
            log.error("危急值撤销异常: ", e);
            return ApiResponse.fail("危急值撤销异常");
        }
    }

    public ApiResponse dangerValueQuery(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + KpThirdConstant.API_DANGER_VALUE_QUERY;
            KpThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<KpThirdApiResponse<Object>>(){}, "危急值查询", weiningApiProperties.isIgnoreSslVerify());
            if (response != null && response.getCode() != null && response.getCode() == 200) {
                return ApiResponse.ok("危急值查询成功", response.getRsp());
            } else {
                String msg = response != null ? response.getMessage() : "三方无响应";
                return ApiResponse.fail("危急值查询失败: " + msg);
            }
        } catch (Exception e) {
            log.error("危急值查询异常: ", e);
            return ApiResponse.fail("危急值查询异常");
        }
    }
}
