package cn.lazylhxzzy.save_client.handler;

import cn.lazylhxzzy.save_client.pojo.LocalFile;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import static cn.lazylhxzzy.save_client.util.ControllerUtil.calculateRelativeTime;
import static cn.lazylhxzzy.save_client.util.ControllerUtil.getFileType;

@Component
@Slf4j
@RefreshScope
public class FileHandler {
    @Value("${my.download.url}")
    private String downloadUrl;
    @Value("${my.folder.path}")
    private String defaultFolderPath;
    public void downloadFile(URL urlParam, String folderPathParam) throws IOException {
        String folderPath = folderPathParam == null || folderPathParam.isEmpty() ? getParentDirectory(defaultFolderPath) : folderPathParam;
        // 创建目标目录的Path对象
        URL url = urlParam == null ? new URL(downloadUrl) : urlParam;
        // 从URL中解析出文件名
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        int responseCode = connection.getResponseCode();
        connection.connect();
        // 设置自动跟随重定向
        if (responseCode == HttpURLConnection.HTTP_MOVED_PERM
                || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
                || responseCode == HttpURLConnection.HTTP_SEE_OTHER) {
            String newUrl = connection.getHeaderField("Location");
            connection.disconnect();
            url = new URL(newUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.connect();
        }

        // 开始下载
        // 优先从Content-Disposition头中解析文件名
        String contentDisposition = connection.getHeaderField("Content-Disposition");
        String fileName = null;
        if (contentDisposition != null && contentDisposition.indexOf("filename=") != -1) {
            // Content-Disposition: attachment; filename="yourfile.zip"
            fileName = contentDisposition.substring(contentDisposition.indexOf("filename=") + 9).trim();
            // 去掉可能的双引号
            fileName = fileName.replace("\"", "");
        }

        // 如果从响应头中没有获取到文件名, 则尝试从URL获取
        if (fileName == null || fileName.isEmpty()) {
            String path = url.getPath();
            fileName = path.substring(path.lastIndexOf("/") + 1);
            if (fileName == null || fileName.isEmpty()) {
                fileName = "downloaded_file"; // 默认文件名
            }
        }

        // 创建目标文件路径
        File folder = new File(folderPath);
        if(!folder.exists()) {
            folder.mkdirs();
        }

        File outputFile = new File(folder, fileName);

        try (InputStream inputStream = connection.getInputStream();
             FileOutputStream fos = new FileOutputStream(outputFile)) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while((bytesRead = inputStream.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            log.info("File downloaded to {}" , outputFile.getAbsolutePath());
            // 打开文件所在目录
            connection.disconnect();
        }
        catch (IOException e) {
            connection.disconnect();
            log.error(e.getMessage());
        }
    }
    public static long getLatestModifiedTime(@NotNull File folder) {
        long lastModified = folder.lastModified();
        for (File file : Objects.requireNonNull(folder.listFiles())) {
            if (file.isDirectory()) {
                lastModified = Math.max(lastModified, getLatestModifiedTime(file));
            } else {
                lastModified = Math.max(lastModified, file.lastModified());
            }
        }
        return lastModified;
    }
    public static void unzipFolder(String path){
        // ZIP 文件路径
        File zipFile = new File(path);

        if (!zipFile.exists()) {
            throw new IllegalArgumentException ("ZIP 文件不存在: " + path);
        }

        // 解压到 ZIP 文件所在目录
        String outputDir = zipFile.getParent();
        if (outputDir == null) {
            outputDir = ".";
        }
        try (ZipFile zip = new ZipFile(zipFile)) {
            Enumeration<ZipArchiveEntry> entries = zip.getEntries();
            while (entries.hasMoreElements()) {
                ZipArchiveEntry entry = entries.nextElement();

                File outFile = new File(outputDir, entry.getName());
                if (entry.isDirectory()) {
                    // 如果是目录，确保创建目录
                    if (!outFile.isDirectory() && !outFile.mkdirs()) {
                        throw new IOException("无法创建目录: " + outFile);
                    }
                } else {
                    // 如果是文件，解压文件
                    File parent = outFile.getParentFile();
                    if (!parent.exists() && !parent.mkdirs()) {
                        throw new IOException("无法创建父目录: " + parent);
                    }

                    try (InputStream in = zip.getInputStream(entry);
                         FileOutputStream out = new FileOutputStream(outFile)) {
                        byte[] buffer = new byte[4096];
                        int len;
                        while ((len = in.read(buffer)) > 0) {
                            out.write(buffer, 0, len);
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.error("解压失败: ",e);
        }
    };
    public static @Nullable File zipFolder(File folder , String outputDirParam, String fileNameParam) {
        String outputDir = outputDirParam == null || outputDirParam.isEmpty() ? folder.getParent() : outputDirParam;
        String fileName = fileNameParam == null || fileNameParam.isEmpty() ? folder.getName() : fileNameParam;
        File zipFile = new File(outputDir, fileName + ".zip");
        try (ZipArchiveOutputStream zipOut = new ZipArchiveOutputStream(new FileOutputStream(zipFile))) {
            compressDirectory(folder, folder.getName(), zipOut);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
        return zipFile;
    }
    private static void compressDirectory(@NotNull File folder, String basePath, ZipArchiveOutputStream zipOut) throws IOException {
        for (File file : Objects.requireNonNull(folder.listFiles())) {
            String entryName = basePath + "/" + file.getName();
            if (file.isDirectory()) {
                compressDirectory(file, entryName, zipOut);
            } else {
                zipOut.putArchiveEntry(new ZipArchiveEntry(file, entryName));
                try (FileInputStream in = new FileInputStream(file)) {
                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = in.read(buffer)) != -1) {
                        zipOut.write(buffer, 0, len);
                    }
                }
                zipOut.closeArchiveEntry();
            }
        }
    }
    public static void backupZipFolder(String folderPath, String outputDirParam, String fileNameParam) {
        File folder = new File(folderPath);
        String outputDir = outputDirParam == null || outputDirParam.isEmpty() ? folder.getParent()+"/backup" : outputDirParam;
        if (!new File(outputDir).exists()) {
            new File(outputDir).mkdirs();
        }
        String fileName = fileNameParam == null || fileNameParam.isEmpty() ?
                folder.getName()+"_backup_"+ String.valueOf((Instant.now().atZone(ZoneId.systemDefault())))
                        .split("\\.")[0]
                        .replace("T", "-")
                        .replace(":", ".")
                : fileNameParam;
        zipFolder(folder, outputDir, fileName);
    }
    public static void deleteFile(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            file.delete();
        }
        else {
            throw new IllegalArgumentException("文件不存在: " + filePath);
        }
    }
    public static @NotNull List<LocalFile> getLocalFiles(String folderPath) {
        List<LocalFile> localFiles = new ArrayList<>();

        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            System.err.println("无效的文件夹路径: " + folderPath);
            return localFiles; // 返回空列表
        }

        File[] files = folder.listFiles();
        if (files == null) {
            return localFiles; // 返回空列表
        }

        for (File file : files) {
            String name = file.getName();
            String type = "";
            LocalDateTime lastModified = null;

            if (file.isDirectory()){
                type = "folder";
                long lastModified1 = file.lastModified();
                for (File file1 : Objects.requireNonNull(file.listFiles())) {
                    if (file1.isDirectory()) {
                        lastModified1 = Math.max(lastModified1, getLatestModifiedTime(file1));

                    } else {
                        lastModified1 = Math.max(lastModified1, file1.lastModified());
                    }
                }
                lastModified = Instant.ofEpochMilli(lastModified1)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime();
            }
            else{
                type = getFileType(name);
                lastModified = Instant.ofEpochMilli(file.lastModified())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime();
            }
            // 计算相对修改时间
            String relativeModifyTime = calculateRelativeTime(lastModified);
            LocalFile localFile = new LocalFile(name, type, relativeModifyTime, file.getAbsolutePath());
            localFiles.add(localFile);
        }

        return localFiles;
    }
    public static String getParentDirectory(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        int lastSlash = path.lastIndexOf('/');
        if (lastSlash == -1) {
            lastSlash = path.lastIndexOf('\\'); // 支持Windows路径
        }
        return (lastSlash != -1) ? path.substring(0, lastSlash + 1) : path;
    }
}