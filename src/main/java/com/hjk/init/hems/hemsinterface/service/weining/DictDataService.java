package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
public interface DictDataService {

    /**
     * 同步用户
     */
    void syncUserDict();

    /**
     * 同步结论
     */
    void syncConclusionDict();

    /**
     * 同步科室
     */
    void syncDept();

    /**
     * 同步医院编码字典
     */
    void syncHospitalCodeDict();

    /**
     * 从报告同步结果中提取医院编码字典
     */
    void syncHospitalCodeDict(List<PatientInfoRequest> patientInfoRequests);

    /**
     * 同步收费项
     */
    void syncFeeItem();
    /**
     * 同步检查项
     */
    void syncExamItem();

    List<DictUser> userListByCache();

    void deptDictSync();

}
