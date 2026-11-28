package sn.isep.marketplace.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigManager {
    private static final Properties PROPS = new Properties();

    static {
        charger();
    }

    private ConfigManager() {}

    public static void charger() {
        try (InputStream is = ConfigManager.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                PROPS.load(is);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de charger config.properties", e);
        }
        // Permet de surcharger par un config.properties externe (bonus deploiement)
        Path externe = Path.of("config.properties");
        if (Files.exists(externe)) {
            try (InputStream fis = new FileInputStream(externe.toFile())) {
                PROPS.load(fis);
            } catch (IOException ignored) {
            }
        }
    }

    public static String get(String key, String defaultVal) {
        return PROPS.getProperty(key, defaultVal);
    }

    public static int getInt(String key, int defaultVal) {
        String val = PROPS.getProperty(key);
        if (val == null || val.isBlank()) {
            return defaultVal;
        }
        return Integer.parseInt(val.trim());
    }

    public static BigDecimal getBigDecimal(String key, String defaultVal) {
        return new BigDecimal(PROPS.getProperty(key, defaultVal).trim());
    }
}
