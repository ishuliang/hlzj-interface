package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.occupational.DepartNameIdRef;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.TargetFeeItemRef;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusionType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictDiseaseType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactor;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatus;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatusFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorType;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职业健康基础字典同步目标库（tr）写入 Mapper。
 *
 * <p>字典同步为“全量快照”语义：先按体软主键 upsert，再在全量读取成功后清理目标库孤儿行。
 * 目标库为 MySQL/OceanBase MySQL 模式，统一使用 {@code INSERT ... ON DUPLICATE KEY UPDATE}。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
public interface OccupationalDictMapper {

    /* ------------------------- 目标库现存主键（用于统计新增/更新数量，并避免依赖驱动 affected-rows 语义） ------------------------- */

    List<Integer> selectFactorTypeIds();

    List<Integer> selectFactorIds();

    List<Integer> selectFactorStatusIds();

    List<Integer> selectFactorStatusFeeItemIds();

    List<Integer> selectConclusionTypeIds();

    List<Integer> selectDiseaseTypeIds();

    List<Integer> selectConclusionIds();

    /**
     * 查询指定父级编码下目标库已有的通用编码字典记录（用于按稳定编码匹配，不能用体软主键匹配）。
     */
    List<SysCodeType> selectSysCodeTypesByParentCodes(@Param("parentTypeCodes") List<String> parentTypeCodes,
                                                      @Param("selfTypeCodes") List<String> selfTypeCodes);

    /**
     * 目标库全部收费项引用（id/名称/科室/InterfaceCode1），用于把体软收费项按名称映射成主检收费项 id。
     */
    List<TargetFeeItemRef> selectFeeItemRefs();

    /**
     * 目标库科室「名称 → ID_Depart」，新建收费项时用于挂科室。
     */
    List<DepartNameIdRef> selectDepartmentNameIdPairs();

    /**
     * 回填主检收费项的 InterfaceCode1（= 体软收费项 ID_FeeItem），建立跨系统稳定关联。
     * 只在该列为空时写入，不覆盖已有值。
     */
    int updateFeeItemInterfaceCode(@Param("idFeeItem") Integer idFeeItem,
                                   @Param("interfaceCode") String interfaceCode);

    /**
     * 按收费项名称查询主检收费项 ID_FeeItem（新建收费项后回查新 id 用，不依赖驱动回填自增主键）。
     */
    Integer selectFeeItemIdByName(@Param("feeItemName") String feeItemName);

    /* ------------------------- ocd_dict_factor_type ------------------------- */

    int upsertFactorTypes(@Param("list") List<OcdDictFactorType> list);

    int deleteFactorTypesNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_factor ------------------------- */

    int upsertFactors(@Param("list") List<OcdDictFactor> list);

    int deleteFactorsNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_factor_status ------------------------- */

    int upsertFactorStatuses(@Param("list") List<OcdDictFactorStatus> list);

    int deleteFactorStatusesNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_factor_status_fee_item ------------------------- */

    int upsertFactorStatusFeeItems(@Param("list") List<OcdDictFactorStatusFeeItem> list);

    int deleteFactorStatusFeeItemsNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_conclusion_type ------------------------- */

    int upsertConclusionTypes(@Param("list") List<OcdDictConclusionType> list);

    int deleteConclusionTypesNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_disease_type ------------------------- */

    int upsertDiseaseTypes(@Param("list") List<OcdDictDiseaseType> list);

    int deleteDiseaseTypesNotIn(@Param("ids") List<Integer> ids);

    /* ------------------------- ocd_dict_conclusion ------------------------- */

    int upsertConclusions(@Param("list") List<OcdDictConclusion> list);

    int deleteConclusionsNotIn(@Param("ids") List<Integer> ids);

    /* ------------- sys_code_type（physical:types / position:status / radiateEvaluation 范围） ------------- */

    /**
     * 按稳定编码（type_code + parent_type_code）更新通用编码字典。
     *
     * <p><b>不能用体软主键匹配</b>：实测不同部署的 {@code sys_code_type_id} 会重新编号
     * （如 physical:types:L/M/N/O/P/R/Y 两边主键不同），而目标表只有主键索引、没有编码唯一键，
     * 按主键 upsert 会产生重复编码行。</p>
     */
    int updateSysCodeTypeByCode(SysCodeType entity);

    /**
     * 批量新增通用编码字典（仅在稳定编码在目标库不存在时调用，保留体软主键用于对账）。
     */
    int insertSysCodeTypes(@Param("list") List<SysCodeType> list);
}
