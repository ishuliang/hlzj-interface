package com.hjk.init.hems.hemsinterface.service.tianrui;

import com.hjk.init.hems.hemsinterface.domain.tr.PushReportCheckResult;

import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
public interface AbstractVerifyReport {
    List<PushReportCheckResult> execute(Integer idPatient);
}
