package cn.lazylhxzzy.save_client.controller.pages;

import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.animation.FillTransition;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Component
@Slf4j
public class FrpController {

    private static final Path TOML_PATH = Paths.get("config", "frpc.toml");

    private boolean isOn = false;
    private TranslateTransition buttonOnTransition;
    private TranslateTransition buttonOffTransition;
    private FillTransition lightOnTransition;
    private FillTransition lightOffTransition;

    @FXML
    private Rectangle track;

    @FXML
    private Circle toggleButton;

    @FXML
    private Rectangle restartRectangle;

    @FXML
    private Rectangle configRectangle;

    @FXML
    private ImageView configImage;

    @FXML
    private ImageView restartImage;

    @FXML
    private Label stateLabel;

    @FXML
    private TextField configPathField;

    @FXML
    private Label pidLabel;

    @FXML
    private Label uptimeLabel;

    @FXML
    private TextArea consoleOutputArea;

    @FXML
    private Button openConfigButton;

    @FXML
    private Button reloadConfigButton;

    @Autowired
    private YamlConfigUtil yamlConfigUtil;

    @Autowired
    private cn.lazylhxzzy.save_client.handler.FileHandler fileHandler;

    @FXML
    private void initialize() {
        stateLabel.setText("未运行");
        pidLabel.setText("PID：-");
        uptimeLabel.setText("运行时长：-");

        if (consoleOutputArea != null) {
            consoleOutputArea.setEditable(false);
            consoleOutputArea.setWrapText(true);
        }

        toggleButton.setFill(Color.WHITE);
        track.setFill(Color.WHITE);

        setupToggleAnimations();
        toggleButton.setOnMouseClicked(event -> toggleSwitch());
        track.setOnMouseClicked(event -> toggleSwitch());

        if (configRectangle != null) {
            configRectangle.setOnMouseClicked(event -> openConfigDialog());
        }
        if (configImage != null) {
            configImage.setOnMouseClicked(event -> openConfigDialog());
        }
        if (openConfigButton != null) {
            openConfigButton.setOnAction(event -> openConfigDialog());
        }
        if (reloadConfigButton != null) {
            reloadConfigButton.setOnAction(event -> reloadConfigPath());
        }

        ObjectNode root = yamlConfigUtil.getConfigFromYaml(null);
        String frpcAddress = root.at("/frpc/address").asText("");
        updateFrpcAvailability(frpcAddress);
    }

    public void setRunning(boolean running) {
        stateLabel.setText(running ? "运行中" : "未运行");
    }

    public void setConfigPath(String path) {
        if (configPathField != null) {
            configPathField.setText(path);
        }
    }

    public void setProcessInfo(String pidText, String uptimeText) {
        pidLabel.setText(pidText);
        uptimeLabel.setText(uptimeText);
    }

    public void appendConsoleLine(String line) {
        if (consoleOutputArea == null) {
            return;
        }
        if (consoleOutputArea.getText().isEmpty()) {
            consoleOutputArea.appendText(line);
        } else {
            consoleOutputArea.appendText(System.lineSeparator() + line);
        }
        consoleOutputArea.setScrollTop(Double.MAX_VALUE);
    }

    private void setupToggleAnimations() {
        Duration duration = Duration.millis(200);
        double moveDistance = track.getWidth() - toggleButton.getRadius() * 2;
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
        lightOnTransition.setToValue(Color.web("#4CAF50"));
        lightOffTransition.setToValue(Color.WHITE);
    }

    private void toggleSwitch() {
        track.setDisable(true);
        toggleButton.setDisable(true);

        buttonOnTransition.setOnFinished(event -> enableToggle());
        buttonOffTransition.setOnFinished(event -> enableToggle());

        if (!isOn) {
            buttonOnTransition.play();
            lightOnTransition.play();
            setRunning(true);
        } else {
            buttonOffTransition.play();
            lightOffTransition.play();
            setRunning(false);
        }
        isOn = !isOn;
    }

    private void enableToggle() {
        Platform.runLater(() -> {
            track.setDisable(false);
            toggleButton.setDisable(false);
        });
    }

    private void restartToggleVisual() {
        Platform.runLater(() -> {
            toggleSwitch();
            toggleSwitch();
        });
    }

    private void reloadConfigPath() {
        setConfigPath(TOML_PATH.toString());
    }

    private void updateFrpcAvailability(String frpcAddress) {
        boolean hasPath = frpcAddress != null && !frpcAddress.isBlank();
        setConfigPath(hasPath ? frpcAddress : "");
        if (!hasPath) {
            setRunning(false);
            stateLabel.setText("未配置frpc.exe地址");
            isOn = false;
            toggleButton.setTranslateX(0);
            track.setFill(Color.WHITE);
        }
        track.setDisable(!hasPath);
        toggleButton.setDisable(!hasPath);
        if (restartRectangle != null) {
            restartRectangle.setDisable(!hasPath);
        }
        if (restartImage != null) {
            restartImage.setDisable(!hasPath);
        }
    }

    private void openConfigDialog() {
        ObjectNode root = yamlConfigUtil.getConfigFromYaml(null);
        String frpcAddress = root.at("/frpc/address").asText("");
        boolean followTimer = root.at("/frpc/followTimer").asBoolean(false);
        boolean exitWithGame = root.at("/frpc/exitWithGame").asBoolean(false);
        TomlConfig tomlConfig = loadTomlConfig();

        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.setTitle("FRP 配置");

        TextField frpcPathField = new TextField(frpcAddress);
        frpcPathField.setPromptText("选择 frpc.exe 路径");
        Button chooseFrpcBtn = new Button("选择 frpc.exe");
        Button downloadFrpcBtn = new Button("下载 frpc");
        chooseFrpcBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("选择 frpc.exe");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("frpc 可执行文件", "*.exe"));
            if (!frpcAddress.isEmpty()) {
                File current = new File(frpcAddress);
                if (current.getParentFile() != null && current.getParentFile().exists()) {
                    chooser.setInitialDirectory(current.getParentFile());
                }
            }
            File file = chooser.showOpenDialog(popupStage);
            if (file != null) {
                frpcPathField.setText(file.getAbsolutePath());
            }
        });
        downloadFrpcBtn.setOnAction(e -> {
            try {
                Path downloaded = downloadFrpcWithExclusion(popupStage);
                if (downloaded != null) {
                    frpcPathField.setText(downloaded.toString());
                }
            } catch (Exception ex) {
                log.error("下载 frpc 失败", ex);
                showAlert(Alert.AlertType.ERROR, "下载失败", ex.getMessage());
            }
        });

        TextField serverAddrField = new TextField(Optional.ofNullable(tomlConfig.getServerAddr()).orElse(""));
        TextField serverPortField = new TextField(String.valueOf(tomlConfig.getServerPort()));
        TextField tokenField = new TextField(Optional.ofNullable(tomlConfig.getToken()).orElse(""));
        TextField nameField = new TextField(Optional.ofNullable(tomlConfig.getProxyName()).orElse(""));
        ComboBox<String> typeCombo = new ComboBox<>();
        typeCombo.getItems().addAll("tcp", "udp");
        typeCombo.setValue(tomlConfig.getType());
        TextField localIpField = new TextField(Optional.ofNullable(tomlConfig.getLocalIP()).orElse("127.0.0.1"));
        TextField localPortField = new TextField(String.valueOf(tomlConfig.getLocalPort()));
        TextField remotePortField = new TextField(String.valueOf(tomlConfig.getRemotePort()));

        CheckBox followTimerCheck = new CheckBox("跟随定时任务启动");
        followTimerCheck.setSelected(followTimer);
        CheckBox exitWithGameCheck = new CheckBox("跟随游戏进程退出");
        exitWithGameCheck.setSelected(exitWithGame);

        GridPane tomlGrid = new GridPane();
        tomlGrid.setHgap(10);
        tomlGrid.setVgap(10);
        tomlGrid.addRow(0, new Label("服务器地址"), serverAddrField);
        tomlGrid.addRow(1, new Label("服务器端口"), serverPortField);
        tomlGrid.addRow(2, new Label("授权令牌"), tokenField);
        tomlGrid.addRow(3, new Label("协议名称"), nameField);
        tomlGrid.addRow(4, new Label("协议类型"), typeCombo);
        tomlGrid.addRow(5, new Label("本地 IP"), localIpField);
        tomlGrid.addRow(6, new Label("本地端口"), localPortField);
        tomlGrid.addRow(7, new Label("远程端口"), remotePortField);

        VBox frpcPathBox = new VBox(6, new Label("frpc 程序路径"), new HBox(8, frpcPathField, chooseFrpcBtn, downloadFrpcBtn));
        frpcPathBox.setSpacing(6);

        VBox tomlBox = new VBox(10, new Label("frpc.toml 配置"), tomlGrid);
        tomlBox.setPadding(new Insets(10, 0, 0, 0));

        VBox checkboxBox = new VBox(6, new Label("启动选项"), followTimerCheck, exitWithGameCheck);
        checkboxBox.setPadding(new Insets(10, 0, 0, 0));

        Button saveButton = new Button("保存");
        Button cancelButton = new Button("取消");
        HBox buttonBox = new HBox(10, saveButton, cancelButton);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        VBox layout = new VBox(10, frpcPathBox, tomlBox, checkboxBox, buttonBox);
        layout.setPadding(new Insets(16));

        saveButton.setOnAction(event -> {
            try {
                handleSaveConfig(
                        frpcPathField.getText(),
                        serverAddrField.getText(),
                        serverPortField.getText(),
                        tokenField.getText(),
                        nameField.getText(),
                        typeCombo.getValue(),
                        localIpField.getText(),
                        localPortField.getText(),
                        remotePortField.getText(),
                        followTimerCheck.isSelected(),
                        exitWithGameCheck.isSelected()
                );
                popupStage.close();
            } catch (IllegalArgumentException ex) {
                showAlert(Alert.AlertType.ERROR, "校验错误", ex.getMessage());
        } catch (Exception ex) {
            log.error("保存 frpc 配置失败", ex);
            showAlert(Alert.AlertType.ERROR, "保存失败", "保存配置时发生错误：" + ex.getMessage());
        }
    });
        cancelButton.setOnAction(event -> popupStage.close());

        popupStage.setScene(new javafx.scene.Scene(layout, 520, 480));
        popupStage.showAndWait();
    }

    private void handleSaveConfig(String frpcPath,
                                  String serverAddr,
                                  String serverPort,
                                  String token,
                                  String proxyName,
                                  String type,
                                  String localIP,
                                  String localPort,
                                  String remotePort,
                                  boolean followTimer,
                                  boolean exitWithGame) throws IOException {
        if (frpcPath == null || frpcPath.isBlank()) {
            throw new IllegalArgumentException("请选择 frpc.exe 路径");
        }
        File frpcFile = new File(frpcPath);
        if (!frpcFile.exists() || !frpcFile.getName().toLowerCase().endsWith(".exe")) {
            throw new IllegalArgumentException("frpc 路径无效或不是 exe 文件");
        }
        if (serverAddr == null || serverAddr.isBlank()) {
            throw new IllegalArgumentException("服务器地址不能为空");
        }
        int sPort = parsePort(serverPort, "服务器端口");
        int lPort = parsePort(localPort, "本地端口");
        int rPort = parsePort(remotePort, "远程端口");
        if (proxyName == null || proxyName.isBlank()) {
            throw new IllegalArgumentException("协议名称不能为空");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("请选择协议类型");
        }
        if (token == null) {
            token = "";
        }
        if (localIP == null || localIP.isBlank()) {
            localIP = "127.0.0.1";
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("frpc.address", frpcPath);
        updates.put("frpc.followTimer", followTimer);
        updates.put("frpc.exitWithGame", exitWithGame);
        yamlConfigUtil.updateConfigToYaml(updates, null);

        writeToml(serverAddr, sPort, token, proxyName, type, localIP, lPort, rPort);
        updateFrpcAvailability(frpcPath);
        setConfigPath(TOML_PATH.toString());
        if (isOn) {
            restartToggleVisual();
        }
    }

    private Path downloadFrpcWithExclusion(Stage owner) throws IOException {
        Path frpDir = Paths.get("frp").toAbsolutePath().normalize();
        Files.createDirectories(frpDir);

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("防病毒排除提示");
        alert.setHeaderText("frpc 可能被 Windows 防病毒拦截");
        alert.setContentText("是否将 " + frpDir + " 添加到防病毒排除列表？");
        alert.initOwner(owner);
        Optional<javafx.scene.control.ButtonType> result = alert.showAndWait();
        if (result.isEmpty() || result.get() != javafx.scene.control.ButtonType.OK) {
            return null;
        }

        addDefenderExclusion(frpDir);

        ObjectNode root = yamlConfigUtil.getConfigFromYaml(null);
        String downloadUrl = root.at("/frpc/download-url").asText("");
        if (downloadUrl == null || downloadUrl.isBlank()) {
            throw new IllegalArgumentException("未配置 frpc.download-url");
        }

        URL url = new URL(downloadUrl);
        fileHandler.downloadFile(url, frpDir.toString());

        Path exePath = frpDir.resolve("frpc.exe");
        if (!Files.exists(exePath)) {
            try (Stream<Path> paths = Files.list(frpDir)) {
                Optional<Path> firstExe = paths.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".exe")).findFirst();
                if (firstExe.isPresent()) {
                    exePath = firstExe.get();
                }
            }
        }
        if (!Files.exists(exePath)) {
            throw new IOException("下载完成但未找到 frpc.exe");
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("frpc.address", exePath.toString());
        yamlConfigUtil.updateConfigToYaml(updates, null);

        showAlert(Alert.AlertType.INFORMATION, "下载成功", "frpc 已下载到 " + exePath);
        updateFrpcAvailability(exePath.toString());
        return exePath;
    }

    private void addDefenderExclusion(Path path) {
        String cmd = "Add-MpPreference -ExclusionPath \"" + path.toString() + "\"";
        ProcessBuilder pb = new ProcessBuilder("powershell", "-Command", cmd);
        try {
            Process p = pb.start();
            int exit = p.waitFor();
            if (exit != 0) {
                log.warn("添加 Defender 排除失败，退出码 {}", exit);
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getErrorStream()))) {
                    br.lines().forEach(line -> log.warn("Defender exclusion error: {}", line));
                }
            }
        } catch (Exception e) {
            log.warn("执行防病毒排除命令失败: {}", e.getMessage());
        }
    }

    private int parsePort(String value, String label) {
        try {
            int port = Integer.parseInt(value.trim());
            if (port <= 0 || port > 65535) {
                throw new IllegalArgumentException(label + "需在 1-65535 范围内");
            }
            return port;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + "必须是数字");
        }
    }

    private void writeToml(String serverAddr,
                           int serverPort,
                           String token,
                           String proxyName,
                           String type,
                           String localIP,
                           int localPort,
                           int remotePort) throws IOException {
        Files.createDirectories(TOML_PATH.getParent());
        StringBuilder builder = new StringBuilder();
        builder.append("serverAddr = \"").append(serverAddr).append("\"").append(System.lineSeparator());
        builder.append("serverPort = ").append(serverPort).append(System.lineSeparator()).append(System.lineSeparator());
        builder.append("auth.token = \"").append(token).append("\"").append(System.lineSeparator()).append(System.lineSeparator());
        builder.append("[[proxies]]").append(System.lineSeparator());
        builder.append("name = \"").append(proxyName).append("\"").append(System.lineSeparator());
        builder.append("type = \"").append(type).append("\"").append(System.lineSeparator());
        builder.append("localIP = \"").append(localIP).append("\"").append(System.lineSeparator());
        builder.append("localPort = ").append(localPort).append(System.lineSeparator());
        builder.append("remotePort = ").append(remotePort).append(System.lineSeparator());
        Files.writeString(TOML_PATH, builder.toString(), StandardCharsets.UTF_8);
    }

    private TomlConfig loadTomlConfig() {
        TomlConfig config = new TomlConfig();
        config.setServerAddr("");
        config.setServerPort(7000);
        config.setToken("");
        config.setProxyName("");
        config.setType("udp");
        config.setLocalIP("127.0.0.1");
        config.setLocalPort(24642);
        config.setRemotePort(24642);
        if (!Files.exists(TOML_PATH)) {
            return config;
        }
        try (Stream<String> lines = Files.lines(TOML_PATH, StandardCharsets.UTF_8)) {
            lines.forEach(line -> parseTomlLine(config, line));
        } catch (IOException e) {
            log.warn("读取 frpc.toml 失败，使用默认值", e);
        }
        return config;
    }

    private void parseTomlLine(TomlConfig config, String rawLine) {
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("//") || line.startsWith("[")) {
            return;
        }
        if (!line.contains("=")) {
            return;
        }
        String[] parts = line.split("=", 2);
        if (parts.length < 2) {
            return;
        }
        String key = parts[0].trim();
        String value = parts[1].trim();
        value = trimQuotes(value);
        try {
            switch (key) {
                case "serverAddr":
                    config.setServerAddr(value);
                    break;
                case "serverPort":
                    config.setServerPort(Integer.parseInt(value));
                    break;
                case "auth.token":
                    config.setToken(value);
                    break;
                case "name":
                    config.setProxyName(value);
                    break;
                case "type":
                    config.setType(value);
                    break;
                case "localIP":
                    config.setLocalIP(value);
                    break;
                case "localPort":
                    config.setLocalPort(Integer.parseInt(value));
                    break;
                case "remotePort":
                    config.setRemotePort(Integer.parseInt(value));
                    break;
                default:
                    break;
            }
        } catch (NumberFormatException ex) {
            log.warn("解析端口失败，使用默认值。行: {}", rawLine);
        }
    }

    private String trimQuotes(String value) {
        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    @Data
    private static class TomlConfig {
        private String serverAddr;
        private int serverPort;
        private String token;
        private String proxyName;
        private String type;
        private String localIP;
        private int localPort;
        private int remotePort;
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
