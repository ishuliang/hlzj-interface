package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

@Data
public class ReportUser {
    private String sequenceId; // 体检流程的唯一id
    private String fid; // 渠道号
    private String envName; // 医院名称
    private String name; // 用户姓名
    private String phone; // 手机号码
    private String idCard; // 身份证号
    private String gender; // 性别（0：未知 1:男 2：女）
    private String birthday; // 出生年月（YYYY-MM-DD）
    private String age; // 年龄
    private String examType; // 体检类型分类名称/获取医院原始名字（健康检/职业检/福利检）
    private String summaryer; // 总检医生姓名
    private String auditor; // 审核医生姓名
    private String checkTime; // 检查时间（yyyy-MM-dd HH:mm:ss）
    private String lastUpdateTime; // 报告总检时间
    private String pdfUrl; // PDF地址
    private CompanyInfo companyInfo; // 单位信息
    private BatchInfo batchInfo; // 批次信息
    private String summary; // 总检结论
    private String suggest; // 建议
    private String conclusion; // 总检结论$总检建议$重症级别@
    private String level; //
    private String married;
    private Integer patientLevel;
}
