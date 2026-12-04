package aralinks.exception;

public class ClassFullException extends AralinksException {
    public ClassFullException(int taken, int max) {
        super("No slots left (" + taken + "/" + max + "). Choose another class.");
    }
}
