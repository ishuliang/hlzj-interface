package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingException;
import com.hjk.init.hems.hemsinterface.domain.bo.KangpingUserDictFilterRequest;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingReportPullService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingReportRangeRequest;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KangpingUserDictSyncService;
import com.hjk.init.hems.hemsinterface.task.shijitan.KangpingUserDictTask;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import java.util.List;

@RestController("kangpingSyncController")
@RequestMapping("/kangping/sync")
@Profile({"shijitan", "shijitan-dev"})
@Validated
public class KangPingSyncController {
    private final KangpingReportPullService reports;
    private final KangpingUserDictSyncService users;
    private final KangpingUserDictTask userDictTask;

    @Autowired
    public KangPingSyncController(KangpingReportPullService reports,
                                  KangpingUserDictSyncService users,
                                  KangpingUserDictTask userDictTask) {
        this.reports = reports;
        this.users = users;
        this.userDictTask = userDictTask;
    }

    public KangPingSyncController(KangpingReportPullService reports) {
        this(reports, null, null);
    }

//    @RequestMapping(value = "/pullReport/byPatientCode", method = {RequestMethod.GET, RequestMethod.POST})
//    public KangPingResponse<String> pullByPatientCode(@RequestParam("patientCode") String patientCode) {
//        reports.pullByPatientCode(patientCode);
//        return KangPingResponse.ok("已处理单个体检号", patientCode);
//    }

    @PostMapping("/pullReport/byTimeRange")
    public KangPingResponse<Void> pullByTimeRange(@RequestBody QueryPatientCodeRequest request) {
        reports.pullRange(request);
        return KangPingResponse.ok("指定时间范围的报告同步已完成");
    }

    @PostMapping("/userDict/sync")
    public KangPingResponse<Void> syncUserDict() {
        userDictTask.runNow();
        return KangPingResponse.ok("用户字典同步已完成");
    }

    @PostMapping("/userDict/query")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public KangPingResponse<List<UserDictVO>> queryUserDict(@RequestBody KangpingUserDictFilterRequest request) {
        if (!hasFilter(request)) {
            throw new KangpingException(400, 400, "userCode 和 userName 至少填写一个");
        }
        return KangPingResponse.ok("体软用户查询完成",
                users.queryUsers(request.getUserCode(), request.getUserName()));
    }

    @PostMapping("/userDict/syncMatched")
    public KangPingResponse<List<UserDictVO>> syncMatchedUserDict(
            @RequestBody KangpingUserDictFilterRequest request) {
        if (!hasFilter(request)) {
            throw new KangpingException(400, 400, "userCode 和 userName 至少填写一个");
        }
        List<UserDictVO> matches = users.syncUsers(request.getUserCode(), request.getUserName());
        if (matches.isEmpty()) {
            throw new KangpingException(404, 404, "体软未查询到匹配人员，未执行本地同步");
        }
        return KangPingResponse.ok("匹配人员已同步到本地用户表", matches);
    }

    private boolean hasFilter(KangpingUserDictFilterRequest request) {
        return request != null && (org.springframework.util.StringUtils.hasText(request.getUserCode())
                || org.springframework.util.StringUtils.hasText(request.getUserName()));
    }
}
