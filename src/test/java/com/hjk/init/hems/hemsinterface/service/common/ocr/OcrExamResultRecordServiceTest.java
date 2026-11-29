package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.mapper.tr.OcrExamResultRecordMapper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class OcrExamResultRecordServiceTest {

    @Mock
    private OcrExamResultRecordMapper mapper;
    @InjectMocks
    private OcrExamResultRecordService service;

    @Test
    public void shouldIgnoreRecordInsertFailure() {
        when(mapper.insertSelective(any(OcrExamResultRecord.class))).thenThrow(new RuntimeException("db error"));

        service.save(record());

        verify(mapper).insertSelective(any(OcrExamResultRecord.class));
    }

    private OcrExamResultRecord record() {
        OcrExamResultRecord record = new OcrExamResultRecord();
        record.setPatientCode("26041600084");
        record.setApplyStatus("APPLIED");
        return record;
    }
}
