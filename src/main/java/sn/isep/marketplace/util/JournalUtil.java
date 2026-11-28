package sn.isep.marketplace.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class JournalUtil {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private JournalUtil() {}

    public static void logAlerteStock(String message) {
        ecrire(ConfigManager.get("alerte.log.path", "logs/alertes.log"), "[ALERTE STOCK] " + message);
    }

    public static void logNotification(String destinataire, String sujet, String message) {
        ecrire(ConfigManager.get("notif.log.path", "logs/notifications.log"),
                "[NOTIF -> " + destinataire + "] " + sujet + " : " + message);
    }

    private static synchronized void ecrire(String chemin, String ligne) {
        try {
            Path p = Path.of(chemin);
            if (p.getParent() != null) {
                Files.createDirectories(p.getParent());
            }
            String horodate = LocalDateTime.now().format(FMT) + " " + ligne + System.lineSeparator();
            Files.writeString(p, horodate, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
