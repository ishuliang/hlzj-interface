package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

import java.util.List;

@Data
public class ReportVo {
    private ReportUser user;
    private List<ReportDeptItemDto> deptItems;
 }
