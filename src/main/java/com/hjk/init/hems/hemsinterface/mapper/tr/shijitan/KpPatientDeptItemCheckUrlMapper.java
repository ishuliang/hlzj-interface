package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.PatientDeptItemCheckUrl;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface KpPatientDeptItemCheckUrlMapper {
    int deleteDepartmentAttachments(@Param("patientDepartId") int patientDepartId);

    int insertDepartmentAttachments(@Param("attachments") List<PatientDeptItemCheckUrl> attachments);
}
