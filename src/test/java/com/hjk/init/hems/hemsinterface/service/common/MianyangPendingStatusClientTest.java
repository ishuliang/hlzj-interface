package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.MianyangPendingStatusSourceMapper;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Collections;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MianyangPendingStatusClientTest {
    @Test
    public void limitsSourceLookupAndPropagatesTimeoutWithoutFalseSuccess() {
        MianyangPendingStatusSourceMapper mapper = mock(MianyangPendingStatusSourceMapper.class);
        MianyangPendingStatusClient client = new MianyangPendingStatusClient();
        ReflectionTestUtils.setField(client, "sourceMapper", mapper);
        when(mapper.query(Collections.singletonList("P1"))).thenReturn(Collections.<MianyangSourceStatus>emptyList());
        assertTrue(client.query(Collections.singletonList("P1")).isEmpty());
        when(mapper.query(Collections.singletonList("P1"))).thenThrow(new IllegalStateException("查询超时"));
        try { client.query(Collections.singletonList("P1")); fail(); } catch (IllegalStateException expected) { }
        try { client.query(Collections.nCopies(21, "P1")); fail(); } catch (IllegalArgumentException expected) { }
        try { client.query(Collections.<String>emptyList()); fail(); } catch (IllegalArgumentException expected) { }
    }
}
