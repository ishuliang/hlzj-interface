package com.hjk.init.hems.hemsinterface.service.tianrui;

import java.util.List;

/**
 * 三方医院检查数据
 */
public interface ThirdExamData<T> {

    /**
     * 获取第三方医院检查数据
     * @param patientCode
     * @return
     */
    List<T> getExamData(String patientCode);





}
