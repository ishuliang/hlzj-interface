package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.dto.KpVocaPatientDangerValueDTO;

import com.google.common.collect.Lists;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 10:34
 * @Version V1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "VocaPatientDangerValue")
public class KpVocaPatientDangerValue {
    /**
     *idVocaPatientDangerValue
     */
    @Id
    @Column(name = "idVocaPatientDangerValue",insertable = false)
    private Long idVocaPatientDangerValue;

    /**
     * 用户id
     */
    @Column(name = "idPatient")
    private Integer idPatient;

    /**
     * 部门名称
     */
    @Column(name = "departName")
    private String departName;

    /**
     * 上报内容
     */
    @Column(name = "dangerDescription")
    private String dangerDescription;

    /**
     * 建议
     */
    @Column(name = "suggest")
    private String suggest;

    /**
     * 危险值
     */
    @Column(name = "dangerValue")
    private Integer dangerValue;

    /**
     * 异常分类（院方视图 AbnormalType 原值，如 B类/A类；不做归一，归一由 hlzj 侧负责）
     */
    @Column(name = "abnormalType")
    private String abnormalType;

    /**
     * 创建人
     */
    @Column(name = "creator")
    private String creator;

    /**
     * 创建时间
     */
    @Column(name = "createTime")
    private String createTime;

    /**
     * 更新人
     */
    @Column(name = "updater")
    private String updater;

    /**
     * 更新时间
     */
    @Column(name = "updateTime")
    private String updateTime;

    /**
     * 是否删除
     */
    @Column(name = "isDeleted")
    private Integer isDeleted;

    /**
     * 检查项目名称
     */
    @Column(name = "examItemName")
    private String examItemName;



    public static KpVocaPatientDangerValue dto2Entity(KpVocaPatientDangerValueDTO vocaPatientDangerValueDTO) {
        if (Objects.isNull(vocaPatientDangerValueDTO)) {
            return null;
        }
        return KpVocaPatientDangerValue.builder()
                .idVocaPatientDangerValue(vocaPatientDangerValueDTO.getIdVocaPatientDangerValue())
                .idPatient(vocaPatientDangerValueDTO.getIdPatient())
                .departName(vocaPatientDangerValueDTO.getDepartName())
                .dangerDescription(vocaPatientDangerValueDTO.getDangerDescription())
                .suggest(vocaPatientDangerValueDTO.getSuggest())
                .dangerValue(vocaPatientDangerValueDTO.getDangerValue())
                .abnormalType(vocaPatientDangerValueDTO.getAbnormalType())
                .creator(vocaPatientDangerValueDTO.getCreator())
                .createTime(vocaPatientDangerValueDTO.getCreateTime())
                .updater(vocaPatientDangerValueDTO.getUpdater())
                .updateTime(vocaPatientDangerValueDTO.getUpdateTime())
                .isDeleted(vocaPatientDangerValueDTO.getIsDeleted())
                .examItemName(vocaPatientDangerValueDTO.getExamItemName())
                .build();
    }

    public static List<KpVocaPatientDangerValue> dtos2Entities(List<KpVocaPatientDangerValueDTO> entities) {
        if (CollectionUtils.isEmpty(entities)) {
            return Lists.newArrayList();
        }
        return entities.stream().map(KpVocaPatientDangerValue::dto2Entity).collect(Collectors.toList());
    }
}
