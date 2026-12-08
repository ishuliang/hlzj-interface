package com.hjk.init.hems.hemsinterface.controller.weining;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import jcifs.CIFSContext;
import jcifs.context.SingletonContext;
import jcifs.smb.NtlmPasswordAuthenticator;
import jcifs.smb.SmbFile;
import jcifs.smb.SmbFileInputStream;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.weining.*;
import com.hjk.init.hems.hemsinterface.task.weining.SyncDataTask;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Slf4j
@RestController("weiningTestController")
@RequestMapping("/weining/test")
@ConditionalOnProperty(name = "hospital.name",havingValue = "weining")
public class TestController {

    @Resource(name = "weiningExamDataService")
    private ExamDataService examDataService;

    @Resource(name = "weiningDictDataService")
    private DictDataService dictDataService;

    @Resource(name = "weiningTestService")
    private TestService testService;

    @Resource(name = "weiningQuestionnaireDictService")
    private QuestionnaireDictService questionnaireDictService;
    @Resource(name = "weiningDangerValueService")
    private DangerValueService dangerValueService;

    @Resource
    private VocapatientMapper vocapatientMapper;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;
    @Autowired(required = false)
    private SyncDataTask syncDataTask;
    @Resource(name = "weiningReportDataService")
    private ReportDataService reportDataService;

    @ApiOperation(value = "读取报告信息测试")
    @GetMapping(value = "/reportData")
    public ApiResponse reportData(@RequestParam String patientCode) {
        return testService.reportData(patientCode);
    }

    /**
     * 测试体检编号查询
     * @param queryPatientCodeRequest
     * @return
     */
    @PostMapping("/queryReportNo")
    public List<PatientCodeResponse> queryReportNo(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        return examDataService.queryReportNo(queryPatientCodeRequest);
    }

    /**
     * 测试体检拉取
     */
/*    @PostMapping("/pullReportNo")
    public void pushReportNo(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        patientExamResultDataEntry.pullReportByCondition(queryPatientCodeRequest);
    }*/

    /**
     * 测试数据录入接口
     */
    @PostMapping("/dataEntry")
    public void dataEntryWitParam(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
            examDataService.importPatientExamData(patientInfoRequest);
        }

    }

    /**
     * 用本地/上传的卫宁报告 JSON 走现有 importPatientExamData（含 PACS/B超 mergePacs 逻辑）。
     * 支持格式：
     * 1) {code,message,rsp:{rows:[PatientInfoRequest...]}} （体软拉取原样）
     * 2) [PatientInfoRequest...]
     * 3) 单个 PatientInfoRequest 对象
     */
    @ApiOperation(value = "本地JSON导入体检数据（复现卫宁入库/B超合并）")
    @PostMapping("/importReportJson")
    public ApiResponse importReportJson(@RequestPart("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return ApiResponse.fail("文件为空");
            }
            String json = new String(file.getBytes(), StandardCharsets.UTF_8);
            return doImportReportJson(json);
        } catch (Exception e) {
            log.error("本地JSON导入失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }



    private ApiResponse doImportReportJson(String json) {
        List<PatientInfoRequest> rows = parsePatientInfoRequests(json);
        if (CollUtil.isEmpty(rows)) {
            return ApiResponse.fail("未解析到体检人数据（请确认是 rsp.rows / 数组 / 单对象）");
        }

        List<String> success = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (PatientInfoRequest patientInfoRequest : rows) {
            fillPatientCodeIfBlank(patientInfoRequest);
            String patientCode = patientInfoRequest.getPatientCode();
            try {
                long start = System.currentTimeMillis();
                examDataService.importPatientExamData(patientInfoRequest);
                long costSec = (System.currentTimeMillis() - start) / 1000;
                log.info("本地JSON导入成功，体检号={}，耗时={}秒", patientCode, costSec);
                success.add(patientCode);
            } catch (Exception e) {
                log.error("本地JSON导入失败，体检号={}", patientCode, e);
                failed.add(patientCode + ": " + e.getMessage());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("total", rows.size());
        result.put("successCount", success.size());
        result.put("failedCount", failed.size());
        result.put("success", success);
        result.put("failed", failed);
        if (CollUtil.isNotEmpty(failed)) {
            return ApiResponse.ok("部分失败", result);
        }
        return ApiResponse.ok("成功", result);
    }

    private List<PatientInfoRequest> parsePatientInfoRequests(String json) {
        if (StrUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        Object parsed = JSONUtil.parse(json);
        JSONArray rowsArray = null;
        if (parsed instanceof JSONObject) {
            JSONObject root = (JSONObject) parsed;
            JSONObject rsp = root.getJSONObject("rsp");
            if (rsp != null && rsp.get("rows") != null) {
                rowsArray = rsp.getJSONArray("rows");
            } else if (root.get("rows") != null) {
                rowsArray = root.getJSONArray("rows");
            } else if (StrUtil.isNotBlank(root.getStr("patientCode"))
                    || StrUtil.isNotBlank(root.getStr("patientId"))
                    || StrUtil.isNotBlank(root.getStr("uniquePatientNumber"))) {
                return CollUtil.newArrayList(root.toBean(PatientInfoRequest.class));
            }
        } else if (parsed instanceof JSONArray) {
            rowsArray = (JSONArray) parsed;
        }
        if (rowsArray == null || rowsArray.isEmpty()) {
            return new ArrayList<>();
        }
        return JSONUtil.toList(rowsArray, PatientInfoRequest.class);
    }

    private void fillPatientCodeIfBlank(PatientInfoRequest patientInfoRequest) {
        if (patientInfoRequest == null || StrUtil.isNotBlank(patientInfoRequest.getPatientCode())) {
            return;
        }
        if (StrUtil.isNotBlank(patientInfoRequest.getPatientId())) {
            patientInfoRequest.setPatientCode(patientInfoRequest.getPatientId());
            return;
        }
        if (StrUtil.isNotBlank(patientInfoRequest.getUniquePatientNumber())) {
            patientInfoRequest.setPatientCode(patientInfoRequest.getUniquePatientNumber());
        }
    }

    /**
     * 测试三方返回数据的条数
     */
    @PostMapping("/dataEntryNum")
    public ApiResponse dataEntryWithParamNum(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        log.info("{}", patientInfoDataResponse);
        log.info("条数：" + patientInfoDataResponse.getRows().size());
        return ApiResponse.ok("成功", patientInfoDataResponse);
    }

    @PostMapping("/pullReportTask")
    public void pullReportTask(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
            log.info("查询结果为空");
            return;
        }
        // 保存检查结果
        for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
            try {
                examDataService.importPatientExamData(patientInfoRequest);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }


    @ApiOperation(value = "推送报告")
    @PostMapping("/pushReport")
    public ApiResponse pushReport(@RequestBody ReportPushDTO dto) {
       return reportDataService.pushInitialReport(dto);
    }

    @ApiOperation(value = "读取体软用户")
    @GetMapping("/syncUserDict")
    public void syncUserDict() {
        dictDataService.syncUserDict();
    }

    @ApiOperation(value = "同步院区字典")
    @GetMapping(value = "/syncHospitalCodeDict")
    public void syncHospitalCodeDict() {
        dictDataService.syncHospitalCodeDict();
    }

    @ApiOperation(value = "读取结论字典")
    @GetMapping(value = "/conclusionDict")
    public void conclusionDict() {
        dictDataService.syncConclusionDict();
    }

    @ApiOperation(value = "读取问卷")
    @GetMapping(value = "/questionnaireDictSync")
    public void questionnaireDictSync () {
        questionnaireDictService.questionnaireDictSync();
    }

    @ApiOperation(value = "读取危机值")
    @PostMapping("/getDangerValue")
    public ApiResponse getDangerValueByPatientId(@RequestBody DangerValueRequestVO requestVO) {
        ApiResponse responseVO = dangerValueService.getDangerValueByPatientId(requestVO);
        return responseVO;
    }



    @ApiOperation(value = "读取患者结论")
    @GetMapping("/patientStatus")
    public ApiResponse patientStatus(@RequestParam String patientCode) {
        return examDataService.queryReportConclusionsData(patientCode);
    }

    @ApiOperation(value = "读取主检结论")
    @GetMapping("/patientConclusions")
    public ApiResponse patientConclusions(@RequestParam String patientCode) {
        return examDataService.patientConclusions(patientCode);
    }

    @ApiOperation(value = "推送主检结论参数")
    @GetMapping("/pullConclusionsParam")
    public ApiResponse pullConclusionsParam(@RequestParam String patientCode) {
        return examDataService.pullConclusionsParam(patientCode);
    }

    @ApiOperation(value = "历年数据抽取")
    @GetMapping(value = "/pullHistoryReport")
    public ApiResponse pullHistoryReport() {
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.pullHistoryReport());
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "数据抽取--历年")
    @GetMapping(value = "/syncCalendarPatientData")
    public ApiResponse syncCalendarPatientData(@RequestParam(required = false) Integer status,@RequestParam String startDateStr, @RequestParam Integer days) {
        Date startDate = DateUtil.parse(startDateStr, "yyyy-MM-dd");
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.syncCalendarPatientData(status,true,startDate,days));
        return ApiResponse.ok("成功");
    }
    @GetMapping("/insert/CalendarDataSyncRecord")
    public void insertCalendarDataSyncRecord(@RequestParam String start, @RequestParam String end) {
        examDataService.insertCalendarDataSyncRecord(start, end);
    }

    @ApiOperation(value = "数据抽取--非历年")
    @PostMapping(value = "/syncPatientByCodes")
    public ApiResponse syncPatientByCodes(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        threadPoolTaskExecutor.submit(()->examDataService.syncPatientByCodes(queryPatientCodeRequest.getState(),queryPatientCodeRequest.getPatientCodes()));
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "数据抽取--非历年")
    @GetMapping(value = "/pullReport")
        public ApiResponse pullReport(@RequestParam Integer status,@RequestParam String startDateStr, @RequestParam Integer days) {
        Date startDate = DateUtil.parse(startDateStr, "yyyy-MM-dd");
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.syncPatientData(status,true,startDate,days));
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "导出指定体检号数据到文件")
    @PostMapping(value = "/exportPatientJson")
    public void exportPatientJson(HttpServletResponse response, @RequestBody List<String> patientCodes) {
        testService.exportPatientJson(response, patientCodes);
    }

    @ApiOperation(value = "导入体检人json数据")
    @PostMapping(value = "/importPatientJson")
    public ApiResponse<String> importPatientJson(@RequestPart MultipartFile file) {
        testService.importPatientJson(file);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "更新科室")
    @GetMapping(value = "/syncDept")
    public ApiResponse syncDept() {
        dictDataService.syncDept();
        return ApiResponse.ok("成功");
    }
    @ApiOperation(value = "更新收费项")
    @GetMapping(value = "/syncFeeItem")
    public ApiResponse syncFeeItem() {
        dictDataService.syncFeeItem();
        return ApiResponse.ok("成功");
    }
    @ApiOperation(value = "更新检查项")
    @GetMapping(value = "/syncExamItem")
    public ApiResponse syncExamItem() {
        dictDataService.syncExamItem();
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "同步打回状态")
    @GetMapping(value = "/syncRejectStatus")
    public ApiResponse syncRejectStatus(@RequestParam Integer days) {
        examDataService.syncRejectStatus(days);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "同步报告状态")
    @GetMapping(value = "/updateVocaPatientStatus")
    public ApiResponse updateVocaPatientStatus(@RequestParam Integer days) {
        examDataService.updateVocaPatientStatus(days);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "日志清理")
    @GetMapping(value = "/deleteOldLogsDatabase")
    public ApiResponse deleteOldLogsDatabase() {
        syncDataTask.deleteOldLogsDatabase();
        return ApiResponse.ok("成功");
    }

    @RequestMapping("/syncReport")
    public void syncReport(@RequestParam("patientCode") String patientCode) {
        examDataService.syncReport(patientCode);
    }

    @RequestMapping("/syncReportList")
    public void syncReport(@RequestBody List<String> patientCodeList) {
        examDataService.syncReportList(patientCodeList);
    }

    @RequestMapping("/exportData")
    public void exportData(@RequestBody ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {
        examDataService.exportData(examinationFormImportBO);
    }

    /**
     * 测试三方共享文件（UNC 路径）访问
     * 示例 path（注意 Java 字符串中反斜杠需要转义，调用时传入实际路径即可）：
     * \\\\isilon.eastrj.com\\TJ_REPORT\\体检图片\\2025\\8\\7\\15290333_DSL_2e4c0f506afb4c6d9f2ff9968d992e0b_1.jpg
     *
     * 调用方式：
     *   GET /weining/test/sharedFile/info?path=\\isilon.eastrj.com\TJ_REPORT\体检图片\2025\8\7\xxx.jpg
     *
     * 注意：
     *   1. 应用所在 Windows 服务器需能访问该 UNC 共享（必要时配置访问凭据）；
     *   2. Linux 部署需先 mount.cifs 挂载共享目录，再传入挂载后的本地路径；
     *   3. 路径中的中文目录依赖系统/JVM 编码，如有乱码请确认 file.encoding=UTF-8。
     */
    @ApiOperation(value = "测试共享文件(UNC)访问-返回文件信息")
    @GetMapping("/sharedFile/info")
    public ApiResponse sharedFileInfo(@RequestParam String path) {
        log.info("[sharedFileInfo] 访问共享文件路径: {}", path);
        Map<String, Object> result = new HashMap<>();
        result.put("path", path);
        try {
            File file = new File(path);
            result.put("exists", file.exists());
            result.put("isFile", file.isFile());
            result.put("canRead", file.canRead());
            if (file.exists() && file.isFile()) {
                result.put("size", file.length());
                result.put("lastModified", new Date(file.lastModified()));
                // 尝试读取前若干字节，验证是否真的可读
                try (InputStream in = Files.newInputStream(Paths.get(path))) {
                    byte[] buf = new byte[16];
                    int n = in.read(buf);
                    result.put("firstBytesRead", n);
                }
            }
            return ApiResponse.ok("成功", result);
        } catch (Exception e) {
            log.error("[sharedFileInfo] 访问共享文件失败, path={}", path, e);
            result.put("error", e.getClass().getSimpleName() + ":" + e.getMessage());
            return ApiResponse.ok("失败", result);
        }
    }

    /**
     * 测试共享文件(UNC)访问-直接将文件内容下载/预览
     * 调用方式：
     *   GET /weining/test/sharedFile/download?path=\\isilon.eastrj.com\TJ_REPORT\体检图片\...\xxx.jpg
     */
    /**
     * 使用 SMB 协议(jcifs)访问共享文件 - 返回文件信息
     * 适用于服务器未挂载/未映射该共享，直接走 SMB 协议读取的场景。
     *
     * smbUrl 形如：smb://isilon.eastrj.com/TJ_REPORT/体检图片/2025/8/7/15290333_DSL_xxx.jpg
     * 即把 UNC 路径 \\host\share\dir\file 转成 smb://host/share/dir/file（反斜杠改正斜杠）。
     *
     * 调用方式：
     *   GET /weining/test/smb/info?smbUrl=smb://isilon.eastrj.com/TJ_REPORT/体检图片/2025/8/7/xxx.jpg
     *        &domain=EASTRJ&username=xxx&password=xxx
     * domain/username/password 三个参数都可选，匿名访问可不传。
     */
    @ApiOperation(value = "测试SMB共享文件访问-返回文件信息")
    @GetMapping("/smb/info")
    public ApiResponse smbFileInfo(@RequestParam String smbUrl,
                                   @RequestParam(required = false) String domain,
                                   @RequestParam(required = false) String username,
                                   @RequestParam(required = false) String password) {
        log.info("[smbFileInfo] 访问SMB路径: {}, domain={}, username={}", smbUrl, domain, username);
        Map<String, Object> result = new HashMap<>();
        result.put("smbUrl", smbUrl);
        try {
            CIFSContext baseContext = SingletonContext.getInstance();
            SmbFile smbFile;
            if (username != null && !username.isEmpty()) {
                CIFSContext authContext = baseContext.withCredentials(
                        new NtlmPasswordAuthenticator(domain, username, password));
                smbFile = new SmbFile(smbUrl, authContext);
            } else {
                smbFile = new SmbFile(smbUrl, baseContext);
            }

            boolean exists = smbFile.exists();
            result.put("exists", exists);
            if (exists) {
                result.put("isFile", smbFile.isFile());
                result.put("canRead", smbFile.canRead());
                result.put("size", smbFile.length());
                result.put("lastModified", new Date(smbFile.lastModified()));
                // 试读前 16 字节验证可读
                try (SmbFileInputStream in = new SmbFileInputStream(smbFile)) {
                    byte[] buf = new byte[16];
                    int n = in.read(buf);
                    result.put("firstBytesRead", n);
                }
            }
            return ApiResponse.ok("成功", result);
        } catch (Exception e) {
            log.error("[smbFileInfo] SMB访问失败, smbUrl={}", smbUrl, e);
            result.put("error", e.getClass().getSimpleName() + ":" + e.getMessage());
            return ApiResponse.ok("失败", result);
        }
    }

    /**
     * 使用 SMB 协议(jcifs)访问共享文件 - 直接下载/预览文件流
     * 调用方式：
     *   GET /weining/test/smb/download?smbUrl=smb://isilon.eastrj.com/TJ_REPORT/体检图片/2025/8/7/xxx.jpg
     *        &domain=&username=&password=
     */
    @ApiOperation(value = "测试SMB共享文件访问-下载文件流")
    @GetMapping("/smb/download")
    public void smbFileDownload(@RequestParam String smbUrl,
                                @RequestParam(required = false) String domain,
                                @RequestParam(required = false) String username,
                                @RequestParam(required = false) String password,
                                HttpServletResponse response) throws IOException {
        log.info("[smbFileDownload] 访问SMB路径: {}, domain={}, username={}", smbUrl, domain, username);
        try {
            CIFSContext baseContext = SingletonContext.getInstance();
            SmbFile smbFile;
            if (username != null && !username.isEmpty()) {
                CIFSContext authContext = baseContext.withCredentials(
                        new NtlmPasswordAuthenticator(domain, username, password));
                smbFile = new SmbFile(smbUrl, authContext);
            } else {
                smbFile = new SmbFile(smbUrl, baseContext);
            }

            if (!smbFile.exists() || !smbFile.isFile()) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("smb file not found: " + smbUrl);
                return;
            }
            String fileName = smbFile.getName();
            String lower = fileName.toLowerCase();
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                response.setContentType("image/jpeg");
            } else if (lower.endsWith(".png")) {
                response.setContentType("image/png");
            } else {
                response.setContentType("application/octet-stream");
                response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            }
            response.setContentLengthLong(smbFile.length());
            try (SmbFileInputStream in = new SmbFileInputStream(smbFile);
                 OutputStream out = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                out.flush();
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            log.error("[smbFileDownload] SMB下载失败, smbUrl={}", smbUrl, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("smb error: " + e.getMessage());
        }
    }

    @ApiOperation(value = "测试共享文件(UNC)访问-下载文件流")
    @GetMapping("/sharedFile/download")
    public void sharedFileDownload(@RequestParam String path, HttpServletResponse response) throws IOException {
        log.info("[sharedFileDownload] 访问共享文件路径: {}", path);
        Path filePath = Paths.get(path);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.getWriter().write("file not found: " + path);
            return;
        }
        String fileName = filePath.getFileName().toString();
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            response.setContentType("image/jpeg");
        } else if (lower.endsWith(".png")) {
            response.setContentType("image/png");
        } else {
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        }
        response.setContentLengthLong(Files.size(filePath));
        try (InputStream in = Files.newInputStream(filePath); OutputStream out = response.getOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            out.flush();
        }
    }


}
