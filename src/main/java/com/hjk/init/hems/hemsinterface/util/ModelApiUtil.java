package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.UnicodeUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.model.Result;
import com.hjk.init.hems.hemsinterface.domain.bo.model.inf.InfChoice;
import com.hjk.init.hems.hemsinterface.domain.bo.model.inf.InfResData;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * @Description:
 * @Project hjk
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author zilin
 * @Date 2024/12/9 15:16
 * @Version V1.0
 */
@Slf4j
public class ModelApiUtil {
    public static final String MODEL_API_URL = "192.168.103.236:9234/chat/api/v2/send";
    public static final String APPCODE = "5cc9dc738d0b490a920b5c95a51cfe32";
    public static final String TEMPERATURE = "0";
    public static final String MODEL = "inf-gpt-med";

    public static String getFullPrompt(String basePrompt, String... additionalInfo) {
        String originPrompt = basePrompt;
        if (basePrompt.contains("%s")) {
            originPrompt = String.format(basePrompt, additionalInfo);
        }
        String fullPrompt = originPrompt.replaceAll("\r", " ").replaceAll("\n", " ");
        return fullPrompt;
    }

    public static String getModelResponse(String basePrompt, String... additionalInfo) {
        String content = "";
        try {
            String prompt = getFullPrompt(basePrompt, additionalInfo);
            System.setProperty("https.protocols", "TLSv1.2,TLSv1.1,SSLv3");
            HttpRequest request = HttpUtil.createPost(MODEL_API_URL);
            request.header("Content-Type", "application/json");
            request.header("Authorization", "APPCODE " + APPCODE);
            String body = "{\n" +
                    "    \"model\": \"" + MODEL + "\",\n" +
                    "    \"temperature\": " + TEMPERATURE + ",\n" +
                    "    \"messages\": [{\n" +
                    "        \"role\": \"user\",\n" +
                    "        \"content\": \"" + prompt + "\"" +
                    "    }]\n" +
                    "}";

            request.body(body);
            request.timeout(300 *1000);
            log.info("modelFullRequestBody = " + body);
            HttpResponse response = request.execute();
            String modelResponseStr = UnicodeUtil.toString(response.body());
            log.info("modelResStr = " + modelResponseStr);
            Result result = new JSONObject(modelResponseStr).toBean(Result.class);

            InfResData infResData = (InfResData) result.getObjData(InfResData.class);
            List<InfChoice> choices = infResData.getChoices();
            if (CollUtil.isEmpty(choices)) {
                log.error("inf model response is empty");
            }
            InfChoice infChoice = choices.get(0);
            content = infChoice.getMessage().getContent();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return content;
    }
}
