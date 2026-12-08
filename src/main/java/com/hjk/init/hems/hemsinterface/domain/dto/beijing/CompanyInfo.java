package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

@Data
public class CompanyInfo {
    private String companyId; // 体检单位id
    private String companyName; // 体检单位名称
    private String contactName; // 体检单位联系人姓名
    private String contactPhone; // 体检单位联系方式
}
