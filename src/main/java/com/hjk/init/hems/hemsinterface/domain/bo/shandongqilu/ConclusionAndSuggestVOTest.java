package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-03-11 13:25
 */
@Data
public class ConclusionAndSuggestVOTest {

    private String orderCode;

    private String operateCode;

    private String operateTime;

    private String sourceType;

    private String reportPdfUrl;

    private Integer reportPdfStatus;

    private List<ConclusionVO> abnormalDetails;

    private List<SuggestVO> adviceDetails;

}
