package cn.lazylhxzzy.save_client.service;

import cn.lazylhxzzy.save_client.handler.FileHandler;
import cn.lazylhxzzy.save_client.progress.ProgressListener;
import cn.lazylhxzzy.save_client.progress.ResultListener;
import cn.lazylhxzzy.save_client.util.HttpClientUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
@Getter
@Setter
@Service
@Slf4j
public class FileWatcherTask implements Runnable {

    @Autowired
    private HttpClientUtil httpClientUtil;

    private String folderPath;
    private String uploadUrl;
    private boolean isImmediatelyUpload = false;
    private final AtomicLong lastModifiedTime = new AtomicLong(0);
    private AtomicReference<Integer> uploadTimes = new AtomicReference(0);
    private AtomicReference<Integer> successTimes = new AtomicReference(0);
    private AtomicReference<Integer> failTimes = new AtomicReference(0);
    private AtomicReference<Integer> tryTimes = new AtomicReference(0);
    private AtomicReference<Integer> unchangedTimes = new AtomicReference(0);
    private AtomicReference<Integer> uploadTimesAndAvoidSql = new AtomicReference(0);
    private AtomicReference<Boolean> isUploading = new AtomicReference(false);
    private AtomicReference<String> lastSuccessTime = new AtomicReference<>("1234-56-78|12:34:56");
    private ProgressListener progressListener;
    private ResultListener resultListener;
    private File folder;

    public void setParams(String folderPath, String uploadUrl, ProgressListener progressListener, ResultListener resultListener) {
        this.folderPath = folderPath;
        this.uploadUrl = uploadUrl;
        this.progressListener = progressListener;
        this.resultListener = resultListener;
        this.folder = new File(folderPath);
        this.lastModifiedTime.set(FileHandler.getLatestModifiedTime(folder));
    }

    public void clear(){
        lastModifiedTime.set(0);
        lastSuccessTime.set(null);
        uploadTimes.set(0);
        successTimes.set(0);
        unchangedTimes.set(0);
        failTimes.set(0);
        tryTimes.set(0);
        uploadTimesAndAvoidSql.set(0);
    }

    @Override
    public void run() {
        resultListener.onStart();
        try {
            tryTimes.set(tryTimes.get() + 1);
            if (!folder.exists() || !folder.isDirectory()) {
                log.error("配置的文件夹路径无效:{} " , folderPath);
                resultListener.onFailure(new Exception("配置的文件夹路径无效"));
                return;
            }
            long latestModification = FileHandler.getLatestModifiedTime(folder);
            if (latestModification > lastModifiedTime.get() || isImmediatelyUpload) {
                resultListener.onStart();
                isUploading.set(true);
                lastModifiedTime.set(latestModification);
                // 压缩文件夹
                File zipFile = FileHandler.zipFolder(folder, null, null);
                if (zipFile != null) {
                    // 上传文件
                    httpClientUtil.uploadFile(uploadUrl, zipFile,
                            progressListener,
                            new ResultListener() {
                                @Override
                                public void onStart(){}

                                @Override
                                public void onSuccess(String message) {
                                    log.info("文件夹更新已上传: {}", zipFile.getName());
                                    lastSuccessTime.set(String.valueOf((Instant.now().atZone(ZoneId.systemDefault()))).split("\\.")[0].replace("T", "|"));
                                    successTimes.set(successTimes.get() + 1);
                                    resultListener.onSuccess(message);
                                }

                                @Override
                                public void onFailure(Exception e) {
                                    log.error("文件夹上传失败: " + e.getMessage());
                                    uploadTimesAndAvoidSql.set(uploadTimesAndAvoidSql.get() + 1);
                                    if (httpClientUtil.uploadOssFile(zipFile)) {
                                        log.info("文件夹更新已上传(OSS): {}", zipFile.getName());
                                        lastSuccessTime.set(String.valueOf((Instant.now().atZone(ZoneId.systemDefault()))).split("\\.")[0].replace("T", "|"));
                                        successTimes.set(successTimes.get() + 1);
                                        resultListener.onSuccess("文件夹更新已上传(OSS)");
                                    } else {
                                        log.error("文件夹上传失败");
                                        failTimes.set(failTimes.get() + 1);
                                        resultListener.onFailure(e);
                                    }
                                }

                                @Override
                                public void onFinish() {
                                    isUploading.set(false);
                                    uploadTimes.set(uploadTimes.get() + 1);
                                    resultListener.onFinish();
                                }
                            });
                }
            } else {
                unchangedTimes.set(unchangedTimes.get() + 1);
                log.info("文件夹未更新");
                resultListener.onFinish();
            }
        }
        catch(Exception e) {
            log.error("文件夹上传失败{}", e.getMessage());
            resultListener.onFailure(e);
            resultListener.onFinish();
        }
    }
}