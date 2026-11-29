package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.dto.*;
import com.hjk.init.hems.hemsinterface.domain.tr.DictDepart;
import com.hjk.init.hems.hemsinterface.domain.tr.DictFeeItem;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.domain.wj.*;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictDepartMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictFeeItemMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.*;
import com.hjk.init.hems.hemsinterface.service.tianrui.CommonTestService;
import com.hjk.init.hems.hemsinterface.service.tianrui.ExamDataService;
import com.hjk.init.hems.hemsinterface.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-02-26 10:47
 */
@Slf4j
@Service("tianruiCommonTestServiceImpl")
public class CommonTestServiceImpl implements CommonTestService {

    @Resource(name = "tianruiVwEsiHmhisZjygbmMapper")
    private VwEsiHmhisZjygbmMapper vwEsiHmhisZjygbmMapper;

    @Resource(name = "tianruiViewExamDataMapper")
    private ViewExamDataMapper viewExamDataMapper;

    @Resource(name = "tianruiWjHmYwJkwjjgMapper")
    private WjHmYwJkwjjgMapper wjHmYwJkwjjgMapper;

    @Resource(name = "tianruiWjHmYwJkwjjg2Mapper")
    private WjHmYwJkwjjg2Mapper wjHmYwJkwjjg2Mapper;

    @Resource(name = "tianruiWjViewDangerValueMapper")
    private WjViewDangerValueMapper wjViewDangerValueMapper;

    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private DictDepartMapper dictDepartMapper;

    @Resource(name = "tianruiExamDataServiceImpl")
    private ExamDataService examDataService;

    @Override
    public void testSyncUserDict() {
        log.info("开始测试同步人员字典信息");
        List<VwEsiHmhisZjygbm> vwEsiHmhisZjygbms = vwEsiHmhisZjygbmMapper.selectAll();
        log.info("人员字典信息：{} 数量：{}", vwEsiHmhisZjygbms, vwEsiHmhisZjygbms.size());
    }

    @Override
    public void testSyncUserType() {
        log.info("开始测试同步人员类型信息");
        List<ThirdUserType> thirdUserTypes = viewExamDataMapper.selectDictUserType();
        log.info("人员类型信息：{} 数量：{}", thirdUserTypes, thirdUserTypes.size());
    }

    @Override
    public void testSyncConclusionDict1() {
        try {
            List<VwConclusion> vwConclusions1 = viewExamDataMapper.queryConclusionDict1();
            log.info("字典结论信息1：{} 数量；{}", vwConclusions1, vwConclusions1.size());
        } catch (Exception e) {
            log.error("查询字典结论信息1异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncConclusionDict2() {
        try {
            List<VwConclusion> vwConclusions2 = viewExamDataMapper.queryConclusionDict2();
            log.info("字典结论信息2：{} 数量；{}", vwConclusions2, vwConclusions2.size());
        } catch (Exception e) {
            log.error("查询字典结论信息2异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncConclusionDict() {
        log.info("开始测试同步结论字典信息");
        try {
            List<VwConclusion> vwConclusions = viewExamDataMapper.queryAllDictConclusion();
            log.info("字典结论信息：{} 数量；{}", vwConclusions, vwConclusions.size());
        } catch (Exception e) {
            log.error("查询字典结论信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncConclusionDictPlus() {
        try {
            List<VwConclusion> vwConclusions = viewExamDataMapper.queryAllDictConclusionPlus();
            log.info("字典结论信息：{} 数量；{}", vwConclusions, vwConclusions.size());
        } catch (Exception e) {
            log.error("查询字典结论信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncQuestionDict1() {

        try {
            List<WjHmYwJkwjjg> wjHmYwJkwjjgs = wjHmYwJkwjjgMapper.selectAll();
            log.info("问卷1字典信息：" + JSON.toJSONString(wjHmYwJkwjjgs) + "\n数量：" + wjHmYwJkwjjgs.size());
        } catch (Exception e) {
            log.error("查询问卷1字典信息异常：{}", e.getMessage());
        }

    }

    @Override
    public void testSyncQuestionDict2() {
        try {
            List<WjHmYwJkwjjg2> wjHmYwJkwjjg2s = wjHmYwJkwjjg2Mapper.selectAll();
            log.info("问卷2字典信息：" + JSON.toJSONString(wjHmYwJkwjjg2s) + "\n数量：" + wjHmYwJkwjjg2s.size());
        } catch (Exception e) {
            log.error("查询问卷2字典信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncDangerValue() {
        log.info("开始测试同步危急值信息");
        List<WjViewDangerValue> wjViewDangerValues = wjViewDangerValueMapper.selectAll();
        log.info("危急值信息：{} 数量：{}", wjViewDangerValues, wjViewDangerValues.size());
    }

    @Override
    public void testSyncDeptDict() {
        log.info("开始测试同步科室字典信息");
        List<VwDepartInfo> vwDepartInfos = viewExamDataMapper.selectAllTianRuiDeparts();
        log.info("科室字典信息：{} 数量：{}", vwDepartInfos, vwDepartInfos.size());
    }

    @Override
    public void testSyncReportStatus(String patientCode) {
        log.info("开始测试获取报告状态");
        ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(patientCode);
        log.info("报告状态：" + JSON.toJSONString(reportStatusInfoVO));
    }

    @Override
    public void testSyncPacsPicture(List<String> tianRuiPatientCodes) {
        log.info("开始测试获取图片信息");
        List<DemonstrationDepartPic> demonstrationDepartPics = viewExamDataMapper.selectDepartPics(tianRuiPatientCodes);
        log.info("图片信息：{} 数量：{}", demonstrationDepartPics, demonstrationDepartPics.size());
    }

    @Override
    public void testSyncCalendarPhysicalInfo(String latestFinalExamTime) {
        log.info("开始测试查询历年体检人信息");
        int limit = 10;
        List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectByFinalExamTime(latestFinalExamTime, null);
        log.info("历年体检人信息：{} 数量：{}", demonstrationReportObjects, demonstrationReportObjects.size());
    }

    @Override
    public void testSyncLatestPhysicalInfo(List<String> patientCodes) {

        try {
            List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(patientCodes);
            log.info("最近体检人信息：{} 数量：{}", demonstrationReportObjects, demonstrationReportObjects.size());
        } catch (Exception e) {
            log.error("查询最近体检人信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncDeptInfo(List<String> patientCodes) {
        try {
            List<DemonstrationHospitalDepartment> hospitalDepartmentList = viewExamDataMapper.selectDepartListByPatientCodes(patientCodes);
            log.info("业务科室信息：{} 数量：{}", hospitalDepartmentList, hospitalDepartmentList.size());
        } catch (Exception e) {
            log.error("查询业务科室信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncFeeItemInfo(List<String> patientCodes) {
        try {
            List<DemonstrationFeeItem> demonstrationFeeItemList = viewExamDataMapper.selectFeeItemByPatientCodes(patientCodes);
            log.info("收费项信息：{} 数量：{}", demonstrationFeeItemList, demonstrationFeeItemList.size());
        } catch (Exception e) {
            log.error("查询收费项信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncExamItemInfo(List<String> patientCodes) {
        try {
            List<DemonstrationExaminationItem> demonstrationExaminationItems = viewExamDataMapper.selectExamItemByPatientCodes(patientCodes);
            log.info("检查项信息：{} 数量：{}", demonstrationExaminationItems, demonstrationExaminationItems.size());
        } catch (Exception e) {
            log.error("查询检查项信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncConclusionAndSuggest(List<String> patientCodes) {
        try {
            List<ConclusionAndSuggest> conclusionAndSuggestList = viewExamDataMapper.selectConclusionAndSuggestByPatientCodes(patientCodes);
            log.info("结论建议信息：{} 数量：{}", conclusionAndSuggestList, conclusionAndSuggestList.size());
        } catch (Exception e) {
            log.error("查询结论建议信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void testSyncHealthGuide(List<String> patientCodes) {
        try {
            List<HealthGuidance> healthGuidanceList = viewExamDataMapper.selectHealthGuidanceByPatientCodes(patientCodes);
            log.info("健康指导信息：{} 数量：{}", healthGuidanceList, healthGuidanceList.size());
        } catch (Exception e) {
            log.error("查询健康指导信息异常：{}", e.getMessage());
        }
    }

    @Override
    public void updateFeeItemOrder() {
        List<DemonstrationFeeItem> list = viewExamDataMapper.selectFeeItemInfo();
        Map<String, DemonstrationFeeItem> feeItemMap = list.stream().collect(Collectors.toMap(t -> t.getDepartmentCode() + t.getFeeItemName(), Function.identity(), (v1, v2) -> v1));
        Map<Integer, String> departMap = dictDepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getIdDepart, DictDepart::getThirdIdDepart));
        for (DictFeeItem dictFeeItem : dictFeeItemMapper.selectAll()) {
            String thirdIdDepart = departMap.get(dictFeeItem.getIdDepart());
            if (StrUtil.isBlank(thirdIdDepart)){
                continue;
            }
            DemonstrationFeeItem demonstrationFeeItem = feeItemMap.get(thirdIdDepart + dictFeeItem.getFeeItemName());
            if (demonstrationFeeItem == null){
                continue;
            }
            dictFeeItem.setDisplayOrder(demonstrationFeeItem.getDisplayOrder());
            dictFeeItemMapper.updateByPrimaryKeySelective(dictFeeItem);
        }
    }

    @Override
    public void syncReportList(List<String> patientCodeList) {
        log.info("开始同步报告列表，数量：{}", patientCodeList.size());
        for (String patientCode : patientCodeList) {
            syncReportPlus(patientCode);
        }
        log.info("同步报告列表完成");
    }

    @Override
    public void syncReportPlus(String patientCode) {
        log.info("开始同步报告（包含历史报告）到JSON文件：{}", patientCode);
        try {
            // 查询体检人数据（包含历史报告）
            List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(java.util.Arrays.asList(patientCode));

            if (CollUtil.isEmpty(demonstrationReportObjects)) {
                log.warn("未查询到体检编号【{}】的报告数据", patientCode);
                return;
            }

            // 将报告数据保存到JSON文件
            String directoryPath = "/usr/local/helian/hzz/";
            File directory = new File(directoryPath);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            for (DemonstrationReportObject reportObject : demonstrationReportObjects) {
                try {
                    // 直接将DemonstrationReportObject保存为JSON
                    String jsonString = JSON.toJSONString(reportObject);
                    String fileName = reportObject.getPatientCode() + ".json";
                    Path filePath = Paths.get(directoryPath, fileName);

                    // 如果文件已存在，先删除
                    if (Files.exists(filePath)) {
                        Files.delete(filePath);
                    }

                    // 写入JSON文件
                    try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                        writer.write(jsonString);
                        log.info("体检编号【{}】报告数据已保存到文件：{}", reportObject.getPatientCode(), filePath);
                    }
                } catch (Exception e) {
                    log.error("保存体检编号【{}】报告数据失败", reportObject.getPatientCode(), e);
                }
            }

            log.info("体检编号【{}】同步完成，共处理{}份报告", patientCode, demonstrationReportObjects.size());
        } catch (Exception e) {
            log.error("同步体检编号【{}】报告失败", patientCode, e);
        }
    }

    @Override
    public void importReportByFile(MultipartFile file) {
        log.info("开始从本地文件夹读取JSON文件并导入报告");

        // 指定JSON文件所在目录
        String directoryPath = "D:\\\\myfiles\\\\reports";
        Path path = Paths.get(directoryPath);

        // 检查目录是否存在
        if (!Files.exists(path) || !Files.isDirectory(path)) {
            log.error("目录不存在或不是目录：{}", directoryPath);
            return;
        }

        // 获取目录下所有.json文件
        List<Path> jsonFiles;
        try {
            jsonFiles = Files.list(path)
                    .filter(f -> f.toString().endsWith(".json"))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("读取目录失败：{}", directoryPath, e);
            return;
        }

        if (CollUtil.isEmpty(jsonFiles)) {
            log.warn("目录【{}】下没有找到JSON文件", directoryPath);
            return;
        }

        log.info("在目录【{}】下找到{}个JSON文件", directoryPath, jsonFiles.size());

        int successCount = 0;
        int failCount = 0;

        // 遍历所有JSON文件
        for (Path jsonFile : jsonFiles) {
            String fileName = jsonFile.getFileName().toString();
            try {
                // 读取JSON文件内容
                String content = new String(Files.readAllBytes(jsonFile), StandardCharsets.UTF_8);

                // 验证JSON内容是否为空
                if (StringUtil.isNullOrEmpty(content)) {
                    log.warn("JSON文件【{}】内容为空", fileName);
                    failCount++;
                    continue;
                }

                // 解析JSON为DemonstrationReportObject对象
                DemonstrationReportObject demonstrationReportObject = JSON.parseObject(content, DemonstrationReportObject.class);

                // 验证解析后的对象
                if (demonstrationReportObject == null) {
                    log.warn("JSON文件【{}】解析失败", fileName);
                    failCount++;
                    continue;
                }

                // 调用河南现有的导入方法（通过syncExamData）
                List<DemonstrationReportObject> reportList = new ArrayList<>();
                reportList.add(demonstrationReportObject);
                examDataService.syncExamData(null, reportList);

                log.info("JSON文件【{}】导入成功，体检编号：{}", fileName, demonstrationReportObject.getPatientCode());
                successCount++;
            } catch (Exception e) {
                log.error("JSON文件【{}】导入失败", fileName, e);
                failCount++;
            }
        }

        log.info("报告导入完成，成功：{}份，失败：{}份，总计：{}份", successCount, failCount, jsonFiles.size());
    }
}
