package cn.lazylhxzzy.save_client.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TopNavBarController {
    @FXML
    public Button homeButton;

    @FXML
    private Button settingsButton;

    @FXML
    private Button minimizeButton;

    @FXML
    private Button closeButton;

    @FXML
    private Label pageInfo;

    private double xOffset = 0;
    private double yOffset = 0;

    @Getter
    private static TopNavBarController instance;

    @Autowired
    private MainController mainController;

    /**
     * 处理主页按钮点击事件。
     */

    @FXML
    void initialize() {
        instance = this;
        mainController.setActiveButton(homeButton);
    }

    @FXML
    public void handlePageButtonAction(ActionEvent event) {
        Button button = (Button) event.getSource();
        String pageName = button.getId().replace("Button", "");
        pageInfo.setText(pageName);
        // 更新主内容区域
        String fxmlName = "/fxml/pages/" + pageName.toLowerCase() + ".fxml";
        // 通过主控制器加载主页
        MainController mainController = MainController.getInstance();
        if (mainController != null) {
            mainController.setActiveButton(button);
            mainController.handlePageButtonAction(fxmlName);
        }
    }
    /**
     * 处理鼠标按下事件，用于窗口拖动。
     */
    @FXML
    private void handleMinimizeButtonAction() {
        // 获取当前窗口并最小化
        javafx.stage.Stage stage = (javafx.stage.Stage) closeButton.getScene().getWindow();
        stage.setIconified(true);
    }


    /**
     * 处理关闭按钮点击事件。
     */
    @FXML
    private void handleCloseButtonAction() {
        // 关闭当前窗口
        javafx.stage.Stage stage = (javafx.stage.Stage) closeButton.getScene().getWindow();
        stage.close();
        System.exit(0);
    }

    /**
     * 处理鼠标按下事件，用于窗口拖动。
     */
    @FXML
    private void handleMousePressed(MouseEvent event) {
        // 实现窗口拖动功能（参考之前的实现）
//        MainController mainController = MainController.getInstance();
//        if (mainController != null) {
//            mainController.handleMousePressed(event);
//        }
        Stage stage = (Stage) homeButton.getScene().getWindow();
        xOffset = event.getScreenX() - stage.getX();
        yOffset = event.getScreenY() - stage.getY();
    }

    /**
     * 处理鼠标拖动事件，用于窗口拖动。
     */
    @FXML
    private void handleMouseDragged(MouseEvent event) {
        // 实现窗口拖动功能（参考之前的实现）
//        MainController mainController = MainController.getInstance();
//        if (mainController != null) {
//            mainController.handleMouseDragged(event);
//        }
        Stage stage = (Stage) homeButton.getScene().getWindow();
        stage.setX(event.getScreenX() - xOffset);
        stage.setY(event.getScreenY() - yOffset);
    }

    /**
     * 获取主控制器的实例。
     *
     * @return MainController 实例
     */

}
