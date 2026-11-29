package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import com.hjk.init.hems.hemsinterface.domain.dto.MianyangPendingStatusJob;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.mapper.tr.MianyangPendingStatusMapper;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class MianyangPendingStatusServiceTest {
    private final MianyangPendingStatusMapper mapper = mock(MianyangPendingStatusMapper.class);
    private final MianyangPendingStatusClient client = mock(MianyangPendingStatusClient.class);
    private final List<Runnable> tasks = new ArrayList<>();

    @Test
    public void submissionIsImmediateAndIdempotentAndSingleFailureIsIsolated() {
        MianyangPendingStatusService service = service(tasks::add);
        MianyangPendingStatusJob queued = service.start();
        assertEquals("QUEUED", queued.getStatus());
        assertEquals(queued.getJobId(), service.start().getJobId());
        verifyZeroInteractions(mapper, client);
        assertEquals(1, tasks.size());
        when(mapper.upperBound()).thenReturn(4);
        when(mapper.countPending(4)).thenReturn(4);
        when(mapper.page(0, 4)).thenReturn(Arrays.asList(row(1), row(2), row(3), row(4)));
        when(client.query(anyList())).thenReturn(Arrays.asList(state(1, "6"), state(2, "6"), state(4, "8")));
        when(mapper.advance(1, "5", "6")).thenReturn(1);
        when(mapper.advance(2, "5", "6")).thenThrow(new IllegalStateException("单份写入失败"));
        when(mapper.advance(4, "5", "8")).thenReturn(1);
        tasks.get(0).run();
        MianyangPendingStatusJob job = service.current();
        assertEquals("PARTIAL", job.getStatus());
        assertEquals(4, job.getProcessed());
        assertEquals(2, job.getUpdated());
        assertEquals(2, job.getFailed());
        verify(mapper).advance(4, "5", "8");
        assertEquals("QUEUED", queued.getStatus()); // 之前返回的不可变快照不能被后台修改
    }

    @Test
    public void upstreamBatchTimeoutDoesNotLoseFollowingPage() {
        MianyangPendingStatusService service = service(tasks::add);
        List<VocaPatient> first = new ArrayList<>();
        for (int i = 1; i <= 20; i++) first.add(row(i));
        when(mapper.upperBound()).thenReturn(21);
        when(mapper.page(0, 21)).thenReturn(first);
        when(mapper.page(20, 21)).thenReturn(Collections.singletonList(row(21)));
        when(client.query(anyList())).thenThrow(new IllegalStateException("体软超时"))
                .thenReturn(Collections.singletonList(state(21, "9")));
        when(mapper.advance(21, "5", "9")).thenReturn(1);
        service.start(); tasks.get(0).run();
        assertEquals(21, service.current().getProcessed());
        assertEquals(20, service.current().getFailed());
        assertEquals(1, service.current().getUpdated());
    }

    @Test
    public void unchangedAndConcurrentlyHandledReportsAreSkipped() {
        MianyangPendingStatusService service = service(tasks::add);
        when(mapper.upperBound()).thenReturn(2);
        when(mapper.page(0, 2)).thenReturn(Arrays.asList(row(1), row(2)));
        when(client.query(anyList())).thenReturn(Arrays.asList(state(1, "4"), state(2, "6")));
        service.start(); tasks.get(0).run();
        assertEquals("COMPLETED", service.current().getStatus());
        assertEquals(2, service.current().getSkipped());
        verify(mapper, never()).advance(eq(1), anyString(), anyString());
    }

    @Test
    public void rejectedSubmissionAndDatabaseErrorAreVisibleAndRetryable() {
        MianyangPendingStatusService rejected = service(task -> { throw new RejectedExecutionException(); });
        assertEquals("FAILED", rejected.start().getStatus());
        MianyangPendingStatusService service = service(tasks::add);
        assertNull(service.current());
        String old = service.start().getJobId();
        when(mapper.upperBound()).thenThrow(new IllegalStateException("数据库不可用"));
        tasks.get(0).run();
        assertEquals("FAILED", service.current().getStatus());
        assertNotEquals(old, service.start().getJobId());
    }

    private MianyangPendingStatusService service(Executor executor) {
        MianyangPendingStatusService service = new MianyangPendingStatusService();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        ReflectionTestUtils.setField(service, "client", client);
        ReflectionTestUtils.setField(service, "executor", executor);
        return service;
    }

    @Test
    public void duplicateOrInvalidSourceOnlyFailsThatReportAndReviewStateIsPreserved() {
        MianyangPendingStatusService service = service(tasks::add);
        when(mapper.upperBound()).thenReturn(3);
        when(mapper.page(0, 3)).thenReturn(Arrays.asList(row(1), row(2), row(3)));
        when(client.query(anyList())).thenReturn(Arrays.asList(state(1, "6"), state(1, "8"),
                state(2, "BAD"), state(3, "7")));
        when(mapper.advance(3, "5", "7")).thenReturn(1);
        service.start(); tasks.get(0).run();
        assertEquals(3, service.current().getProcessed());
        assertEquals(2, service.current().getFailed());
        assertEquals(1, service.current().getUpdated());
        verify(mapper).advance(3, "5", "7");
        verify(mapper, never()).advance(eq(1), anyString(), anyString());
    }

    private VocaPatient row(int id) {
        VocaPatient row = new VocaPatient(); row.setIdPatient(id); row.setPatientCode("P" + id); row.setIsState("5");
        return row;
    }

    private MianyangSourceStatus state(int id, String status) {
        MianyangSourceStatus state = new MianyangSourceStatus(); state.setPatientCode("P" + id);
        state.setState(status); return state;
    }
}
