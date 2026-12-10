package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;
import lombok.experimental.Accessors;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.File;

@Table(name = "VocaPatientExamItemPicture")
@Data
@Accessors(chain = true)
public class KpVocaPatientExamItemPicture {

    /**
     * 影像图片ID
     */
    @Id
    @Column(name = "ID_ExamItemPicture",insertable = false)
    private Integer idExamItemPicture;

    /**
     * 科室ID
     */
    @Column(name = "ID_Depart")
    private Integer idDepart;

    /**
     * 人员ID
     */
    @Column(name = "ID_Patient")
    private Integer idPatient;

    /**
     * 图片编号
     */
    @Column(name = "PictureCode")
    private String pictureCode;

    /**
     * 图片地址
     */
    @Column(name = "PictureUrl")
    private String pictureUrl;

    /**
     * 业务检查项ID
     */
    @Column(name = "ID_PatientExamItem")
    private Integer idPatientExamItem;

    /**
     * 采集时间
     */
    @Column(name = "CollectionTime")
    private String collectionTime;

    /**
     * 采集人ID
     */
    @Column(name = "ID_Collection")
    private Integer idCollection;

    /**
     * 采集人名称
     */
    @Column(name = "CollectionName")
    private String collectionName;

    /**
     * 操作人ID
     */
    @Column(name = "ID_Operate")
    private Integer idOperate;

    /**
     * 操作人名称
     */
    @Column(name = "OperateName")
    private String operatename;

    /**
     * 操作时间
     */
    @Column(name = "OperateTime")
    private String operatetime;

    /**
     * 状态 1进报告 0不进报告
     */
    @Column(name = "IS_State")
    private String isState;

    /**
     * 文件类型：0/null:未知 1:pic 2:PDF 3：word ;4:excel;5:dicom
     */
    @Column(name = "FileType")
    private Integer fileType;

    /**
     * 文件类型：0/null:自动获取的 1:手动上传
     */
    @Column(name = "FileFrom")
    private Integer fileFrom;

    @Transient
    private Integer idPatientFeeItem;

    @Transient
    private File file;
}
