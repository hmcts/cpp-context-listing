// From hmcts/cp-microservice-framework@release-17.104.0
// persistence/persistence-jdbc/src/test/java/uk/gov/justice/services/jdbc/persistence/PreparedStatementWrapperTest.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.jdbc.persistence;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.Is.is;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class PreparedStatementWrapperTest {

    @Mock
    private Connection connection;

    @Mock
    private PreparedStatement preparedStatement;

    @Mock
    private ResultSet resultSet;

    @Test
    public void shouldCloseConnectionWhenPreparedStatementCreationCausesException() throws SQLException {
        final String query = "someQuery";
        when(connection.prepareStatement(query)).thenThrow(new SQLException());
        try {
            PreparedStatementWrapper.valueOf(connection, query);
        } catch (Exception e) {

        }

        verify(connection).close();
    }

    @Test
    public void shouldCloseConnectionAndStatementWhenQueryExecutionThrowsException() throws SQLException {
        final String query = "someQuery2";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenThrow(new SQLException());
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        try {
            ps.executeQuery();
        } catch (Exception e) {

        }

        final InOrder inOrder = inOrder(preparedStatement, connection);
        inOrder.verify(preparedStatement).close();
        inOrder.verify(connection).close();
    }

    @Test
    public void shouldCloseConnectionStatementAndResultset() throws SQLException {
        final String query = "someQuery3";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);

        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        ps.executeQuery();

        ps.close();

        final InOrder inOrder = inOrder(resultSet, preparedStatement, connection);

        inOrder.verify(resultSet).close();
        inOrder.verify(preparedStatement).close();
        inOrder.verify(connection).close();
    }

    @Test
    public void shouldDelegateSetObjectMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 1;
        final Object obj = new Object();
        ps.setObject(parameterIndex, obj);

        verify(preparedStatement).setObject(parameterIndex, obj);
    }

    @Test
    public void shouldDelegateSetStringMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 2;
        final String str = "aaa";
        ps.setString(parameterIndex, str);

        verify(preparedStatement).setString(parameterIndex, str);
    }

    @Test
    public void shouldDelegateSetLongMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 2;
        final Long lng = 123l;
        ps.setLong(parameterIndex, lng);

        verify(preparedStatement).setLong(parameterIndex, lng);
    }

    @Test
    public void shouldDelegateSetIntMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 2;
        final Integer value = 123;
        ps.setInt(parameterIndex, value);

        verify(preparedStatement).setInt(parameterIndex, value);
    }

    @Test
    public void shouldDelegateSetBooleanMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 2;
        final Boolean bool = false;
        ps.setBoolean(parameterIndex, bool);

        verify(preparedStatement).setBoolean(parameterIndex, bool);
    }

    @Test
    public void shouldDelegateSetTimestampMethodCall() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 2;
        final Timestamp timestamp = Timestamp.valueOf(LocalDateTime.now());
        ps.setTimestamp(parameterIndex, timestamp);

        verify(preparedStatement).setTimestamp(parameterIndex, timestamp);
    }

    @Test
    public void shouldDelegateExecuteUpdateMethodCall() throws SQLException {
        final String query = "someQuery3";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        when(preparedStatement.executeUpdate()).thenReturn(4);


        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        assertThat(ps.executeUpdate(), is(4));
    }

    @Test
    public void shouldCloseStatementAndConnectionOnExceptionOnSetObject() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 1;
        final Object obj = new Object();
        doThrow(new SQLException()).when(preparedStatement).setObject(parameterIndex, obj);
        try {
            ps.setObject(parameterIndex, obj);
        } catch (Exception e) {

        }

        final InOrder inOrder = inOrder(preparedStatement, connection);
        inOrder.verify(preparedStatement).close();
        inOrder.verify(connection).close();
    }

    @Test
    public void shouldCloseStatementOnExceptionOnSetString() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 1;
        final String str = "aaa";
        doThrow(new SQLException()).when(preparedStatement).setString(parameterIndex, str);
        try {
            ps.setString(parameterIndex, str);
        } catch (Exception e) {

        }
        final InOrder inOrder = inOrder(preparedStatement, connection);
        inOrder.verify(preparedStatement).close();
        inOrder.verify(connection).close();


    }

    @Test
    public void shouldCloseStatementOnExceptionOnSetLong() throws SQLException {
        final String query = "dummy";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query);
        final int parameterIndex = 1;
        final Long lng = 5l;
        doThrow(new SQLException()).when(preparedStatement).setLong(parameterIndex, lng);
        try {
            ps.setLong(parameterIndex, lng);
        } catch (Exception e) {

        }
        final InOrder inOrder = inOrder(preparedStatement, connection);
        inOrder.verify(preparedStatement).close();
        inOrder.verify(connection).close();


    }

    @Test
    public void shouldSetFetchSizeIfNotInTransaction() throws SQLException {
        final String query = "someQuery3";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        when(preparedStatement.getConnection()).thenReturn(connection);

        when(connection.getAutoCommit()).thenReturn(true);

        try (final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query)) {
            ps.setFetchSize();
        }

        final InOrder inOrder = inOrder(resultSet, preparedStatement, connection);

        inOrder.verify(preparedStatement).setFetchSize(200);
        inOrder.verify(connection, never()).setAutoCommit(anyBoolean());
    }

    @Test
    public void shouldSetFetchSizeIfInTransaction() throws SQLException {
        final String query = "someQuery3";
        when(connection.prepareStatement(query)).thenReturn(preparedStatement);
        when(preparedStatement.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(false);

        try(final PreparedStatementWrapper ps = PreparedStatementWrapper.valueOf(connection, query)){
            ps.setFetchSize();
        }

        final InOrder inOrder = inOrder(resultSet, preparedStatement, connection);

        inOrder.verify(connection, never()).setAutoCommit(false);
        inOrder.verify(preparedStatement).setFetchSize(200);
    }

}
