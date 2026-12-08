package com.hjk.init.hems.hemsinterface.service.shijitan.sms;

import com.hjk.init.hems.hemsinterface.client.shijitan.sms.SmsClient;
import com.hjk.init.hems.hemsinterface.config.sms.SmsProperties;
import com.hjk.init.hems.hemsinterface.dto.sms.SendSmsRequest;
import com.hjk.init.hems.hemsinterface.dto.sms.SendSmsResponse;
import com.hjk.init.hems.hemsinterface.exceptions.HjkException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class SmsService {
    private static final Pattern MOBILE = Pattern.compile("[0-9]+(?:,[0-9]+)*");
    private static final Pattern SIGNATURE = Pattern.compile("【[^【】\\s]{3,8}】");
    private static final Pattern EXTNO = Pattern.compile("[0-9]{0,5}");
    private static final DateTimeFormatter SEND_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);

    private final SmsClient client;
    private final SmsProperties properties;

    public SmsService(SmsClient client, SmsProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public SendSmsResponse sendMessage(String phone, String content) {
        if (!StringUtils.hasText(phone) || !MOBILE.matcher(phone).matches()) {
            throw invalidRequest("data.phone 必须是手机号，多个号码使用半角逗号分隔");
        }
        if (!StringUtils.hasText(content)) {
            throw invalidRequest("data.content 不能为空");
        }
        if (!content.endsWith("】") || content.lastIndexOf('【') < 0) {
            String signature = "【" + properties.getSignature() + "】";
            if (!SIGNATURE.matcher(signature).matches()) {
                throw new HjkException(503, "SMS_SIGNATURE_NOT_CONFIGURED", "请配置 3 至 8 个字的已报备短信签名");
            }
            content += signature;
        }
        SendSmsRequest request = new SendSmsRequest();
        request.setMobile(phone);
        request.setContent(content);
        return send(request);
    }

    /**
     * 调用方业务层负责控制平台限额：同一号码含“验证码”的短信 3 分钟内最多 3 条，
     * 超出会被判为恶意注册。同一号码每天最多 10 条。
     * 计费规则：70 字以内按 1 条计费，超过 70 字时按每 67 字一条向上取整（71 字计 2 条）。
     */
    public SendSmsResponse send(SendSmsRequest input) {
        validate(input);
        return client.send(input);
    }

    private void validate(SendSmsRequest input) {
        if (input == null || input.getMobile() == null || !MOBILE.matcher(input.getMobile()).matches()) {
            throw invalidRequest("mobile 必须是手机号，多个号码使用半角逗号分隔");
        }
        String content = input.getContent();
        int signatureStart = content == null ? -1 : content.lastIndexOf('【');
        if (signatureStart <= 0 || !StringUtils.hasText(content.substring(0, signatureStart))
                || !SIGNATURE.matcher(content.substring(signatureStart)).matches()) {
            throw invalidRequest("content 必须包含短信正文，并以 3 至 8 个字的【签名】结尾");
        }
        if (input.getExtno() != null && !EXTNO.matcher(input.getExtno()).matches()) {
            throw invalidRequest("extno 必须为空或为最多 5 位数字");
        }
        String sendTime = input.getSendTime();
        if (sendTime != null && !sendTime.isEmpty()) {
            String message = "sendTime 必须为空或为有效的 yyyy-MM-dd HH:mm:ss 时间";
            if (sendTime.length() != 19) {
                throw invalidRequest(message);
            }
            try {
                if (LocalDateTime.parse(sendTime, SEND_TIME).getYear() == 0) {
                    throw invalidRequest(message);
                }
            } catch (DateTimeParseException failure) {
                throw invalidRequest(message);
            }
        }
    }

    private static HjkException invalidRequest(String message) {
        return new HjkException(400, "SMS_INVALID_REQUEST", message);
    }

}
