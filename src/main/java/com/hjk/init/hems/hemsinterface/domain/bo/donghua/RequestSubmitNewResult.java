package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;

/**
 * 东华体软 PUB0132 WebService RequestSubmit 应答结构
 * (对应接口文档「应答消息 RequestSubmitNewResult」)
 * <p>
 * 说明：
 * - ResultCode：0=成功，其他=失败（错误代码/提示见 ResultDesc）
 * - ResultList：返回的数据集，结构与具体 RequestCode(RPxxx) 对应
 *
 * @author zlp
 * @description 三方体软 RequestSubmitNewResult
 */
@Data
public class RequestSubmitNewResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 返回状态 0=成功/其他=失败
     * 注意：现场 RP001 返回字符串 "0"，RP007 返回数字 0，此处统一用 String 兼容两者
     */
    @JSONField(name = "ResultCode")
    private String resultCode;

    /**
     * 返回描述：ResultCode 为 0 时为成功，其他为错误代码提示
     */
    @JSONField(name = "ResultDesc")
    private String resultDesc;

    /**
     * 返回数据集：具体节点结构随 RequestCode(RPxxx) 不同而变化，
     * 由调用方按业务码自行解析（JSONObject / JSONArray）。
     */
    @JSONField(name = "ResultList")
    private Object resultList;

    public boolean isSuccess() {
        return resultCode != null && "0".equals(resultCode.trim());
    }

    /**
     * 便捷：以 JSONObject 形式取 ResultList（当结果为对象时）
     */
    public JSONObject resultListAsJsonObject() {
        return resultList instanceof JSONObject ? (JSONObject) resultList : null;
    }
}
