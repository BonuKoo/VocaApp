package android.example.app.exception;

public class InvalidBulkDataRequestException extends RuntimeException {
    public InvalidBulkDataRequestException(String message) {
        super(message);
    }
}
