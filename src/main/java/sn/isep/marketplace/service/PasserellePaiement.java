package sn.isep.marketplace.service;

import java.math.BigDecimal;

public interface PasserellePaiement {
    record ResultatPaiement(boolean succes, String transactionId, String message) {}

    ResultatPaiement payer(String referenceCommande, BigDecimal montant, String modeTestCarte);
    boolean verifierStatut(String transactionId);
    boolean rembourser(String transactionId, BigDecimal montant);
    String getNomPasserelle();
}
