package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;

@Table(name = "DictFee_Exam")
@Data
public class KpDictFeeExam {
    @Id
    @Column(name = "ID_Fee_Exam", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idFeeExam;

    @Column(name = "ID_FeeItem")
    private Integer idFeeItem;

    @Column(name = "ID_ExamItem")
    private Integer idExamItem;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

}
