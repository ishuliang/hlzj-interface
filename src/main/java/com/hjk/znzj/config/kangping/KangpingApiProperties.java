package com.hjk.znzj.config.kangping;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kangping.api")
public class KangpingApiProperties {
    private String url = "";
    private boolean ignoreSslVerify = false;
    private int connectTimeout = 5000;
    private int readTimeout = 60000;
    private String fileUrl = "";
    private String smbDomain = "";
    private String smbUserName = "";
    private String smbPassWord = "";
    /** 使用统一 thirdParty 出站 SM4 开关。 */
    private boolean sm4Enabled = false;
    /** 使用统一 thirdParty 出站 Token 开关。 */
    private boolean tokenEnabled = false;

    /** 与原项目的文件服务器配置访问方式保持一致。 */
    public String getFileHost() {
        return fileUrl.replaceAll("/+$", "");
    }
}
