package com.hjk.init.hems.hemsinterface.filter.integration;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;

final class JsonRequest extends HttpServletRequestWrapper {
    private final byte[] body;
    private final boolean json;

    JsonRequest(HttpServletRequest request, byte[] body) {
        this(request, body, true);
    }

    JsonRequest(HttpServletRequest request, byte[] body, boolean json) {
        super(request);
        this.body = body;
        this.json = json;
    }

    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream input = new ByteArrayInputStream(body);
        return new ServletInputStream() {
            @Override public int read() { return input.read(); }
            @Override public boolean isFinished() { return input.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(ReadListener listener) { throw new IllegalStateException("仅支持同步 JSON"); }
        };
    }

    @Override public BufferedReader getReader() {
        java.nio.charset.Charset charset = getCharacterEncoding() == null ? StandardCharsets.ISO_8859_1
                : java.nio.charset.Charset.forName(getCharacterEncoding());
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }
    @Override public int getContentLength() { return body.length; }
    @Override public long getContentLengthLong() { return body.length; }
    @Override public String getContentType() { return json ? "application/json" : super.getContentType(); }
    @Override public String getCharacterEncoding() { return json ? "UTF-8" : super.getCharacterEncoding(); }

    @Override
    public String getHeader(String name) {
        if ("Content-Length".equalsIgnoreCase(name)) {
            return Integer.toString(body.length);
        }
        if (json && "Content-Type".equalsIgnoreCase(name)) {
            return getContentType();
        }
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if ("Content-Length".equalsIgnoreCase(name) || json && "Content-Type".equalsIgnoreCase(name)) {
            return Collections.enumeration(Collections.singletonList(getHeader(name)));
        }
        return super.getHeaders(name);
    }
}
