package com.hjk.init.hems.hemsinterface.config;

import com.hjk.init.hems.hemsinterface.HemsInterfaceApplication;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingExceptionHandler;
import com.hjk.init.hems.hemsinterface.controller.kangping.hjk.HjkController;
import com.hjk.init.hems.hemsinterface.controller.kangping.KangPingController;
import com.hjk.init.hems.hemsinterface.controller.token.TokenController;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit4.SpringRunner;

import static org.assertj.core.api.Assertions.assertThat;

@RunWith(SpringRunner.class)
@SpringBootTest(classes = HemsInterfaceApplication.class, properties = {
        "spring.profiles.active=profile-isolation-test", "hospital.name=profile-isolation-test",
        "hospital.api.url=http://localhost", "spring.datasource.tr.url=${TR_TEST_DB_URL}",
        "spring.datasource.tr.username=${TR_TEST_DB_USERNAME}", "spring.datasource.tr.password=${TR_TEST_DB_PASSWORD}",
        "spring.datasource.tr.driver-class-name=com.p6spy.engine.spy.P6SpyDriver"})
public class ShijitanProfileIsolationTest {
    @Autowired
    private ApplicationContext context;

    @Test
    public void otherProfilesStartWithoutShijitanEndpointsOrSecurityFilters() {
        assertThat(context.getBeansOfType(TokenController.class)).isEmpty();
        assertThat(context.getBeansOfType(KangPingController.class)).isEmpty();
        assertThat(context.getBeansOfType(HjkController.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.controller.kangping.hjk.OpenSmsController.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.controller.kangping.hjk.HjkExceptionHandler.class)).isEmpty();
        assertThat(context.getBeansOfType(KangPingExceptionHandler.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.service.shijitan.kangping.impl.ExamDataServiceImpl.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.service.shijitan.kangping.impl.MockCryptoServiceImpl.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.service.shijitan.sms.SmsService.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient.class)).isEmpty();
        assertThat(context.getBeansOfType(com.hjk.init.hems.hemsinterface.client.shijitan.sms.SmsClient.class)).isEmpty();
        assertThat(context.containsBean("springSecurityFilterChain")).isFalse();
        assertThat(context.containsBean("integrationSecurityFilterRegistration")).isFalse();
    }
}
