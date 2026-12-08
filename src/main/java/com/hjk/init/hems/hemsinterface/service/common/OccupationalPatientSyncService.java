package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.OccupationalPatientSyncBundle;
import com.hjk.init.hems.hemsinterface.domain.dto.occupational.OccupationalPatientTargetState;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElectricalAudiometry;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewOccupationalPatientData;
import com.hjk.init.hems.hemsinterface.domain.tr.ElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientElectricalAudiometry;
import com.hjk.init.hems.hemsinterface.mapper.tr.OccupationalPatientSyncMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * F08-I02 / F08-I03 体检人职业检业务数据同步：体软 wj 库 → 目标 tr 库。
 *
 * <p>本类没有独立定时任务，而是嵌入现有分科数据同步流程调用：
 * 定时同步（{@code PatientExamResultDataEntry#execute}）与主检页手动同步
 * （{@code PatientExamResultDataEntry#updateDepartAndFeeAndItemInfos}）都调用
 * {@link #syncByPatientCodes(List)}；两处调用前均判断开关，本方法入口再判断一次。</p>
 *
 * <p>关键设计：
 * <ol>
 *     <li>三个独立批量查询（人员职业资料、电测听点位、电测听汇总）后按 patientCode 聚合，
 *         不并入普通检查项大 SQL，避免一对多连接造成检查项成倍膨胀；</li>
 *     <li>使用独立的 {@code VocaPatient.ThirdOcdMd5} 做变化判断，与分科 {@code ThirdReportMd5} 完全隔离，
 *         职业字段变化不会触发分科数据清理重建；仅在摘要变化时落库；</li>
 *     <li>每名患者一个独立事务；电测听点位先删后全量写，重复同步不产生重复点位；</li>
 *     <li>只写人员职业资料与电测听，<b>绝不</b>写 VocaPatientOcdConclusion /
 *         VocaPatientConclusionOcdFeeItem / VocapatientOcdConclusionFactor（进入智能主检流程后由 hlzj 维护）。</li>
 * </ol>
 * </p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Component("commonOccupationalPatientSync")
public class OccupationalPatientSyncService {

    /**
     * 批量查询患者编码上限，与现有分科同步保持一致，避免 SQL Server 2100 参数限制
     */
    private static final int PATIENT_CODE_BATCH_SIZE = 500;

    /**
     * 单批电测听点位写入条数
     */
    private static final int AUDIOMETRY_INSERT_BATCH_SIZE = 500;

    private static final Integer OPERATE_ID = -2;
    private static final String OPERATE_NAME = "智能主检";

    @Resource
    private OccupationalSyncSwitch occupationalSyncSwitch;

    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    @Resource
    private OccupationalPatientSyncMapper occupationalPatientSyncMapper;

    @Resource(name = "trTransactionManager")
    private PlatformTransactionManager trTransactionManager;

    /**
     * 嵌入现有分科数据同步流程的入口。
     *
     * @param patientCodes 本次分科同步涉及的体软体检号（目标库 patientThirdCode）
     */
    public void syncByPatientCodes(List<String> patientCodes) {
        if (occupationalSyncSwitch.isDisabled("体检人职业检数据同步")) {
            return;
        }
        if (CollUtil.isEmpty(patientCodes)) {
            return;
        }
        long start = System.currentTimeMillis();
        List<String> distinctCodes = new ArrayList<>(new LinkedHashSet<>(patientCodes));
        int synced = 0;
        for (List<String> batch : Lists.partition(distinctCodes, PATIENT_CODE_BATCH_SIZE)) {
            try {
                synced += syncBatch(batch);
            } catch (Exception e) {
                log.error("体检人职业检数据批量同步失败，batchSize={}", batch.size(), e);
            }
        }
        log.info("体检人职业检数据同步结束：候选={}，实际落库={}，耗时={}ms",
                distinctCodes.size(), synced, System.currentTimeMillis() - start);
    }

    /**
     * 单批处理：三次独立查询 → 按 patientCode 聚合 → 逐患者事务落库。
     *
     * @return 实际完成落库的患者数
     */
    private int syncBatch(List<String> patientCodes) {
        List<ReportViewOccupationalPatientData> patientDataList =
                syncExamDataMapper.queryOccupationalPatientDataByPatientCodes(patientCodes);
        List<ReportViewElectricalAudiometry> audiometryList =
                syncExamDataMapper.queryElectricalAudiometryByPatientCodes(patientCodes);
        List<ReportViewElecAudioMetryExtend> extendList =
                syncExamDataMapper.queryElecAudioMetryExtendByPatientCodes(patientCodes);

        Map<String, OccupationalPatientSyncBundle> bundleMap = groupByPatientCode(patientDataList, audiometryList, extendList);
        if (bundleMap.isEmpty()) {
            return 0;
        }
        int synced = 0;
        for (OccupationalPatientSyncBundle bundle : bundleMap.values()) {
            try {
                if (syncSinglePatient(bundle)) {
                    synced++;
                }
            } catch (Exception e) {
                log.error("体检编号[{}]职业检数据同步失败", bundle.getPatientCode(), e);
            }
        }
        return synced;
    }

    private Map<String, OccupationalPatientSyncBundle> groupByPatientCode(
            List<ReportViewOccupationalPatientData> patientDataList,
            List<ReportViewElectricalAudiometry> audiometryList,
            List<ReportViewElecAudioMetryExtend> extendList) {

        Map<String, OccupationalPatientSyncBundle> map = new LinkedHashMap<>();
        if (CollUtil.isNotEmpty(patientDataList)) {
            for (ReportViewOccupationalPatientData data : patientDataList) {
                if (StrUtil.isBlank(data.getPatientCode())) {
                    continue;
                }
                bundleOf(map, data.getPatientCode()).setOccupationalPatientData(data);
            }
        }
        if (CollUtil.isNotEmpty(audiometryList)) {
            for (ReportViewElectricalAudiometry point : audiometryList) {
                if (StrUtil.isBlank(point.getPatientCode())) {
                    continue;
                }
                bundleOf(map, point.getPatientCode()).getElectricalAudiometries().add(point);
            }
        }
        if (CollUtil.isNotEmpty(extendList)) {
            for (ReportViewElecAudioMetryExtend extend : extendList) {
                if (StrUtil.isBlank(extend.getPatientCode())) {
                    continue;
                }
                bundleOf(map, extend.getPatientCode()).setElecAudioMetryExtend(extend);
            }
        }
        return map;
    }

    private OccupationalPatientSyncBundle bundleOf(Map<String, OccupationalPatientSyncBundle> map, String patientCode) {
        OccupationalPatientSyncBundle bundle = map.get(patientCode);
        if (bundle == null) {
            bundle = new OccupationalPatientSyncBundle();
            bundle.setPatientCode(patientCode);
            map.put(patientCode, bundle);
        }
        return bundle;
    }

    /**
     * 单患者落库：独立事务，独立 MD5 判重。
     *
     * @return 是否实际执行了落库
     */
    private boolean syncSinglePatient(OccupationalPatientSyncBundle bundle) {
        String patientCode = bundle.getPatientCode();
        String newMd5 = buildOccupationalMd5(bundle);
        TransactionTemplate transactionTemplate = new TransactionTemplate(trTransactionManager);
        Boolean updated = transactionTemplate.execute(status -> {
            OccupationalPatientTargetState state = findTargetState(patientCode);
            if (state == null) {
                log.warn("体检编号[{}]在目标库未找到对应体检单，跳过职业检数据同步", patientCode);
                return false;
            }
            /*if (isRerunningOrQueued(state)) {
                log.info("体检编号[{}]正在重跑或已在重跑队列，跳过职业检数据同步", patientCode);
                return false;
            }*/
            if (state.getThirdOcdMd5() != null && StrUtil.equals(state.getThirdOcdMd5(), newMd5)
                    && isTargetDataConsistent(state, bundle)) {
                log.debug("体检编号[{}]职业检数据未变化，跳过落库", patientCode);
                return false;
            }

            Integer idPatient = state.getIdPatient();
            String now = DateUtil8.getNowTime_EN();
            ReportViewOccupationalPatientData data = bundle.getOccupationalPatientData();

            // 1. 人员职业资料：完整快照，允许被有效源记录覆盖为空
            if (data != null) {
                if (state.getIdPatientExtend() == null) {
                    occupationalPatientSyncMapper.insertOccupationalPatientExtend(idPatient, data, OPERATE_ID, OPERATE_NAME, now);
                } else {
                    occupationalPatientSyncMapper.updateOccupationalPatientExtend(idPatient, data, OPERATE_ID, OPERATE_NAME, now);
                }
            }

            // 2. 电测听原始点位：先删后全量写，保证幂等
            occupationalPatientSyncMapper.deleteElectricalAudiometries(idPatient);
            List<VocaPatientElectricalAudiometry> points = toAudiometryEntities(idPatient, bundle.getElectricalAudiometries());
            for (List<VocaPatientElectricalAudiometry> batch : Lists.partition(points, AUDIOMETRY_INSERT_BATCH_SIZE)) {
                occupationalPatientSyncMapper.insertElectricalAudiometries(batch);
            }

            // 3. 电测听汇总：按 ID_Patient 唯一一行
            ReportViewElecAudioMetryExtend extend = bundle.getElecAudioMetryExtend();
            if (extend != null) {
                occupationalPatientSyncMapper.upsertElecAudioMetryExtend(toElecAudioMetryExtendEntity(idPatient, extend));
            }

            // 4. 记录独立 MD5 与复查标识
            occupationalPatientSyncMapper.updateOccupationalSyncState(idPatient, newMd5, deriveIsReExamSign(data));
            log.info("体检编号[{}]职业检数据同步完成：职业资料={}，电测听点位={}，电测听汇总={}，md5={}",
                    patientCode, data != null, points.size(), extend != null, newMd5);
            return true;
        });
        return Boolean.TRUE.equals(updated);
    }

    /**
     * MD5 未变化时，进一步校验目标库电测听数据与源数据条数是否一致。
     *
     * <p>目的：目标数据若被外部（人工改库、历史失败写入、其它进程）破坏，仅凭 MD5 会永远判定"未变化"
     * 而不再修复。条数不一致时返回 false，让本次同步强制重写，实现自愈。</p>
     */
    private boolean isTargetDataConsistent(OccupationalPatientTargetState state, OccupationalPatientSyncBundle bundle) {
        int sourcePointCount = bundle.getElectricalAudiometries() == null ? 0 : bundle.getElectricalAudiometries().size();
        int sourceExtendCount = bundle.getElecAudioMetryExtend() == null ? 0 : 1;
        boolean consistent = Objects.equals(state.getPointCount(), sourcePointCount)
                && Objects.equals(state.getExtendCount(), sourceExtendCount);
        if (!consistent) {
            log.warn("体检编号[{}]职业检 MD5 未变化，但目标库电测听数据条数与源不一致（点位 目标={} 源={}，汇总 目标={} 源={}），"
                            + "本次强制重写修复",
                    bundle.getPatientCode(), state.getPointCount(), sourcePointCount,
                    state.getExtendCount(), sourceExtendCount);
        }
        return consistent;
    }

    /**
     * 目标人员定位：优先 patientThirdCode，仅为兼容历史数据才回退 PatientCode。
     */
    private OccupationalPatientTargetState findTargetState(String patientCode) {
        List<OccupationalPatientTargetState> list =
                occupationalPatientSyncMapper.selectOccupationalStateByThirdCode(patientCode);
        if (CollUtil.isEmpty(list)) {
            list = occupationalPatientSyncMapper.selectOccupationalStateByPatientCode(patientCode);
        }
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        if (list.size() > 1) {
            log.warn("体检编号[{}]在目标库匹配到 {} 条体检单，取第一条继续处理，请人工核对数据", patientCode, list.size());
        }
        return list.get(0);
    }

    private boolean isRerunningOrQueued(OccupationalPatientTargetState state) {
        return Objects.equals(state.getCanPushReport(), 1) || Objects.equals(state.getIsRunning(), 1);
    }

    /**
     * 由体软 VocaPatientExtend.ReExamIdPatient 派生目标是否复查标识：非空且非 0 → 1，否则 0。
     *
     * @return 无职业资料时为 null，表示本次不掌握该信息
     */
    private Integer deriveIsReExamSign(ReportViewOccupationalPatientData data) {
        if (data == null) {
            return null;
        }
        Integer reExamIdPatient = data.getReExamIdPatient();
        return (reExamIdPatient != null && reExamIdPatient != 0) ? 1 : 0;
    }

    /**
     * 职业检数据摘要（独立于分科 ThirdReportMd5）。
     *
     * <p>摘要覆盖：复查标识、体检类型编码/名称、岗位状态、危害因素 ID/名称/类型、
     * 全部电测听点位（按耳别/传导方式/频率排序保证稳定）与电测听汇总。</p>
     */
    String buildOccupationalMd5(OccupationalPatientSyncBundle bundle) {
        ReportViewOccupationalPatientData data = bundle.getOccupationalPatientData();
        Map<String, Object> digest = new LinkedHashMap<>();
        digest.put("reExamIdPatient", data == null ? null : data.getReExamIdPatient());
        digest.put("isReExamSign", deriveIsReExamSign(data));
        digest.put("physicalTypes", data == null ? null : data.getPhysicalTypes());
        digest.put("physicalTypeName", data == null ? null : data.getPhysicalTypeName());
        digest.put("positionStatus", data == null ? null : data.getPositionStatus());
        digest.put("ocdFactorId", data == null ? null : data.getOcdFactorId());
        digest.put("ocdFactorName", data == null ? null : data.getOcdFactorName());
        digest.put("ocdFactorType", data == null ? null : data.getOcdFactorType());
        digest.put("electricalAudiometries", sortAudiometries(bundle.getElectricalAudiometries()));
        digest.put("elecAudioMetryExtend", bundle.getElecAudioMetryExtend());
        return MD5Util.getMD5(JSON.toJSONString(digest));
    }

    private List<ReportViewElectricalAudiometry> sortAudiometries(List<ReportViewElectricalAudiometry> points) {
        List<ReportViewElectricalAudiometry> sorted = new ArrayList<>(CollUtil.emptyIfNull(points));
        sorted.sort(Comparator
                .comparing(ReportViewElectricalAudiometry::getEar, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(ReportViewElectricalAudiometry::getConductType, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(point -> StrUtil.nullToEmpty(point.getFreq()))
                .thenComparing(point -> StrUtil.nullToEmpty(point.getVolume())));
        return sorted;
    }

    private List<VocaPatientElectricalAudiometry> toAudiometryEntities(Integer idPatient,
                                                                       List<ReportViewElectricalAudiometry> points) {
        List<VocaPatientElectricalAudiometry> list = new ArrayList<>();
        for (ReportViewElectricalAudiometry point : CollUtil.emptyIfNull(points)) {
            VocaPatientElectricalAudiometry entity = new VocaPatientElectricalAudiometry();
            entity.setIdPatient(idPatient);
            entity.setEar(point.getEar());
            entity.setConductType(point.getConductType());
            entity.setFreq(point.getFreq());
            entity.setVolume(point.getVolume());
            entity.setFix(point.getFix());
            entity.setIsShield(point.getIsShield());
            entity.setIsResp(point.getIsResp());
            list.add(entity);
        }
        return list;
    }

    private ElecAudioMetryExtend toElecAudioMetryExtendEntity(Integer idPatient,
                                                              ReportViewElecAudioMetryExtend extend) {
        ElecAudioMetryExtend entity = new ElecAudioMetryExtend();
        entity.setIdPatient(idPatient);
        entity.setLeftAvgBone(extend.getLeftAvgBone());
        entity.setRightAvgBone(extend.getRightAvgBone());
        entity.setLeftWeightBone(extend.getLeftWeightBone());
        entity.setRightWeightBone(extend.getRightWeightBone());
        entity.setBothAvgBone(extend.getBothAvgBone());
        entity.setBothHighBone(extend.getBothHighBone());
        entity.setLeftAvgCond(extend.getLeftAvgCond());
        entity.setRightAvgCond(extend.getRightAvgCond());
        entity.setLeftWeightCond(extend.getLeftWeightCond());
        entity.setRightWeightCond(extend.getRightWeightCond());
        entity.setBothAvgCond(extend.getBothAvgCond());
        entity.setBothHighCond(extend.getBothHighCond());
        entity.setLeftCondMtmv(extend.getLeftCondMtmv());
        entity.setRightCondMtmv(extend.getRightCondMtmv());
        entity.setLeftBoneMtmv(extend.getLeftBoneMtmv());
        entity.setRightBoneMtmv(extend.getRightBoneMtmv());
        return entity;
    }
}
