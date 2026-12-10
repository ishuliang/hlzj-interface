package com.hjk.init.hems.hemsinterface.service.sqlserver;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.ColumnMapRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.StatementCallback;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(prefix = "spring.datasource.sqlserver", name = "enabled", havingValue = "true")
public class SqlExecutionService {
    private final JdbcTemplate jdbcTemplate;

    public SqlExecutionService(@Qualifier("sqlServerJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> execute(String sql) {
        return jdbcTemplate.execute((StatementCallback<Map<String, Object>>) statement -> {
                boolean hasResultSet = statement.execute(sql);
                List<Map<String, Object>> rows = new ArrayList<>();
                int updateCount = -1;
                if (hasResultSet) {
                    try (ResultSet resultSet = statement.getResultSet()) {
                        ColumnMapRowMapper mapper = new ColumnMapRowMapper();
                        int rowNumber = 0;
                        while (resultSet.next()) {
                            rows.add(mapper.mapRow(resultSet, rowNumber++));
                        }
                    }
                } else {
                    updateCount = statement.getUpdateCount();
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("rows", rows);
                result.put("updateCount", updateCount);
                return result;
        });
    }
}
