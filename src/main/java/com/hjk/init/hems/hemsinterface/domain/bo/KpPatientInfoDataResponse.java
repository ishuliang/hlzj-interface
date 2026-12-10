package com.hjk.init.hems.hemsinterface.domain.bo;



import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PatientInfoReponse.java
 * @Description 体检人信息
 * @createTime 2024年08月09日 02:00:00
 */
@Data
@NoArgsConstructor
public class KpPatientInfoDataResponse {

    /**
     * 下一页是否还有数据 true=有 false=没有
     */
    private Boolean hasMore;
    /**
     * 当前页
     */
    private long pageNum;

    /**
     * 体检数据
     */
    private List<KpPatientInfoRequest> rows;


    public KpPatientInfoDataResponse(Boolean hasMore, long pageNum, List<KpPatientInfoRequest> rows) {
        this.hasMore = hasMore;
        this.pageNum = pageNum;
        this.rows = rows;
    }
}
