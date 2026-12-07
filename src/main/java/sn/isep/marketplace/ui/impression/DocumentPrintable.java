package sn.isep.marketplace.ui.impression;

import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.util.ArrayList;
import java.util.List;

public class DocumentPrintable implements Printable {
    private final String titreDocument;
    private final String numero;
    private final String date;
    private final List<String> infosEntete;
    private final String[] colonnes;
    private final List<String[]> lignes;
    private final List<String> totaux;

    public DocumentPrintable(String titreDocument, String numero, String date,
                             List<String> infosEntete, String[] colonnes,
                             List<String[]> lignes, List<String> totaux) {
        this.titreDocument = titreDocument;
        this.numero = numero;
        this.date = date;
        this.infosEntete = infosEntete != null ? infosEntete : new ArrayList<>();
        this.colonnes = colonnes != null ? colonnes : new String[0];
        this.lignes = lignes != null ? lignes : new ArrayList<>();
        this.totaux = totaux != null ? totaux : new ArrayList<>();
    }

    @Override
    public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2 = (Graphics2D) graphics;
        g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
        dessinerPage(g2, (int) pageFormat.getImageableWidth(), (int) pageFormat.getImageableHeight());
        return PAGE_EXISTS;
    }

    public void dessinerPage(Graphics2D g2, int width, int height) {
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, width, height);

        int margin = 24;
        int y = margin;

        // Bandeau plateforme
        g2.setColor(new Color(15, 92, 77));
        g2.fillRect(margin, y, width - 2 * margin, 38);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g2.drawString("ISEP MARKET - Place de Marche Multi-Vendeurs", margin + 12, y + 24);
        y += 54;

        // Titre & metadonnees
        g2.setColor(Color.BLACK);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g2.drawString(titreDocument, margin, y);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.drawString("Numero : " + numero + "   |   Date : " + date, margin, y + 18);
        y += 32;

        g2.setColor(new Color(200, 210, 210));
        g2.drawLine(margin, y, width - margin, y);
        y += 14;

        // Infos entete
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        for (String info : infosEntete) {
            g2.drawString(info, margin, y);
            y += 15;
        }
        y += 10;

        // Tableau des lignes
        if (colonnes.length > 0) {
            int tableW = width - 2 * margin;
            int colW = tableW / colonnes.length;
            g2.setColor(new Color(235, 242, 240));
            g2.fillRect(margin, y, tableW, 22);
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            for (int c = 0; c < colonnes.length; c++) {
                g2.drawString(colonnes[c], margin + c * colW + 4, y + 15);
            }
            y += 22;

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            for (String[] row : lignes) {
                g2.setColor(new Color(230, 230, 230));
                g2.drawLine(margin, y + 18, width - margin, y + 18);
                g2.setColor(Color.BLACK);
                for (int c = 0; c < Math.min(row.length, colonnes.length); c++) {
                    String val = row[c] != null ? row[c] : "";
                    if (val.length() > 28) val = val.substring(0, 25) + "...";
                    g2.drawString(val, margin + c * colW + 4, y + 13);
                }
                y += 20;
            }
        }

        y += 16;
        g2.setColor(new Color(15, 92, 77));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        for (String tot : totaux) {
            g2.drawString(tot, margin, y);
            y += 18;
        }

        // Pied de page
        g2.setColor(Color.GRAY);
        g2.setFont(new Font("Segoe UI", Font.ITALIC, 8));
        g2.drawString("Document genere par ISEP Market - Export PDF disponible via Microsoft Print to PDF", margin, height - 16);
    }
}
