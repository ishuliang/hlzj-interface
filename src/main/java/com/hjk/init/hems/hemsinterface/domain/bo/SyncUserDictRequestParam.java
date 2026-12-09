package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Getter;
import lombok.Setter;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/** 主检读取体软人员字典的分页参数。 */
@Getter
@Setter
public class SyncUserDictRequestParam {
    @NotNull
    @Min(1)
    private Integer pageNum;

    @NotNull
    @Min(1)
    private Integer pageSize;
}
