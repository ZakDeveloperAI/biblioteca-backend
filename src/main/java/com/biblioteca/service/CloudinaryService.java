package com.biblioteca.service;

import com.biblioteca.exception.BadRequestException;
import com.biblioteca.exception.ExternalApiException;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

// API DI TERZE PARTI #2: Cloudinary (hosting di immagini).
// Usata per l'immagine profilo degli utenti e per le copertine del catalogo.
@Service
public class CloudinaryService {

    @Value("${cloudinary.cloud-name}")
    private String cloudName;

    @Value("${cloudinary.api-key}")
    private String apiKey;

    @Value("${cloudinary.api-secret}")
    private String apiSecret;

    // Carica l'immagine su Cloudinary e restituisce l'URL pubblico
    public String uploadImage(MultipartFile file, String folder) {
        checkFile(file);

        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new ExternalApiException("Image upload is not configured (missing Cloudinary keys)");
        }

        try {
            Cloudinary cloudinary = new Cloudinary(ObjectUtils.asMap(
                    "cloud_name", cloudName,
                    "api_key", apiKey,
                    "api_secret", apiSecret,
                    "secure", true));
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap("folder", folder));
            return (String) result.get("secure_url");
        } catch (IOException | RuntimeException e) {
            throw new ExternalApiException("Image upload failed, try again later");
        }
    }

    // Validazione del file ricevuto: non vuoto, solo immagini JPG/PNG/WEBP
    private void checkFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        String type = file.getContentType();
        boolean ok = "image/jpeg".equals(type) || "image/png".equals(type) || "image/webp".equals(type);
        if (!ok) {
            throw new BadRequestException("Only JPG, PNG or WEBP images are allowed");
        }
    }
}
