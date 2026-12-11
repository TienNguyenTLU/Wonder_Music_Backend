package com.ms.app.service;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Service
public class CloudinaryService {
    @Autowired
    private Cloudinary cloudinary;
    public Map uploadFile(MultipartFile file) throws IOException {
        // "resource_type", "auto" là QUAN TRỌNG NHẤT khi upload MP3/Video
        // Nếu để default, nó sẽ coi là ảnh và có thể gây lỗi với file nhạc.
        return cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "auto",
                        "folder", "music_app_mp3" // Tên thư mục trên Cloudinary
                ));
    }
    public Map uploadImage(MultipartFile file) throws IOException {
        return cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "auto",
                        "folder", "music_app_images" // Tên thư mục trên Cloudinary
                ));
    }
    public Map uploadWallpaper(MultipartFile file) throws IOException {
        return cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "auto",
                        "folder", "music_app_wallpapers" // Tên thư mục trên Cloudinary
                ));
    }
    public Map uploadAdminImage(MultipartFile file, String publicId) throws IOException {
        return cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "image",
                        "folder", "MusicApp/Admin/Media/Images",
                        "public_id", publicId,
                        "overwrite", false
                ));
    }
    public Map uploadGenreImage(MultipartFile file) throws IOException {
        return cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "image",
                        "folder", "MusicApp/Admin/Media/genres"
                ));
    }
    public Map uploadUserAudio(MultipartFile file, Long userId, Long songId, boolean isPublic) throws IOException {
        return uploadUserMedia(file, "video", "MusicApp/User/" + userId + "/media/audios/" + songId,
                "audio", isPublic);
    }
    public Map uploadUserCover(MultipartFile file, Long userId, Long songId, boolean isPublic) throws IOException {
        return uploadUserMedia(file, "image", "MusicApp/Users/" + userId + "/media/covers/" + songId,
                "cover", isPublic);
    }
    public Map deleteUserAudio(String publicId, boolean isPublic) throws IOException {
        return cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "video", "type", isPublic ? "upload" : "authenticated"));
    }
    public Map deleteUserCover(String publicId, boolean isPublic) throws IOException {
        return cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "image", "type", isPublic ? "upload" : "authenticated"));
    }
    private Map uploadUserMedia(MultipartFile file, String resourceType, String folder,
                                String publicId, boolean isPublic) throws IOException {
        String deliveryType = isPublic ? "upload" : "authenticated";
        Map uploaded = cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", resourceType,
                        "type", deliveryType,
                        "folder", folder,
                        "public_id", publicId,
                        "overwrite", false
                ));
        if (isPublic) return uploaded;

        Object uploadedPublicId = uploaded.get("public_id");
        try {
            Object version = uploaded.get("version");
            if (uploadedPublicId == null || version == null) {
                throw new IllegalStateException("Cloudinary did not return the authenticated media identifier and version");
            }
            Map privateUpload = new HashMap(uploaded);
            privateUpload.put("secure_url", cloudinary.url()
                    .resourceType(resourceType)
                    .type("authenticated")
                    .secure(true)
                    .signed(true)
                    .version(version)
                    .generate(uploadedPublicId.toString()));
            return privateUpload;
        } catch (RuntimeException exception) {
            if (uploadedPublicId != null) {
                try {
                    cloudinary.uploader().destroy(uploadedPublicId.toString(),
                            ObjectUtils.asMap("resource_type", resourceType, "type", "authenticated"));
                } catch (IOException cleanupError) {
                    exception.addSuppressed(cleanupError);
                }
            }
            throw exception;
        }
    }
    public Map deleteFile(String publicId) throws IOException {
        return cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "video")); // MP3 thường được xếp vào nhóm video/raw
    }
    public Map deleteImage(String publicId) throws IOException {
        return cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "image"));
    }
    public Map deleteWallpaper(String publicId) throws IOException {
        return cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "image"));
    }
    public String extractPublicID(String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            int uploadIndex = url.indexOf("upload/");
            if (uploadIndex == -1) return "";
            String p = url.substring(uploadIndex + 7);
            if (p.startsWith("v")) {
                int slashIndex = p.indexOf("/");
                if (slashIndex != -1) {
                    p = p.substring(slashIndex + 1);
                }
            }
            int dotIndex = p.lastIndexOf(".");
            if (dotIndex != -1) {
                p = p.substring(0, dotIndex);
            }
            return p;
        } catch (Exception e) {
            return "";
        }
    }
}