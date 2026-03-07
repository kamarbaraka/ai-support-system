package com.jaiagent.agent.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

public record AppConfig(
    String dbUrl,
    String dbUser,
    String dbPassword,
    String dbSchema,
    String mailHost,
    int mailPort,
    String mailUser,
    String mailPassword
) {
    private static AppConfig instance;

    public static void load() {
        if (instance != null) return;

        Properties props = new Properties();
        
        // 1. Determine the source without reassigning a single variable
        InputStream inputStream = Thread.currentThread().getContextClassLoader().getResourceAsStream("application.properties");
        if (inputStream == null) {
            inputStream = AppConfig.class.getResourceAsStream("/application.properties");
        }

        // 2. Use the effectively final variable in try-with-resources
        try (InputStream is = inputStream) {
            if (is == null) {
                String classpath = System.getProperty("java.class.path");
                throw new IllegalStateException("application.properties not found! \nClasspath: " + classpath);
            }
            
            props.load(is);

            // 3. Map properties to the record instance
            instance = new AppConfig(
                props.getProperty("db.url"),
                props.getProperty("db.user"),
                props.getProperty("db.password"),
                props.getProperty("db.schema", "public"),
                props.getProperty("mail.host"),
                Integer.parseInt(props.getProperty("mail.port", "587")),
                props.getProperty("mail.user"),
                props.getProperty("mail.password")
            );

        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load application.properties", e);
        }
    }

    public static AppConfig getInstance() {
        if (instance == null) {
            // Self-healing: try to load if someone forgot to call load()
            load(); 
        }
        return instance;
    }
}