package kz.iitu.springlab.security;

import java.util.List;

/** A token was requested with a scope this server does not know. */
public class InvalidScopeException extends RuntimeException {

    private final List<String> scopes;

    public InvalidScopeException(List<String> scopes) {
        super("Unknown scope: " + String.join(", ", scopes));
        this.scopes = scopes;
    }

    public List<String> getScopes() {
        return scopes;
    }
}
