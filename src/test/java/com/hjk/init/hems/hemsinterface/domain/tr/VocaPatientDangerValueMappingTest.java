package com.hjk.init.hems.hemsinterface.domain.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.VocaPatientDangerValueDTO;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 防回归（Redmine #21859）：院方视图已提供异常分类 AbnormalType，
 * DTO 与 HEMS 实体之间来回映射都不能丢掉它，也不做任何值归一（B类 原样传）。
 */
public class VocaPatientDangerValueMappingTest {

    @Test
    public void dto2EntityShouldKeepAbnormalTypeVerbatim() {
        VocaPatientDangerValueDTO dto = VocaPatientDangerValueDTO.builder()
                .idPatient(1001)
                .departName("CT室")
                .examItemName("胸椎正侧位")
                .dangerDescription("胸椎侧弯")
                .suggest("")
                .abnormalType("B类")
                .creator("sync")
                .createTime("2026-09-22 22:48:04")
                .updater("sync")
                .updateTime("2026-09-22 22:48:04")
                .isDeleted(0)
                .build();

        VocaPatientDangerValue entity = VocaPatientDangerValue.dto2Entity(dto);

        assertEquals("B类", entity.getAbnormalType());
        // 新数据不再承载 dangerValue 业务标记
        assertNull(entity.getDangerValue());
        assertEquals("CT室", entity.getDepartName());
        assertEquals("胸椎侧弯", entity.getDangerDescription());
    }

    @Test
    public void entity2DTOShouldKeepAbnormalTypeVerbatim() {
        VocaPatientDangerValue entity = VocaPatientDangerValue.builder()
                .idVocaPatientDangerValue(9L)
                .idPatient(1001)
                .abnormalType("A类")
                .build();

        VocaPatientDangerValueDTO dto = VocaPatientDangerValueDTO.entity2DTO(entity);

        assertEquals("A类", dto.getAbnormalType());
    }

    @Test
    public void nullAbnormalTypeShouldStayNullInsteadOfBeingFilled() {
        VocaPatientDangerValue entity = VocaPatientDangerValue.dto2Entity(
                VocaPatientDangerValueDTO.builder().idPatient(1001).build());

        assertNull(entity.getAbnormalType());
        assertNull(entity.getDangerValue());
    }
}
