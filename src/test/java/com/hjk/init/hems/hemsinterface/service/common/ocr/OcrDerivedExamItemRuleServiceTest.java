package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class OcrDerivedExamItemRuleServiceTest {

    private final OcrDerivedExamItemRuleService service = new OcrDerivedExamItemRuleService();

    @Test
    public void shouldResolveFibroscanDerivedExamItems() {
        OcrDerivedExamItemRuleService.DerivedExamItem capItem = service.resolve("Fibroscan(新)", "CAP值");
        OcrDerivedExamItemRuleService.DerivedExamItem eItem = service.resolve("Fibroscan检测", "E值");

        assertThat(capItem).isNotNull();
        assertThat(capItem.getExamItemName()).isEqualTo("CAP值");
        assertThat(capItem.getExamItemId()).isNotBlank();
        assertThat(capItem.getUnit()).isEqualTo("dB/m");
        assertThat(eItem).isNotNull();
        assertThat(eItem.getExamItemName()).isEqualTo("E值");
        assertThat(eItem.getExamItemId()).isNotBlank();
        assertThat(eItem.getUnit()).isEqualTo("kPa");
    }

    @Test
    public void shouldNormalizeFeeAndExamItemNames() {
        OcrDerivedExamItemRuleService.DerivedExamItem item = service.resolve(" Fibroscan（新） ", " C A P 值 ");

        assertThat(item).isNotNull();
        assertThat(item.getExamItemName()).isEqualTo("CAP值");
    }

    @Test
    public void shouldReturnNullForUnknownOrBlankItems() {
        assertThat(service.resolve("Fibroscan(新)", "未知项")).isNull();
        assertThat(service.resolve("", "CAP值")).isNull();
        assertThat(service.resolve("Fibroscan(新)", null)).isNull();
    }
}
