package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.service.BoutiqueService;
import sn.isep.marketplace.service.CatalogueService;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AdminPanel extends JPanel {
    private final BoutiqueService boutiqueService;
    private final CatalogueService catalogueService;

    private final DefaultTableModel modelBoutiques;
    private final JTable tableBoutiques;
    private final DefaultTableModel modelCats;
    private final JTable tableCats;

    private List<Boutique> boutiques = new ArrayList<>();
    private List<Categorie> categories = new ArrayList<>();
    private final JLabel lblKpi = new JLabel("Tableau de bord Administrateur");

    public AdminPanel(BoutiqueService boutiqueService, CatalogueService catalogueService) {
        this.boutiqueService = boutiqueService;
        this.catalogueService = catalogueService;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(ThemeUi.COULEUR_FOND);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(ThemeUi.titreSection("Espace Administrateur"), BorderLayout.WEST);
        lblKpi.setFont(ThemeUi.POLICE_SOUS_TITRE);
        top.add(lblKpi, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Onglet Boutiques
        JPanel pBoutiques = new JPanel(new BorderLayout(8, 8));
        modelBoutiques = new DefaultTableModel(new String[]{"ID", "Nom", "Statut", "Reversement", "Commission (%)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableBoutiques = new JTable(modelBoutiques);
        tableBoutiques.setAutoCreateRowSorter(true);
        tableBoutiques.setRowHeight(24);
        pBoutiques.add(new JScrollPane(tableBoutiques), BorderLayout.CENTER);

        JPanel actB = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnValider = ThemeUi.boutonPrimaire("Valider boutique");
        btnValider.addActionListener(e -> changerStatut(StatutBoutique.VALIDEE));
        JButton btnSuspendre = ThemeUi.boutonDanger("Suspendre boutique");
        btnSuspendre.addActionListener(e -> changerStatut(StatutBoutique.SUSPENDUE));
        JButton btnCommB = new JButton("Taux commission");
        btnCommB.addActionListener(e -> definirCommissionBoutique());
        JButton btnRefB = new JButton("Actualiser");
        btnRefB.addActionListener(e -> rafraichir());
        actB.add(btnValider);
        actB.add(btnSuspendre);
        actB.add(btnCommB);
        actB.add(btnRefB);
        pBoutiques.add(actB, BorderLayout.SOUTH);
        tabs.addTab("Moderation Boutiques", pBoutiques);

        // Onglet Categories
        JPanel pCats = new JPanel(new BorderLayout(8, 8));
        modelCats = new DefaultTableModel(new String[]{"ID", "Nom", "Parent ID", "Commission (%)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableCats = new JTable(modelCats);
        tableCats.setRowHeight(24);
        pCats.add(new JScrollPane(tableCats), BorderLayout.CENTER);

        JPanel actC = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnAddCat = ThemeUi.boutonPrimaire("+ Nouvelle categorie");
        btnAddCat.addActionListener(e -> ajouterCategorie());
        JButton btnCommC = new JButton("Modifier commission");
        btnCommC.addActionListener(e -> definirCommissionCategorie());
        actC.add(btnAddCat);
        actC.add(btnCommC);
        pCats.add(actC, BorderLayout.SOUTH);
        tabs.addTab("Categories & Commissions", pCats);

        add(tabs, BorderLayout.CENTER);
    }

    public void rafraichir() {
        if (!SessionContext.estConnecte()) return;
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() {
                List<Boutique> b = boutiqueService.listerToutes(50, 0);
                List<Categorie> c = catalogueService.listerCategories();
                return new Object[]{b, c};
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                try {
                    Object[] res = get();
                    boutiques = (List<Boutique>) res[0];
                    categories = (List<Categorie>) res[1];

                    long enAttente = boutiques.stream().filter(b -> b.getStatut() == StatutBoutique.EN_ATTENTE).count();
                    lblKpi.setText("Boutiques en attente : " + enAttente + " | Total : " + boutiques.size());

                    modelBoutiques.setRowCount(0);
                    for (Boutique b : boutiques) {
                        modelBoutiques.addRow(new Object[]{
                                b.getId(), b.getNom(), b.getStatut(), b.getCoordonneesReversement(),
                                b.getTauxCommission() != null ? b.getTauxCommission() + "%" : "Defaut/Cat"
                        });
                    }
                    modelCats.setRowCount(0);
                    for (Categorie c : categories) {
                        modelCats.addRow(new Object[]{
                                c.getId(), c.getNom(), c.getParentId(),
                                c.getTauxCommission() != null ? c.getTauxCommission() + "%" : "Defaut (10%)"
                        });
                    }
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(AdminPanel.this, ex);
                }
            }
        }.execute();
    }

    private Boutique getBoutiqueSelectionnee() {
        int r = tableBoutiques.getSelectedRow();
        if (r < 0) return null;
        return boutiques.get(tableBoutiques.convertRowIndexToModel(r));
    }

    private void changerStatut(StatutBoutique cible) {
        Boutique b = getBoutiqueSelectionnee();
        if (b == null) return;
        if (cible == StatutBoutique.SUSPENDUE) {
            int ok = JOptionPane.showConfirmDialog(this,
                    "Suspendre la boutique " + b.getNom() + " ? Toutes ses offres seront desactivees.",
                    "Confirmation", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                boutiqueService.changerStatutBoutique(SessionContext.getUtilisateurConnecte(), b.getId(), cible);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(AdminPanel.this, ex);
                }
            }
        }.execute();
    }

    private void definirCommissionBoutique() {
        Boutique b = getBoutiqueSelectionnee();
        if (b == null) return;
        String val = JOptionPane.showInputDialog(this, "Taux commission (%) pour " + b.getNom() + " :", "12.00");
        if (val == null) return;
        BigDecimal taux;
        try {
            taux = new BigDecimal(val.trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Taux de commission invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                boutiqueService.definirTauxCommissionBoutique(SessionContext.getUtilisateurConnecte(), b.getId(), taux);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(AdminPanel.this, ex);
                }
            }
        }.execute();
    }

    private void ajouterCategorie() {
        JTextField txtNom = new JTextField();
        JTextField txtParent = new JTextField();
        JTextField txtTaux = new JTextField();
        Object[] champs = {"Nom *:", txtNom, "ID Categorie parente (optionnel):", txtParent, "Taux commission % (optionnel):", txtTaux};
        if (JOptionPane.showConfirmDialog(this, champs, "Nouvelle categorie", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Long parentId;
        BigDecimal taux;
        try {
            parentId = txtParent.getText().isBlank() ? null : Long.parseLong(txtParent.getText().trim());
            taux = txtTaux.getText().isBlank() ? null : new BigDecimal(txtTaux.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "ID parent ou taux invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                catalogueService.creerCategorie(SessionContext.getUtilisateurConnecte(), txtNom.getText(), parentId, taux);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(AdminPanel.this, ex);
                }
            }
        }.execute();
    }

    private void definirCommissionCategorie() {
        int r = tableCats.getSelectedRow();
        if (r < 0) return;
        Categorie c = categories.get(tableCats.convertRowIndexToModel(r));
        String val = JOptionPane.showInputDialog(this, "Taux commission (%) pour " + c.getNom() + " :", "8.00");
        if (val == null) return;
        BigDecimal taux;
        try {
            taux = new BigDecimal(val.trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Taux de commission invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                catalogueService.definirCommissionCategorie(SessionContext.getUtilisateurConnecte(), c.getId(), taux);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(AdminPanel.this, ex);
                }
            }
        }.execute();
    }
}
