package com.hjk.init.hems.hemsinterface.domain.vo.weining;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class HospitalCodeDictRspVO implements Serializable {

    private static final long serialVersionUID = 5391256997946780804L;

    private Integer pageNum;

    private Integer pageSize;

    private String pageTotal;

    private List<HospitalCodeDictItemVO> rows;
}
