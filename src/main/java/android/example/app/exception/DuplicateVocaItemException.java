package android.example.app.exception;

public class DuplicateVocaItemException extends RuntimeException {
  public DuplicateVocaItemException(String word, Long vocaBookId) {
    super(String.format("이미 해당 단어장에 등록된 단어입니다. word=%s, vocaBookId=%d", word, vocaBookId));
  }}
