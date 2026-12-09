package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Adresse;
import sn.isep.marketplace.modele.CatalogueOffreVue;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.PanierItem;
import sn.isep.marketplace.service.AuthService;
import sn.isep.marketplace.service.CatalogueService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.util.FormatUtil;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PanierPanel extends JPanel {
    private final PanierService panierService;
    private final CatalogueService catalogueService;
    private final CommandeService commandeService;
    private final AuthService authService;
    private final Runnable onCommandeCreee;

    private final DefaultTableModel model;
    private final JTable table;
    private final JComboBox<Adresse> cbAdresses = new JComboBox<>();
    private final JLabel lblTotal = new JLabel("Total : 0 FCFA");
    private List<PanierItem> itemsCourants = new ArrayList<>();

    public PanierPanel(PanierService panierService, CatalogueService catalogueService,
                       CommandeService commandeService, AuthService authService, Runnable onCommandeCreee) {
        this.panierService = panierService;
        this.catalogueService = catalogueService;
        this.commandeService = commandeService;
        this.authService = authService;
        this.onCommandeCreee = onCommandeCreee;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(ThemeUi.COULEUR_FOND);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(ThemeUi.titreSection("Mon Panier Multi-Vendeurs"), BorderLayout.WEST);
        JButton btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> rafraichir());
        top.add(btnRefresh, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        String[] cols = {"ID Offre", "Produit", "Boutique", "Prix unitaire", "Quantite", "Sous-total"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(2, 1, 6, 6));
        bottom.setBackground(ThemeUi.COULEUR_CARTE);
        bottom.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel adrPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        adrPanel.setOpaque(false);
        adrPanel.add(new JLabel("Adresse de livraison :"));
        adrPanel.add(cbAdresses);
        JButton btnAddAdr = new JButton("+ Nouvelle adresse");
        btnAddAdr.addActionListener(e -> ajouterAdresse());
        adrPanel.add(btnAddAdr);

        JPanel actPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actPanel.setOpaque(false);
        lblTotal.setFont(ThemeUi.POLICE_SOUS_TITRE);
        actPanel.add(lblTotal);
        actPanel.add(Box.createHorizontalStrut(15));
        JButton btnRetirer = ThemeUi.boutonDanger("Retirer ligne");
        btnRetirer.addActionListener(e -> retirerSelection());
        JButton btnValider = ThemeUi.boutonPrimaire("Valider et passer commande");
        btnValider.addActionListener(e -> validerCommande());
        actPanel.add(btnRetirer);
        actPanel.add(btnValider);

        bottom.add(adrPanel);
        bottom.add(actPanel);
        add(bottom, BorderLayout.SOUTH);
    }

    public void rafraichir() {
        if (!SessionContext.estConnecte()) {
            model.setRowCount(0);
            cbAdresses.removeAllItems();
            lblTotal.setText("Total : 0 FCFA");
            return;
        }
        Long clientId = SessionContext.getUtilisateurConnecte().getId();
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() {
                List<PanierItem> items = panierService.listerPanier(clientId);
                List<CatalogueOffreVue> vues = new ArrayList<>();
                for (PanierItem it : items) {
                    vues.add(catalogueService.consulterFicheOffre(it.getOffreId()).orElse(null));
                }
                List<Adresse> adresses = authService.listerAdresses(clientId);
                return new Object[]{items, vues, adresses};
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                try {
                    Object[] res = get();
                    itemsCourants = (List<PanierItem>) res[0];
                    List<CatalogueOffreVue> vues = (List<CatalogueOffreVue>) res[1];
                    List<Adresse> adresses = (List<Adresse>) res[2];

                    model.setRowCount(0);
                    BigDecimal total = BigDecimal.ZERO;
                    for (int i = 0; i < itemsCourants.size(); i++) {
                        PanierItem it = itemsCourants.get(i);
                        CatalogueOffreVue v = vues.get(i);
                        if (v != null) {
                            BigDecimal st = v.getPrix().multiply(BigDecimal.valueOf(it.getQuantite()));
                            total = total.add(st);
                            model.addRow(new Object[]{
                                    it.getOffreId(), v.getNomProduit(), v.getNomBoutique(),
                                    FormatUtil.formaterMontant(v.getPrix()), it.getQuantite(), FormatUtil.formaterMontant(st)
                            });
                        }
                    }
                    lblTotal.setText("Total : " + FormatUtil.formaterMontant(total));

                    cbAdresses.removeAllItems();
                    for (Adresse a : adresses) {
                        cbAdresses.addItem(a);
                    }
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(PanierPanel.this, ex);
                }
            }
        }.execute();
    }

    private void ajouterAdresse() {
        if (!SessionContext.estConnecte()) return;
        JTextField txtLib = new JTextField("Domicile");
        JTextField txtRue = new JTextField();
        JTextField txtVille = new JTextField("Dakar");
        JTextField txtTel = new JTextField();
        Object[] champs = {"Libelle:", txtLib, "Rue / Quartier:", txtRue, "Ville:", txtVille, "Telephone:", txtTel};
        int res = JOptionPane.showConfirmDialog(this, champs, "Nouvelle adresse de livraison", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                authService.ajouterAdresse(SessionContext.getUtilisateurConnecte().getId(),
                        txtLib.getText(), txtRue.getText(), txtVille.getText(), txtTel.getText(), true);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(PanierPanel.this, ex);
                }
            }
        }.execute();
    }

    private void retirerSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || !SessionContext.estConnecte()) return;
        Long offreId = itemsCourants.get(row).getOffreId();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                panierService.retirer(SessionContext.getUtilisateurConnecte().getId(), offreId);
                return null;
            }

            @Override
            protected void done() {
                rafraichir();
            }
        }.execute();
    }

    private void validerCommande() {
        if (!SessionContext.estConnecte()) return;
        Adresse adr = (Adresse) cbAdresses.getSelectedItem();
        if (adr == null) {
            JOptionPane.showMessageDialog(this, "Veuillez ajouter/selectionner une adresse de livraison.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Commande, Void>() {
            @Override
            protected Commande doInBackground() {
                return commandeService.validerPanier(SessionContext.getUtilisateurConnecte().getId(), adr.formaterComplet());
            }

            @Override
            protected void done() {
                try {
                    Commande cmd = get();
                    int choix = JOptionPane.showConfirmDialog(PanierPanel.this,
                            "Commande " + cmd.getReference() + " creee (" + cmd.getSousCommandes().size() + " vendeur(s), total "
                                    + FormatUtil.formaterMontant(cmd.getMontantTotal()) + ").\nVoulez-vous proceder au paiement en mode test maintenant ?",
                            "Paiement en ligne", JOptionPane.YES_NO_OPTION);
                    if (choix == JOptionPane.YES_OPTION) {
                        commandeService.payerCommande(cmd.getId(), "OK");
                        JOptionPane.showMessageDialog(PanierPanel.this, "Paiement accepte !", "Succes", JOptionPane.INFORMATION_MESSAGE);
                    }
                    rafraichir();
                    if (onCommandeCreee != null) onCommandeCreee.run();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(PanierPanel.this, ex);
                }
            }
        }.execute();
    }
}
