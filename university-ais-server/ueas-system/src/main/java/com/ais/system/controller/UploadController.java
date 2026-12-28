package com.ais.system.controller;

import com.ais.common.result.R;
import com.ais.common.result.ResultCode;
import com.ais.security.util.SaTokenUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

/**
 * 文件上传控制器。
 *
 * <p>处理头像等文件的上传，保存到本地缓存目录，通过内部接口访问。
 *
 * <h3>接口说明</h3>
 * <ul>
 *   <li>POST /upload/avatar — 上传头像，返回本地访问URL</li>
 *   <li>GET /upload/avatar/{filename} — 获取本地缓存的头像文件</li>
 * </ul>
 */
@Tag(name = "文件上传")
@RestController
@RequestMapping("/upload")
public class UploadController {

    /** 单个文件最大大小（字节），默认2MB */
    private static final long MAX_SIZE = 2 * 1024 * 1024;
    /** 允许的图片MIME类型 */
    private static final List<String> ALLOWED_TYPES = List.of("image/jpeg", "image/png", "image/gif", "image/webp");

    @Value("${ueas.avatar.dir:C:/uploads/avatars/}")
    private String avatarDir;

    @Operation(summary = "上传头像")
    @PostMapping("/avatar")
    public R<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        // 上传属于写操作，要求登录用户（GET 展示已免登录，写接口需显式校验）
        if (!SaTokenUtil.hasRole("ROLE_ADMIN") && !SaTokenUtil.hasRole("ROLE_TEACHER")
                && !SaTokenUtil.hasRole("ROLE_ACADEMIC") && !SaTokenUtil.hasRole("ROLE_STUDENT")) {
            return R.fail(ResultCode.UNAUTHORIZED);
        }
        if (file == null || file.isEmpty()) {
            return R.fail("文件不能为空");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            return R.fail("只支持 JPG、PNG、GIF、WEBP 格式的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            return R.fail("文件大小不能超过 2MB");
        }

        try {
            String ext = getExtension(contentType);
            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;

            // 确保本地缓存目录存在
            Files.createDirectories(Paths.get(avatarDir));

            // 保存到本地缓存目录
            Path localPath = Paths.get(avatarDir, fileName);
            Files.copy(file.getInputStream(), localPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            return R.ok("/api/upload/avatar/" + fileName);
        } catch (IOException e) {
            return R.fail("上传失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取本地头像文件")
    @GetMapping("/avatar/{filename:.+}")
    public ResponseEntity<Resource> getAvatar(@PathVariable String filename) {
        try {
            Path filePath = Paths.get(avatarDir).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = getContentType(filename);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private String getContentType(String filename) {
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return switch (ext) {
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "jpeg", "jpg" -> "image/jpeg";
            default -> "application/octet-stream";
        };
    }

    private String getExtension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }
}