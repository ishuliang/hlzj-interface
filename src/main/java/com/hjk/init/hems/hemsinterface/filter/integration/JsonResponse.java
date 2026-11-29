package com.hjk.init.hems.hemsinterface.filter.integration;

import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;
import javax.servlet.ServletOutputStream;
import javax.servlet.WriteListener;

final class JsonResponse extends HttpServletResponseWrapper {
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final int maximum;
    private PrintWriter writer;
    private final ServletOutputStream stream = new ServletOutputStream() {
        @Override public void write(int value) {
            if (buffer.size() >= maximum) {
                throw SecurityFailure.tooLarge();
            }
            buffer.write(value);
        }
        @Override public boolean isReady() { return true; }
        @Override public void setWriteListener(WriteListener listener) { throw new IllegalStateException("仅支持同步 JSON"); }
    };

    JsonResponse(HttpServletResponse response, int maximum) {
        super(response);
        this.maximum = maximum;
    }

    @Override public ServletOutputStream getOutputStream() { return stream; }
    @Override public PrintWriter getWriter() {
        if (writer == null) {
            writer = new PrintWriter(new OutputStreamWriter(stream, StandardCharsets.UTF_8));
        }
        return writer;
    }
    @Override public void setContentLength(int length) { }
    @Override public void setContentLengthLong(long length) { }
    @Override public void setHeader(String name, String value) {
        if (!bodyHeader(name)) { super.setHeader(name, value); }
    }
    @Override public void addHeader(String name, String value) {
        if (!bodyHeader(name)) { super.addHeader(name, value); }
    }
    @Override public void flushBuffer() { if (writer != null) { writer.flush(); } }
    @Override public boolean isCommitted() { return false; }
    @Override public void resetBuffer() { buffer.reset(); }
    @Override public void reset() { super.reset(); buffer.reset(); }
    @Override public void sendError(int status) { sendError(status, "业务处理失败"); }
    @Override public void sendError(int status, String message) {
        setStatus(status);
        setContentType("application/json");
        buffer.reset();
        byte[] body = StrictJson.write(new com.hjk.init.hems.hemsinterface.common.ResultData<>(status, "业务处理失败"));
        buffer.write(body, 0, body.length);
    }
    @Override public void sendRedirect(String location) { throw SecurityFailure.unavailable(); }

    byte[] body() {
        flushBuffer();
        return buffer.toByteArray();
    }

    private boolean bodyHeader(String name) {
        return "Content-Length".equalsIgnoreCase(name) || "ETag".equalsIgnoreCase(name)
                || "Content-MD5".equalsIgnoreCase(name) || "Digest".equalsIgnoreCase(name);
    }
}
