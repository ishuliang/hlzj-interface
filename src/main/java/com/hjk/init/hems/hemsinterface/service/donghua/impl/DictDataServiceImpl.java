package com.hjk.init.hems.hemsinterface.service.donghua.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.QuestionnaireViewData;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.Rp004Conclusion;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.RequestSubmitNewResult;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.DonghuaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncDictConclusionRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.UserExcelDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDataDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.SsmProblem;
import com.hjk.init.hems.hemsinterface.domain.tr.SsmProSubject;
import com.hjk.init.hems.hemsinterface.domain.tr.SsmSubChoice;
import com.hjk.init.hems.hemsinterface.domain.tr.ThirdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.SsmProblemDao;
import com.hjk.init.hems.hemsinterface.mapper.tr.SsmProSubjectDao;
import com.hjk.init.hems.hemsinterface.mapper.tr.SsmSubChoiceDao;
import com.hjk.init.hems.hemsinterface.mapper.tr.ThirdDictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.donghua.ViewDataMapper;
import com.hjk.init.hems.hemsinterface.service.donghua.DictDataService;
import com.hjk.init.hems.hemsinterface.service.donghua.DonghuaWebServiceClient;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("donghuaDictDataService")
public class DictDataServiceImpl implements DictDataService {

    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private DonghuaApiProperties donghuaApiProperties;
    @Resource(name = "donghuaViewDataMapper")
    private ViewDataMapper viewDataMapper;
    @Resource
    private SsmProblemDao ssmProblemDao;
    @Resource
    private SsmProSubjectDao ssmProSubjectDao;
    @Resource
    private SsmSubChoiceDao ssmSubChoiceDao;
    @Resource
    private ThirdDictConclusionMapper thirdDictConclusionMapper;
    @Resource
    private DonghuaWebServiceClient donghuaWebServiceClient;

    // 操作人信息
    Integer operateId = -2;
    @Value("${hospital.operateName:主检系统}")
    String operateName;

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
            String url = donghuaApiProperties.getApiHost() + ThirdConstant.API_QUERY_USERS;
            ThirdApiResponse<UserDictRspVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<UserDictRspVO>>(){}, "查询体检系统用户信息", donghuaApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200) {
                throw new RuntimeException("同步人员字典信息HTTP请求异常：" + response.getMessage());
            }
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

        return StrUtil.format("{}/staticfiles/{}/{}.{}", donghuaApiProperties.getFileHost(), "userSign", fileName, fileType);
    }

    @Override
    public void syncConclusionDict() {
        int pageNum = 1;
        int pageSize = 20;
        while (true) {
            SyncDictConclusionRequestParam requestParam = new SyncDictConclusionRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = donghuaApiProperties.getApiHost() + ThirdConstant.API_DICT_CONCLUSION;
            ThirdApiResponse<SyncConclusionDataDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<SyncConclusionDataDTO>>(){}, "体软系统结论字典", donghuaApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200) {
                throw new RuntimeException("体软系统结论字典查询异常：" + response.getMessage());
            }
            SyncConclusionDataDTO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getRows())) {
                break;
            }else {
                requestParam.setPageNum(pageNum++);
            }
            saveOrUpdateDictConclusion(rsp.getRows());

        }
        log.info("同步体软系统结论字典成功");
    }

    /**
     * 同步东华结论建议库（RP004）→ ThirdDictConclusion
     * <p>入参 diagnosisCode/diagnosisDesc 传空表示查询全量；按 diagnosisCode(=ThirdId) upsert，
     * 本次未返回的历史数据置为失效(isState=0)。</p>
     */
    @Override
    public void syncThirdConclusionDict() {
        Map<String, Object> requestParam = new LinkedHashMap<>();
        requestParam.put("diagnosisCode", "");
        requestParam.put("diagnosisDesc", "");
        RequestSubmitNewResult result = donghuaWebServiceClient.requestSubmitNewNotPrintResponseBody(
                ThirdConstant.RP_QUERY_CONCLUSION_LIB, requestParam);
        if (result == null || !result.isSuccess()) {
            log.error("RP004 查询结论建议库失败：{}", result);
            return;
        }
        List<Rp004Conclusion> list = JSON.parseArray(JSON.toJSONString(result.getResultList()), Rp004Conclusion.class);
        if (CollUtil.isEmpty(list)) {
            log.warn("RP004 查询结论建议库返回为空");
            return;
        }

        List<ThirdDictConclusion> existsList = thirdDictConclusionMapper.selectAll();
        Map<String, ThirdDictConclusion> existsMap = existsList.stream()
                .filter(t -> StrUtil.isNotBlank(t.getThirdId()))
                .collect(Collectors.toMap(ThirdDictConclusion::getThirdId, Function.identity(), (v1, v2) -> v1));

        List<ThirdDictConclusion> updateList = new ArrayList<>();
        List<ThirdDictConclusion> insertList = new ArrayList<>();
        Set<String> syncedIds = new HashSet<>();
        for (Rp004Conclusion item : list) {
            if (item == null || StrUtil.isBlank(item.getDiagnosisCode())) {
                continue;
            }
            String thirdId = item.getDiagnosisCode();
            syncedIds.add(thirdId);
            ThirdDictConclusion old = existsMap.get(thirdId);
            if (old != null) {
                fillThirdDictConclusion(old, item);
                updateList.add(old);
            } else {
                ThirdDictConclusion insert = new ThirdDictConclusion();
                insert.setThirdId(thirdId);
                fillThirdDictConclusion(insert, item);
                insertList.add(insert);
            }
        }
        // 本次未返回的历史数据置失效
        for (ThirdDictConclusion old : existsList) {
            if (StrUtil.isNotBlank(old.getThirdId()) && !syncedIds.contains(old.getThirdId())
                    && !"0".equals(old.getIsState())) {
                old.setIsState("0");
                updateList.add(old);
            }
        }

        for (ThirdDictConclusion update : updateList) {
            thirdDictConclusionMapper.updateByPrimaryKeySelective(update);
        }
        if (CollUtil.isNotEmpty(insertList)) {
            for (List<ThirdDictConclusion> part : Lists.partition(insertList, 20)) {
                thirdDictConclusionMapper.insertList(part);
            }
        }
        log.info("同步东华结论建议库(RP004)完成：三方条数{}，新增{}，更新/失效{}", list.size(), insertList.size(), updateList.size());
    }

    /**
     * RP004 字段 → ThirdDictConclusion
     * TODO[东华] ThirdDictConclusion 无 sort 列（RP004 sort 暂不落库）；analysis(疾病解释) RP004 未提供，暂不写
     */
    private void fillThirdDictConclusion(ThirdDictConclusion target, Rp004Conclusion source) {
        target.setConclusionName(source.getDiagnosisDesc());
        target.setSuggest(source.getAdvice());
        target.setIsState("1");
        target.setBriefCode(Py.codeOf(source.getDiagnosisDesc()));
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
        dictConclusion.setOrderNum(StrUtil.isBlank(syncConclusionDetailDTO.getConclusionOrder()) ? 99 : Integer.parseInt(syncConclusionDetailDTO.getConclusionOrder()));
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

    @Override
    public ApiResponse<String> importUserExcel(MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return ApiResponse.fail("上传文件为空");
            }

            List<UserExcelDTO> userList = EasyExcel.read(file.getInputStream())
                    .head(UserExcelDTO.class)
                    .sheet()
                    .doReadSync();

            if (CollUtil.isEmpty(userList)) {
                return ApiResponse.fail("Excel文件中没有数据");
            }

            log.info("读取到用户数据：{} 条", userList.size());

            int successCount = 0;
            int skipCount = 0;

            for (UserExcelDTO userExcel : userList) {
                if (StrUtil.isBlank(userExcel.getUserCode())) {
                    log.warn("用户编码为空，跳过：{}", userExcel);
                    skipCount++;
                    continue;
                }

                Example example = new Example(DictUser.class);
                example.createCriteria().andEqualTo("thirdIdUser", userExcel.getUserCode());
                DictUser existUser = dictUserMapper.selectOneByExample(example);

                if (existUser == null) {
                    DictUser newUser = new DictUser();
                    newUser.setThirdIdUser(userExcel.getUserCode());
                    newUser.setUsername(StrUtil.isNotBlank(userExcel.getUserName()) ? userExcel.getUserName() : "");
                    newUser.setLoginName(newUser.getUsername());
                    newUser.setIsState("1");
                    newUser.setIdOperate(-1);
                    newUser.setIsSuper("0");
                    newUser.setIdRole(ROLE_ID);
                    newUser.setNote("Excel导入");
                    newUser.setOperatename("管理员");
                    newUser.setOperatetime(DateUtil8.getNowTime_EN());
                    newUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
                    dictUserMapper.insert(newUser);
                    successCount++;
                    log.info("新增用户：{} - {}", userExcel.getUserCode(), userExcel.getUserName());
                } else {
                    existUser.setUsername(StrUtil.isNotBlank(userExcel.getUserName()) ? userExcel.getUserName() : existUser.getUsername());
                    dictUserMapper.updateByPrimaryKeySelective(existUser);
                    skipCount++;
                    log.info("用户已存在，更新信息：{} - {}", userExcel.getUserCode(), userExcel.getUserName());
                }
            }

            String message = String.format("导入完成，新增 %d 条，更新 %d 条", successCount, skipCount);
            log.info(message);
            return ApiResponse.ok(message);

        } catch (Exception e) {
            log.error("导入用户Excel失败", e);
            return ApiResponse.fail("导入失败：" + e.getMessage());
        }
    }


    @Override
    public void questionnaireSync() {
        List<QuestionnaireViewData> list = viewDataMapper.queryQuestionnaireData();
        if (CollUtil.isEmpty(list)) {
            log.info("问卷字典视图无数据，跳过同步");
            return;
        }

        String nowTime = DateUtil8.getNowTime_EN();

        // 按问卷名称分组，每组为一个问卷
        Map<String, List<QuestionnaireViewData>> questionnaireMap = list.stream()
                .filter(q -> StrUtil.isNotBlank(q.getQuestionnaireTypeName()))
                .collect(Collectors.groupingBy(QuestionnaireViewData::getQuestionnaireTypeName));

        int problemCount = 0;
        int subjectCount = 0;
        int choiceCount = 0;

        for (Map.Entry<String, List<QuestionnaireViewData>> entry : questionnaireMap.entrySet()) {
            String questionnaireTypeName = entry.getKey();
            List<QuestionnaireViewData> questions = entry.getValue();

            // 1. 查/建问卷字典
            SsmProblem ssmProblem = getOrCreateProblem(questionnaireTypeName, nowTime);
            if (ssmProblem == null) {
                continue;
            }
            problemCount++;

            // 2. 按题目名称分组
            Map<String, List<QuestionnaireViewData>> topicMap = questions.stream()
                    .filter(q -> StrUtil.isNotBlank(q.getQuestionnaireTopic()))
                    .collect(Collectors.groupingBy(QuestionnaireViewData::getQuestionnaireTopic));

            for (Map.Entry<String, List<QuestionnaireViewData>> topicEntry : topicMap.entrySet()) {
                String topicName = topicEntry.getKey();
                List<QuestionnaireViewData> answers = topicEntry.getValue();
                QuestionnaireViewData first = answers.get(0);

                // 映射答案类型: "1"=文本→0, "2"=单选→1, "3"=多选→2
                Integer ansType = mapViewType(first.getQuestionnaireType());

                // 查/建题目字典
                SsmProSubject ssmProSubject = getOrCreateSubject(ssmProblem.getIdPro(), topicName, ansType, nowTime);
                if (ssmProSubject == null) {
                    continue;
                }
                subjectCount++;

                // 文本类型不插入选项表
                if (ansType == 0) {
                    continue;
                }

                // 3. 查/建选项字典（去重）
                Set<String> uniqueAnswers = answers.stream()
                        .map(QuestionnaireViewData::getAnswer)
                        .filter(StrUtil::isNotBlank)
                        .collect(Collectors.toSet());

                for (String answer : uniqueAnswers) {
                    SsmSubChoice ssmSubChoice = getOrCreateChoice(ssmProSubject.getIdSub(), answer, nowTime);
                    if (ssmSubChoice != null) {
                        choiceCount++;
                    }
                }
            }
        }

        log.info("问卷字典同步完成，问卷：{}，题目：{}，选项：{}", problemCount, subjectCount, choiceCount);
    }

    /**
     * 按名称查问卷，不存在则创建
     */
    private SsmProblem getOrCreateProblem(String firstTitle, String nowTime) {
        Example example = new Example(SsmProblem.class);
        example.createCriteria().andEqualTo("firstTitle", firstTitle);
        SsmProblem ssmProblem = ssmProblemDao.selectOneByExample(example);
        if (ssmProblem != null) {
            return ssmProblem;
        }
        ssmProblem = new SsmProblem();
        ssmProblem.setFirstTitle(firstTitle);
        ssmProblem.setIsState(1);
        ssmProblem.setIdOperate(operateId);
        ssmProblem.setOperateName(operateName);
        ssmProblem.setOperateTime(nowTime);
        ssmProblemDao.insertSelective(ssmProblem);
        return ssmProblemDao.selectOneByExample(example);
    }

    /**
     * 按题目名+问卷ID查题目，不存在则创建
     */
    private SsmProSubject getOrCreateSubject(Integer idPro, String subName, Integer ansType, String nowTime) {
        Example example = new Example(SsmProSubject.class);
        example.createCriteria().andEqualTo("idPro", idPro).andEqualTo("subName", subName);
        SsmProSubject ssmProSubject = ssmProSubjectDao.selectOneByExample(example);
        if (ssmProSubject != null) {
            return ssmProSubject;
        }
        ssmProSubject = new SsmProSubject();
        ssmProSubject.setIdPro(idPro);
        ssmProSubject.setSubName(subName);
        ssmProSubject.setAnsType(ansType);
        ssmProSubject.setIsNecessary(0);
        ssmProSubject.setIdOperate(operateId);
        ssmProSubject.setOperateName(operateName);
        ssmProSubject.setOperateTime(nowTime);
        ssmProSubjectDao.insertSelective(ssmProSubject);
        return ssmProSubjectDao.selectOneByExample(example);
    }

    /**
     * 按选项名+题目ID查选项，不存在则创建
     */
    private SsmSubChoice getOrCreateChoice(Integer idSub, String choiceName, String nowTime) {
        Example example = new Example(SsmSubChoice.class);
        example.createCriteria().andEqualTo("idSub", idSub).andEqualTo("choiceName", choiceName);
        SsmSubChoice ssmSubChoice = ssmSubChoiceDao.selectOneByExample(example);
        if (ssmSubChoice != null) {
            return null; // 已存在，不计入新增
        }
        ssmSubChoice = new SsmSubChoice();
        ssmSubChoice.setIdSub(idSub);
        ssmSubChoice.setChoiceName(choiceName);
        ssmSubChoice.setIdOperate(operateId);
        ssmSubChoice.setOperateName(operateName);
        ssmSubChoice.setOperateTime(nowTime);
        Integer maxOrder = ssmSubChoiceDao.selectMaxOrderBySubId(idSub);
        ssmSubChoice.setDisplayOrder(String.valueOf(maxOrder == null ? 1 : maxOrder + 1));
        ssmSubChoiceDao.insertSelective(ssmSubChoice);
        return ssmSubChoiceDao.selectOneByExample(example);
    }

    /**
     * 视图类型映射: "1"→0(文本), "2"→1(单选), "3"→2(多选)
     */
    private Integer mapViewType(String questionnaireType) {
        if (StrUtil.isBlank(questionnaireType)) {
            return 0;
        }
        switch (questionnaireType) {
            case "1":
                return 0;
            case "2":
                return 1;
            case "3":
                return 2;
            default:
                return 0;
        }
    }
}
