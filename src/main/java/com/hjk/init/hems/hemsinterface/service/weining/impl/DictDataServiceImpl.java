package com.hjk.init.hems.hemsinterface.service.weining.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.WeiningApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncDictConclusionRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDataDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.DictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUserHospital;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import com.hjk.init.hems.hemsinterface.domain.vo.DictDeptItemVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DictDeptVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.domain.vo.weining.HospitalCodeDictItemVO;
import com.hjk.init.hems.hemsinterface.domain.vo.weining.HospitalCodeDictRspVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserHospitalMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.SysCodeTypeMapper;
import com.hjk.init.hems.hemsinterface.service.weining.DictDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("weiningDictDataService")
public class DictDataServiceImpl implements DictDataService {

    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private DictUserHospitalMapper dictUserHospitalMapper;
    @Resource
    private SysCodeTypeMapper sysCodeTypeMapper;

    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private WeiningApiProperties weiningApiProperties;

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
    private static final String localDir = "/data/helianHome/staticfiles";
    private static final String SYNC_USER_DICT_LOCK = "weining:sync:userDict:lock";
    private static final long SYNC_USER_DICT_LOCK_SECONDS = 60 * 60;

    @Resource
    private TransactionTemplate transactionTemplate;


    @Override
    public void syncUserDict() {
        String syncBatchId = UUID.randomUUID().toString();
        boolean locked = redisUtil.setIfAbsent(SYNC_USER_DICT_LOCK, syncBatchId, SYNC_USER_DICT_LOCK_SECONDS);
        if (!locked) {
            log.warn("syncBatchId:{}，卫宁用户同步任务正在执行，请勿重复操作", syncBatchId);
            return;
        }
        SyncUserSummary summary = new SyncUserSummary(syncBatchId);
        try {
            log.info("syncBatchId:{}，开始同步卫宁用户字典", syncBatchId);
            List<UserDictVO> rows = fetchAllUserRows(syncBatchId);
            summary.pullRows = rows.size();
            Map<String, UserAggregate> aggregateMap = aggregateUsers(rows, syncBatchId, summary);
            summary.aggregateUsers = aggregateMap.size();
            syncHospitalCodeDictFromUserRows(rows, syncBatchId);
            Map<String, DictUser> userMap = dictUserMapper.selectAll().stream()
                    .filter(t -> StrUtil.isNotBlank(t.getThirdIdUser()))
                    .collect(Collectors.toMap(DictUser::getThirdIdUser, Function.identity(), (v1, v2) -> v1));
            Map<String, DictUser> loginNameMap = dictUserMapper.selectAll().stream()
                    .filter(t -> StrUtil.isNotBlank(t.getLoginName()))
                    .collect(Collectors.toMap(DictUser::getLoginName, Function.identity(), (v1, v2) -> v1));
            for (UserAggregate aggregate : aggregateMap.values()) {
                if (!aggregate.valid) {
                    summary.failUsers++;
                    continue;
                }
                try {
                    transactionTemplate.execute(status -> {
                        syncOneUser(aggregate, userMap, loginNameMap, summary);
                        return null;
                    });
                } catch (Exception e) {
                    summary.failUsers++;
                    log.error("syncBatchId:{}，用户同步失败，userCode:{}，loginName:{}，hospitalCodes:{}，原因:{}", syncBatchId,
                            aggregate.userCode, aggregate.loginName, aggregate.hospitalCodes, e.getMessage(), e);
                }
            }
            log.info("syncBatchId:{}，卫宁用户同步完成，pullRows:{}，aggregateUsers:{}，insertUsers:{}，updateUsers:{}，initHospitalUsers:{}，skipInitializedUsers:{}，failUsers:{}",
                    syncBatchId, summary.pullRows, summary.aggregateUsers, summary.insertUsers, summary.updateUsers,
                    summary.initHospitalUsers, summary.skipInitializedUsers, summary.failUsers);
        } finally {
            Object lockValue = redisUtil.get(SYNC_USER_DICT_LOCK);
            if (Objects.equals(String.valueOf(lockValue), syncBatchId)) {
                redisUtil.del(SYNC_USER_DICT_LOCK);
            }
        }
    }

    private List<UserDictVO> fetchAllUserRows(String syncBatchId) {
        Integer pageNum = 1;
        Integer pageSize = 20;
        List<UserDictVO> allRows = new ArrayList<>();
        while (true) {
            SyncUserDictRequestParam requestParam = new SyncUserDictRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_QUERY_USERS;
            ThirdApiResponse<UserDictRspVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam,
                    new TypeReference<ThirdApiResponse<UserDictRspVO>>() {}, "查询体检系统用户信息", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200) {
                throw new RuntimeException("同步人员字典信息HTTP请求异常：" + response.getMessage());
            }
            UserDictRspVO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getRows())) {
                break;
            }
            log.info("syncBatchId:{}，拉取卫宁用户第{}页，数量:{}", syncBatchId, pageNum, rsp.getRows().size());
            allRows.addAll(rsp.getRows());
            pageNum++;
        }
        return allRows;
    }

    private Map<String, UserAggregate> aggregateUsers(List<UserDictVO> rows, String syncBatchId, SyncUserSummary summary) {
        Map<String, UserAggregate> aggregateMap = new LinkedHashMap<>();
        for (UserDictVO row : rows) {
            String userCode = StrUtil.trim(row.getUserCode());
            row.setUserCode(userCode);
            if (StrUtil.isBlank(userCode)) {
                summary.failUsers++;
                log.error("syncBatchId:{}，卫宁用户编号为空，row:{}", syncBatchId, JSON.toJSONString(row));
                continue;
            }
            UserAggregate aggregate = aggregateMap.computeIfAbsent(userCode, UserAggregate::new);
            aggregate.rows.add(row);
            mergeField(aggregate.userNames, row.getUserName());
            mergeField(aggregate.numbers, row.getNumber());
            mergeField(aggregate.states, row.getState());
            if (StrUtil.isNotBlank(row.getHospitalCode())) {
                aggregate.hospitalCodes.add(StrUtil.trim(row.getHospitalCode()));
            }
            if (StrUtil.isNotBlank(row.getHospitalName())) {
                aggregate.hospitalNameMap.put(StrUtil.trim(row.getHospitalCode()), StrUtil.trim(row.getHospitalName()));
            }
            if (StrUtil.isBlank(aggregate.userSign) && StrUtil.isNotBlank(row.getUserSign())) {
                aggregate.userSign = row.getUserSign();
            } else if (StrUtil.isNotBlank(aggregate.userSign) && StrUtil.isNotBlank(row.getUserSign()) && !Objects.equals(aggregate.userSign, row.getUserSign())) {
                log.warn("syncBatchId:{}，同一用户签名不一致，userCode:{}，取第一条非空签名", syncBatchId, userCode);
            }
        }
        for (UserAggregate aggregate : aggregateMap.values()) {
            validateAggregate(aggregate, syncBatchId);
        }
        return aggregateMap;
    }

    private void mergeField(Set<String> values, String value) {
        String trimValue = StrUtil.trim(value);
        if (StrUtil.isNotBlank(trimValue)) {
            values.add(trimValue);
        }
    }

    private void validateAggregate(UserAggregate aggregate, String syncBatchId) {
        List<String> conflicts = new ArrayList<>();
        if (aggregate.userNames.size() > 1) {
            conflicts.add("userName=" + aggregate.userNames);
        }
        if (aggregate.numbers.size() > 1) {
            conflicts.add("number=" + aggregate.numbers);
        }
        if (aggregate.states.size() > 1) {
            conflicts.add("state=" + aggregate.states);
        }
        if (CollUtil.isNotEmpty(conflicts)) {
            aggregate.valid = false;
            log.error("syncBatchId:{}，卫宁用户基础资料冲突，userCode:{}，conflicts:{}，hospitalCodes:{}", syncBatchId,
                    aggregate.userCode, conflicts, aggregate.hospitalCodes);
            return;
        }
        aggregate.loginName = aggregate.userCode;
        aggregate.userName = aggregate.userNames.isEmpty() ? aggregate.userCode : aggregate.userNames.iterator().next();
        aggregate.number = aggregate.numbers.isEmpty() ? null : aggregate.numbers.iterator().next();
        aggregate.state = aggregate.states.isEmpty() ? "1" : aggregate.states.iterator().next();
    }

    private void syncHospitalCodeDictFromUserRows(List<UserDictVO> rows, String syncBatchId) {
        Map<String, HospitalCodeDictItemVO> itemMap = new LinkedHashMap<>();
        for (UserDictVO row : rows) {
            String hospitalCode = StrUtil.trim(row.getHospitalCode());
            if (StrUtil.isBlank(hospitalCode)) {
                continue;
            }
            HospitalCodeDictItemVO item = new HospitalCodeDictItemVO();
            item.setHospitalCode(hospitalCode);
            item.setHospitalName(StrUtil.blankToDefault(StrUtil.trim(row.getHospitalName()), hospitalCode));
            item.setState("1");
            itemMap.putIfAbsent(hospitalCode, item);
        }
        if (itemMap.isEmpty()) {
            return;
        }
        Map<String, SysCodeType> interfaceCodeMap = getHospitalCodeMap(true);
        Map<String, SysCodeType> typeCodeMap = getHospitalCodeMap(false);
        for (HospitalCodeDictItemVO item : itemMap.values()) {
            saveOrUpdateHospitalCode(item, item.getHospitalCode(), interfaceCodeMap, typeCodeMap);
        }
        log.info("syncBatchId:{}，同步院区字典数量:{}", syncBatchId, itemMap.size());
    }

    private void syncOneUser(UserAggregate aggregate, Map<String, DictUser> userMap, Map<String, DictUser> loginNameMap, SyncUserSummary summary) {
        DictUser result = userMap.get(aggregate.userCode);
        DictUser loginNameUser = loginNameMap.get(aggregate.loginName);
        if (loginNameUser != null && (result == null || !Objects.equals(loginNameUser.getIdUser(), result.getIdUser()))) {
            throw new RuntimeException("登录名已被其他用户使用");
        }
        String formattedDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        byte[] decode = null;
        if (StrUtil.isNotBlank(aggregate.userSign)) {
            decode = Base64.getDecoder().decode(aggregate.userSign.replaceAll("\\s+", ""));
        }
        if (result == null) {
            DictUser dictUser = new DictUser();
            dictUser.setUsername(StrUtil.blankToDefault(aggregate.userName, aggregate.userCode));
            dictUser.setThirdIdUser(aggregate.userCode);
            dictUser.setLoginName(aggregate.loginName);
            dictUser.setNumber(aggregate.number);
            dictUser.setIsState("1".equals(aggregate.state) ? "1" : "0");
            dictUser.setIdOperate(-1);
            dictUser.setIsSuper("0");
            dictUser.setIdRole(ROLE_ID);
            dictUser.setNote("系统同步");
            dictUser.setOperatename(operateName);
            dictUser.setOperatetime(formattedDate);
            dictUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
            dictUser.setSignPic(decode);
            dictUser.setSignPicUrl(saveImage(aggregate.userCode, "jpg", aggregate.userSign));
            dictUser.setHospitalInitialized(1);
            dictUser.setHospitalInitializedTime(new Date());
            dictUserMapper.insert(dictUser);
            replaceUserHospitals(dictUser.getIdUser(), aggregate.hospitalCodes);
            userMap.put(aggregate.userCode, dictUser);
            loginNameMap.put(aggregate.loginName, dictUser);
            summary.insertUsers++;
            summary.initHospitalUsers++;
        } else {
            result.setUsername(StrUtil.blankToDefault(aggregate.userName, aggregate.userCode));
            result.setNumber(aggregate.number);
            result.setIsState("1".equals(aggregate.state) ? "1" : "0");
            result.setSignPic(decode);
            result.setSignPicUrl(saveImage(aggregate.userCode, "jpg", aggregate.userSign));
            dictUserMapper.updateByPrimaryKeySelective(result);
            summary.updateUsers++;
            if (!Objects.equals(result.getHospitalInitialized(), 1)) {
                replaceUserHospitals(result.getIdUser(), aggregate.hospitalCodes);
                result.setHospitalInitialized(1);
                result.setHospitalInitializedTime(new Date());
                dictUserMapper.updateByPrimaryKeySelective(result);
                summary.initHospitalUsers++;
            } else {
                summary.skipInitializedUsers++;
            }
        }
    }

    private void replaceUserHospitals(Integer idUser, Set<String> hospitalCodes) {
        dictUserHospitalMapper.deleteByUserId(idUser);
        Date now = new Date();
        for (String hospitalCode : hospitalCodes) {
            if (StrUtil.isBlank(hospitalCode)) {
                continue;
            }
            DictUserHospital userHospital = new DictUserHospital();
            userHospital.setIdUser(idUser);
            userHospital.setHospitalCode(hospitalCode);
            userHospital.setIdOperate(operateId);
            userHospital.setOperateName(operateName);
            userHospital.setOperateTime(now);
            dictUserHospitalMapper.insertSelective(userHospital);
        }
    }

    private static class UserAggregate {
        private final String userCode;
        private final List<UserDictVO> rows = new ArrayList<>();
        private final Set<String> userNames = new LinkedHashSet<>();
        private final Set<String> numbers = new LinkedHashSet<>();
        private final Set<String> states = new LinkedHashSet<>();
        private final Set<String> hospitalCodes = new LinkedHashSet<>();
        private final Map<String, String> hospitalNameMap = new LinkedHashMap<>();
        private boolean valid = true;
        private String loginName;
        private String userName;
        private String number;
        private String state;
        private String userSign;

        private UserAggregate(String userCode) {
            this.userCode = userCode;
        }
    }

    private static class SyncUserSummary {
        private final String syncBatchId;
        private int pullRows;
        private int aggregateUsers;
        private int insertUsers;
        private int updateUsers;
        private int initHospitalUsers;
        private int skipInitializedUsers;
        private int failUsers;

        private SyncUserSummary(String syncBatchId) {
            this.syncBatchId = syncBatchId;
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
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_QUERY_DEPT;
            ThirdApiResponse<DictDeptVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<DictDeptVO>>(){}, "查询体检系统科室信息", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200) {
                throw new RuntimeException("同步科室字典信息HTTP请求异常：" + response.getMessage());
            }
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

    @Override
    public void syncHospitalCodeDict() {
        log.warn("医院编码字典需从报告同步接口提取，当前入口不执行独立同步");
    }

    @Override
    public void syncHospitalCodeDict(List<PatientInfoRequest> patientInfoRequests) {
        if (CollUtil.isEmpty(patientInfoRequests)) {
            return;
        }
        Map<String, SysCodeType> interfaceCodeMap = getHospitalCodeMap(true);
        Map<String, SysCodeType> typeCodeMap = getHospitalCodeMap(false);

        for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
            HospitalCodeDictItemVO item = toHospitalCodeItem(patientInfoRequest);
            String hospitalCode = StrUtil.trim(item.getHospitalCode());
            if (StrUtil.isBlank(hospitalCode)) {
                continue;
            }
            saveOrUpdateHospitalCode(item, hospitalCode, interfaceCodeMap, typeCodeMap);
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

        return StrUtil.format("{}/staticfiles/{}/{}.{}", weiningApiProperties.getFileHost(), "userSign", fileName, fileType);
    }

    private Map<String, SysCodeType> getHospitalCodeMap(boolean useInterfaceCode) {
        Example example = new Example(SysCodeType.class);
        example.createCriteria().andEqualTo("parentTypeCode", "hospitalCode");
        List<SysCodeType> hospitalCodeList = sysCodeTypeMapper.selectByExample(example);
        return hospitalCodeList.stream()
                .filter(item -> StrUtil.isNotBlank(useInterfaceCode ? item.getInterfaceCode() : item.getTypeCode()))
                .collect(Collectors.toMap(item -> useInterfaceCode ? item.getInterfaceCode() : item.getTypeCode(), Function.identity(), (v1, v2) -> v1));
    }

    private HospitalCodeDictItemVO toHospitalCodeItem(PatientInfoRequest patientInfoRequest) {
        HospitalCodeDictItemVO item = new HospitalCodeDictItemVO();
        item.setHospitalCode(StrUtil.trim(patientInfoRequest.getHospitalCode()));
        item.setHospitalName(StrUtil.trim(patientInfoRequest.getHospitalName()));
        item.setState("1");
        return item;
    }

    private void saveOrUpdateHospitalCode(HospitalCodeDictItemVO item, String hospitalCode,
                                          Map<String, SysCodeType> interfaceCodeMap,
                                          Map<String, SysCodeType> typeCodeMap) {
        SysCodeType sysCodeType = interfaceCodeMap.get(hospitalCode);
        if (sysCodeType == null) {
            sysCodeType = typeCodeMap.get(hospitalCode);
        }
        if (sysCodeType == null) {
            sysCodeType = buildHospitalCode(item, hospitalCode);
            sysCodeTypeMapper.insertSelective(sysCodeType);
        } else {
            fillHospitalCode(sysCodeType, item, hospitalCode);
            sysCodeTypeMapper.updateByPrimaryKeySelective(sysCodeType);
        }
        interfaceCodeMap.put(hospitalCode, sysCodeType);
        typeCodeMap.put(hospitalCode, sysCodeType);
    }

    private SysCodeType buildHospitalCode(HospitalCodeDictItemVO item, String hospitalCode) {
        SysCodeType sysCodeType = new SysCodeType();
        fillHospitalCode(sysCodeType, item, hospitalCode);
        return sysCodeType;
    }

    private void fillHospitalCode(SysCodeType sysCodeType, HospitalCodeDictItemVO item, String hospitalCode) {
        sysCodeType.setTypeCode(hospitalCode);
        sysCodeType.setTypeName(item.getHospitalName());
        sysCodeType.setInterfaceCode(hospitalCode);
        sysCodeType.setTypeLevel(2);
        sysCodeType.setParentTypeCode("hospitalCode");
        sysCodeType.setDisplayOrder(StrUtil.blankToDefault(StrUtil.trim(item.getSortNo()), "99"));
        sysCodeType.setBriefCode(Py.codeOf(item.getHospitalName()));
        sysCodeType.setIsState(normalizeState(item.getState()));
        sysCodeType.setIdOperate(operateId);
        sysCodeType.setOperateName(operateName);
        sysCodeType.setOperateTime(DateUtil8.getNowTime_EN());
    }

    static String normalizeState(String state) {
        return "1".equals(StrUtil.trim(state)) ? "1" : "0";
    }

    @Override
    public void syncConclusionDict() {
        int pageNum = 1;
        int pageSize = 20;
        while (true) {
            SyncDictConclusionRequestParam requestParam = new SyncDictConclusionRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DICT_CONCLUSION;
            // 卫宁系统返回的JSON字段是data，不是rsp，手动解析
            JSONObject response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<JSONObject>(){}, "体软系统结论字典", weiningApiProperties.isIgnoreSslVerify());
            if (response.getIntValue("code") != 200) {
                throw new RuntimeException("体软系统结论字典查询异常：" + response.getString("message"));
            }
            JSONObject data = response.getJSONObject("data");
            if (data == null || CollUtil.isEmpty(data.getJSONArray("rows"))) {
                break;
            }
            List<SyncConclusionDetailDTO> rows = data.getJSONArray("rows").toJavaList(SyncConclusionDetailDTO.class);
            if (CollUtil.isEmpty(rows)) {
                break;
            }
            pageNum++;
            saveOrUpdateDictConclusion(rows);
        }
        log.info("同步体软系统结论字典成功");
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
