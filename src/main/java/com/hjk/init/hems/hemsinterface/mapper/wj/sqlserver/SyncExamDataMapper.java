package com.hjk.init.hems.hemsinterface.mapper.wj.sqlserver;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.SyncConclusionDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewConclusionData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemSign;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewPatientPic;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository("sqlserverSyncExamDataMapper")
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
     * 根据体检编号查询体检数据
     * @param patientCodes
     * @return
     */
    List<ReportViewExamData> queryExamResultDataByPatientCodes(List<String> patientCodes);

    /**
     * 根据体检编号批量查询体检人照片，每个体检人最多返回一条
     */
    List<ReportViewPatientPic> queryPatientPicsByPatientCodes(@Param("patientCodes") List<String> patientCodes);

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
}
