package com.hjk.init.hems.hemsinterface.exceptions;

public enum ResultStatusCode {;


    private int code;
    private String msg;


    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }


    /**
     * @Title:
     * @MethodName: * @param null
     * @Return
     * @Exception
     * @Description:
     * @author: J.X.H.
     * @date: 2020-04-09 15:33
     */
    ResultStatusCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
