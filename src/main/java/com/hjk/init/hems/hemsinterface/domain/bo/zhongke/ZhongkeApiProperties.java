package com.hjk.init.hems.hemsinterface.domain.bo.zhongke;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * zhongke 医院外部接口地址配置，替代 InterfaceConstant 硬编码。
 * 通过 application-zhongke.yml 中的 hospital.api.* 配置项注入，
 * 支持 http/https 协议切换，只需修改配置文件即可。
 *
 * @author zlp
 * @since 2026/3/2
 */
@Slf4j
@Getter
@Component("zhongkeApiProperties")
public class ZhongkeApiProperties {

    /**
     * API 主机地址，如 https://10.20.7.4:443 或 http://10.20.7.4:8089
     */
    @Value("${hospital.api.url:http://localhost}")
    private String apiHost;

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
