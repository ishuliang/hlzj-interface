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
public class DictExamVO implements Serializable {
    private static final long serialVersionUID = 8226567887182885340L;

    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<DictExamItemVO> rows;
}
