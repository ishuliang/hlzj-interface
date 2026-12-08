package com.hjk.init.hems.hemsinterface.service.weining.impl;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.WeiningApiProperties;
import com.hjk.init.hems.hemsinterface.domain.dto.VocaPatientDangerValueDTO;

import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictExamItem;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictExamItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.weining.DangerValueService;
import com.hjk.init.hems.hemsinterface.util.DateUtil;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2025/5/16
 */
@Service("weiningDangerValueService")
@Slf4j
public class DangerValueServiceImpl implements DangerValueService {
    @Resource
    private VocaPatientDangerValueMapper vocaPatientDangerValueMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private WeiningApiProperties weiningApiProperties;

    @Override
    public ApiResponse getDangerValueByPatientId(DangerValueRequestVO requestVO) {
        String patientId = requestVO.getPatientId();
        VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(patientId);
        if (vocaPatient == null){
            log.info("体检人为空");
            return ApiResponse.fail("体检人为空");
        }
        if (Strings.isNullOrEmpty(patientId)) {
            return ApiResponse.fail("体检编号不能为空");
        }
        ThirdApiResponse<DangerValueRspVO> response = null;
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DANGER_VALUE;
            requestVO.setPatientId(vocaPatient.getPatientCode());
            response = httpRequestUtil.sendPost(url, requestVO, new TypeReference<ThirdApiResponse<DangerValueRspVO>>(){}, "危机值查询", weiningApiProperties.isIgnoreSslVerify());
            if (!Objects.equals(response.getCode(), 200)){
                return ApiResponse.fail("危机值查询失败");
            }
        }catch (Exception e){
            log.info("危机值查询异常");
            return ApiResponse.fail("危机值查询异常");
        }
        DangerValueRspVO rsp = response.getRsp();
        if (CollectionUtils.isEmpty(rsp.getDangerValues())){
            return ApiResponse.fail("危机值为空");
        }
        // 提取需要查询的科室ID和检查项目ID（去重、过滤空值）
        Set<String> departIds = rsp.getDangerValues().stream()
                .map(DangerValueVO::getDepartId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());
        Set<String> examItemIds = rsp.getDangerValues().stream()
                .map(DangerValueVO::getExamItemId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());
        // 按ID集合查询字典
        Map<String, DictDepart> departMap = new HashMap<>();
        if (!departIds.isEmpty()) {
            Example departExample = new Example(DictDepart.class);
            departExample.createCriteria().andIn("thirdIdDepart", departIds);
            departMap = dictDepartMapper.selectByExample(departExample).stream()
                    .collect(Collectors.toMap(DictDepart::getThirdIdDepart, Function.identity(), (v1, v2) -> v1));
        }
        Map<String, DictExamItem> examItemMap = new HashMap<>();
        if (!examItemIds.isEmpty()) {
            Example examItemExample = new Example(DictExamItem.class);
            examItemExample.createCriteria().andIn("interfaceCode1", examItemIds);
            examItemMap = dictExamItemMapper.selectByExample(examItemExample).stream()
                    .collect(Collectors.toMap(DictExamItem::getInterfaceCode1, Function.identity(), (v1, v2) -> v1));
        }
        List<VocaPatientDangerValueDTO> dtos = Lists.newArrayList();
        for (DangerValueVO dangerValue : rsp.getDangerValues()) {
            // 科室名称：查到字典用名称，查不到用id填充
            DictDepart dictDepart = departMap.get(dangerValue.getDepartId());
            String departName = dictDepart != null ? dictDepart.getDepartName() : dangerValue.getDepartId();
            // 检查项目名称：查到字典用名称，查不到用id填充
            DictExamItem dictExamItem = examItemMap.get(dangerValue.getExamItemId());
            String examItemName = dictExamItem != null ? dictExamItem.getExamItemName() : dangerValue.getExamItemId();

            dtos.add(VocaPatientDangerValueDTO.builder()
                    .idPatient(Integer.parseInt(patientId))
                    .departName(departName)
                    .examItemName(examItemName)
                    .dangerDescription(dangerValue.getValue())
                    .suggest("")
                    .dangerValue(1)
                    .creator("sync")
                    .createTime(DateUtil.getNowTime())
                    .updater("sync")
                    .updateTime(DateUtil.getNowTime())
                    .isDeleted(0)
                    .build());
        }
        if (!CollectionUtils.isEmpty(dtos)) {
            List<VocaPatientDangerValue> entities = VocaPatientDangerValue.dtos2Entities(dtos);
            for (VocaPatientDangerValue entity : entities) {
                entity.setCreator("管理员");
                entity.setCreateTime(DateUtil.getNowTime());
            }
            for (List<VocaPatientDangerValue> each : Lists.partition(entities, 30)) {
                try {
                    vocaPatientDangerValueMapper.batchInsert(each);
                } catch (Exception e) {
                    log.error("批量插入危急值失败", e);
                }
            }
        }
        return ApiResponse.ok("危机值查询成功", rsp);
    }

    @Override
    public ApiResponse dangerValueSync(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DANGER_VALUE_SYNC;
            ThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<ThirdApiResponse<Object>>(){}, "危急值同步", weiningApiProperties.isIgnoreSslVerify());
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

    @Override
    public ApiResponse dangerValueCancel(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DANGER_VALUE_CANCEL;
            ThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<ThirdApiResponse<Object>>(){}, "危急值撤销", weiningApiProperties.isIgnoreSslVerify());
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

    @Override
    public ApiResponse dangerValueQuery(JSONObject dto) {
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DANGER_VALUE_QUERY;
            ThirdApiResponse<Object> response = httpRequestUtil.sendPost(url, dto,
                    new TypeReference<ThirdApiResponse<Object>>(){}, "危急值查询", weiningApiProperties.isIgnoreSslVerify());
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
