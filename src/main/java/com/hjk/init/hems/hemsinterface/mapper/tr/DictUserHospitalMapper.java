package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUserHospital;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface DictUserHospitalMapper extends Mapper<DictUserHospital> {

    @Delete("delete from DictUserHospital where ID_User = #{idUser}")
    int deleteByUserId(@Param("idUser") Integer idUser);

    @Select("select HospitalCode from DictUserHospital where ID_User = #{idUser}")
    List<String> selectHospitalCodesByUserId(@Param("idUser") Integer idUser);
}
