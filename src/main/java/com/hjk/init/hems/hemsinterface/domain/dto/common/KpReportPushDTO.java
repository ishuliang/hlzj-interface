package com.hjk.init.hems.hemsinterface.domain.dto.common;

import com.hjk.init.hems.hemsinterface.domain.bo.KpConclusionResponse;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data

public class KpReportPushDTO implements Serializable {
    private static final long serialVersionUID = -3821160888738546168L;

    private Integer idPatient;

    private String patientCode;

    private Integer idOperate;

    private String operateName;

    private Integer idFinalExam;

    private String finalExamCode;

    private String finalExamName;

    private String finalExamTime;

    private Integer idFinalJudgment;

    private String finalJudgmentCode;

    private String finalJudgmentName;

    private String finalJudgmentTime;

    private String status;

    private String healthSuggestTitleMark;

    private List<KpConclusionResponse> conclusionList;

    private String summary;
}
