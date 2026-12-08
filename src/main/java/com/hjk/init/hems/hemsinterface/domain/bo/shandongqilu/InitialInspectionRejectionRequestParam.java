package com.hjk.init.hems.hemsinterface.domain.bo.shandongqilu;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-20 16:59
 */
public class InitialInspectionRejectionRequestParam {

    private String orderCode;

    private String operateId;

    private String rptItemCode;

    private String refuseReason;

    private String operateTime;

    private String patientCoe;

    public String getOrderCode() {
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public String getOperateId() {
        return operateId;
    }

    public void setOperateId(String operateId) {
        this.operateId = operateId;
    }

    public String getRptItemCode() {
        return rptItemCode;
    }

    public void setRptItemCode(String rptItemCode) {
        this.rptItemCode = rptItemCode;
    }

    public String getRefuseReason() {
        return refuseReason;
    }

    public void setRefuseReason(String refuseReason) {
        this.refuseReason = refuseReason;
    }

    public String getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(String operateTime) {
        this.operateTime = operateTime;
    }

    public String getPatientCoe() {
        return patientCoe;
    }

    public void setPatientCoe(String patientCoe) {
        this.patientCoe = patientCoe;
    }
}
