package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * 天方达质控待推送中间表
 * <p>
 * 定时任务从视图读取近20天「质控未完成」的分科数据，按 体检号+科室 存入本表；
 * 科室分科数据 MD5 未变化则跳过，变化则先删旧数据再插入新数据，并推送主检系统。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
@Table(name = "tianfangdaQcData")
public class TianfangdaQcData {

    /**
     * 主键
     */
    @Id
    @Column(name = "IdTianfangdaQcData", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idTianfangdaQcData;

    /**
     * 体检号
     */
    @Column(name = "PatientCode")
    private String patientCode;

    /**
     * 科室ID
     */
    @Column(name = "IdDepart")
    private String idDepart;

    /**
     * 科室名称
     */
    @Column(name = "DepartName")
    private String departName;

    /**
     * 质控状态：0 未质控，1 已质控
     */
    @Column(name = "QcStatus")
    private String qcStatus;

    /**
     * 科室分科数据MD5（复用分科MD5算法，含 v2: 前缀）
     */
    @Column(name = "DeptMd5")
    private String deptMd5;

    /**
     * 分科数据JSON（DeptInfoRequest，推送主检系统用）
     */
    @Column(name = "DeptInfoJson")
    private String deptInfoJson;

    /**
     * 最近推送状态：0 失败，1 成功
     */
    @Column(name = "PushState")
    private String pushState;

    /**
     * 操作时间
     */
    @Column(name = "OperateTime")
    private String operateTime;
}
