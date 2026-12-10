package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.util.Md5Exclude;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpFeeItemInfoRequest.java
 * @Description 收费项信息
 *    "feeItemId":"HY0002",
 *                     "feeItemName":"尿常规",
 *                     "gender":0,
 *                     "marriage":1,
 *                     "price":6,
 *                     "describe":"",
 *                     "isState":1,
 *                     "sortNo":1,
 * @createTime 2024年03月04日 09:32:00
 */
@Data

@AllArgsConstructor
@NoArgsConstructor
public class KpFeeItemInfoRequest {

    @NotEmpty(message = "收费项目唯一标识不能为空")
    private String feeItemId;

    @Md5Exclude

    @NotBlank(message = "收费项目名称不能为空")
    private String feeItemName;
    @Md5Exclude

    private String assemItemName;

    private String feeItemCode;

    private String feeGroups;

    private String assemItemCode;

    @Md5Exclude

    private String gender;

    @Md5Exclude

    private String marriage;

    @Md5Exclude

    private String price;

    @Md5Exclude

    private String describe;

    @Md5Exclude

    @NotBlank(message = "是否启用不能为空")
    private String isState;

    @Md5Exclude

    private String sortNo;

    private String summary;

    @NotEmpty
    @Valid
    private List<KpExamItemInfoRequest> examItemInfos;

    private String finished_sign;

    private String checkDoctorName;

    private String checkDoctorNamePic;

    private String reviewDoctorName;

    private String reviewDoctorNamePic;

    private String checkDate;

    private String isExamine;

    private String examineReason;

    private Boolean declined;

    private Boolean forceEnd;

    private String district;


    public String getFeeItemId() {
        return feeItemId != null ? feeItemId : assemItemCode;
    }

    public String getFeeItemName() {
        return feeItemName != null ? feeItemName : assemItemName;
    }
}
