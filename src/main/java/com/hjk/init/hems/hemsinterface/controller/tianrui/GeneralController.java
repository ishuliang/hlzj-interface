package com.hjk.init.hems.hemsinterface.controller.tianrui;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.service.tianrui.ExamDataService;
import lombok.extern.slf4j.Slf4j;
import javax.annotation.Resource;
import org.springframework.web.bind.annotation.*;


/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-10-30 11:29
 */
@RestController("tianruiGeneralController")
@RequestMapping("/tianrui/general")
@Slf4j
public class GeneralController {

    @Resource
    private ExamDataService examDataService;

    @GetMapping("sync/report")
    @ResponseBody
    public ResultData<Boolean> syncExamReport(@RequestParam("patientCode") String patientCode) {
        log.info("同步患者检查报告数据,patientCode:{}", patientCode);
        examDataService.syncGeneralReport(patientCode);
        return new ResultData<>(200,true,"成功");
    }

}
