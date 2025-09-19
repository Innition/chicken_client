package cn.lazylhxzzy.save_client.progress;

import okio.BufferedSink;
import okio.Okio;
import okio.Source;
import okhttp3.RequestBody;
import okhttp3.MediaType;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;

public class ProgressRequestBody extends RequestBody {

    private final File file;
    private final String fieldName;
    private final ProgressListener progressListener;
    private static final int DEFAULT_BUFFER_SIZE = 2048;

    public ProgressRequestBody(File file, String fieldName, ProgressListener progressListener) {
        this.file = file;
        this.fieldName = fieldName;
        this.progressListener = progressListener;
    }

    @Override
    public MediaType contentType() {
        return MediaType.parse("multipart/form-data");
    }

    @Override
    public long contentLength() throws IOException {
        return file.length();
    }

    @Override
    public void writeTo(@NotNull BufferedSink sink) throws IOException {
        Source source = null;
        try {
            source = Okio.source(file);
            long totalBytes = contentLength();
            long totalBytesRead = 0;
            long read;

            while ((read = source.read(sink.buffer(), DEFAULT_BUFFER_SIZE)) != -1) {
                totalBytesRead += read;
                progressListener.onProgress(totalBytesRead, totalBytes);
            }
            sink.flush();
        } finally {
            if (source != null) {
                source.close();
            }
        }
    }
}
