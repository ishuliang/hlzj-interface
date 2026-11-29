package com.hjk.init.hems.hemsinterface.task.common;

import com.hjk.init.hems.hemsinterface.common.BeanCovertUtil;
import com.hjk.init.hems.hemsinterface.domain.tr.TrVocaPatientSSM;
import com.hjk.init.hems.hemsinterface.domain.tr.TrVocaPatientSSMdetail;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.wj.WjVocaPatientSSM;
import com.hjk.init.hems.hemsinterface.domain.wj.WjVocaPatientSSMdetail;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrVocaPatientSSMDetailMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrVocaPatientSSMMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocaPatientSSMDetailMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocaPatientSSMMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjVocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
@Configuration
@EnableScheduling
@ConditionalOnExpression("'${hospital.name}' == 'common' && '${spring.datasource.wj.enabled:true}' == 'true'")
public class UpdateQuestionnaireTask {
    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private WjVocapatientMapper wjVocapatientMapper;

    @Resource
    private TrVocaPatientSSMMapper trVocaPatientSSMMapper;
    @Resource
    private TrVocaPatientSSMDetailMapper trVocaPatientSSMDetailMapper;
    @Resource
    private WjVocaPatientSSMMapper wjVocaPatientSSMMapper;
    @Resource
    private WjVocaPatientSSMDetailMapper wjVocaPatientSSMDetailMapper;

    @Resource
    private PatientExamResultDataEntry patientExamResultDataEntry;

    @Value("${hospital.questionnaire.strategy:defaultQuestionnaireQueryStrategy}")
    private String questionnaireStrategyName;


    /**
     * 6点后每2小时重新拉取问卷
     */
    @Scheduled(cron = "0 0 6/2 * * ? ")
//    @Scheduled(fixedDelay = 60000)
    public void reSyncQuestion() {
        log.info("重新拉取问卷任务开始");

        try {
            // 查询近一周的报告
            Example example = new Example(VocaPatient.class);
            example.createCriteria()
                    .andLessThan("isState", "6")
                    .andGreaterThanOrEqualTo("createTime", DateUtil8.getAfterOrPreNowTime(DateUtil8.DAY, -7L));
            List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
            if (CollectionUtils.isEmpty(vocaPatients)) {
                return;
            }
            vocaPatients.stream().forEach(patient -> {
                try {
                    if ("sqlServerQuestionnaireQueryStrategy".equals(questionnaireStrategyName)
                            || "oceanBaseQuestionnaireQueryStrategy".equals(questionnaireStrategyName)) {
                        patientExamResultDataEntry.syncQuestionnaireFromWj(patient);
                    } else {
                        doReSysQuestion(patient);
                    }
                } catch (Exception e) {
                    log.error("重新拉取问卷任务异常，体检号：{}",patient.getPatientCode());
                    e.printStackTrace();
                }
            });
        } catch (Exception e) {
            log.error("重新拉取问卷任务异常");
            e.printStackTrace();
        }
        log.info("重新拉取问卷任务结束");
    }


    /**
     * 同步问卷
     * @param patient
     */
//    @Transactional(rollbackFor = Exception.class)
    public void doReSysQuestion(VocaPatient patient) {
        if (Objects.isNull( patient)) {
            return;
        }
        String patientCode = patient.getPatientCode();
        if (StringUtils.isBlank(patientCode)) {
            return;
        }
        try {
            // 删除智能主检问卷记录
            Integer i1 = trHmYwJkwjjgMapper.deleteSSMDetail(patientCode);
            if (i1 > 0) {
                log.info("删除体软库问卷ssm结果,patient:{},i1:{}", patient.getPatientCode(), i1);
            }


            Integer i2 = trHmYwJkwjjgMapper.deleteSSM(patientCode);
            if (i2 > 0) {
                log.info("删除体软库问卷ssm结果,patient:{},i2:{}", patient.getPatientCode(), i2);
            }

            // 重新同步问卷
            executeSync(patient);
            log.info("重新同步问卷数据结束,patient:{}", patient.getPatientCode());
        } catch (Exception e) {
            e.printStackTrace();
            log.error("同步问卷失败，编号：{}",patient.getPatientCode());
        }
    }


    public Boolean executeSync(VocaPatient patient) {
        if (Objects.isNull( patient)) {
            return true;
        }
        String patientCode = patient.getPatientCode();
        if (Strings.isBlank(patientCode)) {
            return true;
        }

        try {
            // 查询体软的体检id
            Integer idPatient = wjVocapatientMapper.selectIdPatientByPatientCode(patientCode);
            if (Objects.isNull(idPatient)) {
                log.info("未查询到体软的体检id，编号：{}",patient.getPatientCode());
                return true;
            }
            // 查询问卷系统问卷
            Example exampleWjVocaPatientSSM = new Example(WjVocaPatientSSM.class);
            exampleWjVocaPatientSSM.createCriteria().andEqualTo("idPatient", idPatient);
            List<WjVocaPatientSSM> wjVocaPatientSSMS = wjVocaPatientSSMMapper.selectByExample(exampleWjVocaPatientSSM);
            if (CollectionUtils.isEmpty(wjVocaPatientSSMS)) {
                log.info("未查询到问卷系统问卷，编号：{}",patient.getPatientCode());
                return true;
            }
            List<Integer> idPatientSSM = wjVocaPatientSSMS.stream().map(WjVocaPatientSSM::getIdPatientSSM).collect(Collectors.toList());

            Example exampleWjVocaPatientSSMdetail = new Example(WjVocaPatientSSMdetail.class);
            exampleWjVocaPatientSSMdetail.createCriteria().andIn("idPatientSsm", idPatientSSM);
            List<WjVocaPatientSSMdetail> wjVocaPatientSSMDetails = wjVocaPatientSSMDetailMapper.selectByExample(exampleWjVocaPatientSSMdetail);
            if(CollectionUtils.isEmpty(wjVocaPatientSSMDetails)) {
                log.info("未查询到问卷系统问卷详情，编号：{}",patient.getPatientCode());
                return true;
            }
            log.info("问卷类别数量：{}，问卷详情数量：{}", wjVocaPatientSSMS.size(), wjVocaPatientSSMDetails.size());

            // 同步到智能主检
            for (WjVocaPatientSSM wjVocaPatientSSM : wjVocaPatientSSMS) {
                //插入TrVocaPatientSSM
                TrVocaPatientSSM copy = BeanCovertUtil.beanCovert(wjVocaPatientSSM, TrVocaPatientSSM.class);
                copy.setIdPatientSSM(null);
                copy.setIdPatient(patient.getIdPatient());
                copy.setPatientCode(patientCode);
                int insert = trVocaPatientSSMMapper.insert(copy);
                if (insert <=0 ) {
                    log.error("问卷数据同步异常,patientCode:{},问卷名称：{}", patientCode, wjVocaPatientSSM.getFirstTitle());
                    continue;
                }
                List<TrVocaPatientSSM> trVocaPatientSSMS = trVocaPatientSSMMapper.select(copy);
                if (CollectionUtils.isEmpty(trVocaPatientSSMS) || Objects.isNull(trVocaPatientSSMS.get(0))) {
                    log.error("未找到问卷,patientCode:{},问卷名称：{}", patientCode, wjVocaPatientSSM.getFirstTitle());
                    continue;
                }
                Integer idPatientSSM1 = trVocaPatientSSMS.get(0).getIdPatientSSM();

                // 插入TrVocaPatientSSMdetail
                List<WjVocaPatientSSMdetail> list = wjVocaPatientSSMDetails.stream()
                        .filter(e -> Objects.equals(e.getIdPatientSsm(), String.valueOf(wjVocaPatientSSM.getIdPatientSSM())))
                        .collect(Collectors.toList());
                for (WjVocaPatientSSMdetail wjDetail : list) {
                    TrVocaPatientSSMdetail copy1 = BeanCovertUtil.beanCovert(wjDetail, TrVocaPatientSSMdetail.class);
                    copy1.setIdPatientSsm(String.valueOf(idPatientSSM1));
                    int insert1 = trVocaPatientSSMDetailMapper.insert(copy1);
                    if (insert1 <=0 ) {
                        log.error("问卷数据同步异常,patientCode:{},问卷名称：{}，题目名称：{}", patientCode, wjVocaPatientSSM.getFirstTitle(), wjDetail.getSubName());
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("问卷数据同步异常,patientCode:{}", patientCode);
        }
        return true;
    }


}
