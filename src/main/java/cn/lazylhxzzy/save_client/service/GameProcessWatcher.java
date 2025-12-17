package cn.lazylhxzzy.save_client.service;

import cn.lazylhxzzy.save_client.controller.pages.FrpController;
import cn.lazylhxzzy.save_client.controller.pages.TimerController;
import cn.lazylhxzzy.save_client.handler.ScheduleHandler;
import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@Slf4j
public class GameProcessWatcher {

    private volatile boolean lastRunning = false;
    private final Runnable task = this::checkGame;

    @Autowired
    private TimerController timerController;

    @Autowired
    private FrpController frpController;

    @Autowired
    private YamlConfigUtil yamlConfigUtil;

    @Autowired
    private ScheduleHandler scheduleHandler;

    @PostConstruct
    public void start() {
        scheduleHandler.startTask(task, "0/5 * * * * ?");
    }

    @PreDestroy
    public void stop() {
        scheduleHandler.stopTask(task);
    }

    private void checkGame() {
        try {
            boolean running = isStardewRunning();
            if (lastRunning && !running) {
                handleGameExit();
            }
            lastRunning = running;
        } catch (Exception e) {
            log.warn("游戏进程检测异常: {}", e.getMessage());
        }
    }

    private boolean isStardewRunning() {
        return java.lang.ProcessHandle.allProcesses()
                .map(ph -> ph.info().command().orElse("").toLowerCase(Locale.ROOT))
                .anyMatch(cmd -> cmd.contains("stardew"));
    }

    private void handleGameExit() {
        ObjectNode cfg = yamlConfigUtil.getConfigFromYaml(null);
        boolean timerExit = cfg.at("/timer/exitWithGame").asBoolean(false);
        boolean frpExit = cfg.at("/frpc/exitWithGame").asBoolean(false);
        boolean frpFollowTimer = cfg.at("/frpc/followTimer").asBoolean(false);
        boolean uploadWithExit = cfg.at("/timer/uploadWithExit").asBoolean(false);

        if (timerExit) {
            timerController.stopFromGameExit(uploadWithExit);
        }
        if (frpExit && !(timerExit && frpFollowTimer)) {
            frpController.stopFromGameExit();
        }
    }
}
