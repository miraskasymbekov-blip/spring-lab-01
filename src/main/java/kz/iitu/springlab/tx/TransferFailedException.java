package kz.iitu.springlab.tx;

/** Checked exception: by default Spring does NOT roll back a transaction on it. */
public class TransferFailedException extends Exception {

    public TransferFailedException(String message) {
        super(message);
    }
}
