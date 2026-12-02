package com.hjk.znzj.client.sms;

import com.hjk.znzj.config.sms.SmsProperties;
import com.hjk.znzj.dto.sms.SendSmsRequest;
import com.hjk.znzj.dto.sms.SendSmsResponse;
import com.hjk.znzj.exception.SecurityFailure;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URLEncodedUtils;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.message.BasicStatusLine;
import org.apache.http.HttpVersion;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class SmsClientTest {
    @Test
    public void postsUtf8FormAndReadsJsonTaskId() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        CloseableHttpResponse response = mock(CloseableHttpResponse.class);
        when(http.execute(any(HttpPost.class))).thenReturn(response);
        when(response.getStatusLine()).thenReturn(new BasicStatusLine(HttpVersion.HTTP_1_1, 200, "OK"));
        when(response.getEntity()).thenReturn(new StringEntity("{\"returnstatus\":\"Success\","
                + "\"message\":\"操作成功\",\"remainpoint\":\"-4\",\"taskID\":\"1504080852350206\","
                + "\"successCounts\":\"1\"}", ContentType.APPLICATION_JSON));

        SmsProperties properties = new SmsProperties();
        properties.setAccount("demo");
        properties.setPassword("abc123");
        SendSmsRequest input = new SendSmsRequest();
        input.setMobile("13800138000,13900139000");
        input.setContent("验证码：1439 + &【腾飞科技】");

        SendSmsResponse result = new SmsClient(properties, http).send(input);

        ArgumentCaptor<HttpPost> captured = ArgumentCaptor.forClass(HttpPost.class);
        verify(http).execute(captured.capture());
        HttpPost post = captured.getValue();
        assertThat(post.getURI().toString()).isEqualTo("https://dx.ipyy.net/smsJson.aspx");
        assertThat(post.getFirstHeader("Accept").getValue()).isEqualTo("application/json");
        ContentType contentType = ContentType.get(post.getEntity());
        assertThat(contentType.getMimeType()).isEqualTo("application/x-www-form-urlencoded");
        assertThat(contentType.getCharset()).isEqualTo(StandardCharsets.UTF_8);
        assertThat(URLEncodedUtils.parse(post.getEntity())).extracting(pair -> pair.getName() + "=" + pair.getValue())
                .containsExactly("action=send", "userid=", "account=demo",
                        "password=E99A18C428CB38D5F260853678922E03", "mobile=13800138000,13900139000",
                        "content=验证码：1439 + &【腾飞科技】", "sendTime=", "extno=");
        assertThat(result.getTaskId()).isEqualTo("1504080852350206");
        assertThat(result.getRemainpoint()).isEqualTo("-4");
        assertThat(result.getMessage()).isEqualTo("操作成功");
        verify(response).close();
    }

    @Test
    public void rejectsValidJsonWithoutARecognizedSendResult() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        CloseableHttpResponse response = mock(CloseableHttpResponse.class);
        when(http.execute(any(HttpPost.class))).thenReturn(response);
        when(response.getStatusLine()).thenReturn(new BasicStatusLine(HttpVersion.HTTP_1_1, 200, "OK"));
        SmsClient client = configuredClient(http);

        when(response.getEntity()).thenReturn(new StringEntity("null", ContentType.APPLICATION_JSON));
        assertInvalidResponse(client, "JSON 对象");

        when(response.getEntity()).thenReturn(new StringEntity("{}", ContentType.APPLICATION_JSON));
        assertInvalidResponse(client, "缺少有效的 returnstatus");

        when(response.getEntity()).thenReturn(new StringEntity("{\"returnstatus\":\"Other\"}", ContentType.APPLICATION_JSON));
        assertInvalidResponse(client, "returnstatus 值无法识别");
    }

    @Test
    public void reportsTimeoutAsAnUnknownAcceptanceResult() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        when(http.execute(any(HttpPost.class))).thenThrow(new SocketTimeoutException());

        SecurityFailure failure = catchThrowableOfType(() -> configuredClient(http).send(new SendSmsRequest()),
                SecurityFailure.class);
        assertThat(failure.getStatus()).isEqualTo(504);
        assertThat(failure.getMessage()).isEqualTo("调用短信平台超时，无法确认是否受理");
    }

    private static void assertInvalidResponse(SmsClient client, String reason) {
        SecurityFailure failure = catchThrowableOfType(() -> client.send(new SendSmsRequest()), SecurityFailure.class);
        assertThat(failure.getStatus()).isEqualTo(502);
        assertThat(failure.getMessage()).contains(reason, "无法确认是否受理");
    }

    private static SmsClient configuredClient(CloseableHttpClient http) {
        SmsProperties properties = new SmsProperties();
        properties.setAccount("demo");
        properties.setPassword("abc123");
        return new SmsClient(properties, http);
    }
}
