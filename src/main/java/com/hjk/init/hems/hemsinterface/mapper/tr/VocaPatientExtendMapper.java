package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExtend;
import tk.mybatis.mapper.common.Mapper;
import org.apache.ibatis.annotations.Update;

/**
 * (Vocapatientextend)表数据库访问层
 *
 * @author jxh
 * @since 2021-04-20 10:17:57
 */
public interface VocaPatientExtendMapper extends Mapper<VocaPatientExtend> {

    /** 体检类型编码和名称成对更新，允许有效源记录清空类型。 */
    @Update("UPDATE VocaPatientExtend SET PhysicalTypes = #{physicalTypes,jdbcType=VARCHAR}, "
            + "PhysicalTypeName = #{physicalTypeName,jdbcType=VARCHAR} WHERE ID_Patient = #{idPatient}")
    int updatePatientPhysicalInfo(VocaPatientExtend patientExtend);



}

