package com.hjk.init.hems.hemsinterface.domain.bo;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/1/14 15:58
 * @Version V1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor

public class KpConclusionResponse {
    /**
     * 结论名称
     */

    private String conclusionName;

    /**
     * 重症级别
     */

    private Integer idSeverelevel;

    /**
     * 结论序号
     */

    private Integer conclusionOrder;

    private String conclusionBasis;

    /**
     * 建议
     */

    private String suggest;

    /**
     * 是否AI生成
     */

    private String suggestType;
}
