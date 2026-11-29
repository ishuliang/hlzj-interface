package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.DictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExtend;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocaPatientExtendMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/** 基础资料独立于分科 MD5 更新，不触发报告重算。 */
@Slf4j
@Service("commonPatientDisplayInfoSync")
public class PatientDisplayInfoSync {
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private DictUserMapper dictUserMapper;

    /** 判断正常定时任务本次选中的患者是否仅有基础资料变化。 */
    public boolean hasChanges(VocaPatient patient, PatientInfoRequest source) {
        if (!Boolean.TRUE.equals(source.getPatientDisplayInfoFromWj())) {
            return false;
        }
        VocaPatient desired = new VocaPatient();
        applyToNewPatient(desired, source);
        if (!samePatientInfo(patient, desired)) {
            return true;
        }
        return Boolean.TRUE.equals(source.getPhysicalInfoPresent())
                && !samePhysicalInfo(findExtend(patient.getIdPatient()), source);
    }

    /** 新增患者同样使用 tr 用户 ID，登记姓名保留体软登记记录。 */
    public void applyToNewPatient(VocaPatient patient, PatientInfoRequest source) {
        if (Boolean.TRUE.equals(source.getPatientDisplayInfoFromWj())) {
            patient.setRegisterName(normalize(source.getRegisterName()));
            patient.setIdRegister(resolveRegisterId(source));
            patient.setTaskName(normalize(source.getTaskName()));
        }
    }

    /** 只写展示字段；任务取消及缺失人员映射必须能清除旧值。 */
    @Transactional(transactionManager = "trTransactionManager", rollbackFor = Exception.class)
    public void syncExisting(VocaPatient patient, PatientInfoRequest source) {
        if (!Boolean.TRUE.equals(source.getPatientDisplayInfoFromWj())) {
            return;
        }
        VocaPatient desired = new VocaPatient();
        desired.setIdPatient(patient.getIdPatient());
        applyToNewPatient(desired, source);
        if (!samePatientInfo(patient, desired)) {
            if (vocapatientMapper.updatePatientDisplayInfo(desired) != 1) {
                throw new IllegalStateException("更新患者基础资料失败: " + patient.getIdPatient());
            }
            // 后续原流程会使用该对象更新状态，避免把旧展示值重新写回。
            patient.setRegisterName(desired.getRegisterName());
            patient.setIdRegister(desired.getIdRegister());
            patient.setTaskName(desired.getTaskName());
        }
        if (Boolean.TRUE.equals(source.getPhysicalInfoPresent())) {
            syncPhysicalInfo(patient.getIdPatient(), source);
        }
    }

    private void syncPhysicalInfo(Integer idPatient, PatientInfoRequest source) {
        VocaPatientExtend existing = findExtend(idPatient);
        if (samePhysicalInfo(existing, source)) {
            return;
        }
        VocaPatientExtend desired = new VocaPatientExtend();
        desired.setIdPatient(idPatient);
        desired.setPhysicalTypes(normalize(source.getPhysicalTypes()));
        desired.setPhysicalTypeName(normalize(source.getPhysicalTypesName()));
        int updated = existing == null ? vocaPatientExtendMapper.insertSelective(desired)
                : vocaPatientExtendMapper.updatePatientPhysicalInfo(desired);
        if (updated != 1) {
            throw new IllegalStateException("更新患者体检类型失败: " + idPatient);
        }
    }

    private VocaPatientExtend findExtend(Integer idPatient) {
        return vocaPatientExtendMapper.selectOne(new VocaPatientExtend().setIdPatient(idPatient));
    }

    private Integer resolveRegisterId(PatientInfoRequest source) {
        String thirdUserId = normalize(source.getRegisterUserId());
        if (thirdUserId == null) {
            return null;
        }
        Example example = new Example(DictUser.class);
        example.createCriteria().andEqualTo("thirdIdUser", thirdUserId);
        List<DictUser> users = dictUserMapper.selectByExample(example);
        if (users.size() == 1 && users.get(0).getIdUser() != null) {
            return users.get(0).getIdUser();
        }
        log.warn("登记人员映射缺失或不唯一，等待后续同步重试，源用户ID={}，匹配数={}", thirdUserId, users.size());
        return null;
    }

    private boolean samePatientInfo(VocaPatient existing, VocaPatient desired) {
        return Objects.equals(existing.getRegisterName(), desired.getRegisterName())
                && Objects.equals(existing.getIdRegister(), desired.getIdRegister())
                && Objects.equals(existing.getTaskName(), desired.getTaskName());
    }

    private boolean samePhysicalInfo(VocaPatientExtend existing, PatientInfoRequest source) {
        return existing != null
                && Objects.equals(existing.getPhysicalTypes(), normalize(source.getPhysicalTypes()))
                && Objects.equals(existing.getPhysicalTypeName(), normalize(source.getPhysicalTypesName()));
    }

    private String normalize(String value) {
        return StrUtil.isBlank(value) ? null : value.trim();
    }
}
