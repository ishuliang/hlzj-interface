package com.hjk.init.hems.hemsinterface.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "shijitan.general")
public class KpWeiningApiProperties {
    private String apiHost;
    private String fileHost;
    private boolean ignoreSslVerify;
    private String smbDomain;
    private String smbUserName;
    private String smbPassWord;
}
