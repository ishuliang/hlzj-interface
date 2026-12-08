package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.mapper.tr.OcrExamResultRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
public class OcrExamResultRecordService {

    @Resource
    private OcrExamResultRecordMapper ocrExamResultRecordMapper;

    public void save(OcrExamResultRecord record) {
        if (record == null) {
            return;
        }
        try {
            ocrExamResultRecordMapper.insertSelective(record);
        } catch (Exception e) {
            log.error("OCR追溯记录写入失败，patientCode={}，status={}，reason={}",
                    record.getPatientCode(), record.getApplyStatus(), e.getClass().getSimpleName());
        }
    }
}
