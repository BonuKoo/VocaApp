package android.example.app.exception;

public class AccountInUseException extends RuntimeException {
    public AccountInUseException(Long accountId) {
        super("생성한 단어장이 있는 계정은 삭제할 수 없습니다. id=" + accountId);
    }
}
