package org.example.utils;

import java.io.InputStream;
import java.util.Properties;

public class ConfigReader {
    private static final Properties prop = new Properties();
    private static boolean loaded = false;

    private ConfigReader() {}

    public static synchronized void loadProperties() {
        if (loaded) return;

        try (InputStream is = ConfigReader.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new RuntimeException("config.properties not found in classpath. Make sure it is in src/test/resources.");
            }
            prop.load(is);
            loaded = true;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config.properties from classpath", e);
        }
    }

    public static String getProperty(String key) {
        if (!loaded) loadProperties();

        String value = prop.getProperty(key);
        if (value == null) {
            throw new RuntimeException("Missing property in config.properties: " + key);
        }
        return value.trim();
    }
}
