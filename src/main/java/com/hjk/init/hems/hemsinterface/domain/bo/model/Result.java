package com.hjk.init.hems.hemsinterface.domain.bo.model;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.domain.bo.model.inf.InfChoice;
import com.hjk.init.hems.hemsinterface.domain.bo.model.inf.InfResData;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import lombok.Data;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2024/12/9 16:53
 * @Version V1.0
 */
@Data
public class Result<T> implements Serializable {

    private Integer code;

    private String message;

    private T data;

    public Result() {
    }

    public Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }


    public Result(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public boolean isSuccess() {
        return (code == 200 || code == 0) ? true : false;
    }


    public T getObjData(Class<T> clazz) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        return objectMapper.readValue(data.toString(), clazz);
    }

    public List<T> getListData(Class<T> clazz) {
        JSONArray jsonArray = new JSONArray(data);
        return jsonArray.toList(clazz);
    }

    public String getInfContext() throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        InfResData infResData = null;
        if (data instanceof InfResData) {
            infResData = (InfResData) data;
        } else {
            infResData = objectMapper.readValue(data.toString(), InfResData.class);
        }

        List<InfChoice> choices = infResData.getChoices();
        if (CollUtil.isEmpty(choices)) {
            throw new MyBusinessException(-1,"infResData.getChoices() is empty");
        }
        InfChoice infChoice = choices.get(0);
        String content = infChoice.getMessage().getContent();
        return content;
    }

    public String getInfJsonContext() throws IOException {
        String infContext = getInfContext();
        if(infContext.contains("{")&&infContext.contains("}")){
            return infContext.substring(infContext.indexOf("{"),infContext.lastIndexOf("}")+1);
        }
        return null;
    }

}
