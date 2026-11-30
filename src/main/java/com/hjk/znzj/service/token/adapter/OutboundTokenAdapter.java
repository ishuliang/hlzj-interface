package com.hjk.znzj.service.token.adapter;

import com.hjk.znzj.client.integration.PartnerTransport;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.model.token.AccessToken;

public interface OutboundTokenAdapter {
    AccessToken fetch(DirectionPolicy policy, PartnerTransport rawTransport, long nowMillis);

}
