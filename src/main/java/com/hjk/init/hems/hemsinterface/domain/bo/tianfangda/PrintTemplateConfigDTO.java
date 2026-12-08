package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/6/12
 */
@Data
public class PrintTemplateConfigDTO implements Serializable {
    private static final long serialVersionUID = 7240653144554638432L;

    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<PrintTemplateConfigItemDTO> rows;
}
