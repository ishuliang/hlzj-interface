package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QcDeptPushParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaExamDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.TianfangdaQcData;
import com.hjk.init.hems.hemsinterface.mapper.tr.TianfangdaQcDataMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianfangda.TianfangdaViewMapper;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.tianfangda.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.tianfangda.QcDataService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.HttpRequestUtil;
import com.hjk.init.hems.hemsinterface.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 天方达质控数据服务实现
 * <p>
 * 1）质控待办同步：近N天【分科开始时间】范围内【质控】未完成的科室，按 体检号+科室 粒度计算分科数据MD5，
 * MD5 无变化则跳过；有变化则先删旧数据、再写入中间表并推送主检服务。
 * <p>
 * 2）质控回传转发：接收主检回传报文后原样转发三方，不查库。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Slf4j
@Service("tianfangdaQcDataService")
public class QcDataServiceImpl implements QcDataService {

    /** 质控状态：0 未质控 */
    private static final Integer QC_STATUS_UNFINISHED = 0;
    /** 推送状态：成功 */
    private static final String PUSH_STATE_SUCCESS = "1";
    /** 推送状态：失败 */
    private static final String PUSH_STATE_FAIL = "0";

    @Resource
    private TianfangdaViewMapper tianfangdaViewMapper;
    @Resource
    private TianfangdaQcDataMapper tianfangdaQcDataMapper;
    @Resource(name = "tianfangdaExamDataService")
    private ExamDataService examDataService;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;
    @Resource
    private HttpRequestUtil httpRequestUtil;

    @Override
    public ApiResponse syncQcPendingDepartData(int days) {
        // 0) 前置校验：主检服务地址独立配置（与体检系统不是同一个 IP），未配置则不回退、整轮直接失败，
        //    且不写中间表——补上配置后下一轮即可按「无记录 → 新增并推送」全量重推
        if (StrUtil.isBlank(tianfangdaApiProperties.getMainInspectionUrl())) {
            String message = "主检服务地址未配置（hospital.api.main-inspection-url），本次同步中止";
            log.error("{}", message);
            return ApiResponse.fail(message);
        }

        String endTime = DateUtil8.getNowTime_EN();
        String startTime = DateUtil.offsetDay(DateUtil.parse(endTime), -days).toString("yyyy-MM-dd HH:mm:ss");
        log.info("质控待办同步开始，分科开始时间范围：{} ~ {}", startTime, endTime);

        // 1) 第一步：按【分科开始时间】从视图 v_hl_ai_djlsh 查询近N天的体检号
        List<String> patientCodes;
        try {
            patientCodes = tianfangdaViewMapper.queryQcPatientCodesByTime(startTime, endTime).stream()
                    .filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询近{}天体检号异常", days, e);
            return ApiResponse.fail("查询近" + days + "天体检号异常：" + e.getMessage());
        }
        if (CollUtil.isEmpty(patientCodes)) {
            log.info("质控待办同步：近{}天按分科开始时间无体检号", days);
            return ApiResponse.ok("无质控未完成数据");
        }
        log.info("质控待办同步：近{}天体检号{}个", days, patientCodes.size());

        // 2) 第二步：查分科明细（SQL 不带【质控】条件），查出后在代码里过滤 [质控]!=0 的行；
        //    为保证内存可控，按体检号逐个拉取并【即时处理该体检人的各科室】后立即释放，
        //    不把近 N 天全部明细累积在内存里（历史版本累积全部明细曾导致 OOM）。
        int inserted = 0;
        int skipped = 0;
        int repushed = 0;
        int failed = 0;
        int deptTotal = 0;
        int qcFinishedSkipped = 0;
        try {
            for (String patientCode : patientCodes) {
                List<TianfangdaExamDetailDTO> details =
                        tianfangdaViewMapper.queryExamDetailByPatientCodes(Lists.newArrayList(patientCode));
                if (CollUtil.isEmpty(details)) {
                    continue;
                }
                // 视图部分列为定长 CHAR/NCHAR，读出来带补位空格，先统一 trim（否则分组键与推送报文都会带空白字符）
                details.forEach(QcDataServiceImpl::trimRow);
                // 单个体检人的明细按 科室代码编号 分组（数据量=一个体检人，内存可控）
                Map<String, List<TianfangdaExamDetailDTO>> deptRowsMap = new LinkedHashMap<>();
                for (TianfangdaExamDetailDTO row : details) {
                    // 代码侧过滤质控条件：已质控（或未知）则跳过处理
                    if (!QC_STATUS_UNFINISHED.equals(row.getQcStatus())) {
                        qcFinishedSkipped++;
                        continue;
                    }
                    if (StrUtil.isBlank(row.getPatientCode()) || StrUtil.isBlank(row.getDeptCode())) {
                        log.warn("质控待办同步：体检号或科室代码编号为空，跳过。patientCode:{}，deptCode:{}，deptId:{}",
                                row.getPatientCode(), row.getDeptCode(), row.getDeptId());
                        continue;
                    }
                    deptRowsMap.computeIfAbsent(row.getDeptCode(), key -> new ArrayList<>()).add(row);
                }
                // 逐科室比对MD5，决定 插入 / 跳过 / 删旧插新 并推送，处理完即释放该体检人数据
                for (Map.Entry<String, List<TianfangdaExamDetailDTO>> deptEntry : deptRowsMap.entrySet()) {
                    List<TianfangdaExamDetailDTO> deptRows = deptEntry.getValue();
                    // 科室类型只保留 LIS/PACS/OTHER：除 LIS、PACS 外一律 OTHER（转换时取首行的该字段）
                    deptRows.get(0).setDeptType(normalizeDepartType(deptRows.get(0).getDeptType()));
                    int result = processDeptRows(deptEntry.getKey(), deptRows);
                    deptTotal++;
                    if (result == RESULT_INSERTED) {
                        inserted++;
                    } else if (result == RESULT_REPUSHED) {
                        repushed++;
                    } else if (result == RESULT_SKIPPED) {
                        skipped++;
                    } else if (result == RESULT_PUSH_FAILED) {
                        failed++;
                    }
                }
                deptRowsMap.clear();
            }
        } catch (Exception e) {
            log.error("查询/处理分科明细异常", e);
            return ApiResponse.fail("查询分科明细异常：" + e.getMessage());
        }
        if (qcFinishedSkipped > 0) {
            log.info("质控待办同步：代码侧过滤已质控明细{}行（跳过处理）", qcFinishedSkipped);
        }
        if (deptTotal == 0) {
            log.info("质控待办同步：近{}天无质控未完成记录", days);
            return ApiResponse.ok("无质控未完成数据");
        }
        log.info("质控待办同步：近{}天体检号{}个，未质控科室{}个", days, patientCodes.size(), deptTotal);

        String summary = String.format("质控待办同步完成：待办%d条，新增%d，MD5变化重推%d，无变化跳过%d，推送失败%d",
                deptTotal, inserted, repushed, skipped, failed);
        log.info(summary);
        return ApiResponse.ok(summary);
    }

    /** processDeptRows 结果：新增并推送 */
    private static final int RESULT_INSERTED = 1;
    /** processDeptRows 结果：MD5 变化，删旧后重推 */
    private static final int RESULT_REPUSHED = 2;
    /** processDeptRows 结果：MD5 无变化，跳过 */
    private static final int RESULT_SKIPPED = 3;
    /** processDeptRows 结果：推送失败（仍已落库） */
    private static final int RESULT_PUSH_FAILED = 4;

    /**
     * 去除视图定长字符列（CHAR/NCHAR）带出的补位空格
     * <p>
     * 天方达视图部分列是定长类型，JDBC 读出会带尾部空格（如科室编码 `"05    "`、医生id `"3103" + 36空格`）。
     * 这些字段都是编码/名称类，两端空白无业务含义，统一 trim 后再分组、转换与推送。
     * 只处理编码/名称/排序类字段，避免误伤检查结果、小结等正文内容。
     *
     * @param row 视图明细行
     */
    private static void trimRow(TianfangdaExamDetailDTO row) {
        if (row == null) {
            return;
        }
        row.setDeptCode(StrUtil.trim(row.getDeptCode()));
        row.setDeptId(StrUtil.trim(row.getDeptId()));
        row.setDeptName(StrUtil.trim(row.getDeptName()));
        row.setDeptType(StrUtil.trim(row.getDeptType()));
        row.setGroupId(StrUtil.trim(row.getGroupId()));
        row.setGroupName(StrUtil.trim(row.getGroupName()));
        row.setExamItemId(StrUtil.trim(row.getExamItemId()));
        row.setExamItemOperateId(StrUtil.trim(row.getExamItemOperateId()));
        row.setExamItemOperateName(StrUtil.trim(row.getExamItemOperateName()));
        row.setExamItemSignId(StrUtil.trim(row.getExamItemSignId()));
        row.setExamItemSignName(StrUtil.trim(row.getExamItemSignName()));
        row.setPatientCode(StrUtil.trim(row.getPatientCode()));
        row.setDeptSortNo(StrUtil.trim(row.getDeptSortNo()));
        row.setGroupSortNo(StrUtil.trim(row.getGroupSortNo()));
        row.setDetailSortNo(StrUtil.trim(row.getDetailSortNo()));
    }

    /**
     * 归一化科室类型：只保留 LIS / PACS / OTHER
     * <p>
     * LIS、PACS 忽略大小写保留（统一输出大写），其余（空、其他字符、异常值）一律 OTHER。
     *
     * @param deptType 视图读出的科室类型原始值
     * @return LIS | PACS | OTHER
     */
    private static String normalizeDepartType(String deptType) {
        if (StrUtil.isBlank(deptType)) {
            return "OTHER";
        }
        String trimmed = deptType.trim();
        if ("LIS".equalsIgnoreCase(trimmed)) {
            return "LIS";
        }
        if ("PACS".equalsIgnoreCase(trimmed)) {
            return "PACS";
        }
        return "OTHER";
    }

    /**
     * 处理单个科室：算分科MD5 → 比对中间表 → 插入/删旧重插 并推送主检服务
     *
     * @param deptCode 科室代码编号
     * @param deptRows 该科室的明细行（同一体检人）
     * @return 处理结果，见 RESULT_* 常量
     */
    private int processDeptRows(String deptCode, List<TianfangdaExamDetailDTO> deptRows) {
        // 分组首行：科室名称等展示字段与推送口径一致
        TianfangdaExamDetailDTO firstRow = deptRows.get(0);
        String patientCode = firstRow.getPatientCode();
        DeptInfoRequest deptInfo = convertToDeptInfoRequest(deptCode, deptRows);
        String md5 = PatientExamResultDataEntry.buildStableDeptInfoMd5(Lists.newArrayList(deptInfo));
        TianfangdaQcData exists = queryOne(patientCode, deptCode);
        if (exists == null) {
            // 无记录：插入 + 推送
            String pushState = pushAndGetState(patientCode, deptInfo);
            save(firstRow, deptInfo, md5, pushState);
            return PUSH_STATE_FAIL.equals(pushState) ? RESULT_PUSH_FAILED : RESULT_INSERTED;
        }
        if (StrUtil.equals(exists.getDeptMd5(), md5)) {
            // MD5 无变化：不处理
            return RESULT_SKIPPED;
        }
        // MD5 有变化：先删除旧数据，再插入新数据并推送
        deleteByPatientAndDept(patientCode, deptCode);
        String pushState = pushAndGetState(patientCode, deptInfo);
        save(firstRow, deptInfo, md5, pushState);
        return PUSH_STATE_FAIL.equals(pushState) ? RESULT_PUSH_FAILED : RESULT_REPUSHED;
    }

    @Override
    public ApiResponse retryPushByPatientCode(String patientCode) {
        if (StrUtil.isBlank(patientCode)) {
            return ApiResponse.fail("体检号不能为空");
        }
        // 与定时任务一致：主检服务地址未配置时整轮中止
        if (StrUtil.isBlank(tianfangdaApiProperties.getMainInspectionUrl())) {
            return ApiResponse.fail("主检服务地址未配置（hospital.api.main-inspection-url）");
        }
        // 查该体检号的全部记录（单体检号数据量很小），再在代码里取「未推送或推送失败」（PushState 非 1：含 0/空/null）
        Example example = new Example(TianfangdaQcData.class);
        example.createCriteria().andEqualTo("patientCode", patientCode);
        List<TianfangdaQcData> records = tianfangdaQcDataMapper.selectByExample(example).stream()
                .filter(r -> !PUSH_STATE_SUCCESS.equals(r.getPushState()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(records)) {
            return ApiResponse.ok("该体检号无待重推记录（未推送/推送失败的记录为空）");
        }

        int success = 0;
        int failed = 0;
        int skipped = 0;
        for (TianfangdaQcData record : records) {
            DeptInfoRequest deptInfo;
            try {
                deptInfo = JSON.parseObject(record.getDeptInfoJson(), DeptInfoRequest.class);
            } catch (Exception e) {
                deptInfo = null;
            }
            if (deptInfo == null) {
                skipped++;
                log.warn("质控重推：中间表分科JSON解析失败，跳过。patientCode:{}，deptId:{}，id:{}",
                        record.getPatientCode(), record.getIdDepart(), record.getIdTianfangdaQcData());
                continue;
            }
            String pushState = pushAndGetState(record.getPatientCode(), deptInfo);
            updatePushState(record.getIdTianfangdaQcData(), pushState);
            if (PUSH_STATE_SUCCESS.equals(pushState)) {
                success++;
            } else {
                failed++;
            }
        }

        String summary = String.format("质控重推完成：体检号%s，待重推%d条，成功%d，失败%d，跳过%d",
                patientCode, records.size(), success, failed, skipped);
        log.info(summary);
        return ApiResponse.ok(summary);
    }

    /**
     * 更新中间表推送状态（重推后回写，成功记 1，失败记 0）
     */
    private void updatePushState(Integer id, String pushState) {
        if (id == null) {
            return;
        }
        TianfangdaQcData update = new TianfangdaQcData();
        update.setIdTianfangdaQcData(id);
        update.setPushState(pushState);
        update.setOperateTime(DateUtil8.getNowTime_EN());
        tianfangdaQcDataMapper.updateByPrimaryKeySelective(update);
    }

    @Override
    public ApiResponse forwardQcData(String requestBody) {
        if (StrUtil.isBlank(requestBody)) {
            return ApiResponse.fail("请求报文不能为空");
        }
        if (StrUtil.isBlank(ThirdConstant.API_PUSH_QUALITY_CONTROL)) {
            return ApiResponse.fail("体软质控接收地址未配置");
        }
        String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_PUSH_QUALITY_CONTROL;
        // 写入接口日志表时 patientCode 取自 ThreadLocal，报文由主检服务传入、顺序不固定，故按字段名解析
        ThreadLocalUtil.setMsg(parsePatientCode(requestBody));
        try {
            log.info("质控回传（来自主检服务）转发体软系统，url:{}，报文长度:{}", url, requestBody.length());
            // 与三方约定为原始报文透传：直接以调用方报文为请求体
            ThirdApiResponse<String> response = httpRequestUtil.sendPostRaw(url, requestBody,
                    new TypeReference<ThirdApiResponse<String>>() {}, "质控回传转发",
                    tianfangdaApiProperties.isIgnoreSslVerify());
            if (response != null && Integer.valueOf(200).equals(response.getCode())) {
                return ApiResponse.ok("质控数据转发成功");
            }
            String message = response == null ? "无响应" : response.getMessage();
            log.error("质控回传转发失败，url:{}，体软响应:{}", url, message);
            return ApiResponse.fail("质控数据转发失败：" + message);
        } catch (Exception e) {
            log.error("质控回传转发异常，url:{}", url, e);
            return ApiResponse.fail("质控数据转发异常：" + e.getMessage());
        } finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    /**
     * 从主检服务回传报文中解析 patientCode（仅用于接口日志表落库）
     * <p>
     * 报文结构由主检服务定义、字段顺序不固定，故按字段名解析；解析不到返回 null，不影响转发。
     *
     * @param requestBody 回传报文
     * @return patientCode，解析不到返回 null
     */
    private String parsePatientCode(String requestBody) {
        if (StrUtil.isBlank(requestBody)) {
            return null;
        }
        try {
            cn.hutool.json.JSONObject json = cn.hutool.json.JSONUtil.parseObj(requestBody);
            String patientCode = json.getStr("patientCode");
            if (StrUtil.isNotBlank(patientCode)) {
                return patientCode;
            }
            // 兼容驼峰/下划线两种写法
            return json.getStr("patient_code");
        } catch (Exception e) {
            log.warn("解析回传报文 patientCode 失败，仅影响接口日志表记录。报文长度:{}", requestBody.length());
            return null;
        }
    }

    /**
     * 推送分科数据给主检服务
     * <p>
     * 主检服务地址独立配置（hospital.api.main-inspection-url），与体检系统地址不是同一个 IP；
     * 未配置时同步入口已整轮中止（见 {@link #syncQcPendingDepartData(int)}），此处仅作兜底，不回退到体检系统地址。
     *
     * @return 推送状态：1 成功，0 失败
     */
    private String pushAndGetState(String patientCode, DeptInfoRequest deptInfo) {
        String mainInspectionUrl = tianfangdaApiProperties.getMainInspectionUrl();
        if (StrUtil.isBlank(mainInspectionUrl)) {
            log.error("推送分科数据给主检服务失败：主检服务地址未配置（hospital.api.main-inspection-url），"
                            + "patientCode:{}，deptId:{}", patientCode, deptInfo.getDeptId());
            return PUSH_STATE_FAIL;
        }
        // 去掉首尾空格与结尾斜杠，避免拼出 //api/... 这种地址
        String url = StrUtil.removeSuffix(mainInspectionUrl.trim(), "/") + ThirdConstant.API_INSERT_DEPT_DATA;
        // 写入接口日志表时 patientCode 取自 ThreadLocal（SysInterfaceLogServiceImpl#insertLog），此处必须设置
        ThreadLocalUtil.setMsg(patientCode);
        try {
            QcDeptPushParam param = new QcDeptPushParam();
            param.setPatientCode(patientCode);
            param.setDeptInfo(deptInfo);
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, param,
                    new TypeReference<ThirdApiResponse<String>>() {}, "推送分科数据给主检服务",
                    tianfangdaApiProperties.isIgnoreSslVerify());
            if (response != null && Integer.valueOf(200).equals(response.getCode())) {
                return PUSH_STATE_SUCCESS;
            }
            log.error("推送分科数据给主检服务失败，patientCode:{}，deptId:{}，响应:{}",
                    patientCode, deptInfo.getDeptId(), response == null ? "无响应" : response.getMessage());
        } catch (Exception e) {
            log.error("推送分科数据给主检服务异常，patientCode:{}，deptId:{}", patientCode, deptInfo.getDeptId(), e);
        } finally {
            ThreadLocalUtil.removeMsg();
        }
        return PUSH_STATE_FAIL;
    }

    /**
     * 写入中间表
     *
     * @param deptRow  该科室分组首行（提供体检号、科室代码编号、科室名称）
     * @param deptInfo 分科数据
     * @param md5      分科数据MD5
     * @param pushState 推送状态
     */
    private void save(TianfangdaExamDetailDTO deptRow, DeptInfoRequest deptInfo, String md5, String pushState) {
        TianfangdaQcData data = new TianfangdaQcData();
        data.setPatientCode(deptRow.getPatientCode());
        // 中间表 IdDepart 与推送报文 deptInfo.deptId 统一取「科室代码编号」，保证主检侧幂等键一致
        data.setIdDepart(deptRow.getDeptCode());
        data.setDepartName(StrUtil.isNotBlank(deptRow.getDeptName()) ? deptRow.getDeptName() : deptInfo.getDeptName());
        data.setQcStatus(String.valueOf(QC_STATUS_UNFINISHED));
        data.setDeptMd5(md5);
        data.setDeptInfoJson(JSON.toJSONString(deptInfo));
        data.setPushState(pushState);
        data.setOperateTime(DateUtil8.getNowTime_EN());
        tianfangdaQcDataMapper.insertSelective(data);
    }

    /**
     * 删除该体检号该科室的旧数据
     */
    private void deleteByPatientAndDept(String patientCode, String deptId) {
        Example example = new Example(TianfangdaQcData.class);
        example.createCriteria().andEqualTo("patientCode", patientCode).andEqualTo("idDepart", deptId);
        tianfangdaQcDataMapper.deleteByExample(example);
    }

    private TianfangdaQcData queryOne(String patientCode, String deptId) {
        Example example = new Example(TianfangdaQcData.class);
        example.createCriteria().andEqualTo("patientCode", patientCode).andEqualTo("idDepart", deptId);
        List<TianfangdaQcData> list = tianfangdaQcDataMapper.selectByExample(example);
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    private String deptKey(String patientCode, String deptCode) {
        return patientCode + "|" + deptCode;
    }

    /**
     * 复用主检录入同一套转换逻辑，保证分科数据结构完全一致。
     */
    private DeptInfoRequest convertToDeptInfoRequest(String deptCode, List<TianfangdaExamDetailDTO> details) {
        return examDataService.convertToDeptInfoRequest(deptCode, details);
    }
}
