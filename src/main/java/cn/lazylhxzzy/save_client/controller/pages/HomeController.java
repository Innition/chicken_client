package cn.lazylhxzzy.save_client.controller.pages;

import cn.lazylhxzzy.save_client.handler.UpdateHandler;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;


@Component
public class HomeController {

    @FXML
    private Label currentVersionLabel;

    @FXML
    private Label latestVersionLabel;

    @FXML
    private TextArea updateLogArea;

    @FXML
    private Button updateButton;


    @Autowired
    private UpdateHandler updateHandler;

//    @Autowired
//    private HttpClientUtil httpClientUtil;
//    @Autowired
//    private ObjectMapper objectMapper;

    @FXML
    public void initialize() throws JSONException, IOException {
//        updateHandler = applicationContext.getBean(UpdateHandler.class);
        // 设置当前版本和最新版本标签
        JSONObject updateInfo = updateHandler.checkUpdate();
        String currentVersion = updateInfo.get("currentVersion").toString();
        currentVersionLabel.setText(currentVersion);
        try {
            // 调用 checkUpdate() 方法获取更新信息
            String latestVersion = updateInfo.get("latestVersion").toString();
            String description = updateInfo.get("description").toString().replace("\\r\\n", "\r\n");
            latestVersionLabel.setText(latestVersion);
            updateLogArea.setText(description);
            // 设置更新日志
            if (description.isEmpty() || description.equals("null")) {
                updateLogArea.setText("暂无");
            }
            else {
                updateLogArea.setText(description);
            }
            String[] latestVersionArr = latestVersion.split("\\.");
            String[] versionArr = currentVersion.split("\\.");
            boolean isUpdateAvailable= false;
            for (int i = 0; i < latestVersionArr.length; i++) {
                if (i >= versionArr.length) {
                    break;
                }
                int latestVersionNum = Integer.parseInt(latestVersionArr[i]);
                int versionNum = Integer.parseInt(versionArr[i]);
                if (latestVersionNum > versionNum) {
                    isUpdateAvailable = true;
                    break;
                }
            }
            // 判断是否需要显示更新按钮
            if (isUpdateAvailable) {
                updateButton.setVisible(true);
            } else {
                updateButton.setVisible(false);
            }

        } catch (Exception e) {
            latestVersionLabel.setText("获取失败");
            showErrorDialog("更新检查失败", "无法检查更新。请稍后再试。");
        }
    }

    /**
     * 处理更新按钮点击事件。
     */
    @FXML
    private void handleUpdateAction() {
        showInfoDialog("正在更新...","程序即将重启");
        try{
            updateHandler.update(latestVersionLabel.getText());
        }catch (Exception e){
            showErrorDialog("更新失败", "更新失败，请检查网络连接或联系作者。");
        }
    }

    /**
     * 显示错误对话框。
     *
     * @param title   对话框标题
     * @param message 对话框内容
     */
    private void showErrorDialog(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * 显示信息对话框。
     *
     * @param title   对话框标题
     * @param message 对话框内容
     */
    private void showInfoDialog(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}
