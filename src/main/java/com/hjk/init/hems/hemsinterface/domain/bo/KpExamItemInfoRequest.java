package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.util.Md5Exclude;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpExamItemInfoRequest.java
 * @Description 检查项信息集合
 * @createTime 2024年03月04日 09:48:00
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KpExamItemInfoRequest implements Serializable {

    @Md5Exclude

    private String rptItemCode;

    private String examItemId;

    @Md5Exclude

    @NotBlank(message = "检查项目名称不能为空")
    private String examItemName;

    private String examItemValue;

    @Md5Exclude

    private String sortNo;

    private String examItemResult;

    private String examItemSuggest;

    private String examItemView;

    private String rangeMaxValue;

    private String rangeMinValue;

    private String rangeValue;

    private String unit;

    @Md5Exclude

    private String classification;

    private String danger;

    private List<KpExamItemCheckUrl> examItemCheckUrls;

    @Md5Exclude

    private String examItemSevereLevelId;

    @Md5Exclude

    private String examItemSevereLevelName;

    private String examItemLisTag;

    private String abnormalFlag;

    private String examItemNote;

    private String examItemSignId;

    @NotBlank(message = "检查项目签名者姓名不能为空")
    private String examItemSignName;

    private String examItemSignTime;

    private String examItemSignPic;

    private String examItemOperateId;

    @NotBlank(message = "检查项操作人姓名不能为空")
    private String examItemOperateName;

    @NotBlank(message = "检查项操作时间不能为空")
    private String examItemOperateTime;

    private String examItemSummary;

    private String checkDoctorName;

    private String checkDoctorNamePic;

    private String reviewDoctorName;

    private String reviewDoctorNamePic;

    private String checkDate;

    private String imageNumber;

    private String checkNumber;

    private String checkGroupName;

    private Integer idPatientExamItem;
}
