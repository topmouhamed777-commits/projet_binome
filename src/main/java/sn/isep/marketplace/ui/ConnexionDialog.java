package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ConnexionDialog extends JDialog {
    private final AuthService authService;
    private Utilisateur utilisateurConnecte;

    public ConnexionDialog(Window owner, AuthService authService) {
        super(owner, "Connexion / Inscription - ISEP Market", ModalityType.APPLICATION_MODAL);
        this.authService = authService;
        setSize(440, 390);
        setLocationRelativeTo(owner);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Se connecter", creerOngletConnexion());
        tabs.addTab("Creer un compte", creerOngletInscription());
        add(tabs);
    }

    private JPanel creerOngletConnexion() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtEmail = new JTextField(20);
        JPasswordField txtMdp = new JPasswordField(20);
        JLabel lblErr = new JLabel(" ");
        lblErr.setForeground(ThemeUi.COULEUR_DANGER);

        gbc.gridx = 0; gbc.gridy = 0; p.add(new JLabel("E-mail :"), gbc);
        gbc.gridx = 1; p.add(txtEmail, gbc);
        gbc.gridx = 0; gbc.gridy = 1; p.add(new JLabel("Mot de passe :"), gbc);
        gbc.gridx = 1; p.add(txtMdp, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2; p.add(lblErr, gbc);

        JButton btnCo = ThemeUi.boutonPrimaire("Connexion");
        btnCo.addActionListener(e -> {
            String email = txtEmail.getText().trim();
            String mdp = new String(txtMdp.getPassword());
            if (email.isEmpty() || mdp.isEmpty()) {
                lblErr.setText("Veuillez saisir votre e-mail et mot de passe.");
                return;
            }
            btnCo.setEnabled(false);
            new SwingWorker<Utilisateur, Void>() {
                @Override
                protected Utilisateur doInBackground() {
                    return authService.connecter(email, mdp);
                }

                @Override
                protected void done() {
                    btnCo.setEnabled(true);
                    try {
                        utilisateurConnecte = get();
                        dispose();
                    } catch (Exception ex) {
                        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                        lblErr.setText(c.getMessage());
                    }
                }
            }.execute();
        });

        gbc.gridy = 3;
        p.add(btnCo, gbc);
        return p;
    }

    private JPanel creerOngletInscription() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(12, 20, 12, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtNom = new JTextField(18);
        JTextField txtEmail = new JTextField(18);
        JTextField txtTel = new JTextField(18);
        JPasswordField txtMdp = new JPasswordField(18);
        JComboBox<Role> cbRole = new JComboBox<>(new Role[]{Role.CLIENT, Role.VENDEUR});
        JLabel lblErr = new JLabel(" ");
        lblErr.setForeground(ThemeUi.COULEUR_DANGER);

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r; p.add(new JLabel("Nom complet * :"), gbc);
        gbc.gridx = 1; p.add(txtNom, gbc); r++;
        gbc.gridx = 0; gbc.gridy = r; p.add(new JLabel("E-mail * :"), gbc);
        gbc.gridx = 1; p.add(txtEmail, gbc); r++;
        gbc.gridx = 0; gbc.gridy = r; p.add(new JLabel("Telephone :"), gbc);
        gbc.gridx = 1; p.add(txtTel, gbc); r++;
        gbc.gridx = 0; gbc.gridy = r; p.add(new JLabel("Mot de passe * :"), gbc);
        gbc.gridx = 1; p.add(txtMdp, gbc); r++;
        gbc.gridx = 0; gbc.gridy = r; p.add(new JLabel("Profil :"), gbc);
        gbc.gridx = 1; p.add(cbRole, gbc); r++;
        gbc.gridx = 0; gbc.gridy = r; gbc.gridwidth = 2; p.add(lblErr, gbc); r++;

        JButton btnInscrire = ThemeUi.boutonPrimaire("Creer mon compte");
        btnInscrire.addActionListener(e -> {
            String nom = txtNom.getText().trim();
            String email = txtEmail.getText().trim();
            String tel = txtTel.getText().trim();
            String mdp = new String(txtMdp.getPassword());
            Role role = (Role) cbRole.getSelectedItem();

            if (nom.isEmpty() || !email.contains("@") || mdp.length() < 6) {
                lblErr.setText("Nom, e-mail valide et mot de passe (6+ car.) requis.");
                return;
            }
            btnInscrire.setEnabled(false);
            new SwingWorker<Utilisateur, Void>() {
                @Override
                protected Utilisateur doInBackground() {
                    authService.inscrire(nom, email, mdp, tel, role);
                    return authService.connecter(email, mdp);
                }

                @Override
                protected void done() {
                    btnInscrire.setEnabled(true);
                    try {
                        utilisateurConnecte = get();
                        dispose();
                    } catch (Exception ex) {
                        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                        lblErr.setText(c.getMessage());
                    }
                }
            }.execute();
        });
        gbc.gridy = r;
        p.add(btnInscrire, gbc);
        return p;
    }

    public Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }
}
