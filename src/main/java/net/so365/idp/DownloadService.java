package net.so365.idp;

import com.intellij.openapi.project.Project;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class DownloadService {

    public String downloadImage(String imageUrl, Project project, String relativeSavePath) throws IOException {
        // 1. 获取项目基础路径
        String projectBasePath = project.getBasePath();

        // 2. 构建完整的保存目录路径
        Path saveDir = Paths.get(Objects.requireNonNull(projectBasePath), relativeSavePath);
        // 确保目录存在
        if (!Files.exists(saveDir)) {
            Files.createDirectories(saveDir);
        }

        // 3. 调用原有的下载逻辑（您需要调整原有的 downloadImage 方法，或重载一个新方法）
        // 这里假设您将原有的下载逻辑封装成了一个 private 方法
        return downloadImageToDirectory(imageUrl, saveDir.toString());
    }

    public String downloadImageToDirectory(String imageUrl, String saveDirectory) throws IOException {
        // 创建连接
        URL url = new URL(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);

        // 检查响应
        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException("HTTP错误: " + responseCode);
        }

        // 获取文件名
        String fileName = extractFileName(imageUrl, connection);

        // 确保目录存在
        Path saveDir = Paths.get(saveDirectory);
        if (!Files.exists(saveDir)) {
            Files.createDirectories(saveDir);
        }

        // 构建完整保存路径
        Path savePath = saveDir.resolve(fileName);

        // 避免文件名冲突
        int counter = 1;
        while (Files.exists(savePath)) {
            String nameWithoutExt = fileName.substring(0, fileName.lastIndexOf('.'));
            String ext = fileName.substring(fileName.lastIndexOf('.'));
            fileName = nameWithoutExt + "_" + counter + ext;
            savePath = saveDir.resolve(fileName);
            counter++;
        }

        // 下载文件
        try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(savePath.toFile())) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
            return savePath.toAbsolutePath().toString();
        } finally {
            connection.disconnect();
        }
    }

    private String extractFileName(String imageUrl, HttpURLConnection connection) throws MalformedURLException {
        // 1. 尝试从URL获取
        String urlPath = new URL(imageUrl).getPath();
        if (urlPath != null && urlPath.contains(".")) {
            String name = urlPath.substring(urlPath.lastIndexOf('/') + 1);
            if (name.contains(".")) {
                return name;
            }
        }

        // 2. 尝试从Content-Disposition头获取
        String disposition = connection.getHeaderField("Content-Disposition");
        if (disposition != null && disposition.contains("filename=")) {
            String filename = disposition.substring(disposition.indexOf("filename=") + 9);
            filename = filename.replace("\"", "").trim();
            if (!filename.isEmpty()) {
                return filename;
            }
        }

        // 3. 尝试从Content-Type推断
        String contentType = connection.getContentType();
        if (contentType != null) {
            String ext = getExtensionFromContentType(contentType);
            if (ext != null) {
                return "image_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ext;
            }
        }

        // 4. 默认文件名
        return "downloaded_image_" + System.currentTimeMillis() + ".jpg";
    }

    private String getExtensionFromContentType(String contentType) {
        if (contentType.contains("jpeg") || contentType.contains("jpg")) {
            return ".jpg";
        } else if (contentType.contains("png")) {
            return ".png";
        } else if (contentType.contains("gif")) {
            return ".gif";
        } else if (contentType.contains("webp")) {
            return ".webp";
        } else if (contentType.contains("svg")) {
            return ".svg";
        } else if (contentType.contains("bmp")) {
            return ".bmp";
        }
        return null;
    }
}