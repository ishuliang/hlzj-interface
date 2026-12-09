package com.hjk.init.hems.hemsinterface.controller.shijitan;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingReportPullService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingReportRangeRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;

@RestController("shijitanTestController")
@RequestMapping("/shijitan/test")
@Profile({"shijitan", "shijitan-dev"})
@Validated
public class TestController {
    private final KangpingReportPullService reports;

    public TestController(KangpingReportPullService reports) {
        this.reports = reports;
    }

    @RequestMapping(value = "/pullReport/byPatientCode", method = {RequestMethod.GET, RequestMethod.POST})
    public ApiResponse pullByPatientCode(@RequestParam("patientCode") String patientCode) {
        reports.pullByPatientCode(patientCode);
        return ApiResponse.ok("已处理单个体检号", patientCode);
    }

    @PostMapping("/pullReport/byTimeRange")
    public ApiResponse pullByTimeRange(@Valid @RequestBody KangpingReportRangeRequest request) {
        reports.pull(request.getStartTime(), request.getEndTime(), request.getState());
        return ApiResponse.ok("指定时间范围的报告同步已完成");
    }
}
