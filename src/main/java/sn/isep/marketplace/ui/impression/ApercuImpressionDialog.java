package sn.isep.marketplace.ui.impression;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

public class ApercuImpressionDialog extends JDialog {

    public ApercuImpressionDialog(Window owner, String titre, DocumentPrintable document) {
        super(owner, "Apercu avant impression - " + titre, ModalityType.APPLICATION_MODAL);
        setSize(680, 760);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        JPanel pagePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                document.dessinerPage(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        pagePanel.setPreferredSize(new Dimension(595, 842));
        pagePanel.setBackground(Color.WHITE);

        JScrollPane scroll = new JScrollPane(pagePanel);
        add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnImprimer = new JButton("Imprimer / Enregistrer en PDF");
        btnImprimer.setBackground(new Color(15, 92, 77));
        btnImprimer.setForeground(Color.WHITE);
        btnImprimer.addActionListener(e -> lancerImpression(document));

        JButton btnFermer = new JButton("Fermer");
        btnFermer.addActionListener(e -> dispose());

        actions.add(btnImprimer);
        actions.add(btnFermer);
        add(actions, BorderLayout.SOUTH);
    }

    private void lancerImpression(DocumentPrintable document) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(document);
        if (job.printDialog()) {
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    job.print();
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(ApercuImpressionDialog.this,
                                "Document envoye a l'imprimante avec succes.", "Impression", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        if (!(cause instanceof PrinterException)) {
                            JOptionPane.showMessageDialog(ApercuImpressionDialog.this,
                                    "Erreur impression : " + cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                        } else {
                            JOptionPane.showMessageDialog(ApercuImpressionDialog.this,
                                    "Impression annulee ou impossible : " + cause.getMessage(), "Impression", JOptionPane.WARNING_MESSAGE);
                        }
                    }
                }
            }.execute();
        }
    }
}
