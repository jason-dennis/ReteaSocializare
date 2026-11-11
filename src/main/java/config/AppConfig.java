package config;

import exceptions.ConfigurationException;
import repository.StorageType;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Properties;

/**
 * Application settings, read from a properties file on the classpath.
 * Every value is required; a missing or unknown value produces a ConfigurationException.
 */
public class AppConfig {
    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    /**
     * Loads the configuration from a properties file on the classpath.
     *
     * @param resourceName the name of the file, for example "config.properties"
     * @return the loaded configuration
     * @throws ConfigurationException if the file cannot be found or read
     */
    public static AppConfig load(String resourceName) {
        Properties properties = new Properties();
        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new ConfigurationException("Configuration file '" + resourceName + "' was not found.");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new ConfigurationException("Could not read configuration file '" + resourceName + "': " + e.getMessage());
        }
        return new AppConfig(properties);
    }

    /**
     * Returns the value of a required setting.
     *
     * @param key the name of the setting
     * @return the value, without leading and trailing spaces
     * @throws ConfigurationException if the setting is missing or empty
     */
    public String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Missing value for '" + key + "' in the configuration file.");
        }
        return value.trim();
    }

    /**
     * Returns the type of persistence.
     *
     * @return the repository type
     * @throws ConfigurationException if the value is missing or unknown
     */
    public StorageType getStorageType() {
        String value = getRequired("repository.type");
        try {
            return StorageType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ConfigurationException("Unknown repository type '" + value
                    + "'. Allowed values: " + Arrays.toString(StorageType.values()) + ".");
        }
    }
}