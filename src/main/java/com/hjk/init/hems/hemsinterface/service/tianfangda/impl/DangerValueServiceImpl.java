package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.TypeReference;
import com.google.common.base.Strings;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientDangerValue;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientDangerValueMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.DangerValueService;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2025/5/16
 */
@Service("tianfangdaDangerValueService")
@Slf4j
public class DangerValueServiceImpl implements DangerValueService {
    @Resource
    private VocaPatientDangerValueMapper vocaPatientDangerValueMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;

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
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_DANGER_VALUE;
            requestVO.setPatientId(vocaPatient.getPatientCode());
            response = httpRequestUtil.sendPost(url, requestVO, new TypeReference<ThirdApiResponse<DangerValueRspVO>>(){}, "危机值查询", tianfangdaApiProperties.isIgnoreSslVerify());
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
        Map<String, DictDepart> departMap = dictDepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getThirdIdDepart, Function.identity(), (v1, v2) -> v1));
        Example example = new Example(VocaPatientDangerValue.class);
        example.createCriteria().andEqualTo("idPatient", patientId);
        List<VocaPatientDangerValue> result = vocaPatientDangerValueMapper.selectByExample(example);
        Map<String, VocaPatientDangerValue> map = result.stream().collect(Collectors.toMap(VocaPatientDangerValue::getDepartName, Function.identity(), (v1, v2) -> v1));
        for (DangerValueVO dangerValue : rsp.getDangerValues()) {
            //先查询有没有，如果有做更新，如果没有做插入
            DictDepart dictDepart = departMap.get(dangerValue.getDepartId());
            if (dictDepart == null){
                log.info("{}：没有匹配的科室", dangerValue.getDepartId());
                continue;
            }
            VocaPatientDangerValue vocaPatientDangerValueOld = map.get(dictDepart.getDepartName());
            if (vocaPatientDangerValueOld != null){
                // 已存在
                vocaPatientDangerValueOld.setDangerValue(Integer.parseInt(dangerValue.getValue()));
                vocaPatientDangerValueOld.setUpdateTime(DateUtil.formatDateTime(new Date()));
                vocaPatientDangerValueMapper.updateByPrimaryKeySelective(vocaPatientDangerValueOld);
                continue;
            }

            VocaPatientDangerValue vocaPatientDangerValue = new VocaPatientDangerValue();
            vocaPatientDangerValue.setIdPatient(Integer.parseInt(patientId));
            vocaPatientDangerValue.setDepartName(dictDepart == null ?  dangerValue.getDepartId() : dictDepart.getDepartName() );
            vocaPatientDangerValue.setDangerDescription("来自体软的危急值");
            vocaPatientDangerValue.setDangerValue(Integer.parseInt(dangerValue.getValue()));
            vocaPatientDangerValue.setCreator("管理员");
            Date currentDate = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String formattedDate = dateFormat.format(currentDate);
            vocaPatientDangerValue.setCreateTime(formattedDate);
            vocaPatientDangerValue.setUpdateTime(formattedDate);
            vocaPatientDangerValue.setIsDeleted(0);
            // vocaPatientDangerValue.setSuggest();
            vocaPatientDangerValueMapper.insert(vocaPatientDangerValue);
        }
        return ApiResponse.ok("危机值查询成功", rsp);
    }
}
