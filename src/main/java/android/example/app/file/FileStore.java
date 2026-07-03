package android.example.app.file;

import android.example.app.exception.InvalidFileException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Slf4j
@Component
public class FileStore {

    @Value("${file.base-dir}")
    private String baseDir;

    // MultipartFile.transferTo(File)는 서블릿 Part.write(String)를 거치는데, 이때 상대 경로는
    // 프로세스 작업 디렉터리가 아니라 멀티파트 임시 저장 위치 기준으로 해석되어 실패한다.
    // 따라서 항상 절대 경로로 변환해서 넘겨야 한다.
    public String store(MultipartFile multipartFile, String subDir) throws IOException {
        String storeFileName = createStoreFileName(multipartFile.getOriginalFilename());
        Path targetDir = Paths.get(baseDir, subDir).toAbsolutePath().normalize();
        Files.createDirectories(targetDir);
        File dest = targetDir.resolve(storeFileName).toFile();
        multipartFile.transferTo(dest);
        return dest.getPath();
    }

    public void delete(String filePath) {
        File file = new File(filePath);
        if (file.exists() && !file.delete()) {
            log.warn("파일 삭제 실패: {}", filePath);
        }
    }

    private String createStoreFileName(String originalFilename) {
        return UUID.randomUUID() + "." + extractExt(originalFilename);
    }

    // 원본 파일명은 클라이언트가 임의로 지정할 수 있으므로, 디렉터리 구분자를 제거한 뒤
    // 영숫자 확장자만 허용해 경로 조작(예: "a.png/../../etc/passwd")을 원천 차단한다.
    private String extractExt(String originalFilename) {
        if (originalFilename == null) {
            throw new InvalidFileException("파일명이 없습니다.");
        }
        String baseName = originalFilename.replace('\\', '/');
        int slashPos = baseName.lastIndexOf('/');
        if (slashPos != -1) {
            baseName = baseName.substring(slashPos + 1);
        }
        int dotPos = baseName.lastIndexOf('.');
        if (dotPos == -1 || dotPos == baseName.length() - 1) {
            throw new InvalidFileException("확장자가 없는 파일입니다: " + originalFilename);
        }
        String ext = baseName.substring(dotPos + 1);
        if (!ext.matches("[a-zA-Z0-9]{1,10}")) {
            throw new InvalidFileException("허용되지 않는 파일 확장자입니다: " + ext);
        }
        return ext;
    }
}
