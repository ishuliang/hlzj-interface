package com.hjk.init.hems.hemsinterface.domain.dto.ssm;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @Package：com.hjk.init.hems.model.vo.ssm
 * @Class：ProblemRequest
 * @Description： 问卷分页查询
 * @Author：cyy
 * @Date：Created in 2021/7/28 4:32 下午
 */
@Data
@ApiModel(value = "问卷分页查询")
public class ProblemRequest {

  @ApiModelProperty("问卷名称")
  private String name;
  @ApiModelProperty("页码")
  private Integer pageNo = 1;
  @ApiModelProperty("页数")
  private Integer pageSize = 10;

}

