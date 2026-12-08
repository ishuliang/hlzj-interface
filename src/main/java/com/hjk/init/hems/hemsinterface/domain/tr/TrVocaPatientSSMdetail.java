package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;

/**
 * @Package： com.domain
 * @Class： VocapatientSSMdetail
 * @Description： TODO
 * @Author： dcd
 * @Date：Created in 2021/12/28 10:17 上午
 */
@Data
@Table(name = "VocapatientSSMdetail")
public class TrVocaPatientSSMdetail implements Serializable {
    @Id
    @Column(name = "id_patientssmdetail", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientSsmDetail;

    @Column(name = "id_patientSSM")
    private String idPatientSsm;

    @Column(name = "id_sub")
    private Integer idSub;

    @Column(name = "sub_name")
    private String subName;

    @Column(name = "is_selected")
    private Integer isSelected;

    @Column(name = "id_choice")
    private String idChoice;

    @Column(name = "choice_name")
    private String choiceName;

    /**
     * 是否是重点項目 0=否 1=是
     */
    @Column(name = "important")
    private Integer important;

    private static final long serialVersionUID = 1L;
}
