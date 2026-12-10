package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.PatientDeptItemCheckUrl;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface KpPatientDeptItemCheckUrlMapper {
    List<PatientDeptItemCheckUrl> findDepartmentAttachments(@Param("patientDepartId") int patientDepartId);

    int updateDepartmentAttachment(@Param("attachment") PatientDeptItemCheckUrl attachment);

    int insertDepartmentAttachments(@Param("attachments") List<PatientDeptItemCheckUrl> attachments);

    int deleteDepartmentAttachmentsForPatient(@Param("patient") int patient);
}
