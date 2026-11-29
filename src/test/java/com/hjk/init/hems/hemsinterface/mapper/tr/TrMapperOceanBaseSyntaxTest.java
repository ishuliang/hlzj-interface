package com.hjk.init.hems.hemsinterface.mapper.tr;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 校验 mapper/tr 下 XML 无 SQL Server 专有语法，确保 OceanBase/MySQL 兼容。
 */
class TrMapperOceanBaseSyntaxTest {

    private static final String TR_MAPPER_DIR = "src/main/resources/mapper/tr";

    @Test
    void trMapperXmlShouldNotContainSqlServerSyntax() throws Exception {
        Path dir = Paths.get(TR_MAPPER_DIR);
        if (!Files.exists(dir)) {
            return;
        }
        List<Path> xmlFiles = Files.walk(dir)
                .filter(p -> p.toString().endsWith(".xml"))
                .collect(Collectors.toList());

        for (Path xml : xmlFiles) {
            String content = new String(Files.readAllBytes(xml), "UTF-8");
            String lower = content.toLowerCase();
            assertThat(lower)
                    .as("%s 不应包含 ISNULL (应使用 COALESCE)", xml.getFileName())
                    .doesNotContain("isnull(");
            assertThat(lower)
                    .as("%s 不应包含 GETDATE() (应使用 NOW())", xml.getFileName())
                    .doesNotContain("getdate()");
            assertThat(content)
                    .as("%s 不应包含 dbo. 前缀", xml.getFileName())
                    .doesNotContain("dbo.");
            assertThat(lower)
                    .as("%s 不应包含 select top( (应使用 LIMIT)", xml.getFileName())
                    .doesNotContain("select top(");
            assertThat(content)
                    .as("%s 不应包含 '%%' + col + '%%' 拼接 (应使用 CONCAT)", xml.getFileName())
                    .doesNotContain("'%' +");
        }
    }
}
