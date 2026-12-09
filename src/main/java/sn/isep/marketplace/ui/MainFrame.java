package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.*;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainFrame extends JFrame {
    private final AuthService authService = new AuthService();
    private final BoutiqueService boutiqueService = new BoutiqueService();
    private final CatalogueService catalogueService = new CatalogueService();
    private final PanierService panierService = new PanierService();
    private final CommandeService commandeService = new CommandeService();
    private final LivraisonService livraisonService = new LivraisonService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel centerPanel = new JPanel(cardLayout);

    private final CataloguePanel cataloguePanel;
    private final PanierPanel panierPanel;
    private final CommandesClientPanel commandesClientPanel;
    private final VendeurPanel vendeurPanel;
    private final AdminPanel adminPanel;

    private final JLabel lblUtilisateur = new JLabel("Mode Visiteur");
    private final JButton btnConnexion = ThemeUi.boutonPrimaire("Connexion / Inscription");
    private final JButton btnPanier = ThemeUi.boutonMenu("Mon Panier");
    private final JButton btnCommandes = ThemeUi.boutonMenu("Mes Commandes");
    private final JButton btnVendeur = ThemeUi.boutonMenu("Espace Vendeur");
    private final JButton btnAdmin = ThemeUi.boutonMenu("Espace Administrateur");

    public MainFrame() {
        super("ISEP Market - Place de Marche Multi-Vendeurs");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        cataloguePanel = new CataloguePanel(catalogueService, panierService, livraisonService, this::allerAuPanier);
        panierPanel = new PanierPanel(panierService, catalogueService, commandeService, authService, this::allerAuxCommandes);
        commandesClientPanel = new CommandesClientPanel(commandeService, livraisonService);
        vendeurPanel = new VendeurPanel(boutiqueService, catalogueService, commandeService, livraisonService);
        adminPanel = new AdminPanel(boutiqueService, catalogueService);

        centerPanel.add(cataloguePanel, "CATALOGUE");
        centerPanel.add(panierPanel, "PANIER");
        centerPanel.add(commandesClientPanel, "COMMANDES");
        centerPanel.add(vendeurPanel, "VENDEUR");
        centerPanel.add(adminPanel, "ADMIN");

        add(creerMenuLateral(), BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        mettreAJourMenuSelonSession();
    }

    private JPanel creerMenuLateral() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBackground(ThemeUi.COULEUR_PRIMAIRE);
        sidebar.setBorder(new EmptyBorder(16, 12, 16, 12));

        JLabel logo = new JLabel("ISEP MARKET");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        logo.setForeground(Color.WHITE);
        sidebar.add(logo);
        sidebar.add(Box.createVerticalStrut(4));

        lblUtilisateur.setForeground(new Color(220, 240, 235));
        lblUtilisateur.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sidebar.add(lblUtilisateur);
        sidebar.add(Box.createVerticalStrut(18));

        JButton btnCatalogue = ThemeUi.boutonMenu("Catalogue Produits");
        btnCatalogue.addActionListener(e -> {
            cataloguePanel.chargerCategories();
            cataloguePanel.chargerResultats();
            cardLayout.show(centerPanel, "CATALOGUE");
        });
        sidebar.add(btnCatalogue);
        sidebar.add(Box.createVerticalStrut(6));

        btnPanier.addActionListener(e -> allerAuPanier());
        sidebar.add(btnPanier);
        sidebar.add(Box.createVerticalStrut(6));

        btnCommandes.addActionListener(e -> allerAuxCommandes());
        sidebar.add(btnCommandes);
        sidebar.add(Box.createVerticalStrut(6));

        btnVendeur.addActionListener(e -> {
            vendeurPanel.rafraichir();
            cardLayout.show(centerPanel, "VENDEUR");
        });
        sidebar.add(btnVendeur);
        sidebar.add(Box.createVerticalStrut(6));

        btnAdmin.addActionListener(e -> {
            adminPanel.rafraichir();
            cardLayout.show(centerPanel, "ADMIN");
        });
        sidebar.add(btnAdmin);

        sidebar.add(Box.createVerticalGlue());

        btnConnexion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnConnexion.addActionListener(e -> gererConnexion());
        sidebar.add(btnConnexion);

        return sidebar;
    }

    private void allerAuPanier() {
        panierPanel.rafraichir();
        cardLayout.show(centerPanel, "PANIER");
    }

    private void allerAuxCommandes() {
        commandesClientPanel.rafraichir();
        cardLayout.show(centerPanel, "COMMANDES");
    }

    private void gererConnexion() {
        if (SessionContext.estConnecte()) {
            authService.deconnecter();
            mettreAJourMenuSelonSession();
            cardLayout.show(centerPanel, "CATALOGUE");
            return;
        }
        ConnexionDialog dlg = new ConnexionDialog(this, authService);
        dlg.setVisible(true);
        mettreAJourMenuSelonSession();
    }

    private void mettreAJourMenuSelonSession() {
        Utilisateur u = SessionContext.getUtilisateurConnecte();
        if (u == null) {
            lblUtilisateur.setText("Mode Visiteur (non connecte)");
            btnConnexion.setText("Connexion / Inscription");
            btnPanier.setVisible(false);
            btnCommandes.setVisible(false);
            btnVendeur.setVisible(false);
            btnAdmin.setVisible(false);
        } else {
            lblUtilisateur.setText(u.getNom() + " [" + u.getRole() + "]");
            btnConnexion.setText("Se deconnecter");
            btnPanier.setVisible(true);
            btnCommandes.setVisible(true);
            btnVendeur.setVisible(u.getRole() == Role.VENDEUR || u.getRole() == Role.CLIENT);
            btnAdmin.setVisible(u.getRole() == Role.ADMIN);
        }
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
