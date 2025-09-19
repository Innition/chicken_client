package cn.lazylhxzzy.save_client.handler;

import cn.lazylhxzzy.save_client.util.ScheduledFutureHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
@Slf4j
@Component
public class ScheduleHandler {

    @Autowired
    private ThreadPoolTaskScheduler threadPoolTaskScheduler;

    private HashMap<String, ScheduledFutureHolder> scheduleMap = new HashMap<>();

    public void startTask(Runnable task, String cron){
        ScheduledFuture<?> schedule =  threadPoolTaskScheduler.schedule(task, new CronTrigger(cron));
        ScheduledFutureHolder scheduledFutureHolder = new ScheduledFutureHolder();
        scheduledFutureHolder.setScheduledFuture(schedule);
        scheduledFutureHolder.setRunnableClass(task.getClass());
        scheduledFutureHolder.setCorn(cron);
        log.info("start schedule task: className:{},cron:{},scheduledFutureHolder:{}", task.getClass().getName(), cron, scheduledFutureHolder);
        scheduleMap.put(scheduledFutureHolder.getRunnableClass().getName(), scheduledFutureHolder);
        log.info("scheduleMap size:{},scheduleMap:{}", scheduleMap.size(), scheduleMap);
    }

    public void stopTask(Runnable task){
        String className = task.getClass().getName();
        if(scheduleMap.containsKey(className)){
            ScheduledFuture<?> scheduledFuture = scheduleMap.get(className).getScheduledFuture();
            if(scheduledFuture != null){
                scheduledFuture.cancel(true);
                log.info("stop schedule task: className:{}", className);
                scheduleMap.remove(className);
            }
        }
    }
    public void stopAllTask(){
        List<String> delList = new ArrayList<>();
        while(!scheduleMap.isEmpty()){
            for (ScheduledFutureHolder scheduledFutureHolder : scheduleMap.values()) {
                ScheduledFuture<?> scheduledFuture = scheduledFutureHolder.getScheduledFuture();
                if (scheduledFuture != null) {
                    scheduledFuture.cancel(true);
                    log.info("stop schedule task: className:{}", scheduledFutureHolder.getRunnableClass().getName());
                }
            }
            for (ScheduledFutureHolder scheduledFutureHolder : scheduleMap.values()) {
                ScheduledFuture<?> scheduledFuture = scheduledFutureHolder.getScheduledFuture();
                if (scheduledFuture != null) {
//                    scheduleMap.remove(scheduledFutureHolder.getRunnableClass().getName());
                    delList.add(scheduledFutureHolder.getRunnableClass().getName());
                }
            }
            for (String key : delList) {
                scheduleMap.remove(key);
            }
            delList.clear();
        }
    }

    public Map<String, ScheduledFutureHolder> queryTask(){
        return scheduleMap;
    }

    public void restartTask(Runnable task, String cron) {
        stopTask(task);
        startTask(task, cron);
    }
}
