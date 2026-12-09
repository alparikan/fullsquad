package com.fullsquad.service;

import com.fullsquad.entity.Pitch;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.NotFoundException;
import com.fullsquad.repository.PitchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Stores pitch photos on disk; the database only keeps the file name (pitches.photo_path). */
@Service
public class PhotoService {

    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);

    private final PitchRepository pitchRepository;
    private final Path uploadDir;

    public PhotoService(PitchRepository pitchRepository, @Value("${fullsquad.upload-dir}") String uploadDir) {
        this.pitchRepository = pitchRepository;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath();
    }

    /** A photo file together with its content type. */
    public record Photo(byte[] bytes, MediaType contentType) {
    }

    @Transactional
    public void upload(Long pitchId, MultipartFile file) {
        Pitch pitch = pitchRepository.findById(pitchId)
                .orElseThrow(() -> new NotFoundException("Pitch not found"));
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No file uploaded");
        }
        String extension;
        if (MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())) {
            extension = ".jpg";
        } else if (MediaType.IMAGE_PNG_VALUE.equals(file.getContentType())) {
            extension = ".png";
        } else {
            throw new BadRequestException("Only JPEG and PNG images are allowed");
        }
        try {
            Files.createDirectories(uploadDir);
            String fileName = "pitch-" + pitchId + extension;
            Files.copy(file.getInputStream(), uploadDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            pitch.setPhotoPath(fileName);
            log.info("Photo uploaded for pitch {} ({} bytes)", pitchId, file.getSize());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the photo", e);
        }
    }

    @Transactional(readOnly = true)
    public Photo load(Long pitchId) {
        Pitch pitch = pitchRepository.findById(pitchId)
                .orElseThrow(() -> new NotFoundException("Pitch not found"));
        if (pitch.getPhotoPath() == null || !Files.exists(uploadDir.resolve(pitch.getPhotoPath()))) {
            throw new NotFoundException("This pitch has no photo");
        }
        try {
            byte[] bytes = Files.readAllBytes(uploadDir.resolve(pitch.getPhotoPath()));
            MediaType type = pitch.getPhotoPath().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new Photo(bytes, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the photo", e);
        }
    }
}
