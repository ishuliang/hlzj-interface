package com.hjk.init.hems.hemsinterface.mapper.wj.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaConclusionViewDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaExamDetailDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaPatientCodeDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.TianfangdaPatientStatusViewDTO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 天方达视图查询Mapper
 * 数据源：SQL Server (tj_xlms)
 *
 * @author zlp
 * @since 2026/8/17
 */
@Repository("tianfangdaViewMapper")
public interface TianfangdaViewMapper {

    /**
     * 根据时间段查询体检号列表
     * 视图：futian_user.TJ_TDJB
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 体检号列表
     */
    List<TianfangdaPatientCodeDTO> queryPatientCodesByTime(@Param("startTime") String startTime,
                                                           @Param("endTime") String endTime);

    /**
     * 根据体检号列表查询分科明细数据
     * 视图：futian_user.V_HL_AI_DJLSH_MXJG
     *
     * @param patientCodes 体检号列表
     * @return 分科明细数据（含质控状态 qcStatus，供调用方在代码中过滤）
     */
    List<TianfangdaExamDetailDTO> queryExamDetailByPatientCodes(@Param("patientCodes") List<String> patientCodes);

    /**
     * 根据单个体检号查询状态信息（取第一条）
     * 视图：futian_user.V_HL_AI_DJLSH_MXJG
     *
     * @param patientCode 体检号
     * @return 体检人状态信息
     */
    TianfangdaPatientStatusViewDTO queryPatientStatusByPatientCode(@Param("patientCode") String patientCode);

    /**
     * 质控待办第一步：按【分科开始时间】查询近N天的体检号
     * 视图：futian_user.v_hl_ai_djlsh
     *
     * @param startTime 分科开始时间起（yyyy-MM-dd HH:mm:ss）
     * @param endTime   分科开始时间止（yyyy-MM-dd HH:mm:ss）
     * @return 体检号列表（已去重）
     */
    List<String> queryQcPatientCodesByTime(@Param("startTime") String startTime,
                                           @Param("endTime") String endTime);

    /**
     * 查询结论字典数据（按【更新时间】过滤，起止时间传空即全量）
     * 视图：futian_user.V_HL_AI_ZDJY
     *
     * @param startTime 更新时间起（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @param endTime   更新时间止（yyyy-MM-dd HH:mm:ss），为空不过滤
     * @return 结论字典数据（含结论编码、结论名称、结论建议、结论解释等）
     */
    List<TianfangdaConclusionViewDTO> queryConclusionListByUpdateTime(@Param("startTime") String startTime,
                                                                     @Param("endTime") String endTime);

}
