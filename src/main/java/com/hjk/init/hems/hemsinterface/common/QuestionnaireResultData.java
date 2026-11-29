package com.hjk.init.hems.hemsinterface.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
public class QuestionnaireResultData implements Serializable {
    private static final long serialVersionUID = -6584958467651575272L;

   //结果类型 0:成功 其他数字:失败
    private int rescode;

    //描述处理结果说明
    private String restext;

    //返回结构体，后文除非特殊说明，否则返回都为空
    private String resbody;

    public QuestionnaireResultData() {
        this.rescode = 0;
        this.restext = "成功";
        this.resbody = "";
    }

    public QuestionnaireResultData(int code, String restext) {
        this.rescode = code;
        this.restext = restext;
        this.resbody = "";
    }
}
