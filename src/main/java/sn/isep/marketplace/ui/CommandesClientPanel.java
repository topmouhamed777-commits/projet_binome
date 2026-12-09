package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.LivraisonService;
import sn.isep.marketplace.ui.impression.ApercuImpressionDialog;
import sn.isep.marketplace.ui.impression.DocumentPrintable;
import sn.isep.marketplace.util.FormatUtil;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CommandesClientPanel extends JPanel {
    private final CommandeService commandeService;
    private final LivraisonService livraisonService;

    private final DefaultTableModel modelCmd;
    private final JTable tableCmd;
    private final DefaultTableModel modelSc;
    private final JTable tableSc;
    private List<Commande> commandes = new ArrayList<>();

    public CommandesClientPanel(CommandeService commandeService, LivraisonService livraisonService) {
        this.commandeService = commandeService;
        this.livraisonService = livraisonService;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(ThemeUi.COULEUR_FOND);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(ThemeUi.titreSection("Mes Commandes & Suivi Colis"), BorderLayout.WEST);
        JButton btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> rafraichir());
        top.add(btnRefresh, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        modelCmd = new DefaultTableModel(new String[]{"ID", "Reference", "Date", "Statut", "Total", "Adresse"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableCmd = new JTable(modelCmd);
        tableCmd.setAutoCreateRowSorter(true);
        tableCmd.setRowHeight(24);
        tableCmd.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) afficherSousCommandes();
        });

        modelSc = new DefaultTableModel(new String[]{"ID Sous-Cmd", "Boutique", "Statut", "Sous-total", "Nb Lignes"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableSc = new JTable(modelSc);
        tableSc.setRowHeight(24);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tableCmd), new JScrollPane(tableSc));
        split.setDividerLocation(240);
        add(split, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setBackground(ThemeUi.COULEUR_CARTE);
        JButton btnPayer = ThemeUi.boutonPrimaire("Payer (Mode Test)");
        btnPayer.addActionListener(e -> payerSelection());
        JButton btnAnnuler = ThemeUi.boutonDanger("Annuler commande");
        btnAnnuler.addActionListener(e -> annulerSelection());
        JButton btnSuivi = new JButton("Suivre colis");
        btnSuivi.addActionListener(e -> suivreColis());
        JButton btnAvis = new JButton("Laisser un avis");
        btnAvis.addActionListener(e -> laisserAvis());
        JButton btnFacture = ThemeUi.boutonPrimaire("Apercu / Imprimer Facture");
        btnFacture.addActionListener(e -> imprimerFacture());

        actions.add(btnPayer);
        actions.add(btnAnnuler);
        actions.add(btnSuivi);
        actions.add(btnAvis);
        actions.add(btnFacture);
        add(actions, BorderLayout.SOUTH);
    }

    public void rafraichir() {
        if (!SessionContext.estConnecte()) {
            modelCmd.setRowCount(0);
            modelSc.setRowCount(0);
            return;
        }
        Long clientId = SessionContext.getUtilisateurConnecte().getId();
        new SwingWorker<List<Commande>, Void>() {
            @Override
            protected List<Commande> doInBackground() {
                return commandeService.listerCommandesClient(clientId, 50, 0);
            }

            @Override
            protected void done() {
                try {
                    commandes = get();
                    modelCmd.setRowCount(0);
                    for (Commande c : commandes) {
                        modelCmd.addRow(new Object[]{
                                c.getId(), c.getReference(), FormatUtil.formaterDateHeure(c.getDateCreation()),
                                c.getStatut(), FormatUtil.formaterMontant(c.getMontantTotal()), c.getAdresseLivraison()
                        });
                    }
                    modelSc.setRowCount(0);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CommandesClientPanel.this, ex);
                }
            }
        }.execute();
    }

    private Commande getCommandeSelectionnee() {
        int r = tableCmd.getSelectedRow();
        if (r < 0) return null;
        return commandes.get(tableCmd.convertRowIndexToModel(r));
    }

    private void afficherSousCommandes() {
        modelSc.setRowCount(0);
        Commande c = getCommandeSelectionnee();
        if (c == null) return;
        for (SousCommande sc : c.getSousCommandes()) {
            modelSc.addRow(new Object[]{
                    sc.getId(), sc.getNomBoutique(), sc.getStatut(),
                    FormatUtil.formaterMontant(sc.getSousTotal()), sc.getLignes().size()
            });
        }
    }

    private void payerSelection() {
        Commande c = getCommandeSelectionnee();
        if (c == null) return;
        new SwingWorker<Paiement, Void>() {
            @Override
            protected Paiement doInBackground() {
                return commandeService.payerCommande(c.getId(), "OK");
            }

            @Override
            protected void done() {
                try {
                    Paiement p = get();
                    JOptionPane.showMessageDialog(CommandesClientPanel.this,
                            "Paiement confirme ! Transaction : " + p.getTransactionId(), "Paiement", JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CommandesClientPanel.this, ex);
                }
            }
        }.execute();
    }

    private void annulerSelection() {
        Commande c = getCommandeSelectionnee();
        if (c == null || !SessionContext.estConnecte()) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Confirmer l'annulation de la commande " + c.getReference() + " ?",
                "Confirmation annulation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                commandeService.annulerCommande(SessionContext.getUtilisateurConnecte().getId(), c.getId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(CommandesClientPanel.this, "Commande annulee (et remboursee si payee).", "Annulation", JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CommandesClientPanel.this, ex);
                }
            }
        }.execute();
    }

    private void suivreColis() {
        Commande c = getCommandeSelectionnee();
        int rSc = tableSc.getSelectedRow();
        if (c == null || rSc < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez une commande puis une sous-commande.", "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        SousCommande sc = c.getSousCommandes().get(rSc);
        new SwingWorker<Optional<Expedition>, Void>() {
            @Override
            protected Optional<Expedition> doInBackground() {
                return livraisonService.suivreParSousCommande(sc.getId());
            }

            @Override
            protected void done() {
                try {
                    Optional<Expedition> expOpt = get();
                    if (expOpt.isEmpty()) {
                        JOptionPane.showMessageDialog(CommandesClientPanel.this, "Aucune expedition creee pour cette sous-commande.", "Suivi", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    Expedition exp = expOpt.get();
                    StringBuilder sb = new StringBuilder();
                    sb.append("Transporteur : ").append(exp.getTransporteur()).append("\n");
                    sb.append("Numero de suivi : ").append(exp.getNumeroSuivi()).append("\n\nHistorique :\n");
                    for (EvenementSuivi ev : exp.getEvenements()) {
                        sb.append("- ").append(FormatUtil.formaterDateHeure(ev.getDateEvenement()))
                                .append(" [").append(ev.getStatut()).append("] ").append(ev.getDescription()).append("\n");
                    }
                    JOptionPane.showMessageDialog(CommandesClientPanel.this, sb.toString(), "Suivi du colis", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CommandesClientPanel.this, ex);
                }
            }
        }.execute();
    }

    private void laisserAvis() {
        Commande c = getCommandeSelectionnee();
        int rSc = tableSc.getSelectedRow();
        if (c == null || rSc < 0 || !SessionContext.estConnecte()) {
            JOptionPane.showMessageDialog(this, "Selectionnez une commande puis une sous-commande livree.", "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        SousCommande sc = c.getSousCommandes().get(rSc);
        if (sc.getLignes().isEmpty()) return;
        LigneCommande lc = sc.getLignes().get(0);

        JComboBox<Integer> cbNote = new JComboBox<>(new Integer[]{5, 4, 3, 2, 1});
        JTextField txtComment = new JTextField(24);
        Object[] form = {"Produit : " + lc.getNomProduitSnapshot(), "Note (1-5) :", cbNote, "Commentaire :", txtComment};
        if (JOptionPane.showConfirmDialog(this, form, "Donner un avis", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                livraisonService.laisserAvis(SessionContext.getUtilisateurConnecte().getId(),
                        c.getId(), sc.getId(), lc.getId(), lc.getOffreId(), (Integer) cbNote.getSelectedItem(), txtComment.getText());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(CommandesClientPanel.this, "Merci pour votre avis !", "Avis enregistre", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CommandesClientPanel.this, ex);
                }
            }
        }.execute();
    }

    private void imprimerFacture() {
        Commande c = getCommandeSelectionnee();
        if (c == null) {
            JOptionPane.showMessageDialog(this, "Selectionnez une commande.", "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> infos = List.of(
                "Client : " + (SessionContext.estConnecte() ? SessionContext.getUtilisateurConnecte().getNom() : ""),
                "Adresse de livraison : " + c.getAdresseLivraison(),
                "Statut : " + c.getStatut()
        );
        String[] cols = {"Produit", "Vendeur", "Prix U.", "Qte", "Total"};
        List<String[]> lignes = new ArrayList<>();
        for (SousCommande sc : c.getSousCommandes()) {
            for (LigneCommande lc : sc.getLignes()) {
                lignes.add(new String[]{
                        lc.getNomProduitSnapshot(),
                        sc.getNomBoutique(),
                        FormatUtil.formaterMontant(lc.getPrixUnitaire()),
                        String.valueOf(lc.getQuantite()),
                        FormatUtil.formaterMontant(lc.getSousTotal())
                });
            }
        }
        List<String> totaux = List.of("TOTAL TTC A PAYER : " + FormatUtil.formaterMontant(c.getMontantTotal()));
        DocumentPrintable doc = new DocumentPrintable(
                "FACTURE CLIENT", c.getReference(), FormatUtil.formaterDate(c.getDateCreation()),
                infos, cols, lignes, totaux);
        new ApercuImpressionDialog(SwingUtilities.getWindowAncestor(this), "Facture " + c.getReference(), doc).setVisible(true);
    }
}
