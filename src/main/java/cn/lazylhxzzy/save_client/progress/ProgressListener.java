package cn.lazylhxzzy.save_client.progress;

public interface ProgressListener {
    void onProgress(long bytesWritten, long totalBytes);
}
