package org.devcorner.accountapi;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SchemaSqlTest {

    @Test
    void springExecutesFunctionAsOneStatement() throws Exception {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.getUpdateCount()).thenReturn(-1);

        ScriptUtils.executeSqlScript(connection, new ClassPathResource("schema.sql"));

        var statements = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(statement, times(9)).execute(statements.capture());
        assertThat(statements.getAllValues().get(2))
                .startsWith("CREATE OR REPLACE FUNCTION update_tables_count()")
                .contains("RETURN NEW;", "RETURN OLD;", "END IF;", "RETURN NULL;", "END;")
                .endsWith("'");
    }
}