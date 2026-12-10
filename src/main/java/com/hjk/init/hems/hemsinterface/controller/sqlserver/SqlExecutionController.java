package com.hjk.init.hems.hemsinterface.controller.sqlserver;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.service.sqlserver.SqlExecutionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/sqlserver")
@ConditionalOnProperty(prefix = "spring.datasource.sqlserver", name = "enabled", havingValue = "true")
public class SqlExecutionController {
    private final SqlExecutionService service;

    public SqlExecutionController(SqlExecutionService service) {
        this.service = service;
    }

    @PostMapping("/execute")
    public KangPingResponse<Map<String, Object>> execute(@RequestBody SqlRequest request) {
        if (request == null || request.getSql() == null || request.getSql().trim().isEmpty()) {
            return KangPingResponse.fail("sql不能为空");
        }
        return KangPingResponse.ok("SqlServer执行sql语句成功", service.execute(request.getSql()));
    }

    public static class SqlRequest {
        private String sql;

        public String getSql() {
            return sql;
        }

        public void setSql(String sql) {
            this.sql = sql;
        }
    }
}
