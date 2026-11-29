package com.hjk.init.hems.hemsinterface.mapper.wj.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.ConclusionSevereLevelSyncDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusion;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictConclusionType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictDiseaseType;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactor;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatus;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorStatusFeeItem;
import com.hjk.init.hems.hemsinterface.domain.tr.OcdDictFactorType;
import com.hjk.init.hems.hemsinterface.domain.tr.SysCodeType;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewConclusionData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElectricalAudiometry;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewFeeItemDict;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewOccupationalPatientData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemSign;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewPatientPic;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository("commonSyncExamDataMapper")
public interface SyncExamDataMapper {

    /**
     * 根据时间段和状态获取可同步报告的体检编号
     * @param queryPatientCodeRequest
     * @return
     */
    List<PatientCodeResponse> queryCanPullPatientCodes(QueryPatientCodeRequest queryPatientCodeRequest);

    /**
     * 根据时间段和状态获取可同步报告的体检编号
     * @param queryPatientCodeRequest
     * @return
     */
    List<PatientCodeResponse> queryPatientCodes(QueryPatientCodeRequest queryPatientCodeRequest);
    /**
     * 直接从体软库字典链路查询主检字典补齐的数据来源。
     * @return
     */
    List<ReportViewExamData> selectDictCompleteSourceFromWjDictData();

    /**
     * 根据体检编号查询体检数据
     * @param patientCodes
     * @param thirdIdColumn 第三方患者ID对应的源表字段名，不同医院可能不同，为空时返回NULL
     * @param isAbnormalColumn VocaPatientExamItem表中异常标记字段名，绵阳中心医院体软没有这个字段，为空时返回NULL
     * @return
     */
    List<ReportViewExamData> queryExamResultDataByPatientCodes(@Param("patientCodes") List<String> patientCodes,
                                                               @Param("thirdIdColumn") String thirdIdColumn,
                                                               @Param("isAbnormalColumn") String isAbnormalColumn);

    /**
     * 根据体检编号批量查询体检人照片，每个体检人最多返回一条
     */
    List<ReportViewPatientPic> queryPatientPicsByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据体检编号查询单位、分组和初检完成时间，用于tr库历史数据补偿
     */
    List<ReportViewExamData> queryPatientOrgGroupCheckFinishTimeByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据体检编号查询体检结论
     * @param patientCodes
     * @return
     */
    List<ReportViewConclusionData> queryExamConclusionDataByPatientCodes(List<String> patientCodes);


    /**
     * 查询体检图片
     * @param patientId
     * @param departId
     * @param examItemId
     * @return
     */
    List<ReportViewExamItemPicture> queryPatientExamItemPicture(Integer patientId, Integer departId, Integer examItemId);

    /**
     * 查询pacs检查结果
     * @param patientId
     * @param examItemId
     * @return
     */
    List<String> queryPatientExamItemSign(Integer patientId, Integer examItemId);

    /**
     * 查询结论字典
     * @return
     */
    List<SyncConclusionDetailDTO> queryConclusionDictList();

    /**
     * 按结论名查询体软结论重症级别；同名结论取体软等级最大值。
     *
     * @return 结论名及体软原始重症级别
     */
    List<ConclusionSevereLevelSyncDTO> queryConclusionSevereLevelList();

    /**
     * 查询用户字典
     * @return
     */
    List<UserDictVO> queryUserDictList();

    /**
     * 批量查询体检影像结果
     * @param allPatientIds
     * @return
     */
    List<ReportViewExamItemSign> queryPatientExamItemSigns(@Param("allPatientIds") Set<Integer> allPatientIds);

    /**
     * 批量查询体检影像图片
     * @param allPatientIds
     * @return
     */
    List<ReportViewExamItemPicture> queryPatientExamItemPictures(@Param("allPatientIds") Set<Integer> allPatientIds);

    /**
     * 批量查询体检图片
     */
    List<ReportViewExamItemPicture> queryPatientExamItemPicturesByPatientCodes(@Param("patientCodes") Set<String> patientCodes);

    /* ==================== 以下为职业健康（F08-I01）基础字典同步的体软源库查询 ==================== */

    /**
     * 查询通用编码字典：体检类型（parent_type_code = physical:types）与岗位状态（position:status）。
     * 不在代码中写死具体枚举值，全部读取体软部署库现有记录。
     */
    List<SysCodeType> queryOccupationalSysCodeTypes(@Param("parentTypeCodes") List<String> parentTypeCodes,
                                                    @Param("selfTypeCodes") List<String> selfTypeCodes);

    /**
     * 查询危害因素类型字典
     */
    List<OcdDictFactorType> queryOcdDictFactorTypeList();

    /**
     * 查询危害因素字典
     */
    List<OcdDictFactor> queryOcdDictFactorList();

    /**
     * 查询危害因素-岗位状态规则
     */
    List<OcdDictFactorStatus> queryOcdDictFactorStatusList();

    /**
     * 查询危害因素-岗位状态规则与收费项关系
     */
    List<OcdDictFactorStatusFeeItem> queryOcdDictFactorStatusFeeItemList();

    /**
     * 查询职业结论类型字典
     */
    List<OcdDictConclusionType> queryOcdDictConclusionTypeList();

    /**
     * 查询职业病分类字典
     */
    List<OcdDictDiseaseType> queryOcdDictDiseaseTypeList();

    /**
     * 查询职业结论目录
     */
    List<OcdDictConclusion> queryOcdDictConclusionList();

    /**
     * 查询体软收费项字典（含科室名称）。用于把 ocd_dict_factor_status_fee_item 中的体软收费项 id
     * 先查出名称、再按名称映射成主检收费项 ID_FeeItem。
     */
    List<ReportViewFeeItemDict> queryFeeItemDictList();

    /* ==================== 以下为职业健康（F08-I02）体检人业务数据同步的体软源库查询 ==================== */

    /**
     * 批量查询人员职业资料（VocaPatient + VocaPatientExtend）。
     * 与普通检查项大 SQL 分开查询，避免一对多连接造成检查项成倍膨胀。
     */
    List<ReportViewOccupationalPatientData> queryOccupationalPatientDataByPatientCodes(@Param("list") List<String> patientCodes);

    /**
     * 批量查询电测听原始点位
     */
    List<ReportViewElectricalAudiometry> queryElectricalAudiometryByPatientCodes(@Param("list") List<String> patientCodes);

    /**
     * 批量查询电测听汇总
     */
    List<ReportViewElecAudioMetryExtend> queryElecAudioMetryExtendByPatientCodes(@Param("list") List<String> patientCodes);
}
