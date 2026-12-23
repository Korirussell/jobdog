package dev.jobdog.backend.auth.social;

public class UnverifiedSocialEmailException extends RuntimeException {

    public UnverifiedSocialEmailException(String provider) {
        super(provider + " did not confirm a verified email address");
    }
}
