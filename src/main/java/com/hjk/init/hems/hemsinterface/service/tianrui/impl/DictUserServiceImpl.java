package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.wj.VwEsiHmhisZjygbm;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.VwEsiHmhisZjygbmMapper;
import com.hjk.init.hems.hemsinterface.service.tianrui.DictUserService;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.utils.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service("tianruiDictUserServiceImpl")
@Slf4j
public class DictUserServiceImpl implements DictUserService {


    @Resource
    private DictUserMapper dictUserMapper;

    @Resource(name = "tianruiVwEsiHmhisZjygbmMapper")
    private VwEsiHmhisZjygbmMapper vwEsiHmhisZjygbmMapper;

    private static final String prefix = "xy";

    /**
     * 固定角色id 默认医生
     */
    private static final Integer ROLE_ID = 10;

    /**
     * 操作人id 系统
     */
    private static final Integer operateId = -1;

    /**
     * 操作人名称 系统
     */
    private static final String operateName = "系统";

    /**
     * 默认密码 111111
     */
    private static final String defaultPassword = "111111";



    @Override
    public void thirdPartyUserDataSync() {
        log.info("三方用戶数据同步开始");

        // 查詢全部三方用戶数据
        log.info("查詢全部三方用戶数据");
        List<VwEsiHmhisZjygbm> vwEsiHmhisZjygbms = vwEsiHmhisZjygbmMapper.selectAll();

        // 查询全部主检用户数据
        log.info("查询全部主检用户数据");
        List<DictUser> dictUsers = dictUserMapper.selectAll();

        if (null == vwEsiHmhisZjygbms || vwEsiHmhisZjygbms.isEmpty()) {
            log.info("三方用戶数据为空");
            return;
        }

        // 根据三方用戶数据编号分组
        Map<String,DictUser> dictUserIdThirdMap = Collections.emptyMap();
        if (null != dictUsers && !dictUsers.isEmpty()) {
            dictUserIdThirdMap = dictUsers.stream()
                    .filter(dictUser -> !StringUtils.isEmpty(dictUser.getNumber()))
                    .collect(Collectors.toMap(DictUser::getNumber, dictUser -> dictUser));
        }

        // 根据三方用戶名称分组
        Map<String,List<VwEsiHmhisZjygbm>> viewUserNameThirdMap = vwEsiHmhisZjygbms.stream()
                .filter(vwEsiHmhisZjygbm -> !StringUtils.isEmpty(vwEsiHmhisZjygbm.getYgxm00()))
                .collect(Collectors.groupingBy(VwEsiHmhisZjygbm::getYgxm00));

        // 遍历三方用戶数据
        for (VwEsiHmhisZjygbm vwEsiHmhisZjygbm : vwEsiHmhisZjygbms) {

            try {
                saveOrUpdateUser(dictUserIdThirdMap, viewUserNameThirdMap, vwEsiHmhisZjygbm);
            } catch (Exception e) {
                log.error("三方用戶数据:{}同步异常", vwEsiHmhisZjygbm.getYgxm00(), e);
            }

        }

        log.info("三方用戶数据同步结束");

    }


    /**
     * 新增用户
     * @param dictUserIdThirdMap
     * @param viewUserNameThirdMap
     * @param vwEsiHmhisZjygbm
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    protected int saveOrUpdateUser(Map<String, DictUser> dictUserIdThirdMap, Map<String, List<VwEsiHmhisZjygbm>> viewUserNameThirdMap, VwEsiHmhisZjygbm vwEsiHmhisZjygbm) {

        int result = 0;

        DictUser dictUser = dictUserIdThirdMap.get(vwEsiHmhisZjygbm.getYgbh00());
        if (null == dictUser) {
            log.info("三方用戶数据:{}开始新增", vwEsiHmhisZjygbm.getYgxm00());
            dictUser = new DictUser();
            dictUser.setUsername(vwEsiHmhisZjygbm.getYgxm00());


            String loginName = vwEsiHmhisZjygbm.getYgxm00();
            List<VwEsiHmhisZjygbm> vwEsiHmhisZjygbmsList = viewUserNameThirdMap.get(vwEsiHmhisZjygbm.getYgxm00());
            if (null != vwEsiHmhisZjygbmsList && vwEsiHmhisZjygbmsList.size() > 1) {
                List<String> sameNameBhList = vwEsiHmhisZjygbmsList.stream().map(VwEsiHmhisZjygbm::getYgbh00).collect(Collectors.toList());
                dictUser.setLoginName(loginName+sameNameBhList.indexOf(vwEsiHmhisZjygbm.getYgbh00()));
            } else {
                dictUser.setLoginName(loginName);
            }


            dictUser.setIdRole(ROLE_ID);

            dictUser.setNumber(vwEsiHmhisZjygbm.getYgbh00());
            dictUser.setIdOperate(operateId);
            dictUser.setIsState(vwEsiHmhisZjygbm.getYxbz00());
            dictUser.setIsSuper("0");
            dictUser.setOperatename(operateName);
            dictUser.setOperatetime(DateUtils.formatDate(new Date(), "yyyy-MM-dd HH:mm:ss"));
            dictUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
            dictUser.setNote("系统同步");
            dictUser.setThirdIdUser(vwEsiHmhisZjygbm.getYgbh00());

            int i = dictUserMapper.insertSelective(dictUser);
            log.info("三方用戶数据:{}新增结果:{}", vwEsiHmhisZjygbm.getYgxm00(), i);
            result = i;
            if (i > 0) {
                dictUserIdThirdMap.put(vwEsiHmhisZjygbm.getYgbh00(), dictUser);
            }
        } else  {
            // 更新用户
            if (!vwEsiHmhisZjygbm.getYxbz00().equals(dictUser.getIsState())) {
                log.info("三方用戶数据:{}开始更新", vwEsiHmhisZjygbm.getYgxm00());
                dictUser.setIsState(vwEsiHmhisZjygbm.getYxbz00());
                dictUser.setOperatename(operateName);
                dictUser.setOperatetime(DateUtils.formatDate(new Date(), "yyyy-MM-dd HH:mm:ss"));
                int i = dictUserMapper.updateByPrimaryKeySelective(dictUser);
                log.info("三方用戶数据:{}更新结果:{}", vwEsiHmhisZjygbm.getYgxm00(), i);
                result = i;
            }
        }



        return result;
    }
}
