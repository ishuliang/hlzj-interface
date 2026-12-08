package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-03-11 13:24
 */
@Data
public class PushReportRequestParam {

    private String patientCode;

    private List<ConclusionAndSuggestVO> conclusionAndSuggestList;

}
