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
public class DictDeptVO implements Serializable {

    private static final long serialVersionUID = -9138573979372070116L;
    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<DictDeptItemVO> rows;
}
