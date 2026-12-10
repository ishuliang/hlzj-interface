package com.hjk.init.hems.hemsinterface.domain.bo;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpExaminationFormFeeItemImportBO.java
 * @Description 收费项信息
 * @createTime 2024年03月06日 10:32:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class KpExaminationFormFeeItemImportBO {

    private String feeItemCode;

    private String feeGroups;

    private String feeItemName;

    private String isState;

    private String isComplete;

    private String summary;

    private String checkDoctorName;

    private String checkDoctorNamePic;

    private String reviewDoctorName;

    private String reviewDate;

    private String reviewDoctorNamePic;

    private String checkDate;

    private String isCheck;

    private Boolean declined;

    private Boolean forceEnd;

    private String displayOrder;

    private List<KpExaminationFormItemImportBO> examinationItemList;
}
