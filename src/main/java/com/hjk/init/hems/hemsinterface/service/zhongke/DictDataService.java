package com.hjk.init.hems.hemsinterface.service.zhongke;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;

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
