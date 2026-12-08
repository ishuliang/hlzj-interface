package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * tianfangda 医院外部接口地址配置，替代 InterfaceConstant 硬编码。
 * 通过 application-tianfangda.yml 中的 hospital.api.* 配置项注入，
 * 支持 http/https 协议切换，只需修改配置文件即可。
 *
 * @author zlp
 * @since 2026/3/2
 */
@Slf4j
@Getter
@Component("tianfangdaApiProperties")
public class TianfangdaApiProperties {

    /**
     * API 主机地址，如 https://10.20.7.4:443 或 http://10.20.7.4:8089
     * （体检系统/体软系统地址）
     */
    @Value("${hospital.api.url:http://localhost}")
    private String apiHost;

    /**
     * 主检服务主机地址，如 http://10.20.4.98:9522
     * <p>
     * 仅用于「推送分科数据给主检服务」（ThirdConstant.API_INSERT_DEPT_DATA）；
     * 主检服务与体检系统（{@link #apiHost}）不是同一个地址。
     * 未配置时不会回退到 apiHost：质控待办同步会整轮快速失败（不写中间表、不发起推送）并记 error 日志。
     */
    @Value("${hospital.api.main-inspection-url:}")
    private String mainInspectionUrl;

    /**
     * 文件服务器主机地址，如 https://10.20.7.243:443 或 http://10.20.7.243:8090
     */
    @Value("${hospital.api.file-url:http://localhost}")
    private String fileHost;

    /**
     * 是否跳过 SSL 证书验证（自签名证书场景设为 true）
     */
    @Value("${hospital.api.ignore-ssl-verify:false}")
    private boolean ignoreSslVerify;

    @Value("${hospital.smb.domain:eastrj}")
    private String smbDomain;

    @Value("${hospital.smb.username:user}")
    private String smbUserName;

    @Value("${hospital.smb.password:user}")
    private String smbPassWord;

    /**
     * FTP 用户名
     */
    @Value("${hospital.ftp.username:anonymous}")
    private String ftpUsername;

    /**
     * FTP 密码
     */
    @Value("${hospital.ftp.password:}")
    private String ftpPassword;
}
