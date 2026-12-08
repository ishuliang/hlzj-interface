package com.hjk.init.hems.hemsinterface.common;

/**
 * @description 返回码
 * @Author shiminghui
 * @date 2018/10/12 11:02
 */
public enum ResultCode {

    SUCCESS(0, "请求正常"),
    BIZ(516, "业务异常"),
    SYSTERM(500, "系统异常"),
    INVALID_TOKEN(401, "未授权");

    /**
     * 返回码code
     */
    private final int code;
    /**
     * 返回码描述
     */
    private final String text;

    ResultCode(int code, String text) {
        this.code = code;
        this.text = text;
    }

    /**
     * 根据code获取枚举类型
     *
     * @param code
     * @return
     */
    public static ResultCode getByCode(int code) {
        for (ResultCode v : ResultCode.values()) {
            if (v.getCode() == code) {
                return v;
            }
        }
        return null;
    }

    public int getCode() {
        return code;
    }

    public String getText() {
        return text;
    }
}
