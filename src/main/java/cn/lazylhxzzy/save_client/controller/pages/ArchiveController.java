package cn.lazylhxzzy.save_client.controller.pages;

import cn.lazylhxzzy.save_client.handler.FileHandler;
import cn.lazylhxzzy.save_client.pojo.LocalFile;
import cn.lazylhxzzy.save_client.pojo.ProcessedFile;
import cn.lazylhxzzy.save_client.pojo.Save;
import cn.lazylhxzzy.save_client.progress.ProgressListener;
import cn.lazylhxzzy.save_client.progress.ResultListener;
import cn.lazylhxzzy.save_client.util.HttpClientUtil;
import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static cn.lazylhxzzy.save_client.util.ControllerUtil.calculateRelativeTime;
import static cn.lazylhxzzy.save_client.util.ControllerUtil.getFileType;
@Slf4j
@Component
public class ArchiveController {

    @FXML
    public ProgressBar progressBar;
    @FXML
    private TableView<ProcessedFile> processedTable;

    @FXML
    private TableColumn<ProcessedFile, String> processedNameColumn;

    @FXML
    private TableColumn<ProcessedFile, String> processedTypeColumn;

    @FXML
    private TableColumn<ProcessedFile, String> processedUploadTimeColumn;

    @FXML
    private TableView<LocalFile> localFilesTable;

    @FXML
    private TableColumn<LocalFile, String> localNameColumn;

    @FXML
    private TableColumn<LocalFile, String> localTypeColumn;

    @FXML
    private TableColumn<LocalFile, String> localModifyTimeColumn;

    @FXML
    private Button downloadButton;

    @FXML
    private Button uploadButton;

    @FXML
    private Button extractButton;

    @FXML
    private Button backupButton;

    @FXML
    private Button deleteButton;
    @FXML
    private Button backButton;

    @FXML
    private Label statusLabel;

    @Autowired
    private HttpClientUtil httpClientUtil;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private FileHandler fileHandler;
    //    @Autowired
//    private FileWatcherTask fwt;
    @Autowired
    private YamlConfigUtil ymlConfigUtil;

    private String folderPath;
    private String upFolderPath;
    private String currentFolderPath;
    private String uploadUrl;

    private boolean autoUnzip = false;
    private boolean autoBackup = false;
    private boolean autodelete = false;

    private final ObservableList<ProcessedFile> processedList = FXCollections.observableArrayList();
    private final ObservableList<LocalFile> localFolderFiles = FXCollections.observableArrayList();
    @FXML
    public void initialize() {
        try {
            // 从配置文件中读取配置
            folderPath = ymlConfigUtil.getRootResolved().at("/my/folder/path").asText();
            uploadUrl = ymlConfigUtil.getRootResolved().at("/my/upload/url").asText();
            autoUnzip = ymlConfigUtil.getRootResolved().at("/my/auto/unzip").asBoolean();
            autoBackup = ymlConfigUtil.getRootResolved().at("/my/auto/backup").asBoolean();
            autodelete = ymlConfigUtil.getRootResolved().at("/my/auto/delete").asBoolean();
            // 路径处理
            folderPath = folderPath.replace("/", "\\");
            currentFolderPath = folderPath.substring(0, folderPath.lastIndexOf("\\"));
            processedTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            localFilesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            // 初始化表格列
            processedNameColumn.setCellValueFactory(data -> data.getValue().fileNameProperty());
            processedTypeColumn.setCellValueFactory(data -> data.getValue().fileTypeProperty());
            processedUploadTimeColumn.setCellValueFactory(data -> data.getValue().relativeUploadTimeProperty());

            localNameColumn.setCellValueFactory(data -> data.getValue().nameProperty());
            localTypeColumn.setCellValueFactory(data -> data.getValue().typeProperty());
            localModifyTimeColumn.setCellValueFactory(data -> data.getValue().relativeModifyTimeProperty());

            // 设置数据
            processedTable.setItems(processedList);
            localFilesTable.setItems(localFolderFiles);

            try {
                // 加载数据
                loadProcessedList();
            } catch (Exception e) {
                log.error("加载云存档失败", e);
            }

            List<LocalFile> localFiles = loadLocalFolderFiles(null);
            localFolderFiles.setAll(localFiles);

            // 按钮状态绑定
            bindButtonStates();

            // 监听选择变化
            processedTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> updateProcessedButtonStates());
            localFilesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> updateLocalButtonStates());

            localFilesTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) { // 双击
                    LocalFile selectedFile = localFilesTable.getSelectionModel().getSelectedItem();
                    if (selectedFile != null && selectedFile.getType().equals("folder")) {
                        openDirectory(selectedFile.getAbsolutePath());
                    }
                    else{
                        try {
                            Runtime.getRuntime().exec("explorer "+ selectedFile.getAbsolutePath());
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    }
                }
            });

        } catch (Exception e) {
            log.error("ArchiveController 初始化失败", e);
        }
    }

    private void openDirectory(String path) {
        upFolderPath = currentFolderPath;
        currentFolderPath = path;
        localFolderFiles.setAll(loadLocalFolderFiles(currentFolderPath));
        backButton.setDisable(false);
        backButton.setVisible(true);
    }
    private void loadProcessedList() {
        // TODO: 调用接口获取 processedList 数据
        JsonNode res = httpClientUtil.getMethod("/save/save-list");
        List<Save> saveList = objectMapper.convertValue(res, new TypeReference<>() {
        });
        List<ProcessedFile> a = saveList.stream()
                .map(save -> {
                    String relativeTime = calculateRelativeTime(save.getDate());
                    String fileType = getFileType(save.getName());
                    return new ProcessedFile(
                            save.getName(),
                            save.getDate(),
                            save.getUrl(),
                            fileType,
                            relativeTime
                    );
                })
                .sorted(Comparator.comparing(ProcessedFile::getUploadTime).reversed()) // 按上传时间降序排序
                .collect(Collectors.toList());
        processedList.setAll(a);
    }

    private List<LocalFile> loadLocalFolderFiles(String folderPathParam) {
        // TODO: 获取指定路径下的文件和文件夹
        return FileHandler.getLocalFiles(folderPathParam==null ? currentFolderPath : folderPathParam);
    }

    private void bindButtonStates() {
        // 初始状态
        downloadButton.setDisable(true);
        uploadButton.setDisable(true);
        extractButton.setDisable(true);
        backupButton.setDisable(true);
    }

    private void updateLocalButtonStates() {
        LocalFile selectedLocal = localFilesTable.getSelectionModel().getSelectedItem();

        // 重置所有按钮
        downloadButton.setDisable(true);
        uploadButton.setDisable(true);
        extractButton.setDisable(true);
        backupButton.setDisable(true);
        deleteButton.setDisable(true);
        // openLocalButton 始终可用


        if (selectedLocal != null) {
            deleteButton.setDisable(false);
            if ("folder".equals(selectedLocal.getType())) {
                uploadButton.setDisable(false);
                backupButton.setDisable(false);
            } else if ("compressed".equals(selectedLocal.getType()) || selectedLocal.getType().contains("压缩")) {
                extractButton.setDisable(false);
            }
        }
    }

    private void updateProcessedButtonStates() {
        ProcessedFile selectedProcessed = processedTable.getSelectionModel().getSelectedItem();

        // 重置所有按钮
        downloadButton.setDisable(true);
        uploadButton.setDisable(true);
        extractButton.setDisable(true);
        backupButton.setDisable(true);
        deleteButton.setDisable(true);
        // openLocalButton 始终可用

        if (selectedProcessed != null) {
            downloadButton.setDisable(false);
        }

    }

    // 按钮操作方法
    @FXML
    private void handleDownload() {
        ProcessedFile selected = processedTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setStatus("正在下载...");
            progressBar.setVisible(true);
            ProgressListener progressListener = (bytesWritten, totalBytes) -> Platform.runLater(() -> {
                double progress = totalBytes > 0 ? ((double) bytesWritten / totalBytes) : 0;
                Platform.runLater(() -> {
                    progressBar.setProgress(progress);
                });
            });
            ResultListener resultListener = new ResultListener() {
                @Override
                public void onStart(){}
                @Override
                public void onSuccess(String response) {
                    Platform.runLater(() -> {
                        setStatus("下载成功: " + selected.getFileName());
                        if (autoUnzip) {
                            if (autoBackup)
                            {
                                FileHandler.backupZipFolder(folderPath
                                        ,null,null);
                            }
//                            FileHandler.unzipFolder(currentFolderPath+"\\"+selected.getFileName());
                            FileHandler.unzipFolder(response);
                            if(autodelete)
                                FileHandler.deleteFile(response);
                        }
                        localFolderFiles.setAll(loadLocalFolderFiles(null));
                    });
                }
                @Override
                public void onFailure(Exception exception) {
                    Platform.runLater(() -> {
                        setStatus("下载失败: " + selected.getFileName());
                    });
                }
                @Override
                public void onFinish() {}
            };
            // TODO: 调用下载接口
            // 示例处理
            new Thread(() -> {
                try {
                    httpClientUtil.downloadFile(new URL(selected.getDownloadUrl()),null,progressListener,resultListener);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }).start();
        }
    }

    @FXML
    private void handleUpload() {
        LocalFile selected = localFilesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setStatus("正在上传...");
            progressBar.setProgress(0);
            progressBar.setVisible(true);
            ProgressListener progressListener = (bytesWritten, totalBytes) -> Platform.runLater(() -> {
                double progress = totalBytes > 0 ? ((double) bytesWritten / totalBytes) : 0;
                Platform.runLater(() -> {
                    progressBar.setProgress(progress);
                });
            });
            ResultListener resultListener = new ResultListener() {
                @Override
                public void onStart(){}
                @Override
                public void onSuccess(String response) {
                    Platform.runLater(() -> {
                        setStatus("上传成功: " + selected.getName());
                        if (autodelete)
                            FileHandler.deleteFile(selected.getAbsolutePath());
                    });
                }
                @Override
                public void onFailure(Exception exception) {
                    Platform.runLater(() -> {
                        setStatus("上传失败: " + selected.getName());
                    });
                }
                @Override
                public void onFinish() {
                    Platform.runLater(() -> {
                        loadProcessedList();
                    });
                }
            };
            // TODO: 调用上传接口
            // 示例处理
            new Thread(() -> {
//                    fwt.setParams(currentFolderPath+"\\"+selected.getName(),uploadUrl);
//                    fwt.upload();
                File folder = new File(currentFolderPath+"\\"+selected.getName());
                File zipFile = FileHandler.zipFolder(folder, null , null);
                httpClientUtil.uploadFile(uploadUrl, zipFile, progressListener, resultListener);
            }).start();
        }
    }

    @FXML
    private void handleExtract() {
        LocalFile selected = localFilesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setStatus("正在解压缩...");
            // TODO: 调用解压缩接口
            // 示例处理
            new Thread(() -> {
                try {
                    if(autoBackup){
                        FileHandler.backupZipFolder(folderPath
                                ,null,null);
                    }
                    FileHandler.unzipFolder(currentFolderPath+"\\"+selected.getName());
                    Platform.runLater(() -> {
                        setStatus("解压缩成功: " + selected.getName());
                        if(autodelete)
                            FileHandler.deleteFile(selected.getAbsolutePath());
                        localFolderFiles.setAll(loadLocalFolderFiles(null));
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        setStatus("解压缩失败: " + selected.getName());
                    });
                }
            }).start();
        }
    }

    @FXML
    private void handleBackup() {
        LocalFile selected = localFilesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setStatus("正在备份...");
            // TODO: 调用备份接口
            // 示例处理
            new Thread(() -> {
                try {
                    FileHandler.backupZipFolder(currentFolderPath+"\\"+selected.getName()
                            ,null,null);
                    Platform.runLater(() -> {
                        localFolderFiles.setAll(loadLocalFolderFiles(null));
                        setStatus("备份成功: " + selected.getName());
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        setStatus("备份失败: " + selected.getName());
                    });
                }
            }).start();
        }
    }
    @FXML
    private void handleBack() {
        if (upFolderPath != null) {
            currentFolderPath = upFolderPath;
            localFolderFiles.setAll(loadLocalFolderFiles(currentFolderPath));
            if (upFolderPath.equals(folderPath.substring(0, folderPath.lastIndexOf("\\")))) {
                upFolderPath = null;
                backButton.setDisable(true);
                backButton.setVisible(false);
            } else {
                upFolderPath = upFolderPath.substring(0, upFolderPath.lastIndexOf("\\"));
            }
        }
    }
    @FXML
    private void handleDelete() {
        LocalFile selected = localFilesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            setStatus("正在删除...");
            new Thread(() -> {
                try {
                    FileHandler.deleteFile(selected.getAbsolutePath());
                    Platform.runLater(() -> {
                        localFolderFiles.setAll(loadLocalFolderFiles(null));
                        setStatus("删除成功: " + selected.getName());
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        setStatus("删除失败: " + selected.getName());
                    });
                }
            }).start();
        }
    }
    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    // 内部类定义

}
