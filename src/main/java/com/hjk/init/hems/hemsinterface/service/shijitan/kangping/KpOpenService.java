package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpPatientAuditInfo;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Profile({"shijitan", "shijitan-dev"})
public class KpOpenService {
    private final KpVocaPatientMapper kpVocaPatientMapper;

    public KangPingResponse<KpPatientAuditInfo> selectStateByPatientCode(String patientCode) {
        if (!StringUtils.hasText(patientCode)) {
            return KangPingResponse.fail("patientCode 必须为非空字符串");
        }
        String state = kpVocaPatientMapper.selectState(patientCode);
        if (!StringUtils.hasText(state)) {
            return KangPingResponse.fail("体检人不存在或报告状态为空");
        }
        String status;
        switch (state) {
            case "5":
                status = "1";
                break;
            case "7":
                status = "2";
                break;
            case "8":
                status = "5";
                break;
            default:
                return KangPingResponse.fail("不支持的报告状态：" + state);
        }
        KpPatientAuditInfo info = new KpPatientAuditInfo();
        info.setPatientCode(patientCode);
        info.setStatus(status);
        return KangPingResponse.ok("查询成功", info);
    }
}
