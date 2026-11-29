package com.hjk.init.hems.hemsinterface.util.integration;

import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;

public final class BoundedBody {
    private BoundedBody() {
    }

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
