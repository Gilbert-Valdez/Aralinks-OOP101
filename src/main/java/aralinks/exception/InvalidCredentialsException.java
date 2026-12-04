package aralinks.exception;

public class InvalidCredentialsException extends AralinksException {
    public InvalidCredentialsException() {
        super("Wrong SR-Code or password.");
    }
}
