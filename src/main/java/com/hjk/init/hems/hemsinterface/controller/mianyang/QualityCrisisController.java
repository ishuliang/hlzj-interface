package com.hjk.init.hems.hemsinterface.controller.mianyang;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.dto.mianyang.QualityCrisisRecord;
import com.hjk.init.hems.hemsinterface.service.mianyang.QualityCrisisService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController("mianyangQualityCrisisController")
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
public class QualityCrisisController {
    @Resource(name = "mianyangQualityCrisisService")
    private QualityCrisisService qualityCrisisService;

    @PostMapping("/mianyang/general/getQualityCrisisList")
    public ResultData<List<QualityCrisisRecord>> list(@RequestParam Integer idPatient) {
        return new ResultData<>(qualityCrisisService.list(idPatient));
    }
}
