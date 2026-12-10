package com.hjk.init.hems.hemsinterface.service.sqlserver;

import org.junit.Before;
import org.junit.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.StatementCallback;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SqlExecutionServiceTest {
    private SqlExecutionService service;

    @Before
    public void setUp() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.execute(any(StatementCallback.class))).thenAnswer(invocation -> {
            StatementCallback<?> callback = invocation.getArgument(0);
            Statement statement = mock(Statement.class);
            ResultSet resultSet = singleRowResultSet();
            when(statement.execute("INSERT INTO sample VALUES (1, 'demo')")).thenReturn(false);
            when(statement.getUpdateCount()).thenReturn(1);
            when(statement.execute("SELECT id, name FROM sample")).thenReturn(true);
            when(statement.getResultSet()).thenReturn(resultSet);
            return callback.doInStatement(statement);
        });
        service = new SqlExecutionService(jdbcTemplate);
    }

    @Test
    public void returnsRowsForQueriesAndUpdateCountForWrites() {
        Map<String, Object> insertResult = service.execute("INSERT INTO sample VALUES (1, 'demo')");

        assertThat(insertResult.get("updateCount")).isEqualTo(1);
        Map<String, Object> queryResult = service.execute("SELECT id, name FROM sample");
        List<?> rows = (List<?>) queryResult.get("rows");

        assertThat(rows).hasSize(1);
        Map<?, ?> row = (Map<?, ?>) rows.get(0);
        assertThat(row.get("ID")).isEqualTo(1);
        assertThat(row.get("NAME")).isEqualTo("demo");
        assertThat(queryResult.get("updateCount")).isEqualTo(-1);
    }

    private ResultSet singleRowResultSet() {
        ResultSet resultSet = mock(ResultSet.class);
        java.sql.ResultSetMetaData metadata = mock(java.sql.ResultSetMetaData.class);
        try {
            when(resultSet.next()).thenReturn(true, false);
            when(resultSet.getMetaData()).thenReturn(metadata);
            when(metadata.getColumnCount()).thenReturn(2);
            when(metadata.getColumnLabel(1)).thenReturn("ID");
            when(metadata.getColumnLabel(2)).thenReturn("NAME");
            when(resultSet.getObject(1)).thenReturn(1);
            when(resultSet.getObject(2)).thenReturn("demo");
            return resultSet;
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

}
