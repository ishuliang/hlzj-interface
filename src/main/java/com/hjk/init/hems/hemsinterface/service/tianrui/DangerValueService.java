package com.hjk.init.hems.hemsinterface.service.tianrui;

import com.hjk.init.hems.hemsinterface.domain.bo.InitialInspectionRejectionRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.InitialInspectionRejectionResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.VocaPatientDangerValueDTO;

import java.util.List;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:46
 * @Version V1.0
 */
public interface DangerValueService {

    /**
     * 危急值同步
     *
     * @return
     */
    boolean getAndSaveDangerValue(Integer idpatient, String patientThirdCode);

    /**
     * 执行天瑞初检拒审打回到分科的存储
     *
     * @return
     */
    InitialInspectionRejectionResponse initialInspectionRejection(InitialInspectionRejectionRequest request);

    /**
     * 批量插入
     * @param dtos dtos
     * @return 成功与否
     */
    boolean batchInsert(List<VocaPatientDangerValueDTO> dtos);
    /**
     * 批量更新
     * @param dtos dtos
     * @return 成功与否
     */
    boolean batchUpdate(List<VocaPatientDangerValueDTO> dtos);
    /**
     * 批量软删除
     * @param dtos dtos
     * @return 成功与否
     */
    boolean batchDelete(List<VocaPatientDangerValueDTO> dtos);
}
