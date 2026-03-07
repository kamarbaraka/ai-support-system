package com.jaiagent.agent.db;

import com.jaiagent.agent.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class RepositoryManager {
	
	private static HikariDataSource dataSource;
    private static TicketRepository ticketRepository;
    private static TicketClassRepository ticketClassRepository;
    private static boolean initialized = false;

    private RepositoryManager() {} // Prevent instantiation

    public static synchronized void init() {
        if (initialized) return;

        // 1. Get the AppConfig we created earlier
        var config = AppConfig.getInstance();

        // 2. Initialize HikariCP
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(config.dbUrl());
        hikariConfig.setUsername(config.dbUser());
        hikariConfig.setPassword(config.dbPassword());
        
        // Performance tuning for PostgreSQL + Virtual Threads
        hikariConfig.setMaximumPoolSize(20); 
        hikariConfig.setMinimumIdle(5);
        hikariConfig.setPoolName("JAI-Pool");

        dataSource = new HikariDataSource(hikariConfig);

        // 3. Initialize Repositories
        ticketRepository = new TicketRepository(dataSource);
        ticketClassRepository = new TicketClassRepository(dataSource);

        initialized = true;
    }

    public static TicketRepository getTicketRepository() {
        checkInitialized();
        return ticketRepository;
    }

    public static TicketClassRepository getTicketClassRepository() {
        checkInitialized();
        return ticketClassRepository;
    }

    private static void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("RepositoryManager not initialized! Call init() first.");
        }
    }

    public static void shutdown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

}
