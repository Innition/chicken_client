package cn.lazylhxzzy.save_client.service;

import cn.lazylhxzzy.save_client.handler.ScheduleHandler;
import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RefreshScope
public class TimerService {
    @Autowired
    private ScheduleHandler scheduleHandler;
    @Autowired
    private YamlConfigUtil yamlConfigUtil;
//    @Autowired
//    private FileWatcherTask fwt;
//
//    @Autowired
//    private FileHandler fileHandler;
//
//    @Value("${user.home}")
//    private String userHome;
//    @Value("${download.default-url}")
//    private String ossDownloadUrl;
//    @Value("${folder.path}")
//    private String defaultFolderPath;
//    @Value("${schedule.interval}")
//    private String defaultScheduleInterval;
//    @Value("${upload.url}")
//    private String defaultUploadUrl;
//
//    private final int configHoldTime = 30;
//    private final int width = 80;
//    private StatusWatcherTask swt;
    private String cron;
    public boolean run() {
        double interval = yamlConfigUtil.getRootResolved().at("/my/schedule/interval").asDouble();
        try {

            int intervalHours, intervalMinutes, intervalSeconds;
            if (interval >= 60 * 24 || interval <= 0) {
                return false;
            }
            if (interval < 1) {
                intervalSeconds = (int) (interval * 60);
                cron = "0/" + intervalSeconds + " * * * * ?";
            } else if (interval >= 60) {
                intervalHours = (int) interval / 60;
                intervalSeconds = intervalHours * 60 * 60;
                cron = "0 0 0/" + intervalHours + " * * ?";
            } else {
                intervalMinutes = (int) interval;
                intervalSeconds = intervalMinutes * 60;
                cron = "0 0/" + intervalMinutes + " * * * ?";
            }
            log.info("设置自动检查cron为：{}", cron);
//                        cron = "0/3 * * * * ?";
//            scheduleHandler.startTask(fwt, cron);
//            swt = new StatusWatcherTask(fwt, intervalSeconds, 1);
//            scheduleHandler.startTask(swt, "0/1 * * * * ?");
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
