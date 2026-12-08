package com.hjk.init.hems.hemsinterface.mapper.wj.tianrui;

import com.hjk.init.hems.hemsinterface.domain.dto.*;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.domain.wj.VwConclusion;
import com.hjk.init.hems.hemsinterface.domain.wj.VwDepartInfo;
import com.hjk.init.hems.hemsinterface.domain.wj.VwEsiHmhisZjtjz0;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;
import java.util.Map;

@Repository("tianruiViewExamDataMapper")
public interface ViewExamDataMapper extends Mapper<VwEsiHmhisZjtjz0> {


    /**
     * 根据登记时间查询体检人员数量
     */
    int selectByFinalExamTimeCount(@Param("finalExamTime") String finalExamTime);

    /**
     * 根据登记时间查询体检人员数据
     * @param latestFinalExamTime
     * @param limit
     * @return
     */
    List<DemonstrationReportObject> selectByFinalExamTime(@Param("latestFinalExamTime") String latestFinalExamTime, @Param("patientCode") String patientCode);


    /**
     * 根据体检人员编号查询科室信息
     * @param patientCodes
     * @return
     */
    List<DemonstrationHospitalDepartment> selectDepartListByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据体检人员编号查询收费项目
     * @param patientCodes
     * @return
     */
    List<DemonstrationFeeItem> selectFeeItemByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据体检人员编号查询检查项目
     * @param patientCodes
     * @return
     */
    List<DemonstrationExaminationItem> selectExamItemByPatientCodes(@Param("patientCodes") List<String> patientCodes);


    /**
     * 根据体检人员编号查询需要校验的检查项目
     * @param patientCode
     * @return
     */
    List<ExamCheckData> selectCheckExamItemByPatientCode(@Param("patientCode") String patientCode);

    /**
     * 根据体检人员编号查询结论与建议
     * @param patientCodes
     * @return
     */
    List<ConclusionAndSuggest> selectConclusionAndSuggestByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据体检人员编号查询健康指导
     * @param patientCodes
     * @return
     */
    List<HealthGuidance> selectHealthGuidanceByPatientCodes(@Param("patientCodes") List<String> patientCodes);



    void callPushReport(@Param("param") Map<String,Object> param);

    /**
     * 查询第三方体检人员编号
     * @param patientIds
     * @return
     */
    @MapKey("idPatient")
    List<Map<String, String>> selectThirdNumber(@Param("patientIds") List<Integer> patientIds);

    /**
     * 查询所有科室
     */
    List<VwDepartInfo> selectAllTianRuiDeparts();

    /**
     * 查询所有结论（天瑞系统下拉的结论）
     * @return
     */
    List<VwConclusion> selectAllTianRuiConclusions();

    /**
     * 根据结论名称查询结论
     * @param notSuitConclusionNames
     * @return
     */
    List<VwConclusion> selectTianRuiConclusionsByName(@Param("notSuitConclusionNames") List<String> notSuitConclusionNames);

    /**
     * 求范围时间内已分科完成，但未录入的体检人员编号
     * @param startDate 开始时间
     * @param endDate 结束时间
     * @return
     */
    List<String>  selectNotImportPatientCodes(@Param("startDate") String startDate,@Param("endDate") String endDate);

    /**
     * 根据体检编号查询体检人信息
     * @param patientCodes
     * @return
     */
    List<DemonstrationReportObject> selectPatientsByCodes(@Param("patientCodes") List<String> patientCodes);

    TrReportInfoDTO selectExamDataByPatientCode(String patientCode);

    /**
     * 查询科室图片
     * @param patientCodes
     * @return
     */
    List<DemonstrationDepartPic> selectDepartPics(@Param("patientCodes") List<String> patientCodes);


    /**
     * 查询体检人员的报告状态
     * @param patientCode
     * @return
     */
    ReportStatusInfoVO selectReportStatus(@Param("patientCode") String patientCode);

    /**
     * 查询人员类型字典
     * @return
     */
    List<ThirdUserType> selectDictUserType();

    /**
     * 查询结论建议字典1
     */
    List<VwConclusion> queryConclusionDict1();

    /**
     * 查询结论建议字典2
     */
    List<VwConclusion> queryConclusionDict2();

    List<VwConclusion> queryAllDictConclusion();

    List<VwConclusion> queryAllDictConclusionPlus();

    List<DemonstrationReportObject> queryVisitRegistrationNumber(@Param("patientCodes") List<String> patientCodes);

    List<DemonstrationReportObject> queryVisitRegistrationNumber2(@Param("patientCodes") List<String> patientCodes);

    List<DemonstrationFeeItem> queryRejectFlag();

    List<DemonstrationReportObject> queryHospitalCode(@Param("patientCodes") List<String> patientCodes);

    List<DemonstrationReportObject> queryHospitalCode2(@Param("patientCodes") List<String> patientCodes);

    List<DemonstrationReportObject> selectCalendarPatientsByCodes(@Param("patientCodes") List<String> patientCodes);

    List<DemonstrationFeeItem> selectFeeItemInfo();
}
