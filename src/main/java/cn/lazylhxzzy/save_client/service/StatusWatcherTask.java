package cn.lazylhxzzy.save_client.service;

import cn.lazylhxzzy.save_client.progress.ResultListener;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicReference;
@Slf4j
@Getter
public class StatusWatcherTask implements Runnable {
    private int counts = 0;
    private int seconds;
    private int interval;
    private int lastTryTimes = 0;

    private AtomicReference<Integer> uploadTimes;
    private AtomicReference<Integer> successTimes;
    private AtomicReference<Integer> failTimes;
    private AtomicReference<Integer> tryTimes;
    private AtomicReference<Integer> unchangedTimes;
    private AtomicReference<String> lastSuccessTime;
    private AtomicReference<Integer> uploadTimesAndAvoidSql;
    private AtomicReference<Boolean> isUploading;
    private ResultListener resultListener;
    // 构造函数注入 FileWatcherTask 的状态
    public StatusWatcherTask(FileWatcherTask fwt, int seconds, int interval, ResultListener resultListener)
    {
        this.uploadTimes = fwt.getUploadTimes();
        this.successTimes = fwt.getSuccessTimes();
        this.failTimes = fwt.getFailTimes();
        this.tryTimes = fwt.getTryTimes();
        this.unchangedTimes = fwt.getUnchangedTimes();
        this.lastSuccessTime = fwt.getLastSuccessTime();
        this.isUploading = fwt.getIsUploading();
        this.uploadTimesAndAvoidSql = fwt.getUploadTimesAndAvoidSql();
        this.seconds = seconds;
        this.interval = interval;
    }
    //更改参数
    public void setParams(FileWatcherTask fwt, int seconds, int interval, ResultListener resultListener){
        this.uploadTimes = fwt.getUploadTimes();
        this.successTimes = fwt.getSuccessTimes();
        this.failTimes = fwt.getFailTimes();
        this.tryTimes = fwt.getTryTimes();
        this.unchangedTimes = fwt.getUnchangedTimes();
        this.lastSuccessTime = fwt.getLastSuccessTime();
        this.uploadTimesAndAvoidSql = fwt.getUploadTimesAndAvoidSql();
        this.isUploading = fwt.getIsUploading();
        this.interval = interval;
        this.seconds = seconds;
    }

    // 重置状态
    public void clear() {
        counts = 0;
    }
    // 重写 run 方法，实现状态监控
    @Override
    public void run() {

        counts++;
        if (lastTryTimes != tryTimes.get()) {
            counts = 0;
            lastTryTimes = tryTimes.get();
        }
        int remainingSeconds = seconds - counts * interval;
        if (remainingSeconds <= 0) {
            resultListener.onFailure(new Exception("似乎超时"+remainingSeconds+"秒了，我不确定有没有问题"));
        }else{
            resultListener.onFinish();
        }
//        String msg1,msg2,msg3;
//        String[] spinIcon = {"|","/","-","\\"};
//        int percent = counts*interval*100/seconds;
//        if (percent > 100) {
//            percent = 100;
//        }
//        int total = 50;
//        int howManyStars = total*percent/100;
//        String msg = "*";
//        String blank = "-";
//
//
//        if (tryTimes.get() - successTimes.get() - failTimes.get() - unchangedTimes.get()== 0){
//            if(seconds-counts*interval < 0)
//                msg1 =spinIcon[0]+"[" + msg.repeat(howManyStars)+blank.repeat(total-howManyStars) + "]  next check in：" + "0s";
//            else
//                msg1 =spinIcon[0]+"[" + msg.repeat(howManyStars)+blank.repeat(total-howManyStars) + "]  next check in：" + (seconds-counts*interval) + "s";
//        }
//        else{
//            String msgInMiddle;
//            if(isUploading.get())
//                msgInMiddle = "uploading...";
//            else
//                msgInMiddle = "checking...";
//            msg1 = spinIcon[counts%4] + "[" + msg.repeat((total- msgInMiddle.length())/2)+ msgInMiddle +msg.repeat(total- msgInMiddle.length()-(total- msgInMiddle.length())/2) + "]";
//        }
//        msg2 = "Status: checked:"+tryTimes.get()+"|unchanged:"+unchangedTimes.get()+"|\033[0;40;32msuccess:" + successTimes.get() + "\033[0m|\033[0;40;31mfailed:\033[31m" + failTimes.get() + "\033[0m";
//        if (uploadTimesAndAvoidSql.get() > 0)
//            msg2 += "|\033[0;40;32muploadOss:" + uploadTimesAndAvoidSql.get() + "\033[0m";
//        msg3 = "no success uploaded yet";
//        if (lastSuccessTime.get() != null ) {
//            String[] lastSuccessTimeStr = lastSuccessTime.get().split("\\|");
//            msg3 = "last success uploaded at " + lastSuccessTimeStr[0]+"|\033[0;40;32m"+lastSuccessTimeStr[1]+"\033[0m";
//        }
//        System.out.print(Ansi.ansi().saveCursorPosition().cursorUp(3).cursorToColumn(0)
//                .eraseLine().render(msg1));
//        System.out.print(Ansi.ansi().cursorDownLine().cursorToColumn(0).eraseLine().render(msg2));
//        System.out.print(Ansi.ansi().cursorDownLine().cursorToColumn(0).eraseLine().render(msg3));
//        System.out.print(Ansi.ansi().restoreCursorPosition());
    }
}
