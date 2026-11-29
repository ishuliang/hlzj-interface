package com.hjk.init.hems.hemsinterface.mapper.wj;

import com.hjk.init.hems.hemsinterface.domain.wj.WjQuestionnaireRow;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * WJ侧问卷数据查询
 * @author zlp
 * @since 2026/7/2
 */
public interface WjQuestionnaireMapper {

    /** 仅用于主检展示：先选择最新原始答卷，再读取该份答卷的答案，不改变同步范围。 */
    @Select("SELECT vpssm.id_patientSSM AS idPatientSSM, vpssm.id_pro AS idPro, " +
            "vpssm.first_title AS firstTitle, vpssm.Create_time AS createTime, " +
            "vpssmd.id_sub AS idSub, vpssmd.sub_name AS subName, " +
            "vpssmd.is_selected AS isSelected, vpssmd.id_choice AS idChoice, " +
            "vpssmd.choice_name AS choiceName, subject.ans_type AS ansType, " +
            "COALESCE(subject.displayOrder, subject.ShowOrder, vpssmd.id_sub) AS displayOrder " +
            "FROM (SELECT TOP 1 vpssm.id_patientSSM FROM VocaPatient vp " +
            "INNER JOIN VocapatientSSM vpssm ON vp.ID_Patient = vpssm.id_patient " +
            "WHERE vp.PatientCode = #{patientCode} " +
            "AND EXISTS (SELECT 1 FROM VocapatientSSMdetail detail " +
            "WHERE detail.id_patientSSM = vpssm.id_patientSSM) " +
            "ORDER BY CASE WHEN ISDATE(vpssm.Create_time) = 1 " +
            "THEN CONVERT(datetime, vpssm.Create_time) ELSE NULL END DESC, " +
            "vpssm.id_patientSSM DESC) latest " +
            "INNER JOIN VocapatientSSM vpssm ON vpssm.id_patientSSM = latest.id_patientSSM " +
            "INNER JOIN VocapatientSSMdetail vpssmd ON vpssm.id_patientSSM = vpssmd.id_patientSSM " +
            "LEFT JOIN SSM_Pro_subject subject ON subject.id_sub = vpssmd.id_sub " +
            "AND subject.ID_PRO = vpssm.id_pro " +
            "WHERE subject.ans_type = 0 OR vpssmd.is_selected = 1 " +
            "ORDER BY COALESCE(subject.displayOrder, subject.ShowOrder, vpssmd.id_sub), " +
            "vpssmd.id_sub, vpssmd.id_patientssmdetail")
    @Options(timeout = 10)
    List<WjQuestionnaireRow> queryLatestQuestionnaireData(@Param("patientCode") String patientCode);

    /**
     * 查询体检人的问卷数据
     *
     * @param patientCode 体检编号
     */
    @Select("SELECT vpssm.id_patientSSM AS idPatientSSM, " +
            "       vpssm.id_pro AS idPro, " +
            "       vpssm.first_title AS firstTitle, " +
            "       vpssmd.id_sub AS idSub, " +
            "       vpssmd.sub_name AS subName, " +
            "       vpssmd.is_selected AS isSelected, " +
            "       vpssmd.id_choice AS idChoice, " +
            "       vpssmd.choice_name AS choiceName " +
            "FROM VocaPatient vp " +
            "INNER JOIN VocapatientSSM vpssm ON vp.ID_Patient = vpssm.id_patient " +
            "INNER JOIN VocapatientSSMdetail vpssmd ON vpssm.id_patientSSM = vpssmd.id_patientSSM " +
            "WHERE vp.PatientCode = #{patientCode}")
    List<WjQuestionnaireRow> queryQuestionnaireData(@Param("patientCode") String patientCode);

    /**
     * 查询体检人的问卷数据（OceanBase / MySQL 兼容模式）
     *
     * @param patientCode 体检编号
     */
    @Select("SELECT vpssm.idPatientSSM AS idPatientSSM, " +
            "       vpssm.idPro AS idPro, " +
            "       vpssm.firstTitle AS firstTitle, " +
            "       vpssmd.idSub AS idSub, " +
            "       vpssmd.subName AS subName, " +
            "       vpssmd.isSelected AS isSelected, " +
            "       vpssmd.idChoice AS idChoice, " +
            "       vpssmd.choiceName AS choiceName " +
            "FROM VocaPatient vp " +
            "INNER JOIN VocapatientSSM vpssm ON vp.idPatient = vpssm.idPatient " +
            "INNER JOIN VocapatientSSMdetail vpssmd ON vpssm.idPatientSSM = vpssmd.idPatientSSM " +
            "WHERE vp.patientCode = #{patientCode}")
    List<WjQuestionnaireRow> queryQuestionnaireDataOceanBase(@Param("patientCode") String patientCode);
}
