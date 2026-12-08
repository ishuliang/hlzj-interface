package com.hjk.init.hems.hemsinterface.util.integration;

import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;

public final class BoundedBody {
    private BoundedBody() {
    }

    /**
     * 分块读取输入流，并限制累计读取的数据大小，避免超大报文被完整载入内存。
     * 数据大小等于上限时允许通过，超过上限则立即抛出异常。
     * 本方法不关闭输入流，由调用方负责管理其生命周期。
     *
     * @param stream 待读取的输入流，例如 HTTP 请求体的数据流
     * @param maximum 允许的数据大小上限，单位为字节，必须非负；例如 16384 表示 16 KB
     * @return 读取到的完整数据；输入流为空时返回空字节数组
     * @throws IOException 读取输入流失败时抛出
     * @throws SecurityFailure 数据超过上限时抛出，状态码为 413，错误码为 PAYLOAD_TOO_LARGE
     */
    public static byte[] read(InputStream stream, int maximum) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(Math.min(maximum, 8192));
        byte[] chunk = new byte[8192];
        int count;
        while ((count = stream.read(chunk)) != -1) {
            if (count > maximum - buffer.size()) {
                throw SecurityFailure.tooLarge();
            }
            buffer.write(chunk, 0, count);
        }
        return buffer.toByteArray();
    }
}
