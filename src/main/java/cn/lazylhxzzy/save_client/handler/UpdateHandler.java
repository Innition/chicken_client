package cn.lazylhxzzy.save_client.handler;

import cn.lazylhxzzy.save_client.controller.pages.FrpController;
import cn.lazylhxzzy.save_client.util.HttpClientUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@Component
@Configuration
@RefreshScope
public class UpdateHandler {
    @Value("${app.version}")
    private String version;
    @Value("${app.latest-version-url}")
    private String latestVersionUrl;
    @Value("${app.version-download-url}")
    private String versionDownloadUrl;

    @Autowired
    private HttpClientUtil httpClientUtil;
    @Autowired
    private FileHandler fileHandler;
    @Autowired
    private ScheduleHandler scheduleHandler;
    @Autowired
    private FrpController frpController;
    public void update(String version) throws IOException{
        URL downloadUrl = new URL(versionDownloadUrl.replace("version", version));
        String path = "C:/Program Files (x86)/ChickenUpload";
        fileHandler.downloadFile(downloadUrl, path);
        selfUpdate();
    }

    public JSONObject checkUpdate(){
        JSONObject res = new JSONObject();
        try{
            res.put("currentVersion", version);
            JsonNode response = httpClientUtil.getMethod(latestVersionUrl);
            ObjectMapper objectMapper = new ObjectMapper();
//            String latestVersion = objectMapper.convertValue(response, String.class);
            String latestVersion = response.at("/version").asText();
            String description = response.at("/description").asText();
//        String latestVersion = String.valueOf(response.get("latestVersion"));

//        List<String> response = httpClientUtil.getMethod(latestVersionUrl, String.class).getData();
//        ObjectMapper mapper = new ObjectMapper();
//        Map<String, Object> map = mapper.readValue(response, Map.class);
//        String latestVersion = (String) response.get("data");
            res.put("latestVersion", latestVersion);
            res.put("description", description);
            return res;
        }
        catch ( Exception e ){
            System.out.println("网络连接异常，本地无网络或服务器未开启"+ e.getMessage());
            return res;
        }
    }

    public void selfUpdate(){
        try {
            // 获取当前正在执行的可执行文件的路径（示例以获取当前类所在路径代替）
            String currentDirPath = System.getProperty("user.dir");
            File currentDir = new File(currentDirPath);
            // 创建update.bat内容
            String batContent = "@echo off\r\n"
                    + "cd /d %~dp0\r\n"
                    + "ping 127.0.0.1 -n 3 >nul\r\n" // 延时约2秒
                    + "del \"ChickenUpload.exe\"\r\n"
                    + "for /f \"delims=\" %%f in ('dir /b ChickenUpload-*.exe') do ren \"%%f\" \"ChickenUpload.exe\"\r\n"
                    + "start \"\" \"ChickenUpload.exe\"\r\n"
                    + "exit\r\n";
            File batFile = new File(currentDir, "update.bat");

            // 写入bat文件
            Files.write(batFile.toPath(), batContent.getBytes(StandardCharsets.UTF_8));

            // 执行bat文件
            // 为命令加上引号
            String command = "cmd /c start \"\" \"" + batFile.getAbsolutePath() + "\"";
            Runtime.getRuntime().exec(command);
            // 当前程序退出，释放对exe的占用，便于bat删除和重命名
            scheduleHandler.stopAllTask();
            frpController.stopFrpcProcess();
            Platform.exit();
            System.exit(0);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

