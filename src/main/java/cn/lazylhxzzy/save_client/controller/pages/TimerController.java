package cn.lazylhxzzy.save_client.controller.pages;

import cn.lazylhxzzy.save_client.handler.ScheduleHandler;
import cn.lazylhxzzy.save_client.progress.FinishOnlyListener;
import cn.lazylhxzzy.save_client.progress.ProgressListener;
import cn.lazylhxzzy.save_client.progress.ResultListener;
import cn.lazylhxzzy.save_client.service.ConfigRefreshService;
import cn.lazylhxzzy.save_client.service.FileWatcherTask;
import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.animation.FillTransition;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class TimerController {

    private int startCount = 1; // 定时任务启动次数
    // FXML 元素

    @FXML
    private Rectangle restartRectangle;

    @FXML
    private Rectangle changeConfigRectangle;

    @FXML
    private ImageView changeConfigImage;

    @FXML
    private ImageView restartImage;

    @FXML
    private Label nextCheckLabel;

    @FXML
    private ProgressBar uploadProgressBar;

    @FXML
    private Label uploadProgressLabel;

    @FXML
    private Label checkCountLabel;

    @FXML
    private Label uploadSuccessLabel;

    @FXML
    private Label uploadFailureLabel;

    @FXML
    private Label lastSuccessTimeLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private PieChart uploadPieChart;

    @FXML
    private Region uploadLight;

    @FXML
    private Region waitLight;

    @FXML
    private Region checkLight;

    @FXML
    private Rectangle track;

    @FXML
    private Circle toggleButton;

    private boolean isOn = false; // 当前开关状态
    // 配置参数
    private int interval; // 定时检查间隔（秒）
    private double scheduleInterval; // 定时任务间隔（分钟）
    private String folderPath;
    private String uploadUrl; // 假设上传的 URL
    private boolean exitWithGame;
    private boolean uploadWithExit;
    // 状态记录
//    private int checkCount = 4;
//    private int unchangedCount = 0;
//    private int uploadSuccessCount = 3;
//    private int uploadFailureCount = 1;
//    private LocalDateTime lastSuccessTime;

    private AtomicReference<Integer> uploadTimes;
    private AtomicReference<Integer> successTimes;
    private AtomicReference<Integer> failTimes;
    private AtomicReference<Integer> tryTimes;
    private AtomicReference<Integer> unchangedTimes;
    private AtomicReference<String> lastSuccessTime;
    private AtomicReference<Integer> uploadTimesAndAvoidSql;
    private AtomicReference<Boolean> isUploading;
    // 定时任务管理
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> scheduledFuture;
    private long previousModifiedTime = -1;

    private TranslateTransition buttonOnTransition;
    private TranslateTransition buttonOffTransition;
    private FillTransition lightOnTransition;
    private FillTransition lightOffTransition;

    @Autowired
    private YamlConfigUtil yamlConfigUtil;

    @Autowired
    private ConfigRefreshService configRefreshService;

    @Autowired
    private FrpController frpController;

    @Autowired
    private ScheduleHandler scheduleHandler;

    private FileWatcherTask fwt;
    private Runnable watcher;
    private final int checkInterval=1;
    private int counts=0;

    @Autowired
    private TimerController(FileWatcherTask fwt) {
        this.fwt = fwt;
        this.uploadTimes = fwt.getUploadTimes();
        this.successTimes = fwt.getSuccessTimes();
        this.failTimes = fwt.getFailTimes();
        this.tryTimes = fwt.getTryTimes();
        this.unchangedTimes = fwt.getUnchangedTimes();
        this.lastSuccessTime = fwt.getLastSuccessTime();
        this.uploadTimesAndAvoidSql = fwt.getUploadTimesAndAvoidSql();
        this.isUploading = fwt.getIsUploading();
    }
//    private StatusWatcherTask swt;

    String cron;


    @FXML
    public void initialize() {
        if(isOn){
            Platform.runLater(()->{
                toggleButton.setTranslateX(track.getWidth() - toggleButton.getRadius() * 2);
                track.setFill(Color.web("#4CAF50")); // 绿色
                lightControl(1);
            });
        }
        // 初始化 UI 状态
        ObjectNode root = yamlConfigUtil.getRootResolved();
        // 这里假设从某处获取配置，您可以根据实际情况修改
        this.scheduleInterval = Double.parseDouble(root.at("/my/schedule/interval").asText()); // 从配置中获取 scheduleInterval
//        this.interval = scheduleInterval*60; // 从配置中获取 interval
        this.interval = (int)(this.scheduleInterval*60); // 从配置中获取 interval
        this.folderPath = root.at("/my/folder/path").asText(); // 从配置中获取 folderPath
        this.uploadUrl = root.at("/my/upload/url").asText(); // 从配置中获取 uploadUrl
        this.exitWithGame = root.at("/timer/exitWithGame").asBoolean(); // 从配置中获取 exitWithGame
        this.uploadWithExit = root.at("/timer/uploadWithExit").asBoolean(); // 从配置中获取 uploadWithExit

        toggleButton.setFill(Color.WHITE);
        track.setFill(Color.WHITE);

        // 添加点击事件处理
        toggleButton.setOnMouseClicked(event -> toggleSwitch(null));
        track.setOnMouseClicked(event -> toggleSwitch(null));

        changeConfigRectangle.setOnMouseClicked(event -> handleChangeConfig());
        changeConfigImage.setOnMouseClicked(event -> handleChangeConfig());

        restartRectangle.setOnMouseClicked(event -> {
                handleRestart();
        });
        restartImage.setOnMouseClicked(event -> {
                handleRestart();
        });

        // 初始化统计信息
        checkCountLabel.setText(String.valueOf(tryTimes.get()));
        uploadSuccessLabel.setText(String.valueOf(successTimes.get()));
        uploadFailureLabel.setText(String.valueOf(failTimes.get()));
        lastSuccessTimeLabel.setText(lastSuccessTime.get());

        // 初始化饼状图
        updatePieChart();

        // 初始化定时任务
        initScheduledTask();

        // 初始化进度条
        uploadProgressBar.setProgress(0.0);
        uploadProgressLabel.setText("0%");

        // 定义动画持续时间
        javafx.util.Duration duration = javafx.util.Duration.millis(200);
        // 计算按钮移动的距离
        double moveDistance = track.getWidth() - toggleButton.getRadius() * 2; // 导轨宽度 - 按钮直径 - padding
        // 创建按钮滑动动画
        buttonOnTransition = new TranslateTransition(duration, toggleButton);
        buttonOffTransition = new TranslateTransition(duration, toggleButton);
        buttonOnTransition.setInterpolator(Interpolator.EASE_BOTH);
        buttonOffTransition.setInterpolator(Interpolator.EASE_BOTH);
        buttonOnTransition.setToX(moveDistance);
        buttonOffTransition.setToX(0);
        lightOnTransition = new FillTransition(duration, track);
        lightOffTransition = new FillTransition(duration, track);
        lightOnTransition.setInterpolator(Interpolator.EASE_BOTH);
        lightOffTransition.setInterpolator(Interpolator.EASE_BOTH);
        lightOnTransition.setToValue(Color.web("#4CAF50")); // 绿色
        lightOffTransition.setToValue(Color.WHITE); // 白色

        // 确保在应用关闭时停止定时任务
        Platform.runLater(() -> {
            Stage stage = (Stage) toggleButton.getScene().getWindow();
            stage.setOnCloseRequest(event -> {
                if (scheduleHandler.queryTask()!= null) {
                    scheduleHandler.stopAllTask();
                }
            });
        });
    }
    private void reset(){
        Platform.runLater(() -> {
            counts=0;
            uploadProgressBar.setProgress(0.0);
            uploadProgressLabel.setText("0%");
            nextCheckLabel.setText("下次检查时间：...");
        });
    }
    private void toggleSwitch(@Nullable ResultListener resultListener) {
        // 禁用按钮和导轨
        track.setDisable(true);
        toggleButton.setDisable(true);
        buttonOnTransition.setOnFinished(event -> {
            track.setDisable(false);
            toggleButton.setDisable(false);
            if (resultListener!= null)
                resultListener.onFinish();
        });
        buttonOffTransition.setOnFinished(event -> {
            track.setDisable(false);
            toggleButton.setDisable(false);
            if (resultListener!= null)
                resultListener.onFinish();
        });
        if (!isOn) {
            // 开启状态：按钮滑动到右侧，导轨变为绿色
            startScheduledTask();
            lightControl(1);
            buttonOnTransition.play();
            lightOnTransition.play();
        } else {
            // 关闭状态：按钮滑动回左侧，导轨变为白色
            stopScheduledTask();
            lightControl(0);
            buttonOffTransition.play();
            lightOffTransition.play();
            reset();
        }
        // 更新开关状态
        isOn = !isOn;
        syncFrpWithTimer(isOn);
    }
    public void stopFromGameExit(boolean uploadAfter) {
        Platform.runLater(() -> {
            if (isOn) {
                if (toggleButton != null && track != null) {
                    toggleSwitch(null);
                } else {
                    stopScheduledTask();
                    isOn = false;
                }
            }
            if (uploadAfter) {
                new Thread(() -> {
                    try {
                        fwt.upload();
                        setParams();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }).start();
            }
        });
    }
    private void syncFrpWithTimer(boolean targetOn) {
        ObjectNode cfg = yamlConfigUtil.getConfigFromYaml(null);
        if (cfg.at("/frpc/followTimer").asBoolean(false)) {
            frpController.syncFromTimer(targetOn);
        }
    }
    private void setCron() {
        int intervalMinutes, intervalSeconds;
        if (interval < 60) {
            intervalSeconds = interval;
            cron = "0/" + intervalSeconds + " * * * * ?";
        } else {
            intervalMinutes = interval/60;
            cron = "0 0/" + intervalMinutes + " * * * ?";
        }
    }
    private void startScheduledTask() {
        scheduleHandler.startTask(fwt, cron);
        scheduleHandler.startTask(watcher, "0/"+checkInterval+" * * * * ?");
    }
    private void stopScheduledTask() {
        scheduleHandler.stopAllTask();
    }
    private void initScheduledTask() {
        setCron();
        if (cron == null) {
            showAlert(Alert.AlertType.ERROR, "错误", "定时检查间隔必须为(0,60)分钟");
            return;
        }
        ResultListener fwtResultListener = new ResultListener() {
            @Override
            public void onStart() {
                System.out.println("onStart");
                startCount ++;
                Platform.runLater(() -> {
                    lightControl(startCount);
                });
                if (startCount == 2) {
                    stopScheduledTask();
                }
                counts = 0;
            }
            @Override
            public void onSuccess(String result) {
                System.out.println("onSuccess");
                setStatus("上传成功！");
                Platform.runLater(() -> {
                    updatePieChart();
                });
            }
            @Override
            public void onFailure(Exception e) {
                System.out.println("onFailure");
                setStatus(e.getMessage());
                Platform.runLater(() -> {
                    updatePieChart();
                });
            }
            @Override
            public void onFinish() {
                System.out.println("onFinish");
                Task<Void> task = new Task<Void>() {
                    @Override
                    protected Void call() throws Exception {
                        Thread.sleep(500);
                        if (isOn) {
                            startScheduledTask();
                            Platform.runLater(() -> {
                                lightControl(1);
                                setParams();
                            });
                        }
                        startCount = 1;
                        return null;
                    }
                };
                new Thread(task).start();
            }
        };
        ProgressListener fwtProgressListener = new ProgressListener() {
            @Override
            public void onProgress(long bytesWritten, long totalBytes) {
                double progress = totalBytes > 0 ? ((double) bytesWritten / totalBytes) : 0;
                Platform.runLater(() -> {
                    uploadProgressBar.setProgress(progress);
                    uploadProgressLabel.setText(String.format("%.0f%%", progress * 100));
                    if(progress==1){
                        setStatus("上传完成,正在等待服务器响应");
                    }
                });
            }
        };
        fwt.setParams(folderPath, uploadUrl, fwtProgressListener, fwtResultListener);
        watcher = () -> {
            if(!isUploading.get()) {
                counts++;
                if(counts*checkInterval>=interval){
                    counts = 0;
                }
            }
            else{
                counts=0;
            }
            Platform.runLater(() -> {nextCheckLabel.setText(getRelativeTime(LocalDateTime.now().plusSeconds(interval-counts*checkInterval)));});
        };
    }
    @FXML
    private void handleRestart(){
        if (!isOn){
            showAlert(Alert.AlertType.ERROR, "错误", "请先打开定时任务");
            return;
        }
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                Platform.runLater(() -> {
                    toggleSwitch(new FinishOnlyListener() {
                        @Override
                        public void onFinish() {
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            toggleSwitch(null);
                        }
                    });
                });
                return null;
            }};
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }
    @FXML
    private void handleChangeConfig() {
        // 创建弹窗
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.setTitle("更改配置");

        // 创建输入控件
        Label intervalLabel = new Label("定时检查间隔（分钟）：");
        TextField intervalField = new TextField(String.valueOf(scheduleInterval));

        Label folderPathLabel = new Label("文件夹路径：");
        TextField folderPathField = new TextField(folderPath);

        CheckBox exitWithGameCheck = new CheckBox("跟随游戏进程关闭");
        exitWithGameCheck.setSelected(exitWithGame);

        CheckBox uploadWithExitCheck = new CheckBox("跟随关闭时进行上传（注意需开启上一选项）");
        uploadWithExitCheck.setSelected(uploadWithExit);

        Button saveButton = new Button("保存");
        Button cancelButton = new Button("取消");

        HBox buttonBox = new HBox(10, saveButton, cancelButton);
        buttonBox.setSpacing(10);
        buttonBox.setStyle("-fx-alignment: center;");

        VBox layout = new VBox(10, intervalLabel, intervalField, folderPathLabel, folderPathField, exitWithGameCheck, uploadWithExitCheck, buttonBox);
        layout.setPadding(new Insets(20));

        Scene scene = new Scene(layout, 400, 250);
        popupStage.setScene(scene);

        // 处理按钮事件
        saveButton.setOnAction(event -> {
            try {
                double newInterval = Double.parseDouble(intervalField.getText());
                String newFolderPath = folderPathField.getText();
                boolean newExitWithGame = exitWithGameCheck.isSelected();
                boolean newUploadWithExit = uploadWithExitCheck.isSelected();
                if (newInterval <= 0) {
                    showAlert(Alert.AlertType.ERROR, "错误", "定时检查间隔必须为正数");
                    return;
                }

                File folder = new File(newFolderPath);
                if (!folder.exists() || !folder.isDirectory()) {
                    showAlert(Alert.AlertType.ERROR, "错误", "无效的文件夹路径");
                    return;
                }
                // 更新配置
                this.interval = (int)(newInterval*60);
                this.folderPath = newFolderPath;
                this.exitWithGame = newExitWithGame;
                this.uploadWithExit = newUploadWithExit;
                handleSaveConfig(newInterval, newFolderPath,newExitWithGame,newUploadWithExit);
                popupStage.close();
                // 重新启动定时任务
//                if (isOn) {
//                    toggleSwitch();
//                }
                initScheduledTask();
                if (isOn)
                    handleRestart();
//                showAlert(Alert.AlertType.INFORMATION, "成功", "配置已保存");
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "错误", e.getMessage());
            }
        });
        cancelButton.setOnAction(event -> popupStage.close());
        popupStage.showAndWait();
    }
    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    private void handleSaveConfig(double newInterval, String newFolderPath, boolean newExitWithGame, boolean newUploadWithExit) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("my.schedule.interval", newInterval);
        updates.put("my.folder.path", newFolderPath);
        updates.put("timer.exitWithGame", newExitWithGame);
        updates.put("timer.uploadWithExit", newUploadWithExit);
        yamlConfigUtil.updateConfigToYaml(updates,null);
        configRefreshService.refreshConfigurations();
    }
    public void lightControl(int label) {
        //恢复默认状态
        uploadLight.setStyle("-fx-background-color: gray; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");
        waitLight.setStyle("-fx-background-color: gray; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");
        checkLight.setStyle("-fx-background-color: gray; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");

        switch (label){
            case 1:
                waitLight.setStyle("-fx-background-color: green; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");
                break;
            case 2:
                checkLight.setStyle("-fx-background-color: green; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");
                break;
            case 3:
                uploadLight.setStyle("-fx-background-color: green; -fx-border-radius: 7.5; -fx-background-radius: 7.5;");
                break;
            default:
                break;
        }
    }
    private void setParams() {
        Platform.runLater(() -> {
            checkCountLabel.setText(String.valueOf(tryTimes.get()));
            uploadSuccessLabel.setText(String.valueOf(successTimes.get()));
            uploadFailureLabel.setText(String.valueOf(failTimes.get()));
            lastSuccessTimeLabel.setText(lastSuccessTime.get());
        });
    }
    private void updatePieChart() {
        uploadPieChart.setLegendVisible(false);
        uploadPieChart.getData().clear();
        int total = uploadTimes.get();
        if (total == 0) {
            PieChart.Data waitingData = new PieChart.Data("等候中 (" + String.format("%.1f", 100.0) + "%)", 1);
            uploadPieChart.getData().addAll(waitingData);
            addPieChartDataStyle(waitingData, "gray");
        } else {
            double successPercentage = ((double) successTimes.get() / total) * 100;
            double failurePercentage = ((double) failTimes.get() / total) * 100;
            PieChart.Data successData = new PieChart.Data("成功 (" + String.format("%.1f", successPercentage) + "%)", successTimes.get());
            PieChart.Data failureData = new PieChart.Data("失败 (" + String.format("%.1f", failurePercentage) + "%)", failTimes.get());
            uploadPieChart.getData().addAll(successData, failureData);
            addPieChartDataStyle(successData, "green"); // 绿色
            addPieChartDataStyle(failureData, "red"); // 红色
        }
        System.out.println("饼状图数据更新完成");
    }
    private void addPieChartDataStyle(PieChart.@NotNull Data data, String color) {
        data.getNode().setStyle("-fx-pie-color: " + color + ";");
    }
    private void setStatus(String message) {
        // 可以在顶部状态栏添加一个状态标签
        // 这里假设有一个状态标签用于显示信息
        Platform.runLater(() -> {
            statusLabel.setText(message);
        });
        // 根据您的 FXML 文件，此处不具体实现
    }
    private @NotNull String getRelativeTime(LocalDateTime time) {
        Duration duration = Duration.between(time, LocalDateTime.now());
        String suffix = "";
        if (duration.isNegative()) {
            suffix = "后";
        }else{
            suffix = "前";
        }
        duration = duration.abs();
        long seconds = duration.getSeconds();
        if (seconds < 60) {
            return seconds + "秒" + suffix;
        }
        long minutes = duration.toMinutes();
        if (minutes < 60) {
            return minutes + "分钟" + suffix;
        }
        long hours = duration.toHours();
        if (hours < 24) {
            return hours + "小时" + suffix;
        }
        long days = duration.toDays();
        if (days < 30) {
            return days + "天"  + suffix;
        }
        long months = days / 30;
        if (months < 12) {
            return months + "个月" + suffix;
        }
        long years = months / 12;
        return years + "年" + suffix;
    }
}
