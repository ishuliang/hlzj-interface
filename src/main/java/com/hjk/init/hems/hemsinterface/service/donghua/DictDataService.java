package com.hjk.init.hems.hemsinterface.service.donghua;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import org.springframework.web.multipart.MultipartFile;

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
     * 同步东华结论建议库（RP004）→ ThirdDictConclusion
     */
    void syncThirdConclusionDict();

    /**
     * 同步科室
     */
    void syncDept();
    /**
     * 同步收费项
     */
    void syncFeeItem();
    /**
     * 同步检查项
     */
    void syncExamItem();

    List<DictUser> userListByCache();

    ApiResponse<String> importUserExcel(MultipartFile file);

    void questionnaireSync();
}
