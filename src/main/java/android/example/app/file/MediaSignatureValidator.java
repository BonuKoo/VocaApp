package android.example.app.file;

import android.example.app.domain.media.MediaType;

/**
 * 업로드된 파일의 앞부분 바이트(매직 넘버)를 확인해, 클라이언트가 보낸 Content-Type 헤더가
 * 실제 파일 내용과 일치하는지 검증한다. Content-Type은 클라이언트가 임의로 조작할 수 있으므로
 * 헤더만 믿고 저장/스트리밍하면 위장된 파일이 업로드될 수 있다.
 */
public final class MediaSignatureValidator {

    private MediaSignatureValidator() {
    }

    public static boolean matches(MediaType mediaType, byte[] header) {
        return switch (mediaType) {
            case VIDEO -> isMp4OrMov(header) || isWebmOrMkv(header);
            case AUDIO -> isMp3(header) || isWav(header) || isMp4OrMov(header); // m4a/aac도 ftyp 박스를 사용
            case IMAGE -> isJpeg(header) || isPng(header) || isWebp(header);
        };
    }

    private static boolean isMp4OrMov(byte[] h) {
        return h.length >= 8 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
    }

    private static boolean isWebmOrMkv(byte[] h) {
        return h.length >= 4
                && (h[0] & 0xFF) == 0x1A && (h[1] & 0xFF) == 0x45
                && (h[2] & 0xFF) == 0xDF && (h[3] & 0xFF) == 0xA3;
    }

    private static boolean isMp3(byte[] h) {
        if (h.length >= 3 && h[0] == 'I' && h[1] == 'D' && h[2] == '3') {
            return true;
        }
        return h.length >= 2 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xE0) == 0xE0;
    }

    private static boolean isWav(byte[] h) {
        return h.length >= 12
                && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'A' && h[10] == 'V' && h[11] == 'E';
    }

    private static boolean isJpeg(byte[] h) {
        return h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] h) {
        return h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
    }

    private static boolean isWebp(byte[] h) {
        return h.length >= 12
                && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
    }
}
