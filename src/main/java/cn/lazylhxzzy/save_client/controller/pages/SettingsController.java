package cn.lazylhxzzy.save_client.controller.pages;

import cn.lazylhxzzy.save_client.service.ConfigRefreshService;
import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
@Slf4j
@Component
public class SettingsController {
    @FXML
    private TextField serverUrlField;

    @FXML
    private TextField downloadUrlField;

    @FXML
    private TextField ossUrlField;

    @FXML
    private TextField uploadUrlField;

    @FXML
    private TextField folderPathField;

    @FXML
    private TextField scheduleIntervalField;

    @FXML
    private CheckBox autoUnzipBox;

    @FXML
    private CheckBox autoBackupBox;

    @FXML
    private CheckBox autoDeleteBox;

    @FXML
    private Button saveButton;

    @FXML
    private Button discardButton;

    @FXML
    private Button resetButton;

    @FXML
    private StackPane autoUnzipStack;
    @Autowired
    private ConfigRefreshService configRefreshService;

    @Autowired
    private YamlConfigUtil yamlConfigUtil;

    private ObjectNode config;
    // 获取配置属性的单例实例
//    private ConfigLoader configLoader = new ConfigLoader();
//    private ConfigProperties configProperties = configLoader.loadConfig();
//    private ConfigProperties newConfigProperties =new ConfigProperties(configProperties.getUploadUrl(), configProperties.getFolderPath(), configProperties.getScheduleInterval());

    public SettingsController() throws IOException {
    }

    @FXML
    public void initialize() {
        // 加载默认配置值
        config = yamlConfigUtil.getRoot();
//        uploadUrlField.setText(newConfigProperties.getUploadUrl());
//        folderPathField.setText(newConfigProperties.getFolderPath());
//        scheduleIntervalField.setText(String.valueOf(newConfigProperties.getScheduleInterval()));
        serverUrlField.setText(config.at("/my/server/url").asText());
        downloadUrlField.setText(config.at("/my/download/url").asText());
        ossUrlField.setText(config.at("/my/download/default-url").asText());
        uploadUrlField.setText(config.at("/my/upload/url").asText());
        folderPathField.setText(config.at("/my/folder/path").asText());
        scheduleIntervalField.setText(config.at("/my/schedule/interval").asText());
        autoUnzipBox.setSelected(config.at("/my/auto/unzip").asBoolean()&&config.at("/my/auto/backup").asBoolean());
        autoUnzipBox.setSelected(config.at("/my/auto/unzip").asBoolean());
        autoBackupBox.setSelected(config.at("/my/auto/backup").asBoolean());
        autoDeleteBox.setSelected(config.at("/my/auto/delete").asBoolean());
        autoUnzipBox.setDisable(!autoBackupBox.isSelected());
        // 绑定按钮事件
        saveButton.setOnAction(e -> handleSave());
        discardButton.setOnAction(e -> handleDiscard());
        resetButton.setOnAction(e -> handleReset());
        log.info("设置页面初始化成功！");
    }

    private void handleReset() {
        try {
            yamlConfigUtil.ResetConfig();
            configRefreshService.refreshConfigurations();
            initialize();
            log.info("Reset config success!");
            showInfoDialog("重置成功", "配置文件已重置为默认配置！");
        } catch (Exception e) {
            showErrorDialog("错误", e.getMessage());
            log.error("Reset config failed: {}", e.getMessage());
        }
    }

    /**
     * 处理保存按钮点击事件。
     */
    private void handleSave() {
        Map<String, Object> updates = new HashMap<>();
        if (!Objects.equals(serverUrlField.getText(), config.at("/my/server/url").asText())) {
            updates.put("my.server.url", serverUrlField.getText());
        }
        if (!Objects.equals(downloadUrlField.getText(), config.at("/my/download/url").asText())) {
            updates.put("my.download.url", downloadUrlField.getText());
        }
        if (!Objects.equals(ossUrlField.getText(), config.at("/my/download/default-url").asText())) {
            updates.put("my.download.default-url", ossUrlField.getText());
        }
        if (!Objects.equals(uploadUrlField.getText(), config.at("/my/upload/url").asText())) {
            updates.put("my.upload.url", uploadUrlField.getText());
        }
        if (!Objects.equals(folderPathField.getText(), config.at("/my/folder/path").asText())) {
            updates.put("my.folder.path", folderPathField.getText());
        }
        if (!Objects.equals(scheduleIntervalField.getText(), config.at("/my/schedule/interval").asText())) {
            updates.put("my.schedule.interval", scheduleIntervalField.getText());
        }
        if (autoUnzipBox.isSelected() != config.at("/my/auto/unzip").asBoolean()) {
            updates.put("my.auto.unzip", autoUnzipBox.isSelected());
        }
        if (autoBackupBox.isSelected() != config.at("/my/auto/backup").asBoolean()) {
            updates.put("my.auto.backup", autoBackupBox.isSelected());
        }
        if (autoDeleteBox.isSelected() != config.at("/my/auto/delete").asBoolean()) {
            updates.put("my.auto.delete", autoDeleteBox.isSelected());
        }
        yamlConfigUtil.updateConfigToYaml(updates,null);
        configRefreshService.refreshConfigurations();
        initialize();
        showInfoDialog("保存成功", updates.toString());
        log.info("保存配置成功 : {}",updates);
    }

    /**
     * 处理放弃更改按钮点击事件。
     */
    private void handleDiscard() {
        initialize();
    }
    @FXML
    private void onAutoBackup(){
        if(autoBackupBox.isSelected()){
            autoUnzipBox.setDisable(false);
        }else{
            autoUnzipBox.setDisable(true);
            autoUnzipBox.setSelected(false);
        }
    }
    /**
     * 显示信息对话框。
     *
     * @param title   对话框标题
     * @param message 对话框内容
     */
    private void showInfoDialog(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * 显示错误对话框。
     *
     * @param title   对话框标题
     * @param message 对话框内容
     */
    private void showErrorDialog(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
