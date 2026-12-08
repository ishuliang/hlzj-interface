package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.collection.CollUtil;
import com.hjk.init.hems.hemsinterface.common.BeanCovertUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.TrHmYwJkwjjg;
import com.hjk.init.hems.hemsinterface.domain.wj.WjHmYwJkwjjg;
import com.hjk.init.hems.hemsinterface.domain.wj.WjHmYwJkwjjg2;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjHmYwJkwjjg2Mapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.service.tianrui.HmYwJkwjjgService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @description
 * @Author shiminghui
 * @date 2024/5/10 15:20
 */
@Service("tianruiHmYwJkwjjgServiceImpl")
@Slf4j
public class HmYwJkwjjgServiceImpl implements HmYwJkwjjgService {

    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;

    @Resource
    private WjHmYwJkwjjgMapper wjHmYwJkwjjgMapper;
    @Resource
    private WjHmYwJkwjjg2Mapper wjHmYwJkwjjg2Mapper;

    @Override
    public boolean excuteSync() {
        // 体软库获取患者三方编号没有问卷的数据,数据为空直接返回
        List<String> patientThirdCodes = trHmYwJkwjjgMapper.getPatientThirdCode();
//        log.info("体软库获取无问卷患者三方编号结果,patientThirdCodes:{}", JSONUtils.toJSONString(patientThirdCodes));
        if (CollectionUtils.isEmpty(patientThirdCodes)) {
            return true;
        }
        return executeSync(patientThirdCodes);
    }

    @Override
    public Boolean executeSync(List<String> patientThirdCodes) {
//        log.info("体软库获取无问卷患者三方编号结果,patientThirdCodes:{}", JSONUtils.toJSONString(patientThirdCodes));
        if (CollectionUtils.isEmpty(patientThirdCodes)) {
            return true;
        }

        // 三方编号没问卷，循环获取问卷数据
        patientThirdCodes.forEach(patientThirdCode -> {
            // 三方code为空跳过
            if (StringUtils.isBlank(patientThirdCode) || patientThirdCode.contains("cx-")) {
                return;
            }

            try {
                // 查询问卷系统问卷
                WjHmYwJkwjjg hmYwJkwjjg = new WjHmYwJkwjjg();
                hmYwJkwjjg.setTjh000(patientThirdCode);
                List<WjHmYwJkwjjg> wjRes = wjHmYwJkwjjgMapper.select(hmYwJkwjjg);

                // 查询 问卷系统问卷2
                WjHmYwJkwjjg2 hmYwJkwjjg2 = new WjHmYwJkwjjg2();
                hmYwJkwjjg2.setTjh000(patientThirdCode);
                List<WjHmYwJkwjjg2> wjRes2 = wjHmYwJkwjjg2Mapper.select(hmYwJkwjjg2);

                if (CollUtil.isEmpty(wjRes)) {
                    wjRes = new ArrayList<>();
                }

                if (CollUtil.isNotEmpty(wjRes2)) {
                    log.info("问卷库获取问卷2结果,patientThirdCode:{},wjRes2 size:{}",patientThirdCode, wjRes2.size());
                    wjRes2.stream().map(wjHmYwJkwjjg2 -> BeanCovertUtil.beanCovert(wjHmYwJkwjjg2, WjHmYwJkwjjg.class)).forEach(wjRes::add);
                }

                // 去重、对问卷填写内容移除空格
                wjRes  = wjRes.stream().distinct()
                        .map(wjHmYwJkwjjg -> {
                            if (StringUtils.isNotBlank(wjHmYwJkwjjg.getWjjg00())) {
                                wjHmYwJkwjjg.setWjjg00(wjHmYwJkwjjg.getWjjg00().trim());
                            }
                            return wjHmYwJkwjjg;
                        }).collect(Collectors.toList());

                // 查到问卷，写入体软数据库
                wjRes.forEach(wjHmYwJkwjjg -> trHmYwJkwjjgMapper.insertSelective(BeanCovertUtil.beanCovert(wjHmYwJkwjjg, TrHmYwJkwjjg.class)));
            } catch (Exception e) {
                e.printStackTrace();
                log.error("问卷数据同步异常,patientThirdCode:{}", patientThirdCode);
            }
        });
        return true;
    }

    @Override
    public void reSyncQuestion(List<String> patientCodes) {
        if (CollectionUtils.isEmpty(patientCodes)) {
            return;
        }
        patientCodes.forEach(patientCode -> {
            try {
                doReSysQuestion(patientCode);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public void reSyncQuestionTask() {
        // 查询待同步的问卷

    }

    /**
     * 重新同步问卷
     * @param patientCode
     */
    @Transactional(rollbackFor = Exception.class)
    protected void doReSysQuestion(String patientCode) {
        if (StringUtils.isBlank(patientCode)) {
            return;
        }
        // 删除体软库问卷
        Example example = new Example(TrHmYwJkwjjg.class);
        example.createCriteria().andEqualTo("tjh000", patientCode);
        int i = trHmYwJkwjjgMapper.deleteByExample(example);
        log.info("删除体软库问卷结果,patientCode:{},i:{}", patientCode, i);

        // 删除ssm detail问卷
        Integer i1 = trHmYwJkwjjgMapper.deleteSSMDetail(patientCode);
        log.info("删除体软库问卷ssm结果,patientCode:{},i1:{}", patientCode, i1);
//        if (i1 <= 0) {
//            return;
//        }
        // 删除 ssm 问卷
        Integer i2 = trHmYwJkwjjgMapper.deleteSSM(patientCode);
        log.info("删除体软库问卷ssm结果,patientCode:{},i2:{}", patientCode, i2);
//        if (i2 <= 0) {
//            return;
//        }
        // 同步问卷
        executeSync(CollUtil.newArrayList(patientCode));
        log.info("重新同步问卷数据结束,patientCode:{}", patientCode);
    }
}
