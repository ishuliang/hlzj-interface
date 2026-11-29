package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

import java.util.Objects;

@Data
public class ReportViewExamItemSign {

    /**
     * 体检人id
     */
    private String idPatient;

    /**
     * 体检项目id
     */
    private String idExamItem;

    /**
     * 体检人业务检查项id
     */
    private Integer idPatientExamItem;

    /**
     * 影像描述
     */
    private String signValue;


    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        ReportViewExamItemSign that = (ReportViewExamItemSign) o;
        return Objects.equals(idPatient, that.idPatient)
                && Objects.equals(idExamItem, that.idExamItem)
                && Objects.equals(idPatientExamItem, that.idPatientExamItem)
                && Objects.equals(signValue, that.signValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPatient, idExamItem, idPatientExamItem, signValue);
    }
}
