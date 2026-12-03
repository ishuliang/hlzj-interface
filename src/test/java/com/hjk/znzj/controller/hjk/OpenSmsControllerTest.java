package com.hjk.znzj.controller.sms;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.hjk.znzj.common.Constants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class OpenSmsControllerTest {
    private final Logger logger = (Logger) LoggerFactory.getLogger(OpenSmsController.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private MockMvc mvc;

    @Before
    public void setUp() {
        logs.start();
        logger.addAppender(logs);
        mvc = MockMvcBuilders.standaloneSetup(new OpenSmsController()).build();
    }

    @After
    public void tearDown() {
        logger.detachAppender(logs);
        logs.stop();
    }

    @Test
    public void logsFullBodyAndEachDeliveryResult() throws Exception {
        String body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><returnsms>"
                + "<statusbox><mobile>15023239810</mobile><taskid>1212</taskid>-------------"
                + "<status>10</status><receivetime>2018-02-02 22:12:11</receivetime>"
                + "<errorcode>DELIVRD</errorcode><extno>01</extno></statusbox>"
                + "<statusbox><mobile>15023239811</mobile><taskid>1212</taskid>"
                + "<status>20</status><receivetime>2018-02-02 22:12:12</receivetime>"
                + "<errorcode>2</errorcode><extno/></statusbox></returnsms>";

        mvc.perform(post(Constants.OPEN_SMS).contentType(MediaType.APPLICATION_XML).content(body))
                .andExpect(status().isOk()).andExpect(content().string("1"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN));

        assertThat(logs.list).hasSize(3);
        assertThat(logs.list.get(0).getFormattedMessage()).contains(body);
        assertThat(logs.list.get(1).getLevel()).isEqualTo(Level.INFO);
        assertThat(logs.list.get(1).getFormattedMessage())
                .contains("发送成功", "15023239810", "2018-02-02 22:12:11", "1212", "DELIVRD");
        assertThat(logs.list.get(2).getLevel()).isEqualTo(Level.ERROR);
        assertThat(logs.list.get(2).getFormattedMessage())
                .contains("15023239811", "2018-02-02 22:12:12", "状态=20", "网关返回值=2");
    }

    @Test
    public void acknowledgesMalformedEmptyAndDoctypeBodiesWithErrorLogs() throws Exception {
        for (String body : new String[]{"<returnsms>", "",
                "<!DOCTYPE returnsms [<!ENTITY value SYSTEM 'file:///not-readable'>]>"
                        + "<returnsms>&value;</returnsms>"}) {
            logs.list.clear();
            mvc.perform(post(Constants.OPEN_SMS).content(body))
                    .andExpect(status().isOk()).andExpect(content().string("1"));
            assertThat(logs.list).hasSize(2);
            assertThat(logs.list.get(1).getLevel()).isEqualTo(Level.ERROR);
            assertThat(logs.list.get(1).getThrowableProxy()).isNotNull();
        }
    }
}
