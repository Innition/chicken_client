package cn.lazylhxzzy.save_client.controller.pages;

import javafx.animation.FillTransition;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

@Component
public class ToggleSwitchController {

    @FXML
    private Rectangle track;

    @FXML
    private Circle toggleButton;

    @FXML
    private Label statusLabel;

    private boolean isOn = false; // 当前开关状态

    @FXML
    public void initialize() {
        // 设置初始颜色
        toggleButton.setFill(Color.WHITE);
        track.setFill(Color.WHITE);

        // 添加点击事件处理
        toggleButton.setOnMouseClicked(event -> toggleSwitch());
        track.setOnMouseClicked(event -> toggleSwitch());
    }

    /**
     * 切换开关状态
     */
    private void toggleSwitch() {
        // 定义动画持续时间
        Duration duration = Duration.millis(200);

        // 计算按钮移动的距离
        double moveDistance = track.getWidth() - toggleButton.getRadius() * 2; // 导轨宽度 - 按钮直径 - padding

        // 创建按钮滑动动画
        TranslateTransition translateTransition = new TranslateTransition(duration, toggleButton);
        translateTransition.setInterpolator(Interpolator.EASE_BOTH);

        // 创建导轨颜色变化动画
        FillTransition fillTransition = new FillTransition(duration, track);
        fillTransition.setInterpolator(Interpolator.EASE_BOTH);

        if (!isOn) {
            // 开启状态：按钮滑动到右侧，导轨变为绿色
            translateTransition.setToX(moveDistance);
            fillTransition.setToValue(Color.web("#4CAF50")); // 绿色

            // 更新状态文本
            statusLabel.setText("开");
            statusLabel.setTextFill(Color.web("#4CAF50"));
        } else {
            // 关闭状态：按钮滑动回左侧，导轨变为白色
            translateTransition.setToX(0);
            fillTransition.setToValue(Color.WHITE); // 白色

            // 更新状态文本
            statusLabel.setText("关");
            statusLabel.setTextFill(Color.GREY);
        }

        // 播放动画
        translateTransition.play();
        fillTransition.play();

        // 更新开关状态
        isOn = !isOn;
    }

    /**
     * 更新状态标签的显示
     */
    private void updateStatusLabel() {
        if (isOn) {
            statusLabel.setText("开");
            statusLabel.setTextFill(Color.web("#4CAF50"));
        } else {
            statusLabel.setText("关");
            statusLabel.setTextFill(Color.GREY);
        }
    }
}