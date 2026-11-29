package com.hjk.init.hems.hemsinterface.service.common.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ExportGeneralOperateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.ReportStatusResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.common.CommonConclusionService;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import com.hjk.init.hems.hemsinterface.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.*;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2025 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2025/1/14 15:48
 * @Version V1.0
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Service("commonConclusionService")
public class CommonConclusionServiceImpl implements CommonConclusionService {

    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private DictDepartMapper dictDepartMapper;
    @Resource
    private ConclusionDataSourceMapper conclusionDataSourceMapper;

    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry commonPatientExamResultDataEntry;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private VocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    private final String SEVERLEVELMODE = "越高越严重";
    private final Integer MAXLEVEL = 7;
    private final String PICTURE_CACHE_KEY = "sync:check:view:image";

    private String url = "http://172.66.200.226:8080/open/export/general/operate/log";

    /**
     * 主检结论同步给体软
     *
     * @param patientCode
     */
    @Override
    public List<ConclusionResponse> generalConclusionSync(String patientCode) {
        if (Strings.isBlank(patientCode)) {
            throw new MyBusinessException(-1, "patientCode不能为空");
        }
        Example exampleVP = new Example(VocaPatient.class);
        exampleVP.createCriteria().andEqualTo("patientThirdCode", patientCode);
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(exampleVP);
        if (vocaPatients.size() != 1) {
            throw new MyBusinessException(-1, "体检单查询出错，patientCode查到" + vocaPatients.size() +"个体检单");
        }
        Integer idPatient = vocaPatients.get(0).getIdPatient();
        Example exampleVPC = new Example(Vocapatientconclusion.class);
        exampleVPC.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("deleted", 0)
                .andEqualTo("isState", "1")
                .andIn("isMerge", Lists.newArrayList(0, 1));
        exampleVPC.orderBy("displayOrder").asc();
        List<Vocapatientconclusion> vocapatientconclusions = vocapatientconclusionMapper.selectByExample(exampleVPC);
        if (CollectionUtils.isEmpty(vocapatientconclusions)) {
            throw new MyBusinessException(-1, "结论查询出错，patientCode查不到结论");
        }
        List<ConclusionResponse> result= Lists.newArrayList();
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusions) {
            String conclusionBasis = vocapatientconclusion.getConclusionBasis();
            String suggest = vocapatientconclusion.getSuggest();
            String analysis = vocapatientconclusion.getAnalysis();
            suggest = getSuggest(conclusionBasis, suggest, analysis);

            if (Objects.isNull(vocapatientconclusion.getIdSeverelevel())) {
                vocapatientconclusion.setIdSeverelevel(3);
            }
            Integer displayOrder = 999999999;
            if (StrUtil.isNotBlank(vocapatientconclusion.getDisplayOrder())) {
                displayOrder = Integer.parseInt(vocapatientconclusion.getDisplayOrder());
            }
            result.add(
                    ConclusionResponse.builder()
                            .conclusionName(vocapatientconclusion.getConclusionName())
                            .idSeverelevel(SEVERLEVELMODE.equals("越低越严重") ? vocapatientconclusion.getIdSeverelevel() : MAXLEVEL - vocapatientconclusion.getIdSeverelevel())
                            .conclusionOrder(displayOrder)
                            .conclusionBasis(conclusionBasis)
                            .suggest(suggest)
                            .suggestType(vocapatientconclusion.getSuggestType()).build()
            );
        }
        return result;
    }

    public String getSuggest(String basis, String suggest, String analysis) {
        StringBuilder sb = new StringBuilder();
        if (Strings.isNotBlank(basis)) {
            sb.append(deleteLastSign(basis)).append("。");
        }
        if (Strings.isNotBlank(analysis)) {
            sb.append(deleteLastSign(analysis)).append("。");
        }
        if (Strings.isNotBlank(suggest)) {
            sb.append(deleteLastSign(suggest)).append("。");
        }
        return sb.toString();
    }

    /**
     * 删除最后一个标点符号
     * @param str
     * @return
     */
    public static String deleteLastSign(String str) {
        if (Strings.isBlank(str)) {
            return "";
        }
        if (str.endsWith("，") || str.endsWith("；") || str.endsWith("。")
                || str.endsWith(",") || str.endsWith(";") || str.endsWith(".") || str.endsWith("\n")) {
            str = str.substring(0, str.length() - 1);
        }
        return str;
    }

    /**
     * 获取报告状态
     *
     * @param patientCode
     * @return
     */
    @Override
    public ReportStatusResponse getReportStatus(String patientCode) {
        if (Strings.isBlank(patientCode)) {
            throw new MyBusinessException(-1, "patientCode不能为空");
        }
        Example exampleVP = new Example(VocaPatient.class);
        exampleVP.createCriteria().andEqualTo("patientThirdCode", patientCode);
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(exampleVP);
        if (vocaPatients.size() != 1) {
            throw new MyBusinessException(-1, "体检单查询出错，patientCode查到" + vocaPatients.size() +"个体检单");
        }
        String isState = "";
        if (Objects.equals(vocaPatients.get(0).getCanPushReport(), 2)) {
            isState = "6";
        } else {
            isState = "5";
        }
        return ReportStatusResponse.builder().patientCode(patientCode).status(isState).build();
    }

    /**
     * 重跑报告
     *
     * @param patientCode
     * @return
     */
    @Override
    public Boolean reRunReport(String patientCode) {
        if (Strings.isBlank(patientCode)) {
            throw new MyBusinessException(-1, "patientCode不能为空");
        }
        Example exampleVP = new Example(VocaPatient.class);
        exampleVP.createCriteria().andEqualTo("patientThirdCode", patientCode);
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(exampleVP);
        if (vocaPatients.size() != 1) {
            throw new MyBusinessException(-1, "体检单查询出错，patientCode查到" + vocaPatients.size() +"个体检单");
        }
        VocaPatient vocaPatient = vocaPatients.get(0);
        vocaPatient.setCanPushReport(1);
        vocaPatient.setGeneratePriority(0);
        vocaPatient.setStartFinalExamTime(null);
        return vocapatientMapper.updateByPrimaryKey(vocaPatient) > 0;
    }

    public void exportGeneralOperateLog(ExportGeneralOperateParam param, HttpServletResponse response) {

        boolean tryFlag = true;
        Integer tryCount = 1;
        if (Objects.isNull(param)) {
            throw new MyBusinessException(-1, "param不能为空");
        }
        while (tryFlag) {
            try {
                log.info("第{}次重跑报告开始", tryCount);
                // 调用http接口
                HttpRequest request = HttpUtil.createPost(url);
                request.header("Content-Type", "application/json");
                request.setReadTimeout(60000);
                request.body(JSONObject.toJSONString(param));
                HttpResponse httpResponse = request.execute();
                response.setContentType("application/vnd.ms-excel");
                int statusCode = httpResponse.getStatus();
                // Check if the request was successful
                if (statusCode == 200) {
                    String today = DateUtil.today();
                    response.setContentType("application/vnd.ms-excel");
                    response.setCharacterEncoding("utf-8");
                    String filename = URLEncoder.encode(today+"_主检操作日志", "UTF-8").replaceAll("\\+", "%20");
                    response.setHeader("Content-disposition", "attachment;filename=" + filename + ".xlsx");

                    // 将HTTP响应的输入流复制到Servlet的输出流中
                    try (InputStream inputStream = httpResponse.bodyStream();
                         OutputStream outputStream = response.getOutputStream()) {
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, bytesRead);
                        }
                        outputStream.flush();
                    }
                    return ;
                } else {
                    throw new MyBusinessException(-1, "调用接口失败，http响应状态为:" + statusCode);
                }
            } catch (Exception e) {
                log.error("第{}次重跑报告失败，错误原因：{}", tryCount, e.getMessage());
            }

            if (tryCount++ > 2) {
                tryFlag = false;
            }
        }
    }

    @Override
    public void syncGeneralReport(String patientCode) throws InterruptedException {
        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(patientCode)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", patientCode);
            return;
        }
        String lockKey = "sync:general:report:" + patientCode;
        String lockValue = UUID.randomUUID().toString();
        boolean lockAcquired = false;
        
        try {
            lockAcquired = redisUtil.getLock(lockKey, lockValue, 300);
            if (!lockAcquired) {
                log.warn("patientCode: {} 正在处理中，请勿重复请求", patientCode);
                throw new MyBusinessException(-1, "该体检单正在处理中，请稍后再试");
            }

            Long startTime = System.currentTimeMillis();
            log.info("获取到锁，开始同步报告，patientCode: {}", patientCode);
            commonPatientExamResultDataEntry.updateDepartAndFeeAndItemInfos(Arrays.asList(patientCode));
            log.info("同步报告完成，patientCode: {}，耗时：{}", patientCode, System.currentTimeMillis() - startTime);
            log.info("开始同步检查报告图片，patientCode: {}", patientCode);
            syncCheckViewImage(patientCode);
            log.info("同步检查报告图片完成，patientCode: {}，耗时：{}", patientCode, System.currentTimeMillis() - startTime);
        } finally {
            if (lockAcquired) {
                boolean released = redisUtil.releaseLock(lockKey, lockValue);
                log.info("释放锁结果: {}, patientCode: {}", released, patientCode);
            }
        }
    }

    /**
     * 报告是否正在重跑或已在重跑队列：canPushReport=1 在重跑队列，isRunning=1 正在重跑
     */
    private boolean isRerunningOrQueued(String patientCode) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(example);
        return vocaPatient != null
                && (Objects.equals(vocaPatient.getCanPushReport(), 1)
                || Objects.equals(vocaPatient.getIsRunning(), 1));
    }

    @Override
    public void syncCheckViewImage(String patientCode) {
        if (Strings.isBlank(patientCode)) {
            throw new MyBusinessException(-1, "patientCode不能为空");
        }
        
        log.info("开始同步体检图片，patientCode: {}", patientCode);
        Map<String, VocaPatientExamItem> examItemMap = new HashMap<>();
        Set<String> allPatientCodes = new HashSet<>();
        allPatientCodes.add(patientCode);
        
        // 1. 根据体检号查询体检人信息
        Example exampleVP = new Example(VocaPatient.class);
        exampleVP.createCriteria().andEqualTo("patientThirdCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(exampleVP);
        if (vocaPatient == null) {
            throw new MyBusinessException(-1, "体检单查询出错，patientCode未找到对应体检单");
        }
        Integer idPatient = vocaPatient.getIdPatient();


        // 3. 从体软（wj数据源）批量查询所有图片数据
        List<ReportViewExamItemPicture> wjPictures = syncExamDataMapper.queryPatientExamItemPicturesByPatientCodes(allPatientCodes);
        log.info("从体软查询到【{}】条图片数据", wjPictures == null ? 0 : wjPictures.size());

        if (CollUtil.isEmpty(wjPictures)) {
            log.warn("体检人【{}】在体软中没有图片数据", patientCode);
            return;
        }

        // 4. 生成MD5并进行缓存判断
        String pictureDataMd5 = MD5Util.MD5(JSONObject.toJSONString(wjPictures));
        String cacheKey = PICTURE_CACHE_KEY + ":" + patientCode;
        String cachedMd5 = (String) redisUtil.get(cacheKey);

        if (Strings.isNotBlank(cachedMd5) && cachedMd5.equals(pictureDataMd5)) {
            log.info("体检人【{}】图片数据未变化，跳过同步", patientCode);
            return;
        }

        
        // 2. 查询体检人所有检查项
        Example examItemExample = new Example(VocaPatientExamItem.class);
        examItemExample.createCriteria().andEqualTo("idPatient", idPatient);
        List<VocaPatientExamItem> examItems = vocaPatientExamItemMapper.selectByExample(examItemExample);
        if (CollUtil.isEmpty(examItems)) {
            log.warn("体检人【{}】没有检查项数据", patientCode);
            return;
        }
        
        // 构建检查项ID映射 (wj的examItemId -> tr的patientExamItemId)
        for (VocaPatientExamItem examItem : examItems) {
            if (examItem.getThirdVocaItemCode() != null) {
                examItemMap.put(examItem.getThirdVocaItemCode().toString(), examItem);
            }
        }

        
        // 5. 匹配图片数据的检查项ID，转换成本项目的图片数据
        List<VocaPatientExamItemPicture> pictureList = new ArrayList<>();
        List<VocaPatientExamItemPictureConvert> convertList = new ArrayList<>();
        String collectionTime = DateUtil.now();
        
        for (ReportViewExamItemPicture wjPicture : wjPictures) {
            if (wjPicture.getIdPatient() == null) {
                continue;
            }
            
            if (wjPicture.getIdPatientExamItem() == null) {
                continue;
            }
            
            // 根据wj的examItemId找到对应的VocaPatientExamItem
            VocaPatientExamItem matchedExamItem = examItemMap.get(wjPicture.getIdPatientExamItem().toString());
            if (matchedExamItem == null) {
                log.warn("未找到匹配的检查项，wj examItemId: {}", wjPicture.getIdExamItem());
                continue;
            }
            
            if (StrUtil.isBlank(wjPicture.getExamCheckFile())) {
                continue;
            }
            
            // 创建图片记录
            VocaPatientExamItemPicture picture = new VocaPatientExamItemPicture();
            picture.setIdPatient(idPatient);
            picture.setIdPatientExamItem(matchedExamItem.getIdPatientExamItem());
            picture.setIdDepart(wjPicture.getIdDepart());
            picture.setPictureUrl(wjPicture.getExamCheckFile());
            picture.setPictureCode(wjPicture.getExamCheckFile());
            picture.setCollectionTime(collectionTime);
            picture.setFileFrom(0);
            picture.setIsState("1");
            picture.setFileType(1);
            
            pictureList.add(picture);
            
            // 创建转换记录
            VocaPatientExamItemPictureConvert convert = new VocaPatientExamItemPictureConvert();
            convert.setIdPatient(idPatient);
            convert.setIdPatientExamItem(matchedExamItem.getIdPatientExamItem());
            convert.setIdDepart(wjPicture.getIdDepart());
            convert.setPictureCode(wjPicture.getExamCheckFile());
            convert.setPictureUrl(wjPicture.getExamCheckFile());
            convert.setCollectionTime(collectionTime);
            convert.setIsState(1);
            convert.setFileFrom(0);
            convert.setFileType(1);
            convert.setOperateTime(DateUtil.now());
            
            convertList.add(convert);
        }
        
        if (CollUtil.isEmpty(pictureList)) {
            log.warn("体检人【{}】没有有效的图片数据需要同步", patientCode);
            return;
        }
        
        // 6. 删除体检人所有旧图片数据
        Example examplePic = new Example(VocaPatientExamItemPicture.class);
        examplePic.createCriteria().andEqualTo("idPatient", idPatient);
        int deletePics = vocaPatientExamItemPictureMapper.deleteByExample(examplePic);
        log.info("删除体检人【{}】旧图片数据: {} 条", patientCode, deletePics);
        
        Example examplePicConvert = new Example(VocaPatientExamItemPictureConvert.class);
        examplePicConvert.createCriteria().andEqualTo("idPatient", idPatient);
        int deletePicsConvert = vocaPatientExamItemPictureConvertMapper.deleteByExample(examplePicConvert);
        log.info("删除体检人【{}】旧图片转换数据: {} 条", patientCode, deletePicsConvert);
        
        // 7. 批量新增体检人图片数据
        if (CollUtil.isNotEmpty(pictureList)) {
            for (List<VocaPatientExamItemPicture> vocaPatientExamItemPictures : Lists.partition(pictureList, 50)) {
                vocaPatientExamItemPictureMapper.batchInsert(pictureList);
            }
            log.info("批量插入体检人【{}】图片数据: {} 条", patientCode, pictureList.size());
        }
        
        if (CollUtil.isNotEmpty(convertList)) {
            vocaPatientExamItemPictureConvertMapper.batchInsert(convertList);
            log.info("批量插入体检人【{}】图片转换数据: {} 条", patientCode, convertList.size());
        }
        
        // 8. 更新缓存
        redisUtil.set(cacheKey, pictureDataMd5, 86400);
        
        log.info("体检人【{}】图片同步完成", patientCode);
    }
}
