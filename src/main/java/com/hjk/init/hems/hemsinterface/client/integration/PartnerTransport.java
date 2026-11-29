package com.hjk.init.hems.hemsinterface.client.integration;

import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import java.net.URI;
import java.util.Map;

public interface PartnerTransport {
    Reply post(URI uri, Map<String, String> headers, byte[] body, int maxResponseBytes, DirectionPolicy policy);

    final class Reply {
        public final int status;
        public final byte[] body;

        public Reply(int status, byte[] body) {
            this.status = status;
            this.body = body.clone();
        }
    }
}
