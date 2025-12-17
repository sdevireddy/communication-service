package com.zen.communication.config;

import javax.sql.DataSource;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.sql.Connection;
import java.sql.SQLException;

@SuppressWarnings("rawtypes")
@Component
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider<String> {
    private static final Logger logger = LoggerFactory.getLogger(MultiTenantConnectionProviderImpl.class);

    private final DataSource datasource;

    public MultiTenantConnectionProviderImpl(DataSource dataSource) {
        this.datasource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return datasource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        logger.info("*** MultiTenantConnectionProvider - Get connection for tenant: {}", tenantIdentifier);
        System.out.println("*** MultiTenantConnectionProvider - Switching to schema: " + tenantIdentifier);
        final Connection connection = getAnyConnection();
        try {
            System.out.println("*** MultiTenantConnectionProvider - Executing USE " + tenantIdentifier);
            connection.createStatement().execute("USE " + tenantIdentifier);
            System.out.println("*** MultiTenantConnectionProvider - Successfully switched to schema: " + tenantIdentifier);
            return connection;
        } catch (SQLException e) {
            System.err.println("*** MultiTenantConnectionProvider - ERROR switching to schema " + tenantIdentifier + ": " + e.getMessage());
            connection.close();
            throw e;
        }
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        logger.info("Release connection for tenant {}", tenantIdentifier);
        String DEFAULT_TENANT = "public";
        connection.setSchema(DEFAULT_TENANT);
        releaseAnyConnection(connection);
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public boolean isUnwrappableAs(Class aClass) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> aClass) {
        return null;
    }

    /**
     * Get DataSource for a specific tenant (used by TenantSchemaValidator)
     */
    public DataSource selectDataSource(String tenantIdentifier) {
        // For now, return the same datasource since we're using schema switching
        // In a true multi-datasource setup, this would return tenant-specific datasources
        return datasource;
    }
}
