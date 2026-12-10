package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.Table;

@Data
@Table(name = "VocaPatientExamItemPictureConvert")
public class KpVocaPatientExamItemPictureConvert {
    private Integer idExamItemPictureConvert;

    private Integer idExamItemPicture;

    private Integer idDepart;

    private Integer idPatient;

    private String pictureCode;

    private String pictureUrl;

    private Integer idPatientExamItem;

    private String collectionTime;

    private Integer idCollection;

    private String collectionName;

    private Integer idOperate;

    private String operateName;

    private String operateTime;

    private Integer isState;

    private Integer fileType;

    private Integer fileFrom;


}
