package com.hjk.init.hems.hemsinterface.service.zhongke.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.ZhongkeApiProperties;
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
import com.hjk.init.hems.hemsinterface.mapper.tr.DictConclusionMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.service.zhongke.DictDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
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
@Service("zhongkeDictDataService")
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
    private ZhongkeApiProperties zhongkeApiProperties;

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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_QUERY_USERS;
            ThirdApiResponse<UserDictRspVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<UserDictRspVO>>(){}, "查询体检系统用户信息", zhongkeApiProperties.isIgnoreSslVerify());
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
                    dictUser.setHospitalInitialized(0);
                    dictUser.setHospitalInitializedTime(new Date());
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_QUERY_DEPT;
            ThirdApiResponse<DictDeptVO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, requestParam, new TypeReference<ThirdApiResponse<DictDeptVO>>(){}, "查询体检系统科室信息", zhongkeApiProperties.isIgnoreSslVerify());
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

        return StrUtil.format("{}/staticfiles/{}/{}.{}", zhongkeApiProperties.getFileHost(), "userSign", fileName, fileType);
    }

    @Override
    public void syncConclusionDict() {
        int pageNum = 1;
        int pageSize = 20;
        while (true) {
            SyncDictConclusionRequestParam requestParam = new SyncDictConclusionRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_DICT_CONCLUSION;
            ThirdApiResponse<SyncConclusionDataDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<SyncConclusionDataDTO>>(){}, "体软系统结论字典", zhongkeApiProperties.isIgnoreSslVerify());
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
