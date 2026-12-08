package com.hjk.init.hems.hemsinterface.service.weining;

import com.hjk.init.hems.hemsinterface.domain.bo.weining.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import com.hjk.init.hems.hemsinterface.domain.vo.weining.HospitalCodeDictItemVO;
import com.hjk.init.hems.hemsinterface.service.weining.impl.ExamDataServiceImpl;
import com.hjk.init.hems.hemsinterface.service.weining.impl.DictDataServiceImpl;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class WeiningHospitalCodeDictSourceTest {

    @Test
    public void shouldDeclareHospitalCodeSyncContractAndUseHospitalCodeParentType() throws Exception {
        String serviceSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/DictDataService.java");
        String implSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/DictDataServiceImpl.java");
        String patientSource = read("src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/PatientInfoRequest.java");

        assertTrue("DictDataService should declare syncHospitalCodeDict", serviceSource.contains("void syncHospitalCodeDict();"));
        assertTrue("DictDataService should declare row-based syncHospitalCodeDict",
                serviceSource.contains("void syncHospitalCodeDict(List<PatientInfoRequest> patientInfoRequests);"));
        assertTrue("DictDataServiceImpl should write hospitalCode as parentTypeCode",
                implSource.contains("setParentTypeCode(\"hospitalCode\")"));
        assertTrue("PatientInfoRequest should include hospitalName", patientSource.contains("private String hospitalName;"));
    }

    @Test
    public void shouldNormalizeHospitalCodeStateToBinaryFlag() throws Exception {
        Method method = DictDataServiceImpl.class.getDeclaredMethod("normalizeState", String.class);
        method.setAccessible(true);

        assertEquals("1", method.invoke(null, "1"));
        assertEquals("0", method.invoke(null, "0"));
        assertEquals("0", method.invoke(null, "2"));
        assertEquals("0", method.invoke(null, ""));
        assertEquals("0", method.invoke(null, new Object[]{null}));
    }

    @Test
    public void shouldFillHospitalCodeFieldsUsingHospitalCodeCategory() throws Exception {
        DictDataServiceImpl service = new DictDataServiceImpl();
        HospitalCodeDictItemVO item = new HospitalCodeDictItemVO();
        item.setHospitalCode("A01");
        item.setHospitalName("东院区");
        item.setState("1");
        item.setSortNo("");

        Method method = DictDataServiceImpl.class.getDeclaredMethod("buildHospitalCode", HospitalCodeDictItemVO.class, String.class);
        method.setAccessible(true);
        SysCodeType sysCodeType = (SysCodeType) method.invoke(service, item, item.getHospitalCode());

        assertEquals("hospitalCode", sysCodeType.getParentTypeCode());
        assertEquals("A01", sysCodeType.getTypeCode());
        assertEquals("A01", sysCodeType.getInterfaceCode());
        assertEquals("东院区", sysCodeType.getTypeName());
        assertEquals(Integer.valueOf(2), sysCodeType.getTypeLevel());
        assertEquals("99", sysCodeType.getDisplayOrder());
        assertEquals("1", sysCodeType.getIsState());
    }

    @Test
    public void shouldKeepLegacyNoArgSyncAsNoOp() {
        DictDataServiceImpl service = new DictDataServiceImpl();
        service.syncHospitalCodeDict();
    }

    @Test
    public void shouldSyncHospitalCodeFromReportRowsBeforeImport() throws Exception {
        String examSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/ExamDataServiceImpl.java");

        int syncHospitalCodeIndex = examSource.indexOf("dictDataService.syncHospitalCodeDict(patientInfoDataResponse.getRows());");
        int importIndex = examSource.indexOf("importPatientExamData(patientInfoRequest);");

        assertTrue("ExamDataServiceImpl should sync hospitalCode from report rows", syncHospitalCodeIndex >= 0);
        assertTrue("ExamDataServiceImpl should import patient exam data", importIndex >= 0);
        assertTrue("syncHospitalCodeDict(rows) should be called before importPatientExamData",
                syncHospitalCodeIndex < importIndex);
    }

    @Test
    public void shouldResolvePeopleTypeByPhysicalTypeNameAndWriteNumericPatientLevel() throws Exception {
        String examSource = read("src/main/java/com/hjk/init/hems/hemsinterface/service/weining/impl/ExamDataServiceImpl.java");

        assertTrue("ExamDataServiceImpl should query peopleType by parentTypeCode",
                examSource.contains("andEqualTo(\"parentTypeCode\", \"peopleType\")"));
        assertTrue("ExamDataServiceImpl should query peopleType by physicalTypeName",
                examSource.contains("andEqualTo(\"typeName\", patientInfoRequest.getPhysicalTypeName())")
                        || examSource.contains("andEqualTo(\"typeName\", physicalTypeName)"));
        assertTrue("ExamDataServiceImpl should write patientLevel to examinationFormImportBO",
                examSource.contains("examinationFormImportBO.setPatientLevel("));
        assertTrue("ExamDataServiceImpl should write patientLevel into VocaPatient.idPatientLevel",
                examSource.contains("vocapatient.setIdPatientLevel(examinationFormImportBO.getPatientLevel())"));
        assertTrue("ExamDataServiceImpl should filter numeric peopleType codes",
                examSource.contains("StrUtil.isNumeric") || examSource.contains("typeCode.matches(\"\\\\d+\")"));
        assertTrue("ExamDataServiceImpl should trim physicalTypeName before peopleType query or insert",
                examSource.contains("StrUtil.trim(patientInfoRequest.getPhysicalTypeName())")
                        || examSource.contains("StrUtil.trim(physicalTypeName)"));
        assertTrue("ExamDataServiceImpl should use dedicated lock or synchronized block for peopleType insert",
                examSource.contains("PEOPLE_TYPE_LOCK") || examSource.contains("synchronized (peopleType") || examSource.contains("synchronized (PEOPLE_TYPE_LOCK)"));
    }

    @Test
    public void shouldReturnNullWhenPhysicalTypeNameIsBlank() throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        Method method = ExamDataServiceImpl.class.getDeclaredMethod("normalizePeopleTypeName", String.class);
        method.setAccessible(true);

        assertNull(method.invoke(service, "   "));
    }

    @Test
    public void shouldUseExistingPeopleTypeCodeValueInsteadOfSysCodeTypeId() throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        Method method = ExamDataServiceImpl.class.getDeclaredMethod("parsePeopleTypeCode", String.class, String.class);
        method.setAccessible(true);

        assertEquals(Integer.valueOf(7), method.invoke(service, "7", "一般检查"));
    }

    @Test
    public void shouldIgnoreNonNumericCodesWhenCalculatingNextPeopleTypeCode() throws Exception {
        ExamDataServiceImpl service = new ExamDataServiceImpl();
        Method method = ExamDataServiceImpl.class.getDeclaredMethod("calculateNextPeopleTypeCode", java.util.List.class);
        method.setAccessible(true);

        Integer nextCode = (Integer) method.invoke(service, Arrays.asList(
                codeType("A"),
                codeType("3"),
                codeType("9x"),
                codeType("10")
        ));

        assertEquals(Integer.valueOf(11), nextCode);
    }

    @Test
    public void shouldExposeManualHospitalCodeSyncEndpoint() throws Exception {
        String controllerSource = read("src/main/java/com/hjk/init/hems/hemsinterface/controller/weining/TestController.java");

        assertTrue("TestController should expose /syncHospitalCodeDict endpoint",
                controllerSource.contains("@GetMapping(value = \"/syncHospitalCodeDict\")")
                        || controllerSource.contains("@GetMapping(\"/syncHospitalCodeDict\")"));
        assertTrue("TestController should call dictDataService.syncHospitalCodeDict",
                controllerSource.contains("dictDataService.syncHospitalCodeDict();"));
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    private SysCodeType codeType(String typeCode) {
        SysCodeType sysCodeType = new SysCodeType();
        sysCodeType.setTypeCode(typeCode);
        return sysCodeType;
    }
}
