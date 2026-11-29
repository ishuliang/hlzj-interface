package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.DepartNameIdRef;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.OccupationalDictionaryBundle;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.TargetFeeItemRef;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewFeeItemDict;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusionType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictDiseaseType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactor;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatus;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatusFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorType;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.OccupationalDictMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.Py;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * F08-I01 职业健康基础字典同步：体软 wj 库 → 目标 tr 库。
 *
 * <p>同步范围（体软源码可核实的真实表）：sys_code_type（physical:types / position:status /
 * radiateEvaluation，其中 radiateEvaluation 的父节点行 parent_type_code 为 NULL，按 type_code 命中）、
 * ocd_dict_factor_type、ocd_dict_factor、ocd_dict_factor_status、ocd_dict_factor_status_fee_item、
 * ocd_dict_conclusion_type、ocd_dict_disease_type、ocd_dict_conclusion。</p>
 *
 * <p>同步策略：
 * <ol>
 *     <li>先做一次完整的源库全量读取；<b>任一张表读取失败则本次不写任何数据、不清理孤儿行</b>；</li>
 *     <li>按体软主键 upsert（保留源主键，便于对账）；</li>
 *     <li>只有在该表本次确实读到数据时才清理目标库孤儿行，避免源端查询异常导致误删；</li>
 *     <li>每张表独立 try-catch，单表失败不影响其它表，并输出读取/新增/更新/停用计数。</li>
 * </ol>
 * </p>
 *
 * <p><b>收费项关系表（ocd_dict_factor_status_fee_item）的特殊处理</b>：
 * 体软与主检的收费项是两套独立编号（实测两库 id 重合但名称 100% 不一致），不能直接按 id 落库。
 * 因此写入前先做映射：体软 id → 体软收费项名称 → 主检收费项 ID_FeeItem；
 * 主检不存在同名收费项时自动新建，并把体软收费项 id 记入主检收费项的 InterfaceCode1 作为稳定关联键。</p>
 *
 * <p>不查询体软源码中不存在的 ocd_dict_factor_status_conclusion；职业病/职业禁忌证信息来自
 * ocd_dict_factor_status.occu_disease / occu_contrain 两个描述字段。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Component("commonOccupationalDictionarySync")
public class OccupationalDictionarySyncService {

    /**
     * 通用编码字典同步范围（按父级编码）：体检类型、岗位状态、放射适任性评价。
     * 只固定父级编码范围，具体编码与取值全部读取体软部署库现有记录，不写死枚举。
     */
    private static final List<String> OCCUPATIONAL_PARENT_TYPE_CODES =
            Collections.unmodifiableList(Arrays.asList("physical:types", "position:status", "radiateEvaluation"));

    /**
     * 通用编码字典同步范围（按编码自身）：radiateEvaluation 的父节点行
     * （type_code=radiateEvaluation、type_name=适应性评价），它的 parent_type_code 为 NULL，
     * 只靠父级编码范围取不到，必须单独按 type_code 命中。
     */
    private static final List<String> OCCUPATIONAL_SELF_TYPE_CODES =
            Collections.unmodifiableList(Collections.singletonList("radiateEvaluation"));

    /**
     * 单批 upsert 条数
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 操作人信息（与现有 common 字典补齐流程保持一致）
     */
    private static final Integer OPERATE_ID = -2;
    private static final String OPERATE_NAME = "智能主检";

    @Resource
    private OccupationalSyncSwitch occupationalSyncSwitch;

    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    @Resource
    private OccupationalDictMapper occupationalDictMapper;

    @Resource
    private DictFeeItemMapper dictFeeItemMapper;

    /**
     * 执行一次职业健康基础字典全量同步。定时任务与人工首次全量同步都走这里。
     */
    public void execute() {
        if (occupationalSyncSwitch.isDisabled("职业健康基础字典同步")) {
            return;
        }
        long start = System.currentTimeMillis();
        log.info("职业健康基础字典同步开始：{}", DateUtil8.getNowTime_EN());

        OccupationalDictionaryBundle bundle = loadSourceBundle();
        if (bundle == null) {
            log.error("职业健康基础字典同步中止：体软源库全量读取失败，本次不写入任何数据、不清理孤儿行");
            return;
        }

        syncTable("ocd_dict_factor_type", bundle.getFactorTypes(),
                OcdDictFactorType::getFactorTypeId, occupationalDictMapper::selectFactorTypeIds,
                occupationalDictMapper::upsertFactorTypes,
                occupationalDictMapper::deleteFactorTypesNotIn);

        syncTable("ocd_dict_factor", bundle.getFactors(),
                OcdDictFactor::getFactorId, occupationalDictMapper::selectFactorIds,
                occupationalDictMapper::upsertFactors,
                occupationalDictMapper::deleteFactorsNotIn);

        syncTable("ocd_dict_factor_status", bundle.getFactorStatuses(),
                OcdDictFactorStatus::getFactorStatusId, occupationalDictMapper::selectFactorStatusIds,
                occupationalDictMapper::upsertFactorStatuses,
                occupationalDictMapper::deleteFactorStatusesNotIn);

        // 收费项关系表：需要先把体软收费项 id 映射成主检收费项 id（见类注释）
        syncFactorStatusFeeItems(bundle.getFactorStatusFeeItems());

        syncTable("ocd_dict_conclusion_type", bundle.getConclusionTypes(),
                OcdDictConclusionType::getConcolusionTypeId, occupationalDictMapper::selectConclusionTypeIds,
                occupationalDictMapper::upsertConclusionTypes,
                occupationalDictMapper::deleteConclusionTypesNotIn);

        syncTable("ocd_dict_disease_type", bundle.getDiseaseTypes(),
                OcdDictDiseaseType::getIdDiseaseType, occupationalDictMapper::selectDiseaseTypeIds,
                occupationalDictMapper::upsertDiseaseTypes,
                occupationalDictMapper::deleteDiseaseTypesNotIn);

        syncTable("ocd_dict_conclusion", bundle.getConclusions(),
                OcdDictConclusion::getConclusionId, occupationalDictMapper::selectConclusionIds,
                occupationalDictMapper::upsertConclusions,
                occupationalDictMapper::deleteConclusionsNotIn);

        syncSysCodeTypes(bundle.getSysCodeTypes());

        log.info("职业健康基础字典同步结束：{}，耗时={}ms", DateUtil8.getNowTime_EN(), System.currentTimeMillis() - start);
    }

    /* ==================== 收费项关系表：体软收费项 id → 主检收费项 id ==================== */

    /**
     * ocd_dict_factor_status_fee_item 同步。
     *
     * <p>写入目标库的 {@code id_fee_item} 是**主检收费项 ID_FeeItem**（不再是体软收费项 id）。</p>
     */
    private void syncFactorStatusFeeItems(List<OcdDictFactorStatusFeeItem> sourceItems) {
        String scene = "职业健康字典表[ocd_dict_factor_status_fee_item]";
        List<OcdDictFactorStatusFeeItem> source = emptyIfNull(sourceItems);
        if (source.isEmpty()) {
            log.warn("{}：体软源库本次读到 0 条记录，为保证安全不执行孤儿清理", scene);
            return;
        }
        try {
            FeeItemMapping mapping = buildFeeItemMapping(source);
            if (mapping == null) {
                log.error("{}：体软收费项字典读取为空，无法完成收费项映射，本次不写入、不清理孤儿行", scene);
                return;
            }

            // 关系主键集合取源全量：映射失败的源行在体软依然存在，不能被当成孤儿删除
            Set<Integer> allSourceIds = source.stream()
                    .map(OcdDictFactorStatusFeeItem::getFactorStatusFeeItemId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            List<OcdDictFactorStatusFeeItem> resolved = new ArrayList<>(source.size());
            for (OcdDictFactorStatusFeeItem item : source) {
                Integer targetFeeItemId = mapping.sourceToTarget.get(item.getIdFeeItem());
                if (targetFeeItemId == null) {
                    continue;
                }
                OcdDictFactorStatusFeeItem row = new OcdDictFactorStatusFeeItem();
                BeanUtil.copyProperties(item, row);
                row.setIdFeeItem(targetFeeItemId);
                resolved.add(row);
            }

            Set<Integer> existingIds = new HashSet<>(emptyIfNull(occupationalDictMapper.selectFactorStatusFeeItemIds()));
            long insertCount = allSourceIds.stream().filter(id -> !existingIds.contains(id)).count();
            long updateCount = allSourceIds.size() - insertCount;

            List<Integer> failedIds = writeWithRowFallback(scene, resolved,
                    OcdDictFactorStatusFeeItem::getFactorStatusFeeItemId,
                    occupationalDictMapper::upsertFactorStatusFeeItems);

            // 孤儿清理范围取「已成功映射出主检收费项的源主键」：
            // 源里存在、但收费项无法映射到主检的行（体软字典缺该收费项）无法表示成合法的主检关系，
            // 必须一并从目标清理，否则会留下指向不存在收费项的脏数据（不静默丢弃，见下方 ERROR 日志）。
            Set<Integer> resolvedIds = resolved.stream()
                    .map(OcdDictFactorStatusFeeItem::getFactorStatusFeeItemId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            int deleted = occupationalDictMapper.deleteFactorStatusFeeItemsNotIn(new ArrayList<>(resolvedIds));

            log.info("{}完成：读取={}，新增={}，更新={}，已有稳定关联={}，按名称命中={}，新建主检收费项={}，"
                            + "无法映射跳过={}，写入失败={}，停用/清理孤儿={}",
                    scene, source.size(), insertCount, updateCount, mapping.byInterfaceCodeCount,
                    mapping.byNameCount, mapping.createdCount, mapping.unresolvedSourceIds.size(),
                    failedIds.size(), deleted);
            if (!mapping.unresolvedSourceIds.isEmpty()) {
                log.error("{}：有 {} 条关系引用的收费项在体软 DictFeeItem 中查不到名称，无法映射到主检收费项、"
                                + "已跳过这些关系（不静默丢弃）。体软收费项ID={}",
                        scene, mapping.unresolvedSourceIds.size(), sample(mapping.unresolvedSourceIds));
            }
        } catch (Exception e) {
            log.error("{}同步失败，本表数据未完整同步，请检查后重试", scene, e);
        }
    }

    /**
     * 构建「体软收费项 id → 主检收费项 ID_FeeItem」映射。
     *
     * <p>解析顺序：
     * <ol>
     *     <li>主检收费项的 InterfaceCode1 已记录该体软收费项 id（稳定关联，体软改名也能命中）；</li>
     *     <li>按收费项名称在主检收费项中匹配（名称在两侧都唯一时回填 InterfaceCode1 建立稳定关联）；</li>
     *     <li>主检不存在该名称的收费项 → 新建一条主检收费项并记录 InterfaceCode1。</li>
     * </ol>
     * </p>
     */
    private FeeItemMapping buildFeeItemMapping(List<OcdDictFactorStatusFeeItem> sourceItems) {
        FeeItemMapping mapping = new FeeItemMapping();

        Set<Integer> wantedSourceFeeItemIds = sourceItems.stream()
                .map(OcdDictFactorStatusFeeItem::getIdFeeItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (wantedSourceFeeItemIds.isEmpty()) {
            return mapping;
        }

        // 体软收费项字典：id -> 收费项；并统计名称在体软侧是否唯一
        Map<Integer, ReportViewFeeItemDict> sourceFeeItems = new LinkedHashMap<>();
        Map<String, Integer> sourceNameCount = new HashMap<>();
        for (ReportViewFeeItemDict feeItem : emptyIfNull(syncExamDataMapper.queryFeeItemDictList())) {
            if (feeItem.getIdFeeItem() == null) {
                continue;
            }
            sourceFeeItems.put(feeItem.getIdFeeItem(), feeItem);
            String name = StrUtil.trimToNull(feeItem.getFeeItemName());
            if (name != null) {
                sourceNameCount.merge(name, 1, Integer::sum);
            }
        }
        if (sourceFeeItems.isEmpty()) {
            // 源库读取异常时不能把「全部映射失败」当成正常结果（会导致关系表被整表清理）
            log.error("体软 DictFeeItem 未读到任何记录，但本次有 {} 个收费项需要映射，疑似源库读取异常，放弃本次收费项映射",
                    wantedSourceFeeItemIds.size());
            return null;
        }

        // 主检收费项：InterfaceCode1（稳定关联键）与名称两个索引
        Map<String, TargetFeeItemRef> targetByInterfaceCode = new HashMap<>();
        Map<String, List<TargetFeeItemRef>> targetByName = new HashMap<>();
        for (TargetFeeItemRef ref : emptyIfNull(occupationalDictMapper.selectFeeItemRefs())) {
            if (ref.getIdFeeItem() == null) {
                continue;
            }
            String code = StrUtil.trimToNull(ref.getInterfaceCode1());
            if (code != null) {
                targetByInterfaceCode.putIfAbsent(code, ref);
            }
            String name = StrUtil.trimToNull(ref.getFeeItemName());
            if (name != null) {
                targetByName.computeIfAbsent(name, key -> new ArrayList<>()).add(ref);
            }
        }

        // 主检科室：名称 -> ID_Depart（新建收费项挂科室用）
        Map<String, Integer> targetDepartIdByName = new HashMap<>();
        for (DepartNameIdRef depart : emptyIfNull(occupationalDictMapper.selectDepartmentNameIdPairs())) {
            String departName = StrUtil.trimToNull(depart.getDepartName());
            if (departName != null && depart.getIdDepart() != null) {
                targetDepartIdByName.putIfAbsent(departName, depart.getIdDepart());
            }
        }

        for (Integer sourceFeeItemId : wantedSourceFeeItemIds) {
            // 1) 已建立过稳定关联
            TargetFeeItemRef byCode = targetByInterfaceCode.get(String.valueOf(sourceFeeItemId));
            if (byCode != null) {
                mapping.sourceToTarget.put(sourceFeeItemId, byCode.getIdFeeItem());
                mapping.byInterfaceCodeCount++;
                continue;
            }

            ReportViewFeeItemDict sourceFeeItem = sourceFeeItems.get(sourceFeeItemId);
            String name = sourceFeeItem == null ? null : StrUtil.trimToNull(sourceFeeItem.getFeeItemName());
            if (name == null) {
                // 体软字典里查不到该收费项，拿不到名称，无法映射
                mapping.unresolvedSourceIds.add(sourceFeeItemId);
                continue;
            }

            // 2) 按名称匹配主检收费项
            List<TargetFeeItemRef> hits = targetByName.get(name);
            if (hits != null && !hits.isEmpty()) {
                TargetFeeItemRef hit = pickTargetFeeItem(name, hits);
                mapping.sourceToTarget.put(sourceFeeItemId, hit.getIdFeeItem());
                mapping.byNameCount++;
                if (hits.size() == 1 && Integer.valueOf(1).equals(sourceNameCount.get(name))
                        && StrUtil.isBlank(hit.getInterfaceCode1())) {
                    backfillInterfaceCode(hit, sourceFeeItemId, targetByInterfaceCode);
                }
                continue;
            }

            // 3) 主检不存在 → 新建收费项
            TargetFeeItemRef created = createTargetFeeItem(sourceFeeItem, targetDepartIdByName);
            if (created == null) {
                mapping.unresolvedSourceIds.add(sourceFeeItemId);
                continue;
            }
            mapping.sourceToTarget.put(sourceFeeItemId, created.getIdFeeItem());
            mapping.createdCount++;
            // 回填内存索引，避免同一批里同名收费项被重复新建
            targetByInterfaceCode.put(String.valueOf(sourceFeeItemId), created);
            targetByName.computeIfAbsent(name, key -> new ArrayList<>()).add(created);
        }

        log.info("收费项映射完成：待映射体软收费项={}，InterfaceCode1 稳定关联={}，按名称命中={}，新建主检收费项={}，无法映射={}",
                wantedSourceFeeItemIds.size(), mapping.byInterfaceCodeCount, mapping.byNameCount,
                mapping.createdCount, mapping.unresolvedSourceIds.size());
        return mapping;
    }

    /**
     * 主检同名收费项多条时取 ID_FeeItem 最小的一条，并输出告警供人工核对。
     */
    private TargetFeeItemRef pickTargetFeeItem(String name, List<TargetFeeItemRef> hits) {
        if (hits.size() == 1) {
            return hits.get(0);
        }
        TargetFeeItemRef smallest = hits.get(0);
        for (TargetFeeItemRef ref : hits) {
            if (ref.getIdFeeItem() != null
                    && (smallest.getIdFeeItem() == null || ref.getIdFeeItem() < smallest.getIdFeeItem())) {
                smallest = ref;
            }
        }
        log.warn("主检收费项存在 {} 条同名[{}]，取 ID_FeeItem 最小的一条({})，请人工核对",
                hits.size(), name, smallest.getIdFeeItem());
        return smallest;
    }

    /**
     * 名称在体软、主检两侧都唯一时，回填主检收费项的 InterfaceCode1 = 体软收费项 ID_FeeItem，
     * 建立跨系统稳定关联（体软后续改名也能命中同一条，不会重复新建）。
     */
    private void backfillInterfaceCode(TargetFeeItemRef hit, Integer sourceFeeItemId,
                                       Map<String, TargetFeeItemRef> targetByInterfaceCode) {
        try {
            String code = String.valueOf(sourceFeeItemId);
            occupationalDictMapper.updateFeeItemInterfaceCode(hit.getIdFeeItem(), code);
            hit.setInterfaceCode1(code);
            targetByInterfaceCode.put(code, hit);
        } catch (Exception e) {
            log.warn("回填主检收费项[{}]的 InterfaceCode1 失败，不影响本次映射", hit.getIdFeeItem(), e);
        }
    }

    /**
     * 主检不存在同名收费项时新增一条，字段口径与现有 common 字典补齐流程（{@code completeSingleFeeItemDict}）一致。
     */
    private TargetFeeItemRef createTargetFeeItem(ReportViewFeeItemDict sourceFeeItem,
                                                 Map<String, Integer> targetDepartIdByName) {
        String name = StrUtil.trimToNull(sourceFeeItem.getFeeItemName());
        if (name == null) {
            return null;
        }
        try {
            DictFeeItem entity = new DictFeeItem();
            entity.setFeeItemName(name);
            entity.setBriefCode(Py.codeOf(name));
            String departName = StrUtil.trimToNull(sourceFeeItem.getDepartName());
            entity.setIdDepart(departName == null ? null : targetDepartIdByName.get(departName));
            entity.setPrice(new BigDecimal("1.0"));
            entity.setLimitDiscount("0");
            entity.setIsConsum("0");
            entity.setIsState("1");
            entity.setIdOperate(OPERATE_ID);
            entity.setOperateName(OPERATE_NAME);
            entity.setOperateTime(DateUtil8.getNowTime_EN());
            // 记录体软收费项 id 作为稳定关联键
            entity.setInterfaceCode1(String.valueOf(sourceFeeItem.getIdFeeItem()));
            // 院区：体软 DictFeeItem.District → 主检 DictFeeItem.HospitalCode
            entity.setHospitalCode(StrUtil.trimToNull(sourceFeeItem.getDistrict()));
            dictFeeItemMapper.insertSelective(entity);

            // 与现有 common 建收费项流程一致：插入后回查取 id（不依赖驱动回填自增主键）。
            // 这里用显式列 SQL 而不是 tk.mybatis 的 Example，与本功能其它查询保持一致的写法。
            Integer newFeeItemId = occupationalDictMapper.selectFeeItemIdByName(name);
            if (newFeeItemId == null) {
                log.error("新增主检收费项[{}]后未回查到记录，该收费项映射失败", name);
                return null;
            }
            log.info("主检收费项不存在，已新增：ID_FeeItem={}，收费项名称={}，体软收费项ID={}",
                    newFeeItemId, name, sourceFeeItem.getIdFeeItem());

            TargetFeeItemRef ref = new TargetFeeItemRef();
            ref.setIdFeeItem(newFeeItemId);
            ref.setFeeItemName(name);
            ref.setIdDepart(entity.getIdDepart());
            ref.setInterfaceCode1(String.valueOf(sourceFeeItem.getIdFeeItem()));
            return ref;
        } catch (Exception e) {
            log.error("新增主检收费项[{}]失败，该收费项映射失败", name, e);
            return null;
        }
    }

    /**
     * 收费项映射结果。
     */
    private static final class FeeItemMapping {
        /** 体软收费项 ID_FeeItem → 主检收费项 ID_FeeItem */
        private final Map<Integer, Integer> sourceToTarget = new LinkedHashMap<>();
        /** 体软字典里查不到名称、无法映射的体软收费项 id */
        private final List<Integer> unresolvedSourceIds = new ArrayList<>();
        /** 通过 InterfaceCode1 稳定关联命中的数量 */
        private int byInterfaceCodeCount;
        /** 通过名称命中主检收费项的数量 */
        private int byNameCount;
        /** 本次新建的主检收费项数量 */
        private int createdCount;
    }

    /* ==================== 通用编码字典（sys_code_type） ==================== */

    /**
     * 通用编码字典（sys_code_type）同步。
     *
     * <p>按稳定编码 {@code type_code + parent_type_code} 匹配更新，而不是按体软主键：
     * 实测不同部署的 {@code sys_code_type_id} 会重新编号（physical:types:L/M/N/O/P/R/Y 两边主键不同），
     * 且目标表只有主键索引、没有编码唯一键，按主键 upsert 会产生重复编码行。</p>
     *
     * <p>本表不做孤儿清理：文档 §4.2 明确指出该表存在目标侧扩展记录（如 physical:types:Y、radiateEvaluation:*），
     * 目标行可能多于体软源库，删除会破坏目标本地配置；停用状态通过 is_state 同步即可。</p>
     */
    private void syncSysCodeTypes(List<SysCodeType> sourceList) {
        String scene = "职业健康字典表[sys_code_type(physical:types/position:status/radiateEvaluation)]";
        try {
            List<SysCodeType> source = emptyIfNull(sourceList);
            Set<String> targetCodes = new HashSet<>();
            for (SysCodeType target : emptyIfNull(occupationalDictMapper.selectSysCodeTypesByParentCodes(
                    OCCUPATIONAL_PARENT_TYPE_CODES, OCCUPATIONAL_SELF_TYPE_CODES))) {
                targetCodes.add(codeKey(target.getTypeCode(), target.getParentTypeCode()));
            }

            int updated = 0;
            List<SysCodeType> toInsert = new ArrayList<>();
            for (SysCodeType item : source) {
                if (StrUtil.isBlank(item.getTypeCode())) {
                    continue;
                }
                if (targetCodes.contains(codeKey(item.getTypeCode(), item.getParentTypeCode()))) {
                    updated += occupationalDictMapper.updateSysCodeTypeByCode(item);
                } else {
                    toInsert.add(item);
                }
            }
            int inserted = 0;
            for (List<SysCodeType> batch : Lists.partition(toInsert, BATCH_SIZE)) {
                inserted += occupationalDictMapper.insertSysCodeTypes(batch);
            }
            log.info("{}完成：读取={}，新增={}，更新={}，孤儿清理=跳过（目标侧扩展记录需保留）",
                    scene, source.size(), inserted, updated);
        } catch (Exception e) {
            log.error("{}同步失败，本表数据未完整同步，请检查后重试", scene, e);
        }
    }

    private static String codeKey(String typeCode, String parentTypeCode) {
        return StrUtil.nullToEmpty(parentTypeCode) + "||" + StrUtil.nullToEmpty(typeCode);
    }

    /* ==================== 通用工具 ==================== */

    /**
     * 体软源库全量读取。任一查询失败返回 null，调用方据此放弃本次全部写入。
     */
    private OccupationalDictionaryBundle loadSourceBundle() {
        try {
            OccupationalDictionaryBundle bundle = new OccupationalDictionaryBundle();
            bundle.setSysCodeTypes(emptyIfNull(syncExamDataMapper.queryOccupationalSysCodeTypes(
                    OCCUPATIONAL_PARENT_TYPE_CODES, OCCUPATIONAL_SELF_TYPE_CODES)));
            bundle.setFactorTypes(emptyIfNull(syncExamDataMapper.queryOcdDictFactorTypeList()));
            bundle.setFactors(emptyIfNull(syncExamDataMapper.queryOcdDictFactorList()));
            bundle.setFactorStatuses(emptyIfNull(syncExamDataMapper.queryOcdDictFactorStatusList()));
            bundle.setFactorStatusFeeItems(emptyIfNull(syncExamDataMapper.queryOcdDictFactorStatusFeeItemList()));
            bundle.setConclusionTypes(emptyIfNull(syncExamDataMapper.queryOcdDictConclusionTypeList()));
            bundle.setDiseaseTypes(emptyIfNull(syncExamDataMapper.queryOcdDictDiseaseTypeList()));
            bundle.setConclusions(emptyIfNull(syncExamDataMapper.queryOcdDictConclusionList()));
            return bundle;
        } catch (Exception e) {
            log.error("读取体软职业健康基础字典失败", e);
            return null;
        }
    }

    /**
     * 单表同步：统计 → 批量 upsert → 孤儿清理。
     *
     * @param orphanCleaner 孤儿清理动作；传 {@code null} 表示本表只做 upsert、不删除任何目标行。
     */
    private <T> void syncTable(String tableName,
                               List<T> sourceList,
                               Function<T, Integer> idGetter,
                               Supplier<List<Integer>> existingIdLoader,
                               Consumer<List<T>> upsertAction,
                               Function<List<Integer>, Integer> orphanCleaner) {
        String scene = "职业健康字典表[" + tableName + "]";
        try {
            List<T> source = emptyIfNull(sourceList);
            Set<Integer> sourceIds = source.stream()
                    .map(idGetter)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            Set<Integer> existingIds = new HashSet<>(emptyIfNull(existingIdLoader.get()));
            long insertCount = sourceIds.stream().filter(id -> !existingIds.contains(id)).count();
            long updateCount = sourceIds.size() - insertCount;

            List<Integer> failedIds = writeWithRowFallback(scene, source, idGetter, upsertAction);

            int deleted = 0;
            if (orphanCleaner == null) {
                log.info("{}完成：读取={}，新增={}，更新={}，写入失败={}，孤儿清理=跳过（目标侧扩展记录需保留）",
                        scene, source.size(), insertCount, updateCount, failedIds.size());
                return;
            }
            if (sourceIds.isEmpty()) {
                log.warn("{}：体软源库本次读到 0 条记录，为保证安全不执行孤儿清理", scene);
            } else {
                deleted = orphanCleaner.apply(new ArrayList<>(sourceIds));
            }
            if (failedIds.isEmpty()) {
                log.info("{}完成：读取={}，新增={}，更新={}，停用/清理孤儿={}",
                        scene, source.size(), insertCount, updateCount, deleted);
            } else {
                log.error("{}完成但有 {} 行写入失败（已跳过，未静默丢弃）：读取={}，新增={}，更新={}，停用/清理孤儿={}，失败主键={}",
                        scene, failedIds.size(), source.size(), insertCount, updateCount, deleted, failedIds);
            }
        } catch (Exception e) {
            log.error("{}同步失败，本表数据未完整同步，请检查后重试", scene, e);
        }
    }

    /**
     * 批量写入，失败时降级为逐条写入。
     *
     * <p>单行数据问题（如目标列宽小于体软源值）不应让整批数据全部丢失：可写入的照常落库，
     * 写不进去的行记录主键与原因（不静默丢弃）。</p>
     *
     * @return 写入失败行的主键
     */
    private <T> List<Integer> writeWithRowFallback(String scene, List<T> rows,
                                                   Function<T, Integer> idGetter,
                                                   Consumer<List<T>> upsertAction) {
        List<Integer> failedIds = new ArrayList<>();
        for (List<T> batch : Lists.partition(rows, BATCH_SIZE)) {
            try {
                upsertAction.accept(batch);
            } catch (Exception batchException) {
                log.error("{} 批量写入失败（batchSize={}），降级为逐条写入以保留可写入数据", scene, batch.size(), batchException);
                for (T item : batch) {
                    try {
                        upsertAction.accept(Collections.singletonList(item));
                    } catch (Exception rowException) {
                        Integer id = idGetter.apply(item);
                        failedIds.add(id);
                        log.error("{} 单条写入失败，已跳过该行：pk={}", scene, id, rowException);
                    }
                }
            }
        }
        return failedIds;
    }

    private static List<Integer> sample(List<Integer> ids) {
        return ids.size() <= 10 ? ids : new ArrayList<>(ids.subList(0, 10));
    }

    private static <T> List<T> emptyIfNull(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }
}
