package com.hjk.init.hems.hemsinterface.domain.bo.model.inf;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName InfChoices.java
 * @Description TODO
 * @createTime 2023年11月26日 13:04:00
 */
@Data
public class InfChoice {

    @JsonProperty("finish_reason")
    private String finishReason;

    @JsonProperty("index")
    private Integer index;

    @JsonProperty("message")
    private InfChoiceMessage message;



}
