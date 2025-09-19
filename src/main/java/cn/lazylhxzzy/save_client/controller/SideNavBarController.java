package cn.lazylhxzzy.save_client.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import org.springframework.stereotype.Component;

@Component
public class SideNavBarController {
    // 左侧导航栏按钮
    @FXML
    private Button archiveButton;

    @FXML
    private Button timerButton;

    @FXML
    private Button frpButton;

    @FXML
    private Button testButton;

    @FXML
    private void handlePageButtonAction(ActionEvent event) {
        TopNavBarController topNavBarController = TopNavBarController.getInstance();
        topNavBarController.handlePageButtonAction(event);
    }
}
