package com.hjk.init.hems.hemsinterface.domain.vo;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 体软人员字典分页结果。 */
@Getter
@Setter
public class UserDictRspVO {
    private Integer pageNum;
    private Integer pageSize;
    private String pageTotal;
    private List<UserDictVO> rows;
}
