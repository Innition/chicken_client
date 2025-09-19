package cn.lazylhxzzy.save_client.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class MainController {

    // 获取单例实例
    // 单例实例
    @Getter
    private static MainController instance;

    @FXML
    private Label pageInfo;
    // 顶部导航栏按钮
    @FXML
    private Button homeButton;

    @FXML
    private Button settingsButton;

    @FXML
    private Button minimizeButton;

    @FXML
    private Button closeButton;

    // 左侧导航栏按钮
    @FXML
    private Button archiveButton;

    @FXML
    private Button timerButton;

    @FXML
    private Button frpButton;


    // 主内容区域
    @FXML
    private StackPane mainContent;

    // 当前激活按钮
    private Button activeButton;

    // 用于窗口拖动
    private double xOffset = 0;
    private double yOffset = 0;
    private final ApplicationContext applicationContext;
    @Autowired
    public MainController(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
    @FXML
    public void initialize() throws IOException {
        // 设置单例实例
        instance = this;
        // 调试输出
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/pages/home.fxml"));
        loader.setControllerFactory(applicationContext::getBean);
        Parent page = loader.load();
        mainContent.getChildren().clear();
        mainContent.getChildren().add(page);
    }


    // 处理存档按钮点击
    @FXML
    private void handleArchiveButtonAction() {
        setActiveButton(archiveButton);
        pageInfo.setText("存档");
        // 更新主内容区域
        // 例如，加载存档页面内容
    }

    // 处理定时按钮点击
    @FXML
    private void handleTimerButtonAction() {
        setActiveButton(timerButton);
        pageInfo.setText("定时");
        // 更新主内容区域
        // 例如，加载定时页面内容
    }

    // 处理FRP按钮点击
    @FXML
    private void handleFrpButtonAction() {
        setActiveButton(frpButton);
        pageInfo.setText("FRP");
        // 更新主内容区域
        // 例如，加载FRP页面内容
    }

    /**
     * 设置当前激活按钮，并更新样式。
     *
     * @param button 要激活的按钮
     */
    public void setActiveButton(Button button) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("active-button");
        }
        if (button != null) {
            activeButton = button;
            activeButton.getStyleClass().add("active-button");
        }
    }

    /**
     * 实现窗口拖动功能。
     * 绑定到主布局或顶部导航栏的鼠标事件。
     */
    @FXML
    public void handleMousePressed(MouseEvent event) {
        Stage stage = (Stage) homeButton.getScene().getWindow();
        xOffset = event.getScreenX() - stage.getX();
        yOffset = event.getScreenY() - stage.getY();
    }

    @FXML
    public void handleMouseDragged(MouseEvent event) {
        Stage stage = (Stage) homeButton.getScene().getWindow();
        stage.setX(event.getScreenX() - xOffset);
        stage.setY(event.getScreenY() - yOffset);
    }

    @FXML
    public void handlePageButtonAction(String fxmlName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlName));
            loader.setControllerFactory(applicationContext::getBean);
            Parent page = loader.load();
            mainContent.getChildren().clear();
            mainContent.getChildren().add(page);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
