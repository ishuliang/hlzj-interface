package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.occupational.OccupationalPatientSyncBundle;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElectricalAudiometry;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewOccupationalPatientData;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

/**
 * 职业检数据独立 MD5（F08-I02）单元测试。
 *
 * <p>重点验证：电测听点位顺序不影响摘要（保证重复同步不会因查询顺序变化而误判为"数据变了"），
 * 以及职业资料 / 电测听任何实质变化都会改变摘要（保证能触发落库）。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
public class OccupationalPatientSyncServiceMd5Test {

    private final OccupationalPatientSyncService service = new OccupationalPatientSyncService();

    @Test
    public void 电测听点位顺序变化不影响摘要() {
        OccupationalPatientSyncBundle a = bundleOf(patientData("physical:types:C", "position:status:B", 0),
                Arrays.asList(point(1, 0, "500", "20"), point(0, 0, "1000", "25")),
                extend("10", "20"));
        OccupationalPatientSyncBundle b = bundleOf(patientData("physical:types:C", "position:status:B", 0),
                Arrays.asList(point(0, 0, "1000", "25"), point(1, 0, "500", "20")),
                extend("10", "20"));

        assertEquals(service.buildOccupationalMd5(a), service.buildOccupationalMd5(b));
    }

    @Test
    public void 岗位状态变化改变摘要() {
        OccupationalPatientSyncBundle a = bundleOf(patientData("physical:types:C", "position:status:B", 0), null, null);
        OccupationalPatientSyncBundle b = bundleOf(patientData("physical:types:C", "position:status:A", 0), null, null);

        assertNotEquals(service.buildOccupationalMd5(a), service.buildOccupationalMd5(b));
    }

    @Test
    public void 危害因素变化改变摘要() {
        ReportViewOccupationalPatientData base = patientData("physical:types:C", "position:status:B", 0);
        ReportViewOccupationalPatientData changed = patientData("physical:types:C", "position:status:B", 0);
        changed.setOcdFactorId("101、202");

        assertNotEquals(service.buildOccupationalMd5(bundleOf(base, null, null)),
                service.buildOccupationalMd5(bundleOf(changed, null, null)));
    }

    @Test
    public void 复查标识由ReExamIdPatient派生且影响摘要() {
        // ReExamIdPatient 非空且非 0 -> 复查 1，与首次检查 0 必须产生不同摘要
        assertNotEquals(
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 5), null, null)),
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 0), null, null)));
        // 摘要同时保留体软原始 ReExamIdPatient，保证源端值变化能被镜像到目标库 VocaPatientExtend
        assertNotEquals(
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 5), null, null)),
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 7), null, null)));
    }

    @Test
    public void 电测听点位与汇总变化改变摘要() {
        List<ReportViewElectricalAudiometry> points = Collections.singletonList(point(1, 1, "6000", "30"));
        OccupationalPatientSyncBundle base = bundleOf(patientData("physical:types:C", "position:status:B", 0),
                points, extend("10", "20"));

        List<ReportViewElectricalAudiometry> changedPoints = Collections.singletonList(point(1, 1, "6000", "35"));
        assertNotEquals(service.buildOccupationalMd5(base),
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 0),
                        changedPoints, extend("10", "20"))));

        assertNotEquals(service.buildOccupationalMd5(base),
                service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 0),
                        points, extend("11", "20"))));
    }

    @Test
    public void 相同数据摘要稳定() {
        String first = service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 0),
                Collections.singletonList(point(1, 1, "6000", "30")), extend("10", "20")));
        String second = service.buildOccupationalMd5(bundleOf(patientData("physical:types:C", "position:status:B", 0),
                Collections.singletonList(point(1, 1, "6000", "30")), extend("10", "20")));

        assertNotNull(first);
        assertEquals(first, second);
    }

    private OccupationalPatientSyncBundle bundleOf(ReportViewOccupationalPatientData data,
                                                   List<ReportViewElectricalAudiometry> points,
                                                   ReportViewElecAudioMetryExtend extend) {
        OccupationalPatientSyncBundle bundle = new OccupationalPatientSyncBundle();
        bundle.setPatientCode("TJ202609070001");
        bundle.setOccupationalPatientData(data);
        if (points != null) {
            bundle.setElectricalAudiometries(new ArrayList<>(points));
        }
        bundle.setElecAudioMetryExtend(extend);
        return bundle;
    }

    private ReportViewOccupationalPatientData patientData(String physicalTypes, String positionStatus, Integer reExamIdPatient) {
        ReportViewOccupationalPatientData data = new ReportViewOccupationalPatientData();
        data.setIdPatient(1001);
        data.setPatientCode("TJ202609070001");
        data.setPhysicalTypes(physicalTypes);
        data.setPhysicalTypeName("职业健康检");
        data.setPositionStatus(positionStatus);
        data.setOcdFactorId("101");
        data.setOcdFactorName("噪声");
        data.setOcdFactorType("10");
        data.setReExamIdPatient(reExamIdPatient);
        return data;
    }

    private ReportViewElectricalAudiometry point(Integer ear, Integer conductType, String freq, String volume) {
        ReportViewElectricalAudiometry point = new ReportViewElectricalAudiometry();
        point.setSourceIdPatient(1001);
        point.setPatientCode("TJ202609070001");
        point.setEar(ear);
        point.setConductType(conductType);
        point.setFreq(freq);
        point.setVolume(volume);
        point.setFix("0");
        point.setIsShield(0);
        point.setIsResp(0);
        return point;
    }

    private ReportViewElecAudioMetryExtend extend(String leftAvgBone, String rightAvgBone) {
        ReportViewElecAudioMetryExtend extend = new ReportViewElecAudioMetryExtend();
        extend.setPatientCode("TJ202609070001");
        extend.setLeftAvgBone(leftAvgBone);
        extend.setRightAvgBone(rightAvgBone);
        return extend;
    }
}
