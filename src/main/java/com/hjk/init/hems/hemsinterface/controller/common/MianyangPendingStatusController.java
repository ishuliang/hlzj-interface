package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.MianyangPendingStatusJob;
import com.hjk.init.hems.hemsinterface.service.common.MianyangPendingStatusService;
import org.springframework.context.annotation.Conditional;
import com.hjk.init.hems.hemsinterface.config.MianyangSourceCondition;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import javax.annotation.Resource;

@RestController("mianyangPendingStatusController")
@Conditional(MianyangSourceCondition.class)
@RequestMapping("/common/mianyang/pending-status-sync")
public class MianyangPendingStatusController {
    @Resource
    private MianyangPendingStatusService service;

    @PostMapping
    public ApiResponse<MianyangPendingStatusJob> start() {
        return ApiResponse.ok("任务已受理", service.start());
    }

    @GetMapping
    public ApiResponse<MianyangPendingStatusJob> current() {
        return ApiResponse.ok("最近一次任务", service.current());
    }
}
