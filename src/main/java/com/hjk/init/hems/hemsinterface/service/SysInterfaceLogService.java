package com.hjk.init.hems.hemsinterface.service;

import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;

/**
 * @author zlp
 * @description
 * @since 2025/8/13
 */

public interface SysInterfaceLogService {
    SysInterfaceLog insertLog(String url, String interfaceDesc, String sendParam);

    SysInterfaceLog insertLog(String patientCode, String url, String interfaceDesc, String sendParam, String sendParam2);

    void updateLog(SysInterfaceLog syslog);
    void updateLogError(SysInterfaceLog syslog, Exception e);

    int count(String patientCode, String url);

    SysInterfaceLog insertLogEntity(SysInterfaceLog log);

    void insertSyncReportFail(String patientCode, String param, Exception e);
}
