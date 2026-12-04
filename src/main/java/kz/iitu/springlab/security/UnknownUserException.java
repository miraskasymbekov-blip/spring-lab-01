package kz.iitu.springlab.security;

/** A token was requested for a username that is not in app_user. */
public class UnknownUserException extends RuntimeException {

    public UnknownUserException(String username) {
        super("No such user: " + username);
    }
}
