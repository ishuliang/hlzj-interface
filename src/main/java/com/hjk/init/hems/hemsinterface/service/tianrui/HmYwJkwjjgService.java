package com.hjk.init.hems.hemsinterface.service.tianrui;

import java.util.List;

/**
 * @description
 * @Author shiminghui
 * @date 2024/5/10 15:20
 */
public interface HmYwJkwjjgService {

    /**
     * 执行问卷同步
     *
     * @return
     */
    boolean excuteSync();

    /**
     * 执行问卷同步
     * @param patientThirdCodes
     * @return
     */
    Boolean executeSync(List<String> patientThirdCodes);

    /**
     * 重新同步问卷
     */
    void reSyncQuestion(List<String> patientCodes);

    /**
     * 重新同步问卷任务
     */
    void reSyncQuestionTask();
}
