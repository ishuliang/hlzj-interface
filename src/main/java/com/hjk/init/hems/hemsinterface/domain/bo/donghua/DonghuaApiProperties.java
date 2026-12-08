package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * donghua 医院外部接口地址配置，替代 InterfaceConstant 硬编码。
 * 通过 application-donghua.yml 中的 hospital.api.* 配置项注入，
 * 支持 http/https 协议切换，只需修改配置文件即可。
 *
 * @author zlp
 * @since 2026/3/2
 */
@Slf4j
@Getter
@Component("donghuaApiProperties")
public class DonghuaApiProperties {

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

    /**
     * 东华体软 PUB0132 WebService 服务地址（完整 URL）。
     * 如 http://172.18.1.218/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls
     * 为空时，由客户端按 apiHost + ThirdConstant.WS_SERVICE_PATH 拼接。
     */
    @Value("${hospital.api.ws-url:}")
    private String wsUrl;

    /**
     * 接收分科数据推送报文的临时目录（文件定时清理）
     */
    @Value("${hospital.api.receive-temp-dir:/usr/local/helianHome/staticfiles/donghua/receive}")
    private String receiveTempDir;

    /**
     * 临时报文文件的 HTTP 访问前缀（默认取 file-url + /staticfiles/donghua/receive；未配置 file-url 时用 http://localhost，避免非东华 profile 启动失败）
     */
    @Value("${hospital.api.receive-temp-url:${hospital.api.file-url:http://localhost}/staticfiles/donghua/receive}")
    private String receiveTempUrl;

    /**
     * 临时报文文件保留天数（超过则被定时清理任务删除）
     */
    @Value("${hospital.api.receive-temp-retain-days:7}")
    private int receiveTempRetainDays;
}
