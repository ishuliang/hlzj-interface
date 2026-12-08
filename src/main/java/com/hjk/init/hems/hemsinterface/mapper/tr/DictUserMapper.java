package com.hjk.init.hems.hemsinterface.mapper.tr;


import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

public interface DictUserMapper extends Mapper<DictUser> {

    DictUser queryDictUserByThirdIdUser(String thirdIdUser);

    /**
     * 按登录名查询尚未绑定第三方用户编码（thirdIdUser 为空）的本地用户，按主键升序。
     * 用于同步时把默认 admin 与源库 admin 关联，避免重复新增。
     */
    List<DictUser> queryUnboundDictUserByLoginName(@Param("loginName") String loginName);
}