package cn.lazylhxzzy.save_client.util;


import cn.lazylhxzzy.save_client.handler.FileHandler;
import cn.lazylhxzzy.save_client.progress.ProgressListener;
import cn.lazylhxzzy.save_client.progress.ProgressRequestBody;
import cn.lazylhxzzy.save_client.progress.ProgressResponseBody;
import cn.lazylhxzzy.save_client.progress.ResultListener;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okio.*;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;

@Slf4j
@Component
@RefreshScope
public class HttpClientUtil {
    @Autowired
    private AliOssUtil aliOssUtil;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${my.server.url}")
    private String myServerUrl;
    @Value("${my.download.url}")
    private String downloadUrl;
    @Value("${my.folder.path}")
    private String defaultFolderPath;

    private final OkHttpClient httpClient;

    public HttpClientUtil() {
        this.httpClient = new OkHttpClient.Builder()
                .build();
    }
//    private final ObjectMapper mapper;
//
//    public HttpClientUtil() {
//        this.mapper = new ObjectMapper();
//    }
//    public static boolean uploadFile(String uploadUrl, File file, ProgressListener progressListener, ResultListener uploadResultListener) {
//        RestTemplateConfig config = new RestTemplateConfig();
//        long totalBytes = file.length();
//        HttpEntity<byte[]> requestEntity = createMultipartRequest(file, progressListener);
//        final RestTemplate restTemplate = config.restTemplate(progressListener, totalBytes);
    ////        RestTemplate restTemplate = new RestTemplate();
//        // 创建HttpHeaders
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.MULTIPART_FORM_DATA); // 设置为multipart/form-data
//        HttpEntity<byte[]> entity = new HttpEntity<>(requestEntity.getBody(), headers);
//
//        try {
//            // 发送POST请求
//            ResponseEntity<String> response = restTemplate.exchange(uploadUrl, HttpMethod.POST, entity, String.class);
//
//            // 判断响应状态是否为2xx
//            if(response.getStatusCode().is2xxSuccessful()){
//                log.info("上传文件成功:{}",response.getBody());
//                uploadResultListener.onSuccess(response.getBody());
//                return true;
//            }
//            else{
//                log.error("上传文件失败,状态码:{}",response.getStatusCode());
//                uploadResultListener.onFailure(new Exception("上传文件失败,状态码: "+response.getStatusCode()));
//                return false;
//            }
//        } catch (Exception e) {
//            log.error("上传文件失败", e);
//            uploadResultListener.onFailure(new Exception("上传文件失败,状态码: "+e.getMessage()));
//            return false;
//        }
//    }
    public void uploadFile(String uploadUrl, File file, ProgressListener progressListener, ResultListener resultListener) {
//        OkHttpClient client = new OkHttpClient();
        // 创建带进度监听的 RequestBody
        ProgressRequestBody fileBody = new ProgressRequestBody(file, "file", progressListener);

        // 构建 MultipartBody
        MultipartBody multipartBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", file.getName(), fileBody)
                .build();

        // 构建 Request
        Request request = new Request.Builder()
                .url(uploadUrl)
                .post(multipartBody)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                resultListener.onFailure(e);
                resultListener.onFinish();
                log.error("上传失败", e);
            }
            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                if (response.isSuccessful()) {
                    resultListener.onSuccess("上传成功");
                } else {
                    resultListener.onFailure(new Exception("上传失败，状态码：" + response.code()));
                }
                resultListener.onFinish();
                response.close();
            }
        });
    }
    public String downloadFile(URL urlParam, String folderPathParam, ProgressListener progressListener, ResultListener resultListener) throws IOException {
        String folderPath = folderPathParam == null || folderPathParam.isEmpty() ? FileHandler.getParentDirectory(defaultFolderPath) : folderPathParam;
        // 创建目标目录的Path对象
        URL url = urlParam == null ? new URL(downloadUrl) : urlParam;
        Request request = new Request.Builder()
                .url(url)
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                resultListener.onFailure(new Exception("服务器返回错误: " + response));
                return null;
            }
            String contentDisposition = response.header("Content-Disposition");
            String fileName = null;
            if (contentDisposition != null && contentDisposition.contains("filename=")) {
                fileName = extractFileName(contentDisposition);
            }

            // 如果没有从头中获取到文件名，则从URL中提取
            if (fileName == null || fileName.isEmpty()) {
                String path = url.getPath();
                fileName = path.substring(path.lastIndexOf('/') + 1);
                if (fileName.isEmpty()) {
                    fileName = "downloaded_file"; // 默认文件名
                }
            }

            // 创建目标文件夹
            File folder = new File(folderPath);
            if (!folder.exists()) {
                boolean dirsCreated = folder.mkdirs();
                if (!dirsCreated) {
                    resultListener.onFailure(new Exception("无法创建文件夹: " + folderPath));
                    return null;
                }
            }

            // 创建目标文件
            File outputFile = new File(folder, fileName);

            // 包装响应体以追踪进度
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                resultListener.onFailure(new Exception("服务器返回空响应"));
                return null;
            }

            ProgressResponseBody progressResponseBody = new ProgressResponseBody(responseBody, progressListener);

            // 读取响应体并写入文件
            try (FileOutputStream fos = new FileOutputStream(outputFile);
                 BufferedSink bufferedSink = Okio.buffer(Okio.sink(outputFile))) {

                // 读取数据并写入文件，同时触发进度监听
                bufferedSink.writeAll(progressResponseBody.source());

                // 刷新并关闭Sink
                bufferedSink.flush();

            } catch (IOException e) {
                log.error("下载文件时出错: {}", e.getMessage());
                return null;
            }
            resultListener.onSuccess(outputFile.getAbsolutePath());
            return outputFile.getAbsolutePath();
        } catch (IOException e) {
            log.error("下载文件时出错: {}", e.getMessage());
            return null;
        }
    }
    public boolean uploadOssFile(File file) {
        //原始文件名
        /*首先通过file.getOriginalFilename()获取原始文件名*/
        String originalFilename = file.getName();
        //截取原始文件名的后缀   dfdfdf.png
        /*然后通过originalFilename.lastIndexOf(".")获取文件名的后缀。*/
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));

        //构造新文件名称与路径
        String objectName = "saves/" + originalFilename;
        try{
            byte[] allBytes = Files.readAllBytes(file.toPath());
            // is即为基于File的输入字节流
            aliOssUtil.upload(allBytes, objectName);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public JsonNode getMethod(String url) {
        String completeUrl = url.contains("http") ? url : myServerUrl + url;
        RestTemplate restTemplate = new RestTemplate();
        try {
            String response = restTemplate.getForObject(completeUrl, String.class);
            Result<JsonNode> result = objectMapper.readValue(response, new TypeReference<>() {});
            if (result.getStatusCode() == 200) {
                if (result.getData() != null) {
                    return result.getData();
                }
            }
            return null;
        } catch (Exception e) {
            log.error("请求失败", e);
            return null;
        }
    }

    private String extractFileName(String contentDisposition) {
        // 示例: Content-Disposition: attachment; filename="yourfile.zip"
        String[] parts = contentDisposition.split(";");
        for (String part : parts) {
            if (part.trim().startsWith("filename=")) {
                String fileName = part.split("=")[1].trim();
                // 去掉可能的双引号
                return fileName.replace("\"", "");
            }
        }
        return null;
    }
}