package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;

/**
 * 东华 RP007(根据总检日期或登记号查询全部总检记录) 响应 ResultList 元素实体
 * （依现场响应：regNo/HPNo/admId/patName/patSexDesc/patAge/telephone/idCardNo/admDate/ordSets.../auditDate/reportStat）
 *
 * @author zlp
 */
@Data
public class Rp007Record implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登记号 */
    private String regNo;
    /** 体检号 */
    @JSONField(name = "HPNo")
    private String hpNo;
    /** 就诊ID */
    private String admId;
    /** 体检人姓名 */
    private String patName;
    /** 性别描述 */
    private String patSexDesc;
    /** 年龄 */
    private String patAge;
    /** 电话 */
    private String telephone;
    /** 身份证号 */
    private String idCardNo;
    /** 体检日期 */
    private String admDate;
    /** 套餐编码 */
    private String ordSetsId;
    /** 套餐描述 */
    private String ordSetsDesc;
    private String preGADM;
    /** 单位/团体 */
    @JSONField(name = "GroupDesc")
    private String groupDesc;
    /** 科室 */
    @JSONField(name = "Department")
    private String department;
    private String vipId;
    private String vipDesc;
    /** 总检日期 */
    private String auditDate;
    /** 报告状态 */
    private String reportStat;
}
