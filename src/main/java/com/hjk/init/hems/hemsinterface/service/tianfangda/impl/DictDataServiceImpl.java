package com.hjk.init.hems.hemsinterface.service.tianfangda.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionSyncResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateBatchResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaConclusionViewDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncDictConclusionRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDataDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.vo.DictDeptItemVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DictDeptVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianfangda.TianfangdaViewMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.DictDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("tianfangdaDictDataService")
public class DictDataServiceImpl implements DictDataService {

    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private DictUserMapper dictUserMapper;

    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private TianfangdaApiProperties tianfangdaApiProperties;
    @Resource(name = "tianfangdaViewMapper")
    private TianfangdaViewMapper tianfangdaViewMapper;
    @Resource(name = "trSqlSessionFactory")
    private SqlSessionFactory trSqlSessionFactory;

    // 操作人信息
    Integer operateId = -2;
    @Value("${hospital.operateName:主检系统}")
    String operateName;

    /**
     * 结论同步互斥标记：定时任务与手动接口共用，防止并发执行导致重复新增
     */
    private final AtomicBoolean conclusionSyncing = new AtomicBoolean(false);

    /**
     * 固定角色id 默认医生
     */
    private static final Integer ROLE_ID = 10;
    /**
     * 默认密码 111111
     */
    private static final String defaultPassword = "111111";
    private static final String localDir = "/usr/local/helianHome/staticfiles";


    @Override
    public void syncUserDict() {
        Integer pageNum = 1;
        Integer pageSize = 20;
        List<DictUser> dictUsers = dictUserMapper.selectAll();
        Map<String, DictUser> userMap = dictUsers.stream().filter(t -> StrUtil.isNotBlank(t.getThirdIdUser())).collect(Collectors.toMap(DictUser::getThirdIdUser, Function.identity(), (v1, v2) -> v1));

        while (true) {
            SyncUserDictRequestParam requestParam = new SyncUserDictRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_QUERY_USERS;
            ThirdApiResponse<UserDictRspVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<UserDictRspVO>>(){}, "查询体检系统用户信息", tianfangdaApiProperties.isIgnoreSslVerify());
            UserDictRspVO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getRows())) {
                break;
            }

            List<UserDictVO> row = rsp.getRows();
            if (CollUtil.isNotEmpty(rsp.getRows())) {
                pageNum++;
            } else {
                break;
            }
            for (UserDictVO item : row) {
                item.setUserCode(StrUtil.trim(item.getUserCode()));
                if (StrUtil.isBlank(item.getUserCode())){
                    log.info("用户编号为空：{}", item);
                    continue;
                }
                //通过三方唯一编码查看主检系统中有没有该人员信息
                DictUser result = userMap.get(item.getUserCode());
                Date currentDate = new Date();
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String formattedDate = dateFormat.format(currentDate);
                byte[] decode = null;
                if (StrUtil.isNotBlank(item.getUserSign())){
                    decode = Base64.getDecoder().decode(item.getUserSign().replaceAll("\\s+", ""));
                }

                if (result == null) {//新增

                    DictUser dictUser = new DictUser();
                    dictUser.setUsername(item.getUserName());
                    dictUser.setThirdIdUser(item.getUserCode());
                    dictUser.setLoginName(item.getUserName());
                    dictUser.setNumber(item.getNumber());
                    dictUser.setIsState("1".equals(item.getState()) ? "1" : "0");
                    dictUser.setIdOperate(-1);
                    dictUser.setIsSuper("0");
                    dictUser.setIdRole(ROLE_ID);
                    dictUser.setNote("系统同步");
                    dictUser.setOperatename("管理员");
                    dictUser.setOperatetime(formattedDate);
                    dictUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
                    dictUser.setSignPic(decode);
                    dictUser.setSignPicUrl(saveImage(item.getUserCode(), "jpg", item.getUserSign()));
                    dictUserMapper.insert(dictUser);
                    userMap.put(item.getUserCode(), dictUser);
                } else {//更新
                    result.setUsername(item.getUserName());
                    result.setNumber(item.getNumber());
                    result.setIsState("1".equals(item.getState()) ? "1" : "0");
                    result.setSignPic(decode);
                    result.setSignPicUrl(saveImage(item.getUserCode(), "jpg", item.getUserSign()));
                    dictUserMapper.updateByPrimaryKeySelective(result);
                }
            }

        }
    }

    @Override
    public void deptDictSync() {
        Integer pageNum = 1;
        Integer pageSize = 20;
        List<DictDepart> departList = dictDepartMapper.selectAll();
        Map<String, DictDepart> dictDepartMap = departList.stream().filter(t -> StrUtil.isNotBlank(t.getThirdIdDepart())).collect(Collectors.toMap(DictDepart::getThirdIdDepart, Function.identity(), (v1, v2) -> v1));

        while (true) {
            SyncUserDictRequestParam requestParam = new SyncUserDictRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_QUERY_DEPT;
            ThirdApiResponse<DictDeptVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<DictDeptVO>>(){}, "查询体检系统科室信息", tianfangdaApiProperties.isIgnoreSslVerify());
            DictDeptVO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getRows())) {
                break;
            }

            List<DictDeptItemVO> row = rsp.getRows();
            if (CollUtil.isNotEmpty(rsp.getRows())) {
                pageNum++;
            } else {
                break;
            }
            for (DictDeptItemVO item : row) {
                if (StrUtil.isBlank(item.getDeptCode())){
                    log.info("科室编号为空：{}", item);
                    continue;
                }
                //通过三方唯一编码查看主检系统中有没有该人员信息
                DictDepart result = dictDepartMap.get(item.getDeptCode());
                Date currentDate = new Date();
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String formattedDate = dateFormat.format(currentDate);

                if (result == null) {//新增
                    continue;
                } else {//更新
                    result.setDepartName(item.getDeptName());
                    result.setThirdIdDepart(item.getDeptCode());
                    result.setIsState("1".equals(item.getState()) ? "1" : "0");
                    result.setDisplayOrder(StrUtil.isBlank(item.getSortNo()) ? "999" : item.getSortNo());
                    dictDepartMapper.updateByPrimaryKeySelective(result);
                }
            }

        }
    }

    private String saveImage(String fileName, String fileType, String base64) {
        if (StrUtil.isBlank(base64)){
            return "";
        }

        String filePath = StrUtil.format("{}/{}/{}.{}", localDir, "userSign", fileName, fileType);
        if (Files.exists(Paths.get(filePath))){
            FileUtil.del(filePath);
        }
        byte[] decodedBytes = Base64.getDecoder().decode(base64.replaceAll("\\s+",""));
        FileUtil.writeBytes(decodedBytes, filePath);

        return StrUtil.format("{}/staticfiles/{}/{}.{}", tianfangdaApiProperties.getFileHost(), "userSign", fileName, fileType);
    }

    @Override
    public void syncConclusionDict() {
        int pageNum = 1;
        int pageSize = 20;
        while (true) {
            SyncDictConclusionRequestParam requestParam = new SyncDictConclusionRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = tianfangdaApiProperties.getApiHost() + ThirdConstant.API_DICT_CONCLUSION;
            ThirdApiResponse<SyncConclusionDataDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<SyncConclusionDataDTO>>(){}, "体软系统结论字典", tianfangdaApiProperties.isIgnoreSslVerify());
            SyncConclusionDataDTO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getData())) {
                break;
            }else {
                requestParam.setPageNum(pageNum++);
            }
            saveOrUpdateDictConclusion(rsp.getData());

        }
        log.info("同步体软系统结论字典成功");
    }

    @Override
    public ConclusionSyncResultDTO syncConclusionDictFromView(String startTime, String endTime) {
        // 定时任务与手动接口共用同一段逻辑，加互斥避免并发执行导致重复新增
        if (!conclusionSyncing.compareAndSet(false, true)) {
            log.warn("结论同步：已有同步在执行中，本次跳过。startTime={}, endTime={}", startTime, endTime);
            ConclusionSyncResultDTO skipResult = new ConclusionSyncResultDTO();
            skipResult.setConcurrentSkip(true);
            return skipResult;
        }
        try {
            return doSyncConclusionDictFromView(startTime, endTime);
        } finally {
            conclusionSyncing.set(false);
        }
    }

    /**
     * 结论同步主流程
     *
     * @param startTime 更新时间起（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @param endTime   更新时间止（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @return 同步结果统计
     */
    private ConclusionSyncResultDTO doSyncConclusionDictFromView(String startTime, String endTime) {
        ConclusionSyncResultDTO result = new ConclusionSyncResultDTO();
        // 1. 查询视图结论数据（按【更新时间】过滤，起止时间为空即全量）
        List<TianfangdaConclusionViewDTO> viewList = tianfangdaViewMapper.queryConclusionListByUpdateTime(startTime, endTime);
        if (CollUtil.isEmpty(viewList)) {
            log.info("结论同步：视图 V_HL_AI_ZDJY 未查询到数据，startTime={}, endTime={}", startTime, endTime);
            return result;
        }
        result.setViewCount(viewList.size());

        // 2. 视图内按结论名去重：同名取【更新时间】最新的一条（时间不可比较时保留先出现的一条）
        Map<String, TianfangdaConclusionViewDTO> viewConclusionMap = new LinkedHashMap<>();
        for (TianfangdaConclusionViewDTO viewConclusion : viewList) {
            if (StrUtil.isBlank(viewConclusion.getConclusionName())) {
                result.setSkipCount(result.getSkipCount() + 1);
                log.info("结论同步：结论名称为空，跳过。结论编码={}, TJLX={}, 科室名称={}",
                        viewConclusion.getConclusionCode(), viewConclusion.getTjlx(), viewConclusion.getDeptName());
                continue;
            }
            String conclusionName = viewConclusion.getConclusionName().trim();
            viewConclusion.setConclusionName(conclusionName);
            TianfangdaConclusionViewDTO exist = viewConclusionMap.get(conclusionName);
            if (exist == null) {
                viewConclusionMap.put(conclusionName, viewConclusion);
            } else {
                result.setSkipCount(result.getSkipCount() + 1);
                if (isNewerUpdateTime(viewConclusion.getUpdateTime(), exist.getUpdateTime())) {
                    viewConclusionMap.put(conclusionName, viewConclusion);
                    log.warn("结论同步：视图存在同名结论，保留更新时间较新的。名称={}，保留编码={}({})，替换编码={}({})",
                            conclusionName, viewConclusion.getConclusionCode(), viewConclusion.getUpdateTime(),
                            exist.getConclusionCode(), exist.getUpdateTime());
                } else {
                    log.warn("结论同步：视图存在同名结论，保留更新时间较新的。名称={}，保留编码={}({})，跳过编码={}({})",
                            conclusionName, exist.getConclusionCode(), exist.getUpdateTime(),
                            viewConclusion.getConclusionCode(), viewConclusion.getUpdateTime());
                }
            }
        }

        // 3. 主检系统现有结论：结论名称(去空格) -> 结论集合；三方结论编码 -> 结论集合（改名场景兜底）
        List<DictConclusion> allDictConclusions = dictConclusionMapper.selectAll();
        Map<String, List<DictConclusion>> dictConclusionMap = allDictConclusions.stream()
                .filter(dictConclusion -> StrUtil.isNotBlank(dictConclusion.getConclusionName()))
                .collect(Collectors.groupingBy(dictConclusion -> dictConclusion.getConclusionName().trim()));
        Map<String, List<DictConclusion>> dictConclusionByCodeMap = allDictConclusions.stream()
                .filter(dictConclusion -> StrUtil.isNotBlank(dictConclusion.getThirdIdConclusion()))
                .collect(Collectors.groupingBy(dictConclusion -> dictConclusion.getThirdIdConclusion().trim()));

        List<DictConclusion> updateDictConclusions = new ArrayList<>();
        List<DictConclusion> insertDictConclusions = new ArrayList<>();
        for (TianfangdaConclusionViewDTO viewConclusion : viewConclusionMap.values()) {
            List<DictConclusion> oldDictConclusions = dictConclusionMap.get(viewConclusion.getConclusionName());
            if (CollUtil.isNotEmpty(oldDictConclusions)) {
                if (oldDictConclusions.size() > 1) {
                    log.warn("结论同步：主检存在同名结论{}条，将一并更新。名称={}", oldDictConclusions.size(), viewConclusion.getConclusionName());
                }
                for (DictConclusion oldDictConclusion : oldDictConclusions) {
                    // 名称/建议/解释/编码均无实际变化时不写库，避免无谓刷新 OperateTime、覆盖人工维护记录
                    if (!needUpdateConclusion(viewConclusion, oldDictConclusion)) {
                        result.setSkipCount(result.getSkipCount() + 1);
                        continue;
                    }
                    updateDictConclusions.add(buildUpdatePatchConclusion(viewConclusion, oldDictConclusion));
                }
            } else {
                // 按名称没匹配上，但编码已存在 -> 体软侧改了名：按编码更新名称，避免插入一条重复词条
                List<DictConclusion> sameCodeConclusions = StrUtil.isBlank(viewConclusion.getConclusionCode())
                        ? null : dictConclusionByCodeMap.get(viewConclusion.getConclusionCode().trim());
                if (CollUtil.isNotEmpty(sameCodeConclusions)) {
                    for (DictConclusion sameCodeConclusion : sameCodeConclusions) {
                        if (!needUpdateConclusion(viewConclusion, sameCodeConclusion)) {
                            result.setSkipCount(result.getSkipCount() + 1);
                            continue;
                        }
                        log.info("结论同步：编码={} 名称由【{}】变更为【{}】，按编码更新（不新增）",
                                viewConclusion.getConclusionCode(), sameCodeConclusion.getConclusionName(), viewConclusion.getConclusionName());
                        updateDictConclusions.add(buildUpdatePatchConclusion(viewConclusion, sameCodeConclusion));
                    }
                    continue;
                }
                insertDictConclusions.add(buildDictConclusionFromView(viewConclusion));
            }
        }

        // 4. 更新：tr 未开 allowMultiQueries，使用 ExecutorType.BATCH + updateSingle（SQL 内已做非空判断）
        batchUpdateDictConclusions(updateDictConclusions);
        // 5. 新增：分批插入
        if (CollUtil.isNotEmpty(insertDictConclusions)) {
            for (List<DictConclusion> partition : Lists.partition(insertDictConclusions, 200)) {
                dictConclusionMapper.insertList(partition);
            }
        }

        result.setUpdateCount(updateDictConclusions.size());
        result.setInsertCount(insertDictConclusions.size());
        log.info("结论同步：{}", result.summary());
        return result;
    }

    @Override
    public ConclusionSyncResultDTO syncConclusionDictRecentDays(int days) {
        int recentDays = Math.abs(days);
        Date endDate = new Date();
        Date startDate = cn.hutool.core.date.DateUtil.offsetDay(endDate, -recentDays);
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String startTime = dateFormat.format(startDate);
        String endTime = dateFormat.format(endDate);
        log.info("结论同步：同步近{}天变更的结论，更新时间{} ~ {}", recentDays, startTime, endTime);
        return syncConclusionDictFromView(startTime, endTime);
    }

    // ==================== 体软推送：结论词条更新（结论名 + 建议） ====================

    @Override
    public ConclusionUpdateResultDTO updateConclusionDict(ConclusionUpdateParam param) {
        if (param == null) {
            throw new MyBusinessException(-1, "参数不能为空");
        }
        String conclusionCode = StrUtil.trim(param.getConclusionCode());
        String conclusionName = StrUtil.trim(param.getConclusionName());
        if (StrUtil.isBlank(conclusionName)) {
            throw new MyBusinessException(-1, "conclusionName（结论名）不能为空");
        }
        param.setConclusionName(conclusionName);
        if (StrUtil.isNotBlank(conclusionCode)) {
            param.setConclusionCode(conclusionCode);
        }

        ConclusionUpdateResultDTO result = new ConclusionUpdateResultDTO();
        result.setConclusionCode(StrUtil.emptyToNull(conclusionCode));

        // 1. 定位目标词条：名称优先（旧结论名 → 新结论名），名称都匹配不到时再用三方结论编码兜底
        List<DictConclusion> targets = new ArrayList<>();
        String matchedBy = null;
        String oldConclusionName = StrUtil.trim(param.getOldConclusionName());
        if (StrUtil.isNotBlank(oldConclusionName)) {
            targets = selectByConclusionName(oldConclusionName);
            if (CollUtil.isNotEmpty(targets)) {
                matchedBy = ConclusionUpdateResultDTO.MATCH_BY_OLD_NAME;
            }
        }
        if (CollUtil.isEmpty(targets)) {
            targets = selectByConclusionName(conclusionName);
            if (CollUtil.isNotEmpty(targets)) {
                matchedBy = ConclusionUpdateResultDTO.MATCH_BY_NEW_NAME;
            }
        }
        if (CollUtil.isEmpty(targets) && StrUtil.isNotBlank(conclusionCode)) {
            targets = selectByThirdIdConclusion(conclusionCode);
            if (CollUtil.isNotEmpty(targets)) {
                matchedBy = ConclusionUpdateResultDTO.MATCH_BY_CODE;
            }
        }
        result.setMatchedBy(CollUtil.isEmpty(targets) ? null : matchedBy);

        // 2. 未命中：默认不新增，避免改名场景下产生重复词条
        if (CollUtil.isEmpty(targets)) {
            if (Boolean.TRUE.equals(param.getAllowInsert())) {
                return insertConclusionFromParam(param, result);
            }
            result.setAction(ConclusionUpdateResultDTO.ACTION_NOT_FOUND);
            result.setMessage("未找到对应词条，未更新（编码=" + StrUtil.blankToDefault(conclusionCode, "空")
                    + "，旧名=" + StrUtil.blankToDefault(param.getOldConclusionName(), "空")
                    + "，新名=" + conclusionName + "；如需新增请传 allowInsert=true）");
            log.warn("结论更新：{}", result.getMessage());
            return result;
        }

        if (targets.size() > 1) {
            log.warn("结论更新：编码={} 匹配到{}条词条（历史重复数据），将一并更新。新名={}，匹配方式={}",
                    StrUtil.blankToDefault(conclusionCode, "空"), targets.size(), conclusionName, matchedBy);
        }

        // 3. 逐条比对：名称/建议/解释均无变化则不写库，避免刷新 OperateTime
        int changeTargetCount = 0;
        int updateCount = 0;
        for (DictConclusion target : targets) {
            DictConclusion patch = buildConclusionUpdatePatch(param, target, result);
            if (patch == null) {
                continue;
            }
            changeTargetCount++;
            int rows = dictConclusionMapper.updateSingle(patch);
            updateCount += Math.max(rows, 0);
            if (rows <= 0) {
                log.warn("结论更新：ID_Conclusion={} 更新影响行数为0（可能已被删除或并发修改）", target.getIdConclusion());
            }
        }
        result.setChangedFields(new ArrayList<>(new LinkedHashSet<>(result.getChangedFields())));
        result.setUpdateCount(updateCount);
        if (changeTargetCount == 0) {
            result.setAction(ConclusionUpdateResultDTO.ACTION_SKIPPED);
            result.setMessage("结论名/建议/解释均无变化，未写库（匹配方式=" + matchedBy + "）");
            log.info("结论更新：编码={} {}，ID_Conclusion={}", conclusionCode, result.getMessage(), result.getIdConclusion());
            return result;
        }
        if (updateCount == 0) {
            result.setAction(ConclusionUpdateResultDTO.ACTION_FAILED);
            result.setMessage("匹配到词条但更新影响行数为0，可能已被删除（匹配方式=" + matchedBy + "）");
            log.warn("结论更新：编码={} {}，ID_Conclusion={}", conclusionCode, result.getMessage(), result.getIdConclusion());
            return result;
        }
        if (updateCount < changeTargetCount) {
            log.warn("结论更新：编码={} 匹配{}条待更新，实际更新{}条", conclusionCode, changeTargetCount, updateCount);
        }
        result.setAction(ConclusionUpdateResultDTO.ACTION_UPDATED);
        result.setMessage("更新成功（匹配方式=" + matchedBy + "，更新字段=" + result.getChangedFields() + "）");
        log.info("结论更新：编码={} 更新成功，ID_Conclusion={}，匹配方式={}，字段={}，原名={}，新名={}",
                conclusionCode, result.getIdConclusion(), matchedBy, result.getChangedFields(),
                result.getOldConclusionName(), conclusionName);
        return result;
    }

    @Override
    public ConclusionUpdateBatchResultDTO updateConclusionDictBatch(List<ConclusionUpdateParam> params) {
        ConclusionUpdateBatchResultDTO batchResult = new ConclusionUpdateBatchResultDTO();
        if (CollUtil.isEmpty(params)) {
            return batchResult;
        }
        batchResult.setTotal(params.size());
        for (ConclusionUpdateParam param : params) {
            ConclusionUpdateResultDTO itemResult;
            try {
                itemResult = updateConclusionDict(param);
            } catch (Exception e) {
                itemResult = new ConclusionUpdateResultDTO();
                itemResult.setConclusionCode(param == null ? null : param.getConclusionCode());
                itemResult.setAction(ConclusionUpdateResultDTO.ACTION_FAILED);
                itemResult.setMessage(e.getMessage());
                log.error("结论更新：批量处理单条失败，编码={}", itemResult.getConclusionCode(), e);
            }
            batchResult.getDetails().add(itemResult);
            String action = itemResult.getAction();
            if (ConclusionUpdateResultDTO.ACTION_UPDATED.equals(action)) {
                batchResult.setUpdated(batchResult.getUpdated() + 1);
            } else if (ConclusionUpdateResultDTO.ACTION_INSERTED.equals(action)) {
                batchResult.setInserted(batchResult.getInserted() + 1);
            } else if (ConclusionUpdateResultDTO.ACTION_SKIPPED.equals(action)) {
                batchResult.setSkipped(batchResult.getSkipped() + 1);
            } else if (ConclusionUpdateResultDTO.ACTION_NOT_FOUND.equals(action)) {
                batchResult.setNotFound(batchResult.getNotFound() + 1);
            } else {
                batchResult.setFailed(batchResult.getFailed() + 1);
            }
        }
        log.info("结论更新：批量处理完成，{}", batchResult.summary());
        return batchResult;
    }

    /**
     * 按三方结论编码查询主检词条
     */
    private List<DictConclusion> selectByThirdIdConclusion(String conclusionCode) {
        Example example = new Example(DictConclusion.class);
        example.createCriteria().andEqualTo("thirdIdConclusion", conclusionCode);
        List<DictConclusion> conclusions = dictConclusionMapper.selectByExample(example);
        return conclusions == null ? new ArrayList<>() : conclusions;
    }

    /**
     * 按结论名（去空格）查询主检词条
     */
    private List<DictConclusion> selectByConclusionName(String conclusionName) {
        Example example = new Example(DictConclusion.class);
        example.createCriteria().andEqualTo("conclusionName", conclusionName);
        List<DictConclusion> conclusions = dictConclusionMapper.selectByExample(example);
        return conclusions == null ? new ArrayList<>() : conclusions;
    }

    /**
     * 构造单条词条的最小更新实体：只带主键与真正变化的字段（updateSingle 按非空拼 set）
     * <p>
     * 结论名变化时同步刷新名称拼音简码；建议变化时同步刷新建议拼音；
     * 历史词条未落三方编码时，借本次更新回填，便于后续按编码精确匹配。
     *
     * @return 待更新实体；名称/建议/解释均无变化时返回 null（不写库）
     */
    private DictConclusion buildConclusionUpdatePatch(ConclusionUpdateParam param, DictConclusion target,
                                                      ConclusionUpdateResultDTO result) {
        if (result.getIdConclusion() == null) {
            result.setIdConclusion(target.getIdConclusion());
        }
        if (StrUtil.isBlank(result.getOldConclusionName())) {
            result.setOldConclusionName(target.getConclusionName());
        }
        if (StrUtil.isBlank(result.getOldSuggest())) {
            result.setOldSuggest(target.getSuggest());
        }

        DictConclusion patch = new DictConclusion();
        patch.setIdConclusion(target.getIdConclusion());
        if (!param.getConclusionName().equals(target.getConclusionName())) {
            patch.setConclusionName(param.getConclusionName());
            patch.setBriefcode(Py.codeOf(param.getConclusionName()));
            result.getChangedFields().add("conclusionName");
        }
        if (StrUtil.isNotBlank(param.getSuggest()) && !param.getSuggest().equals(target.getSuggest())) {
            patch.setSuggest(param.getSuggest());
            patch.setSuggestPinyin(Py.codeOf(param.getSuggest()));
            result.getChangedFields().add("suggest");
        }
        if (StrUtil.isNotBlank(param.getConclusionExplain())
                && !param.getConclusionExplain().equals(target.getAnalysis())) {
            patch.setAnalysis(param.getConclusionExplain());
            result.getChangedFields().add("analysis");
        }
        if (patch.getConclusionName() == null && patch.getSuggest() == null && patch.getAnalysis() == null) {
            return null;
        }
        if (StrUtil.isBlank(target.getThirdIdConclusion()) && StrUtil.isNotBlank(param.getConclusionCode())) {
            patch.setThirdIdConclusion(param.getConclusionCode());
        }
        patch.setOperatename(operateName);
        patch.setOperatetime(StrUtil.isBlank(param.getOperatetime()) ? DateUtil8.getNowTime_EN() : param.getOperatetime());
        patch.setNote("体软接口更新结论");
        return patch;
    }

    /**
     * allowInsert=true 且三个匹配键都未命中时新增词条，字段口径与视图同步新增保持一致
     */
    private ConclusionUpdateResultDTO insertConclusionFromParam(ConclusionUpdateParam param,
                                                               ConclusionUpdateResultDTO result) {
        TianfangdaConclusionViewDTO viewConclusion = new TianfangdaConclusionViewDTO();
        viewConclusion.setConclusionCode(param.getConclusionCode());
        viewConclusion.setConclusionName(param.getConclusionName());
        viewConclusion.setConclusionSuggest(param.getSuggest());
        viewConclusion.setConclusionExplain(param.getConclusionExplain());

        DictConclusion dictConclusion = buildDictConclusionFromView(viewConclusion);
        dictConclusion.setNote("体软接口新增结论");
        if (StrUtil.isNotBlank(param.getOperatetime())) {
            dictConclusion.setOperatetime(param.getOperatetime());
        }
        dictConclusionMapper.insertSelective(dictConclusion);

        result.setAction(ConclusionUpdateResultDTO.ACTION_INSERTED);
        result.setMatchedBy(null);
        result.setIdConclusion(dictConclusion.getIdConclusion());
        result.setUpdateCount(0);
        result.getChangedFields().add("conclusionName");
        if (StrUtil.isNotBlank(param.getSuggest())) {
            result.getChangedFields().add("suggest");
        }
        result.setMessage("未匹配到既有词条，已按结论编码新增");
        log.info("结论更新：编码={} 未匹配到既有词条，已新增，ID_Conclusion={}，名称={}",
                param.getConclusionCode(), dictConclusion.getIdConclusion(), param.getConclusionName());
        return result;
    }

    /**
     * 视图结论相对主检已有结论是否有实际变更（名称/建议/解释/编码；视图值为空视为不覆盖、不算变化）
     *
     * @param viewConclusion    视图结论
     * @param oldDictConclusion 主检已有结论
     * @return true=需要更新
     */
    private boolean needUpdateConclusion(TianfangdaConclusionViewDTO viewConclusion, DictConclusion oldDictConclusion) {
        return isChanged(viewConclusion.getConclusionName(), oldDictConclusion.getConclusionName())
                || isChanged(viewConclusion.getConclusionSuggest(), oldDictConclusion.getSuggest())
                || isChanged(viewConclusion.getConclusionExplain(), oldDictConclusion.getAnalysis())
                || isChanged(viewConclusion.getConclusionCode(), oldDictConclusion.getThirdIdConclusion());
    }

    /**
     * 视图值非空且与主检现值不同才算变更
     */
    private boolean isChanged(String viewValue, String oldValue) {
        return StrUtil.isNotBlank(viewValue) && !viewValue.equals(oldValue);
    }

    /**
     * 比较视图【更新时间】，判断候选是否比当前更新（格式一致时按字符串比较即可；为空视为最旧）
     */
    private boolean isNewerUpdateTime(String candidate, String current) {
        if (StrUtil.isBlank(candidate)) {
            return false;
        }
        if (StrUtil.isBlank(current)) {
            return true;
        }
        return candidate.compareTo(current) > 0;
    }

    /**
     * 构造最小更新实体：只带主键与真正变化的字段，避免把整行快照旧值写回
     * （updateSingle 的 SQL 按非空拼接 set，因此必须始终带上 OperateName/Note/OperateTime）
     *
     * @param viewConclusion    视图结论
     * @param oldDictConclusion 主检已有结论
     * @return 待更新实体
     */
    private DictConclusion buildUpdatePatchConclusion(TianfangdaConclusionViewDTO viewConclusion, DictConclusion oldDictConclusion) {
        DictConclusion patch = new DictConclusion();
        patch.setIdConclusion(oldDictConclusion.getIdConclusion());
        if (isChanged(viewConclusion.getConclusionName(), oldDictConclusion.getConclusionName())) {
            patch.setConclusionName(viewConclusion.getConclusionName());
            patch.setBriefcode(Py.codeOf(viewConclusion.getConclusionName()));
        }
        if (isChanged(viewConclusion.getConclusionSuggest(), oldDictConclusion.getSuggest())) {
            patch.setSuggest(viewConclusion.getConclusionSuggest());
            patch.setSuggestPinyin(Py.codeOf(viewConclusion.getConclusionSuggest()));
        }
        if (isChanged(viewConclusion.getConclusionExplain(), oldDictConclusion.getAnalysis())) {
            patch.setAnalysis(viewConclusion.getConclusionExplain());
        }
        if (isChanged(viewConclusion.getConclusionCode(), oldDictConclusion.getThirdIdConclusion())) {
            patch.setThirdIdConclusion(viewConclusion.getConclusionCode());
        }
        patch.setOperatename(operateName);
        patch.setNote("同步更新数据");
        patch.setOperatetime(DateUtil8.getNowTime_EN());
        return patch;
    }

    /**
     * 视图结论 -> 主检结论字典（新增），字段口径与 {@link #insertDictConclusion} 保持一致
     *
     * @param viewConclusion 视图结论
     * @return 待新增的结论
     */
    private DictConclusion buildDictConclusionFromView(TianfangdaConclusionViewDTO viewConclusion) {
        DictConclusion dictConclusion = new DictConclusion();
        dictConclusion.setConclusionName(viewConclusion.getConclusionName());
        dictConclusion.setSuggest(viewConclusion.getConclusionSuggest());
        dictConclusion.setSuggestPinyin(Py.codeOf(viewConclusion.getConclusionSuggest()));
        dictConclusion.setThirdIdConclusion(viewConclusion.getConclusionCode());
        dictConclusion.setAnalysis(viewConclusion.getConclusionExplain());
        dictConclusion.setIsMergelevel(0d);
        dictConclusion.setIdOperate(operateId);
        dictConclusion.setOperatename(operateName);
        dictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        dictConclusion.setIsMaster(1);
        dictConclusion.setBriefcode(Py.codeOf(viewConclusion.getConclusionName()));
        dictConclusion.setNote("同步新增数据");
        dictConclusion.setIsState("1");
        dictConclusion.setHospital(operateName);
        dictConclusion.setOrderNum(99);
        // 设置较低优先级
        dictConclusion.setMatchPriority(5);
        return dictConclusion;
    }

    /**
     * BATCH 批量更新（tr 未开 allowMultiQueries，不能使用多语句 updateBatch）
     *
     * @param updateDictConclusions 待更新结论
     */
    private void batchUpdateDictConclusions(List<DictConclusion> updateDictConclusions) {
        if (CollUtil.isEmpty(updateDictConclusions)) {
            return;
        }
        try (SqlSession sqlSession = trSqlSessionFactory.openSession(ExecutorType.BATCH)) {
            DictConclusionMapper mapper = sqlSession.getMapper(DictConclusionMapper.class);
            for (DictConclusion dictConclusion : updateDictConclusions) {
                mapper.updateSingle(dictConclusion);
            }
            sqlSession.flushStatements();
            sqlSession.commit();
        }
    }

    private void saveOrUpdateDictConclusion(List<SyncConclusionDetailDTO> physicalDictConclusionList) {
        // 查询主检系统所有结论
        // Map<String, List<DictConclusion>> dictConclusionMap = getDictConclusionMap();

        List<DictConclusion> updateDictConclusions = new ArrayList<>();
        List<DictConclusion> insertDictConclusions = new ArrayList<>();
        Set<String> suggestSet = new HashSet<>();
        for (SyncConclusionDetailDTO syncConclusionDetailDTO : physicalDictConclusionList) {

            if (StrUtil.isBlank(syncConclusionDetailDTO.getConclusionName())) {
                if (StrUtil.isNotBlank(syncConclusionDetailDTO.getConclusionSuggest())) {
                    suggestSet.add(syncConclusionDetailDTO.getConclusionName());
                }
                continue;
            }

            Example example = new Example(DictConclusion.class);
            example.createCriteria().andEqualTo("conclusionName", syncConclusionDetailDTO.getConclusionName());
            //.andEqualTo("suggest", syncConclusionDetailDTO.getConclusionSuggest());
            List<DictConclusion> oldDictConclusions = dictConclusionMapper.selectByExample(example);

            if (CollUtil.isNotEmpty(oldDictConclusions)) {
                // 添加更新结论集合
                updateDictConclusion(syncConclusionDetailDTO, oldDictConclusions);
                updateDictConclusions.addAll(oldDictConclusions);
            } else {
                // 添加新增结论集合
                insertDictConclusion(syncConclusionDetailDTO, insertDictConclusions);
            }
        }
        log.info("更新结论数量：{}",updateDictConclusions.size());
        log.info("新增结论数量：{}",insertDictConclusions.size());
        log.info("结论名为空的建议, {}", suggestSet);
        // 批量更新
        if (CollUtil.isNotEmpty(updateDictConclusions)) {
            List<List<DictConclusion>> partitionUpdateDictConclusions = Lists.partition(updateDictConclusions, 20);
            for (List<DictConclusion> updateDictConclusions1 : partitionUpdateDictConclusions) {
                dictConclusionMapper.updateBatch(updateDictConclusions1);
            }
        }
        // 批量插入
        if (CollUtil.isNotEmpty(insertDictConclusions)) {
            for (List<DictConclusion> dictConclusions : Lists.partition(insertDictConclusions, 20)) {
                dictConclusionMapper.insertList(dictConclusions);
            }
        }
    }

    /**
     * 获取字典结论map key:结论名称+建议 value:结论集合
     * @return
     */
    protected Map<String, List<DictConclusion>> getDictConclusionMap() {
        Example example = new Example(DictConclusion.class);
        List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example);
        Map<String, List<DictConclusion>> dictConclusionMap = dictConclusions.stream()
                .filter(dictConclusion -> StrUtil.isNotBlank(dictConclusion.getConclusionName()))
                .collect(Collectors.groupingBy(item -> item.getConclusionName() + "-" + item.getSuggest()));
        return dictConclusionMap;
    }

    /**
     * 插入字典结论
     * @param syncConclusionDetailDTO
     * @param insertDictConclusions
     */
    private void insertDictConclusion(SyncConclusionDetailDTO syncConclusionDetailDTO, List<DictConclusion> insertDictConclusions) {
        DictConclusion dictConclusion = new DictConclusion();
        dictConclusion.setConclusionName(syncConclusionDetailDTO.getConclusionName());
        dictConclusion.setSuggest(syncConclusionDetailDTO.getConclusionSuggest());
        dictConclusion.setSuggestPinyin(Py.codeOf(dictConclusion.getSuggest()));
        dictConclusion.setThirdIdConclusion(syncConclusionDetailDTO.getConclusionCode());
        dictConclusion.setIsMergelevel(0d);
        dictConclusion.setIdOperate(operateId);
        dictConclusion.setOperatename(operateName);
        dictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        dictConclusion.setIsMaster(1);
        dictConclusion.setBriefcode(Py.codeOf(syncConclusionDetailDTO.getConclusionName()));
        dictConclusion.setNote("同步新增数据");
        dictConclusion.setIsState("1");
        dictConclusion.setHospital(operateName);
        dictConclusion.setAnalysis(syncConclusionDetailDTO.getConclusionExplain());
        dictConclusion.setOrderNum(StrUtil.isBlank(syncConclusionDetailDTO.getSortNo()) ? 99 : Integer.parseInt(syncConclusionDetailDTO.getSortNo()));
        // 科室编码
        dictConclusion.setInterfacecode1(syncConclusionDetailDTO.getDeptCode());
        /*dictConclusion.setConclusionType(syncConclusionDetailDTO.getAdvType());
        dictConclusion.setOrderNum(syncConclusionDetailDTO.getPriority());
        dictConclusion.setInterfacecode1(syncConclusionDetailDTO.getExpression());
        dictConclusion.setInterfacecode2(syncConclusionDetailDTO.getIsStar().toString());*/
        // 蝶美没有这个属性
        // dictConclusion.setHealthProblemType(vwConclusion.getHealthProblemType());
        // 设置较低优先级
        dictConclusion.setMatchPriority(5);

        insertDictConclusions.add(dictConclusion);
    }

    private void updateDictConclusion(SyncConclusionDetailDTO syncConclusionDetailDTO, List<DictConclusion> oldDictConclusions) {

        for (DictConclusion oldDictConclusion : oldDictConclusions) {
            oldDictConclusion.setThirdIdConclusion(syncConclusionDetailDTO.getConclusionCode());
            oldDictConclusion.setSuggest(syncConclusionDetailDTO.getConclusionSuggest());
            oldDictConclusion.setSuggestPinyin(Py.codeOf(syncConclusionDetailDTO.getConclusionSuggest()));
            oldDictConclusion.setAnalysis(syncConclusionDetailDTO.getConclusionExplain());
            oldDictConclusion.setNote("同步更新数据");
            oldDictConclusion.setHospital(operateName);
            oldDictConclusion.setOperatename(operateName);
            oldDictConclusion.setOrderNum(StrUtil.isBlank(syncConclusionDetailDTO.getSortNo()) ? 99 : Integer.parseInt(syncConclusionDetailDTO.getSortNo()));
            /*oldDictConclusion.setConclusionType(syncConclusionDetailDTO.getAdvType());
            oldDictConclusion.setOrderNum(syncConclusionDetailDTO.getPriority());
            oldDictConclusion.setInterfacecode1(syncConclusionDetailDTO.getExpression());
            oldDictConclusion.setInterfacecode2(syncConclusionDetailDTO.getIsStar().toString());*/
            oldDictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        }
    }

    @Override
    public void syncDept() {

    }

    @Override
    public void syncFeeItem() {

    }

    @Override
    public void syncExamItem() {

    }

    @Override
    public List<DictUser> userListByCache() {
        Object o = redisUtil.get("interface:userList");
        if (o == null){
            List<DictUser> dictUsers = dictUserMapper.selectAll();
            for (DictUser dictUser : dictUsers) {
                dictUser.setSignPic(null);
            }
            redisUtil.set("interface:userList", JSON.toJSONString(dictUsers), 60 * 60 * 12);
            return dictUsers;
        }

        return JSON.parseObject(o.toString(), new TypeReference<List<DictUser>>(){});

    }
}
