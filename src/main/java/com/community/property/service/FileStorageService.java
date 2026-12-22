package com.community.property.service;

import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * 本地文件存储（报修图片与附件），演示环境不依赖对象存储
 */
@Slf4j
@Service
public class FileStorageService {

    @Value("${property.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${property.upload.url-prefix:/uploads}")
    private String urlPrefix;

    public Map<String, String> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "上传文件不能为空");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String suffix = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        String folder = "yyyy/MM";
        LocalDate today = LocalDate.now();
        String relative = today.format(java.time.format.DateTimeFormatter.ofPattern(folder));
        String fileName = UUID.randomUUID().toString().replace("-", "") + suffix;
        Path target = Paths.get(uploadDir, relative, fileName).toAbsolutePath().normalize();
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target.toFile());
        } catch (IOException ex) {
            log.error("文件保存失败", ex);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件保存失败");
        }
        return Map.of("url", urlPrefix + "/" + relative + "/" + fileName, "name", original);
    }
}
