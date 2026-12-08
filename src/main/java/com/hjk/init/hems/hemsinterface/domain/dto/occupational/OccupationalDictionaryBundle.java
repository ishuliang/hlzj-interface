package com.hjk.init.hems.hemsinterface.domain.dto.occupational;

import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusionType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictDiseaseType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactor;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatus;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatusFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorType;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 职业健康基础字典全量快照（F08-I01）。
 *
 * <p>体软 wj 库与目标 tr 库的这些字典表结构一致，因此直接复用目标实体承载源数据，
 * 避免为每张表再定义一套同构 DTO。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class OccupationalDictionaryBundle {

    /** 通用编码字典：physical:types（体检类型）、position:status（岗位状态） */
    private List<SysCodeType> sysCodeTypes = new ArrayList<>();

    /** 危害因素类型字典 */
    private List<OcdDictFactorType> factorTypes = new ArrayList<>();

    /** 危害因素字典 */
    private List<OcdDictFactor> factors = new ArrayList<>();

    /** 危害因素-岗位状态规则 */
    private List<OcdDictFactorStatus> factorStatuses = new ArrayList<>();

    /** 危害因素-岗位状态规则与收费项关系 */
    private List<OcdDictFactorStatusFeeItem> factorStatusFeeItems = new ArrayList<>();

    /** 职业结论类型字典 */
    private List<OcdDictConclusionType> conclusionTypes = new ArrayList<>();

    /** 职业病分类字典 */
    private List<OcdDictDiseaseType> diseaseTypes = new ArrayList<>();

    /** 职业结论目录 */
    private List<OcdDictConclusion> conclusions = new ArrayList<>();
}
