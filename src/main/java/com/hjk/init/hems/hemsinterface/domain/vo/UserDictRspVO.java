package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 13:47
 */
@Data
public class UserDictRspVO {

    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<UserDictVO> rows;
}
