package com.hjk.init.hems.hemsinterface.domain.tr;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * @author zlp
 * @description
 * @since 2025/6/24
 */
@Data
@Table(name = "sys_interface_log")
public class SysInterfaceLog {
    @Id
    @Column(name = "id", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 父日志id
     */
    @Column(name = "parent")
    private Integer parent;

    /**
     * 对应体检人id
     */
    @Column(name = "id_patient")
    private Integer idPatient;

    /**
     * 对应体检人id
     */
    @Column(name = "patient_code")
    private String patientCode;

    /** 业务类型
     */
    @Column(name = "interface_type")
    private Integer interfaceType;
    /** 业务类型名称
     */
    @Column(name = "interface_name")
    private String interfaceName;

    /** 业务类型描述
     */
    @Column(name = "interface_desc")
    private String interfaceDesc;

    @Column(name = "third_url")
    private String thirdUrl;

    @Column(name = "third_message_id")
    private String thirdMessageId;

    /**
     * 发送次数，可配置重试次数
     */
    @Column(name = "send_count")
    private Integer sendCount;

    /**
     * 0:默认值；1:成功 3:失败
     */
    @Column(name = "is_state")
    private Integer isState;

    /**
     * 错误类型 0 jarvis错误 1接口程序错误 2 接口调用厂商错误
     * 枚举类 SysLogErrorType
     **/
    @Column(name = "error_type")
    private Integer errorType;

    /**
     * 失败原因
     */
    @Column(name = "error_msg")
    private String errorMsg;

    /**
     * jarvis调用接口程序的发送参数
     */
    @Column(name = "send_param" )
    private String sendParam;

    /**
     * jarvis调用接口程序时的返回值
     */
    @Column(name = "return_msg" )
    private String returnMsg;

    /**
     * errorType = 2时，接口调用厂商的入参
     **/
    @Column(name = "req_param" )
    private String reqParam;

    /**
     * errorType = 2时，接口调用厂商的出参
     **/
    @Column(name = "res_param" )
    private String resParam;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Column(name = "create_time")
    private Date createTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Column(name = "end_time")
    private Date endTime;

    @Column(name = "note")
    private String note;
}
