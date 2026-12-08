package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 15:29
 */
@Data
public class QuestionnaireDictRspVO {

    private Integer pageNum;

    private Boolean hasMore;

    private List<QuestionnaireDictVO> rows;
}
