package android.example.app.exception;

public class VocaItemInUseException extends RuntimeException {
  public VocaItemInUseException(Long vocaItemId) {
    super("하나 이상의 단어장에서 사용 중인 단어라 삭제할 수 없습니다. id=" + vocaItemId);
  }}
