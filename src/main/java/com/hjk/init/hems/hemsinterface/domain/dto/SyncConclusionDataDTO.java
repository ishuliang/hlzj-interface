package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName SyncConclusionDTO.java
 * @Description 同步结论DTO
 * @createTime 2024年08月08日 09:02:00
 */
@Data
public class SyncConclusionDataDTO {
    private boolean hasMore;
    private long pageNum;
    private long pageSize;
    private long pageTotal;
    private List<SyncConclusionDetailDTO> rows;

    private List<SyncConclusionDetailDTO> data;
}
