package com.hjk.init.hems.hemsinterface.domain.dto;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 检查小结及建议
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class KpDemonstrationSummaryAndSuggestion {

    /**
     * 检查小结
     */
    private String examinationSummary;

    /**
     * 检查建议
     */
    private String suggestion;
}
