package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import java.util.List;

@Data
@ApiModel(description = "医疗检查数据")
public class BJ301RegPatInfo {
    @ApiModelProperty(value = "记录列表", required = true)
    private List<Row> rows;

    @ApiModelProperty(value = "当前页码", example = "1")
    private int pagenum;

    @ApiModelProperty(value = "是否有更多数据", example = "false")
    private boolean hasMore;

    @Data
    @ApiModel(description = "医疗检查数据")
    public static class Row {
        @ApiModelProperty(value = "检查来源", example = "门诊")
        private String pe_source;

        @ApiModelProperty(value = "年龄", example = "71")
        private String age;

        @ApiModelProperty(value = "证件类型", example = "1")
        private String cardType;

        @ApiModelProperty(value = "结论与建议")
        private List<Object> conclusionAndSuggest;

        @ApiModelProperty(value = "科室信息")
        private List<Object> deptInfos;

        @ApiModelProperty(value = "性别，1表示男，2表示女", example = "1")
        private String gender;

        @ApiModelProperty(value = "分组代码")
        private String groupCode;

        @ApiModelProperty(value = "健康指导")
        private String healthGuidance;

        @ApiModelProperty(value = "健康问题")
        private String healthQuestions;

        @ApiModelProperty(value = "身份证号")
        private String idCard;

        @ApiModelProperty(value = "婚姻状况，2表示已婚", example = "2")
        private String married;

        @ApiModelProperty(value = "病史")
        private String medicalHistory;

        @ApiModelProperty(value = "疾病列表")
        private List<Disease> disease;

        @ApiModelProperty(value = "机构信息")
        private OrgInfo orgInfo;

        @ApiModelProperty(value = "患者ID", example = "2")
        private String patientId;

        @ApiModelProperty(value = "检查访问ID", example = "9")
        private String pe_visit_id;

        @ApiModelProperty(value = "患者等级", example = "2")
        private String patientLevel;

        @ApiModelProperty(value = "患者姓名", example = "aa")
        private String patientName;

        @ApiModelProperty(value = "出生日期")
        private String date_of_birth;

        @ApiModelProperty(value = "部门名称")
        private String dept_name;

        @ApiModelProperty(value = "联系电话")
        private String phone;

        @ApiModelProperty(value = "体检类型")
        private String physicalTypes;

        @ApiModelProperty(value = "登记人姓名", example = "管理员")
        private String registerName;

        @ApiModelProperty(value = "登记时间", example = "2025-09-08 16:57:45")
        private String registerTime;

        @ApiModelProperty(value = "登记用户ID", example = "TJ")
        private String registerUserId;

        @ApiModelProperty(value = "状态", example = "-1")
        private String status;

        @ApiModelProperty(value = "初检代码")
        private String firstExamCode;

        @ApiModelProperty(value = "初检时间")
        private String firstExamTime;

        @ApiModelProperty(value = "终检代码")
        private String finalExamCode;

        @ApiModelProperty(value = "终检时间")
        private String finalExamTime;

        @ApiModelProperty(value = "套餐代码")
        private String suitCode;

        @ApiModelProperty(value = "是否暂停")
        private String suspend;

        @ApiModelProperty(value = "任务代码")
        private String taskCode;

        @ApiModelProperty(value = "未检查信息")
        private Object unExamInfos;
    }

    @Data
    @ApiModel(description = "疾病信息")
    public static class Disease {
        @ApiModelProperty(value = "危险程度")
        private String danger;

        @ApiModelProperty(value = "检查项目图片URLs")
        private Object examItemCheckUrls;

        @ApiModelProperty(value = "检查项目ID", example = "JKGL01")
        private String examItemId;

        @ApiModelProperty(value = "检查项目LIS标签")
        private String examItemLisTag;

        @ApiModelProperty(value = "检查项目名称", example = "疾病风险评估")
        private String examItemName;

        @ApiModelProperty(value = "检查项目备注")
        private String examItemNote;

        @ApiModelProperty(value = "检查项目操作ID")
        private String examItemOperateId;

        @ApiModelProperty(value = "检查项目操作人姓名")
        private String examItemOperateName;

        @ApiModelProperty(value = "检查项目操作时间", example = "2025-09-08 17:02:42")
        private String examItemOperateTime;

        @ApiModelProperty(value = "检查项目严重程度ID")
        private String examItemSevereLevelId;

        @ApiModelProperty(value = "检查项目严重程度名称")
        private String examItemSevereLevelName;

        @ApiModelProperty(value = "检查项目标志ID")
        private String examItemSignId;

        @ApiModelProperty(value = "检查项目标志名称")
        private String examItemSignName;

        @ApiModelProperty(value = "检查项目标志图片")
        private String examItemSignPic;

        @ApiModelProperty(value = "检查项目值")
        private String examItemValue;

        @ApiModelProperty(value = "参考范围最大值")
        private String rangeMaxValue;

        @ApiModelProperty(value = "参考范围最小值")
        private String rangeMinValue;

        @ApiModelProperty(value = "参考范围值")
        private String rangeValue;

        @ApiModelProperty(value = "单位")
        private String unit;
    }

    @Data
    @ApiModel(description = "机构信息")
    public static class OrgInfo {
        @ApiModelProperty(value = "机构ID", example = "****")
        private String idOrg;

        @ApiModelProperty(value = "机构名称", example = "个人体检")
        private String orgName;

        @ApiModelProperty(value = "机构访问ID", example = "0")
        private String orgVisitId;
    }
}
