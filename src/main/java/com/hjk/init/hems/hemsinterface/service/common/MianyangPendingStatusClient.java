package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.config.MianyangSourceCondition;
import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.MianyangPendingStatusSourceMapper;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.List;

@Service("mianyangPendingStatusClient")
@Conditional(MianyangSourceCondition.class)
public class MianyangPendingStatusClient {
    @Resource
    private MianyangPendingStatusSourceMapper sourceMapper;

    public List<MianyangSourceStatus> query(List<String> patientCodes) {
        if (patientCodes.isEmpty() || patientCodes.size() > 20) {
            throw new IllegalArgumentException("体软状态查询每批限1至20份");
        }
        return sourceMapper.query(patientCodes);
    }
}
