package sn.isep.marketplace.exception;

public class MetierException extends RuntimeException {
    public MetierException(String message) {
        super(message);
    }

    public MetierException(String message, Throwable cause) {
        super(message, cause);
    }
}
