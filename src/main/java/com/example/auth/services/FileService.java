
package com.example.auth.services;

import com.example.auth.entities.FileMetadata;
import com.example.auth.repository.FileRepository;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;

    //این قسمت مسیر پوشه‌ای را مشخص می‌کند که فایل‌ها در آن ذخیره می‌شوند.
    //یک مسیر نسبی با نام uploads می‌سازد.
    //مسیر نسبی را به مسیر مطلق تبدیل می‌کند.
    //مسیر را استاندارد می‌کند و بخش‌های غیرضروری مثل .. را حذف می‌کند.
    private final Path uploadPath =
            Paths.get("uploads").toAbsolutePath().normalize();

    //بعد از اینکه Spring وابستگی‌های کلاس را تزریق کرد، این متد اجرا شود.
    @PostConstruct
    public void init() throws IOException {
        //بررسی می‌کند پوشه uploads وجود داشته باشد.
        //اگر وجود نداشته باشد، آن را ایجاد می‌کند.
        //بنابراین هنگام اجرای برنامه، پوشه ذخیره فایل به‌صورت خودکار آماده می‌شود.
        Files.createDirectories(uploadPath);
    }

    public FileMetadata uploadFile(MultipartFile file)
            throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        //چون هنگام دانلود می‌خواهیم فایل با همان نام اولیه به کاربر تحویل داده شود.
        String originalFileName =
                //مسیرهای غیرضروری و بخش‌های مسیر را از نام فایل پاک‌سازی می‌کند.
                StringUtils.cleanPath(
                        //بررسی می‌کند مقدار null نباشد.
                        Objects.requireNonNull(
                                //نام فایل را دریافت می‌کند.
                                file.getOriginalFilename())
                );

        //در نتیجه نام ذخیره‌شده برای هر فایل متفاوت خواهد بود.
        String storedFileName = UUID.randomUUID().toString();

        //این قسمت مسیر نهایی ذخیره فایل را می‌سازد.
        //متد resolve() نام فایل را به مسیر پوشه اضافه می‌کند
        Path targetPath = uploadPath
                .resolve(storedFileName)
                .normalize();

        //این شرط بررسی می‌کند مسیر نهایی فایل همچنان داخل پوشه uploads باشد.
        if (!targetPath.startsWith(uploadPath)) {
            throw new SecurityException("Invalid file path");
        }

        //محتوای فایل ارسال‌شده توسط کاربر را به‌صورت Stream دریافت می‌کند.
        //محتوای فایل را در مسیر targetPath کپی می‌کند.
        Files.copy(file.getInputStream(), targetPath);

        //در این قسمت اطلاعات فایل برای ذخیره در دیتابیس آماده می‌شود.
        FileMetadata metadata = FileMetadata.builder()
                .originalFileName(originalFileName)
                .storedFileName(storedFileName)
                .contentType(file.getContentType())
                .size(file.getSize())
                .uploadedAt(LocalDateTime.now())
                .build();

        try {
            return fileRepository.save(metadata);
        } catch (RuntimeException exception) {
            //فایل فیزیکی را حذف می‌کند تا فایل بدون رکورد دیتابیس باقی نماند.
            Files.deleteIfExists(targetPath);
            throw exception;
        }
    }

    public Resource downloadFile(Long id) throws IOException {

        FileMetadata metadata = fileRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("File not found"));

        //از نام ذخیره‌شده در دیتابیس استفاده می‌کند تا مسیر فایل را بسازد.
        Path filePath = uploadPath
                .resolve(metadata.getStoredFileName())
                .normalize();

        //بررسی می‌کند فایل خارج از پوشه مجاز قرار نگرفته باشد.
        if (!filePath.startsWith(uploadPath)) {
            throw new SecurityException("Invalid file path");
        }

        //اینجا مسیر فایل به یک URI تبدیل می‌شود.
        //
        //سپس UrlResource آن را به یک Resource قابل استفاده توسط Spring تبدیل می‌کند.
        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new RuntimeException("File not found");
        }

        return resource;
    }

    public FileMetadata getFileMetadata(Long id) {

        return fileRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("File not found"));
    }
}
