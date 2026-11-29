package com.hjk.init.hems.hemsinterface.service.token.adapter;

import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.bo.token.AccessToken;

public interface OutboundTokenAdapter {
    AccessToken fetch(DirectionPolicy policy, PartnerTransport rawTransport, long nowMillis);

}
