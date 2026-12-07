package sn.isep.marketplace.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class ThemeUi {
    public static final Color COULEUR_PRIMAIRE = new Color(15, 92, 77);
    public static final Color COULEUR_PRIMAIRE_FONCE = new Color(10, 66, 55);
    public static final Color COULEUR_ACCENT = new Color(217, 119, 6);
    public static final Color COULEUR_FOND = new Color(245, 247, 248);
    public static final Color COULEUR_CARTE = Color.WHITE;
    public static final Color COULEUR_DANGER = new Color(185, 28, 28);

    public static final Font POLICE_TITRE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font POLICE_SOUS_TITRE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font POLICE_NORMALE = new Font("Segoe UI", Font.PLAIN, 13);

    private ThemeUi() {}

    public static JButton boutonPrimaire(String texte) {
        JButton btn = new JButton(texte);
        btn.setBackground(COULEUR_PRIMAIRE);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(7, 14, 7, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton boutonDanger(String texte) {
        JButton btn = new JButton(texte);
        btn.setBackground(COULEUR_DANGER);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(7, 14, 7, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton boutonMenu(String texte) {
        JButton btn = new JButton(texte);
        btn.setBackground(COULEUR_PRIMAIRE_FONCE);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(10, 14, 10, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JLabel titreSection(String texte) {
        JLabel lbl = new JLabel(texte);
        lbl.setFont(POLICE_TITRE);
        lbl.setForeground(COULEUR_PRIMAIRE_FONCE);
        return lbl;
    }

    public static void afficherErreur(Component parent, Throwable ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        JOptionPane.showMessageDialog(parent, cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
