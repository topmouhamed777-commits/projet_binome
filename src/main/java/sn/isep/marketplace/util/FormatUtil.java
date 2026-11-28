package sn.isep.marketplace.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class FormatUtil {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatUtil() {}

    public static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0 FCFA";
        }
        DecimalFormatSymbols syms = new DecimalFormatSymbols(Locale.FRENCH);
        syms.setGroupingSeparator(' ');
        DecimalFormat df = new DecimalFormat("#,##0", syms);
        return df.format(montant) + " FCFA";
    }

    public static String formaterDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_FMT);
    }

    public static String formaterDate(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATE_FMT);
    }

    public static String formaterDateHeure(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATETIME_FMT);
    }
}
