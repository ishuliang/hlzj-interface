package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUserHospital;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface KpDictUserHospitalMapper extends Mapper<KpDictUserHospital> {
    @Delete("delete from DictUserHospital where ID_User = #{userId}")
    int deleteByUserId(@Param("userId") Integer userId);

    int deleteByUserIds(@Param("userIds") List<Integer> userIds);

    int insertBatch(@Param("relations") List<KpDictUserHospital> relations);
}
