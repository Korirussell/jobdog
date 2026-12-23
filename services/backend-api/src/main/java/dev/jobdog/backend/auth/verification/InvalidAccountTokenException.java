package dev.jobdog.backend.auth.verification;

public class InvalidAccountTokenException extends IllegalArgumentException {

    public InvalidAccountTokenException() {
        super("This link has expired or was already used. Request a new one.");
    }
}
