package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.DangerValueRequest;
import com.hjk.init.hems.hemsinterface.service.common.CommonDangerValueService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 15:47
 * @Version V1.0
 */
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@RestController("commonDangerValueController")
@RequestMapping("common/dangerValue")
@Slf4j
public class DangerValueController {

    @Resource
    private CommonDangerValueService commonDangerValueService;

    /**
     * 危急值同步
     * @param request
     * @return
     */
    @PostMapping("/getAndSaveDangerValue")
    @ResponseBody
    public ResultData<Boolean> getAndSaveDangerValue(@Valid @RequestBody DangerValueRequest request) {
        log.info("getAndSaveDangerValue request:{}", request);
        boolean res = commonDangerValueService.getAndSaveDangerValue(request.getIdPatient(), request.getPatientThirdCode());
        return new ResultData<>(res, "", res, 400);
    }

}
