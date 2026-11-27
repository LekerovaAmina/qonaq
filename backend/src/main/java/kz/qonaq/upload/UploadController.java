package kz.qonaq.upload;

import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Загрузка фото (анкеты, жалобы в парках). MVP: файлы на диске сервера в папке uploads/,
 * раздаются по /uploads/<имя>. Для продакшена — объектное хранилище (S3-совместимое).
 */
@RestController
@RequestMapping("/api/v1/uploads")
public class UploadController {
    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private final Path dir;

    public UploadController(@Value("${qonaq.upload-dir}") String dir) throws IOException {
        this.dir = Path.of(dir).toAbsolutePath();
        Files.createDirectories(this.dir);
    }

    @PostMapping(consumes = "multipart/form-data")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        UserPrincipal.current(); // только для вошедших
        if (file.isEmpty() || file.getContentType() == null || !TYPES.contains(file.getContentType()))
            throw ApiException.badRequest("BAD_FILE", "Нужна картинка JPG, PNG или WEBP до 5 МБ");
        String ext = switch (file.getContentType()) { case "image/png" -> ".png"; case "image/webp" -> ".webp"; default -> ".jpg"; };
        String name = UUID.randomUUID() + ext;
        file.transferTo(dir.resolve(name));
        return Map.of("url", "/uploads/" + name);
    }

    @Configuration
    static class Static implements WebMvcConfigurer {
        private final String dir;
        Static(@Value("${qonaq.upload-dir}") String dir) { this.dir = dir; }
        @Override
        public void addResourceHandlers(ResourceHandlerRegistry r) {
            r.addResourceHandler("/uploads/**").addResourceLocations(Path.of(dir).toAbsolutePath().toUri().toString());
        }
    }
}
