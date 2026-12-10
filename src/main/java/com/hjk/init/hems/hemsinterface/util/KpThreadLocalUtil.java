package com.hjk.init.hems.hemsinterface.util;

import com.hjk.init.hems.hemsinterface.domain.dto.KpOperate;


/**
 * @version V1.0
 * @Title:
 * @BelongProjecet hjk
 * @BelongPackage com.hjk.init.hemshjk.filters
 * @Description:
 * @Copyright
 * @author: J.X.H.
 * @date: 2021/1/20$ 13:52$
 */

public class KpThreadLocalUtil {


    static final ThreadLocal<KpOperate> sThreadLocal = new ThreadLocal<>();

    static final ThreadLocal<String> msgThreadLocal = new ThreadLocal<>();

    public static KpOperate getOperate() {
        return sThreadLocal.get();
    }

    public static void setOperate(KpOperate operate) {
        sThreadLocal.set(operate);
    }

    public static String getMsg(){
        return msgThreadLocal.get();
    }

    public static void setMsg(String msg){
        msgThreadLocal.set(msg);
    }

    public static void removeMsg(){
        msgThreadLocal.remove();
    }
}
