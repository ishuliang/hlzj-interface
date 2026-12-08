package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/7/14
 */
@Data
public class DictFeeVO implements Serializable {
    private static final long serialVersionUID = -4963419787824681456L;

    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<DictFeeItemVO> rows;
}
