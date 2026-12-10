package com.hjk.init.hems.hemsinterface.domain.dto;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpVocaPatientDangerValue;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import javax.persistence.Column;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:51
 * @Version V1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class KpVocaPatientDangerValueDTO {
    private Long idVocaPatientDangerValue;
    private Integer idPatient;
    private String departName;
    private String examItemName;
    private String dangerDescription;
    private String suggest;
    private Integer dangerValue;
    /**
     * 异常分类（院方视图 AbnormalType 原值，如 B类/A类；不做归一，归一由 hlzj 侧负责）
     */
    private String abnormalType;
    private String creator;
    private String createTime;
    private String updater;
    private String updateTime;
    private Integer isDeleted;

    public static KpVocaPatientDangerValueDTO entity2DTO(KpVocaPatientDangerValue entity) {
        if (Objects.isNull(entity)) {
            return null;
        }
        return KpVocaPatientDangerValueDTO.builder()
                .idVocaPatientDangerValue(entity.getIdVocaPatientDangerValue())
                .idPatient(entity.getIdPatient())
                .departName(entity.getDepartName())
                .dangerDescription(entity.getDangerDescription())
                .suggest(entity.getSuggest())
                .dangerValue(entity.getDangerValue())
                .abnormalType(entity.getAbnormalType())
                .creator(entity.getCreator())
                .createTime(entity.getCreateTime())
                .updater(entity.getUpdater())
                .updateTime(entity.getUpdateTime())
                .isDeleted(entity.getIsDeleted())
                .examItemName(entity.getExamItemName())
                .build();
    }

    public static List<KpVocaPatientDangerValueDTO> entities2DTOs(List<KpVocaPatientDangerValue> entities) {
        if (CollectionUtils.isEmpty(entities)) {
            return null;
        }
        return entities.stream().map(KpVocaPatientDangerValueDTO::entity2DTO).collect(Collectors.toList());
    }

}
