package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import tk.mybatis.mapper.common.Mapper;

import javax.validation.constraints.NotBlank;
import java.util.List;

public interface VocapatientMapper extends Mapper<VocaPatient> {

    @Select("SELECT top ${limit} ID_Patient from VocaPatient where IS_State = 6 and canPushReport = 2 and isCalendarData != 1 order by RegisterTime; ")
    List<Integer> selectCanPushList(int limit);

    @Update("update VocaPatient set canPushReport = #{pushState} where ID_Patient = #{idPatient};")
    int updatePushState(@Param("idPatient") Integer idPatient, @Param("pushState") Integer pushState);

    @Update("update VocaPatient set canPushReport = 1,startFinalExamTime = null where patientCode = #{patientCode} ")
    int resetPushStateByPatientCode(@Param("patientCode") String patientCode);

    @Update("update VocaPatient set SummaryReview = #{summaryReview} where ID_Patient = #{idPatient}")
    int updateSummaryReview(@Param("idPatient") Integer idPatient, @Param("summaryReview") String summaryReview);

    int insertWithId(VocaPatient vocaPatient);

    /** 仅更新体软基础展示信息，允许源字段置空，不触碰报告状态和任务关联。 */
    @Update("UPDATE VocaPatient SET RegisterName = #{registerName,jdbcType=VARCHAR}, "
            + "ID_Register = #{idRegister,jdbcType=INTEGER}, TaskName = #{taskName,jdbcType=VARCHAR} "
            + "WHERE ID_Patient = #{idPatient}")
    int updatePatientDisplayInfo(VocaPatient patient);

    @Select("select isnull(count(ID_Patient),0) from VocaPatient where left(FinalExamTime,10) = #{finalExamTime}")
    int selectCalCountByFinalExamTime(String finalExamTime);

    @Select("SELECT min(FinalExamTime) FROM VocaPatient WHERE isCalendarData = 1")
    String selectOldestFinalExamTime();

    @Select("SELECT ID_Patient as idPatient, PatientCode as patientCode, IS_State as isState, FinalExamTime as finalExamTime,isCalendarData FROM VocaPatient WHERE OperateTime >= #{beforeDate} AND OperateTime < #{toDayDate}")
    List<VocaPatient> selectByDays(@Param("beforeDate") String beforeDate,@Param("toDayDate") String toDayDate);

    @Select("select top ${limit} PatientCode from VocaPatient where IS_State < '6'  ORDER BY CreateTime desc")
    List<String> selectLatestPatientCode(int limit);

    /**
     * 更新分配信息
     * @param patientCode
     * @param idFinalExam
     * @param finalExamName
     * @return
     */
    int updateAssignInfoByPatientCode(@Param("patientCode") String patientCode,@Param("idFinalExam") Integer idFinalExam,@Param("finalExamName") String finalExamName,@Param("finalExamTime") String finalExamTime);


    /**
     * 根据体检号更新优先级
     * @param patientCode
     * @param generatePriority
     * @return
     */
    int updateGeneratePriorityByPatientCode(@Param("patientCode") String patientCode,@Param("generatePriority") Integer generatePriority);

    List<VocaPatient> listByVisitRegistrationNumberIsNull();

    List<VocaPatient> listByHospitalCodeIsNull();

    List<VocaPatient> listByPhysicalTypeNameIsNull();

    List<VocaPatient> listPatientCodesForOrgGroupCheckFinishTimeCompensation();

    int updateOrgGroupCheckFinishTimeByPatientCode(ReportViewExamData reportViewExamData);

    /**
     * 更新报告状态
     * @param patientCode 体检人编号
     * @param isState 报告状态
     */
    @Update("update VocaPatient set IS_State = #{isState} where PatientCode = #{patientCode};")
    Integer updateReportStatusByPatientCode(@Param("patientCode") String patientCode,@Param("isState") String isState);
}
