package com.hjk.init.hems.hemsinterface.mapper.tr;

import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DictConclusionMapperXmlTest {

    @Test
    public void severeLevelUpdateShouldOnlyChangeSevereLevelWithOceanBaseCompatibleSql() throws Exception {
        String xml = StreamUtils.copyToString(
                new ClassPathResource("mapper/tr/DictConclusionMapper.xml").getInputStream(),
                StandardCharsets.UTF_8
        );
        String update = updateBlock(xml, "updateSevereLevel");

        assertTrue(update.contains("set ID_SevereLevel = #{idSeverelevel}"));
        assertTrue(update.contains("where ID_Conclusion = #{idConclusion}"));
        assertFalse(update.contains("<if"));
        assertFalse(update.toLowerCase().contains("isnull("));
        assertFalse(update.toLowerCase().contains("getdate()"));
    }

    private String updateBlock(String xml, String updateId) {
        int start = xml.indexOf("<update id=\"" + updateId + "\"");
        int end = xml.indexOf("</update>", start);
        return xml.substring(start, end);
    }
}
