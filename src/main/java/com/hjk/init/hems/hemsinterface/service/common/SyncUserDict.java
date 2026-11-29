package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.AbstractSyncUserDict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-01-07 09:30
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Component("commonSyncUserDict")
public class SyncUserDict extends AbstractSyncUserDict {

    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private SyncExamDataMapper syncExamDataMapper;

    /** 系统默认管理员登录名：主检库初始化自带，thirdIdUser 为空 */
    private static final String ADMIN_LOGIN_NAME = "admin";

    // 操作人信息
    Integer operateId = -2;
    String operateName = "智能主检";

    @Override
    public void execute() {

        List<DictUser> insertList = new ArrayList<>();
        List<DictUser> updateList = new ArrayList<>();

        List<UserDictVO> userDictVOList = syncExamDataMapper.queryUserDictList();

        for (UserDictVO item : userDictVOList) {
            //通过三方唯一编码查看主检系统中有没有该人员信息
            DictUser result = dictUserMapper.queryDictUserByThirdIdUser(item.getUserCode());
            Date currentDate = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String formattedDate = dateFormat.format(currentDate);
            if (result == null && bindDefaultAdmin(item)) {
                // 默认 admin 已回填 thirdIdUser，不再新增，避免出现两条 admin
                continue;
            }
            if (result == null) {//新增
                DictUser dictUser = new DictUser();
                dictUser.setUsername(item.getUserName());
                dictUser.setLoginName(item.getLoginName());
                dictUser.setThirdIdUser(item.getUserCode());
                dictUser.setIsState("1".equals(item.getState()) ? "1" : "0");
                dictUser.setPositionType(item.getPositionType());
                dictUser.setOperatetime(formattedDate);
                dictUser.setIdOperate(operateId);
                dictUser.setOperatename(operateName);
                dictUser.setLoginPassword("96e79218965eb72c92a549dd5a330112");
                dictUser.setHospitalInitialized(1);
                dictUserMapper.insertSelective(dictUser);
                insertList.add(dictUser);
            } else {//更新
                result.setUsername(item.getUserName());
                result.setIsState("1".equals(item.getState()) ? "1" : "0");
                result.setPositionType(item.getPositionType());
                dictUserMapper.updateByPrimaryKey(result);
                updateList.add(result);
            }
        }
        log.info("新增人员字典：{}", insertList.size());
        log.info("更新人员字典：{}", updateList.size());
    }

    /**
     * 源库 admin 与主检库默认 admin 的关联：默认 admin 的 thirdIdUser 为空，按 thirdIdUser 匹配不到，
     * 会被当成新用户再插入一条 admin。这里仅对登录名为 admin 的用户，按登录名找到未绑定的本地 admin，
     * 只回填 thirdIdUser，不改姓名、密码、角色、状态等其他字段。
     *
     * @return true 表示已绑定到本地 admin（调用方应跳过新增）；false 表示不是 admin 或本地没有可绑定的 admin
     */
    private boolean bindDefaultAdmin(UserDictVO item) {
        if (item.getLoginName() == null || !ADMIN_LOGIN_NAME.equalsIgnoreCase(item.getLoginName().trim())) {
            return false;
        }
        List<DictUser> unboundAdmins = dictUserMapper.queryUnboundDictUserByLoginName(item.getLoginName().trim());
        if (unboundAdmins == null || unboundAdmins.isEmpty()) {
            return false;
        }
        // 取主键最小的一条（即初始化自带的默认 admin）
        DictUser localAdmin = unboundAdmins.get(0);
        DictUser patch = new DictUser();
        patch.setIdUser(localAdmin.getIdUser());
        patch.setThirdIdUser(item.getUserCode());
        dictUserMapper.updateByPrimaryKeySelective(patch);
        log.info("默认 admin 已绑定第三方用户编码，idUser：{}，thirdIdUser：{}", localAdmin.getIdUser(), item.getUserCode());
        return true;
    }
}
