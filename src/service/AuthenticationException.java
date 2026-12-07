package service;

/** Thrown when a login or password change is refused (wrong password, inactive account...). */
public class AuthenticationException extends Exception {
    public AuthenticationException(String message) {
        super(message);
    }
}
