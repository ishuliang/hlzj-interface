package com.hjk.init.hems.hemsinterface.domain.bo.model.inf;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName InfResData.java
 * @Description TODO
 * @createTime 2023年11月26日 13:05:00
 */
@Data
public class InfResData implements Serializable {

    private String id;

    private List<InfChoice> choices;

    private Object object;

    private Object ext;
}
