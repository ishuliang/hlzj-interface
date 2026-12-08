package com.hjk.init.hems.hemsinterface.service.impl;

import cn.hutool.core.exceptions.ExceptionUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.mapper.tr.SysInterfaceLogMapper;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.util.ThreadLocalUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;

/**
 * @author zlp
 * @description
 * @since 2025/8/13
 */
@Service
public class SysInterfaceLogServiceImpl implements SysInterfaceLogService {
    @Resource
    private SysInterfaceLogMapper sysInterfaceLogMapper;
    @Override
    public SysInterfaceLog insertLog(String url, String interfaceDesc, String sendParam) {
        SysInterfaceLog sysInterfaceLog = new SysInterfaceLog();
        sysInterfaceLog.setPatientCode(ThreadLocalUtil.getMsg());
        sysInterfaceLog.setThirdUrl(url);
        sysInterfaceLog.setSendParam(sendParam);
        sysInterfaceLog.setCreateTime(new Date());
        sysInterfaceLog.setIsState(1);
        sysInterfaceLog.setInterfaceDesc(interfaceDesc);
        sysInterfaceLogMapper.insert(sysInterfaceLog);
        return sysInterfaceLog;
    }

    @Override
    public SysInterfaceLog insertLog(String patientCode, String url, String interfaceDesc, String sendParam, String sendParam2) {
        SysInterfaceLog sysInterfaceLog = new SysInterfaceLog();
        sysInterfaceLog.setPatientCode(patientCode);
        sysInterfaceLog.setInterfaceDesc(interfaceDesc);
        sysInterfaceLog.setThirdUrl(url);
        sysInterfaceLog.setSendParam(sendParam);
        sysInterfaceLog.setReqParam(sendParam2);
        sysInterfaceLog.setCreateTime(new Date());
        sysInterfaceLog.setIsState(1);
        sysInterfaceLogMapper.insert(sysInterfaceLog);
        return sysInterfaceLog;
    }

    @Override
    public SysInterfaceLog insertLogEntity(SysInterfaceLog log) {
        sysInterfaceLogMapper.insert(log);
        return log;
    }

    @Override
    public void updateLog(SysInterfaceLog syslog) {
        syslog.setEndTime(new Date());
        sysInterfaceLogMapper.updateByPrimaryKeySelective(syslog);
    }

    @Override
    public void updateLogError(SysInterfaceLog syslog, Exception e) {
        syslog.setErrorType(2);
        syslog.setIsState(3);
        syslog.setErrorMsg(ExceptionUtil.stacktraceToString(e));
        syslog.setEndTime(new Date());
        sysInterfaceLogMapper.updateByPrimaryKeySelective(syslog);
    }

    @Override
    public int count(String patientCode, String url) {
        SysInterfaceLog sysInterfaceLog = new SysInterfaceLog();
        sysInterfaceLog.setPatientCode(patientCode);
        sysInterfaceLog.setThirdUrl(url);
        return sysInterfaceLogMapper.selectCount(sysInterfaceLog);
    }

    @Override
    public void insertSyncReportFail(String patientCode, String param, Exception e) {
        SysInterfaceLog sysInterfaceLog = new SysInterfaceLog();
        sysInterfaceLog.setPatientCode(patientCode);
        sysInterfaceLog.setInterfaceDesc("同步报告失败");
        sysInterfaceLog.setSendParam(param);
        sysInterfaceLog.setCreateTime(new Date());
        sysInterfaceLog.setIsState(3);
        sysInterfaceLog.setErrorMsg(ExceptionUtil.stacktraceToString(e));
        sysInterfaceLogMapper.insert(sysInterfaceLog);
    }
}
