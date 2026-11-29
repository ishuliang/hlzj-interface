package com.hjk.init.hems.hemsinterface.service.mianyang;

import com.hjk.init.hems.hemsinterface.domain.dto.mianyang.QualityCrisisRecord;
import com.hjk.init.hems.hemsinterface.mapper.wj.mianyang.QualityCrisisMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service("mianyangQualityCrisisService")
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
public class QualityCrisisService {
    @Resource(name = "mianyangQualityCrisisMapper")
    private QualityCrisisMapper qualityCrisisMapper;

    public List<QualityCrisisRecord> list(Integer idPatient) {
        if (idPatient == null || idPatient <= 0) {
            throw new IllegalArgumentException("体软患者ID必须为正整数");
        }
        return qualityCrisisMapper.selectByPatientId(idPatient);
    }
}
