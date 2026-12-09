package com.hjk.init.hems.hemsinterface.mapper.tr.shijitan;

import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface KpDictUserMapper extends Mapper<KpDictUser> {
    @Select("select * from DictUser where thirdIdUser = #{userCode} limit 1")
    KpDictUser findByThirdIdUser(@Param("userCode") String userCode);

    @Select("select * from DictUser where LoginName = #{loginName} limit 1")
    KpDictUser findByLoginName(@Param("loginName") String loginName);

    List<KpDictUser> selectSyncCandidates(@Param("userCodes") List<String> userCodes);

    List<KpDictUser> findByFilters(@Param("userCode") String userCode,
                                   @Param("userName") String userName);

    int batchInsert(@Param("users") List<KpDictUser> users);

    int batchUpdate(@Param("users") List<KpDictUser> users);
}
