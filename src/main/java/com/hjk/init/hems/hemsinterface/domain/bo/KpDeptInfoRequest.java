package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.util.Md5Exclude;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpDeptInfoRequest.java
 * @Description 分科数据
 * @createTime 2024年03月04日 09:41:00
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KpDeptInfoRequest implements Serializable {

    @NotBlank(message = "科室id不能为空")
    private String deptId;

    @Md5Exclude

    @NotBlank(message = "科室名称不能为空")
    private String deptName;

    private String deptCode;

    private String departId;

    @Md5Exclude

    private String departName;

    private String departCode;

    @Md5Exclude

    private String note;

    @Md5Exclude

    private String sortNo;

    @Md5Exclude

    private String departType;

    @Md5Exclude

    @NotBlank(message = "科室状态不能为空")
    private String state;

    @NotBlank(message = "小结数据不能为空")
    private String summary;

    @NotBlank(message = "小结时间不能为空")
    private String summaryTime;

    @NotBlank(message = "科室医生姓名不能为空")
    private String deptOperatorName;

    @NotBlank(message = "科室医生id不能为空")
    private String deptOperatorId;

    /**
     * 科室病史
     */
    private String medicalHistory;

    private String doctorCode;

    @com.alibaba.fastjson.annotation.JSONField(name = "IsCheck")
    @com.fasterxml.jackson.annotation.JsonProperty("IsCheck")
    @com.fasterxml.jackson.annotation.JsonAlias("isCheck")

    private String isCheck;

    /**
     * 仅供301使用
     */

    @NotEmpty
    @Valid
    private List<KpFeeItemInfoRequest> assemItemInfos;

    @NotEmpty
    @Valid
    private List<KpFeeItemInfoRequest> feeItemInfos;

    private List<DeptItemCheckUrl> deptItemCheckUrls;


}
