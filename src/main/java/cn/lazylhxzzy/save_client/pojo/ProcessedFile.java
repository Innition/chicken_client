package cn.lazylhxzzy.save_client.pojo;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;

import java.time.LocalDateTime;

public class ProcessedFile {
    private final SimpleStringProperty fileName;
    private final SimpleObjectProperty<LocalDateTime> uploadTime;
    private final SimpleStringProperty downloadUrl;
    private final SimpleStringProperty fileType;
    private final SimpleStringProperty relativeUploadTime;

    public ProcessedFile(String fileName, LocalDateTime uploadTime, String downloadUrl, String fileType, String relativeUploadTime) {
        this.fileName = new SimpleStringProperty(fileName);
        this.uploadTime = new SimpleObjectProperty<>(uploadTime);
        this.downloadUrl = new SimpleStringProperty(downloadUrl);
        this.fileType = new SimpleStringProperty(fileType);
        this.relativeUploadTime = new SimpleStringProperty(relativeUploadTime);
    }

    public String getFileName() {
        return fileName.get();
    }

    public SimpleStringProperty fileNameProperty() {
        return fileName;
    }

    public LocalDateTime getUploadTime() {
        return uploadTime.get();
    }

    public SimpleObjectProperty<LocalDateTime> uploadTimeProperty() {
        return uploadTime;
    }

    public String getDownloadUrl() {
        return downloadUrl.get();
    }

    public SimpleStringProperty downloadUrlProperty() {
        return downloadUrl;
    }

    public String getFileType() {
        return fileType.get();
    }

    public SimpleStringProperty fileTypeProperty() {
        return fileType;
    }

    public String getRelativeUploadTime() {
        return relativeUploadTime.get();
    }

    public SimpleStringProperty relativeUploadTimeProperty() {
        return relativeUploadTime;
    }
}
