//package cn.lazylhxzzy.save_client.config;
//
//import cn.lazylhxzzy.save_client.handler.FileHandler;
//import cn.lazylhxzzy.save_client.handler.UpdateHandler;
//import cn.lazylhxzzy.save_client.pojo.ConfigProperties;
//import cn.lazylhxzzy.save_client.service.FileWatcherTask;
//import cn.lazylhxzzy.save_client.service.StatusWatcherTask;
//import cn.lazylhxzzy.save_client.util.BoxUtil;
//import cn.lazylhxzzy.save_client.handler.ScheduleHandler;
//import cn.lazylhxzzy.save_client.util.FrpcService;
//import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
//import lombok.extern.slf4j.Slf4j;
//import org.fusesource.jansi.Ansi;
//import org.fusesource.jansi.AnsiConsole;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.boot.CommandLineRunner;
//import org.springframework.stereotype.Component;
//
//import javax.swing.*;
//import java.io.IOException;
//import java.net.URL;
//import java.time.Instant;
//import java.time.ZoneId;
//import java.util.NoSuchElementException;
//import java.util.Scanner;
//import java.util.concurrent.*;
//
//
//@Component
//@Slf4j
//public class ConfigUpdater implements CommandLineRunner {
//    @Autowired
//    private ScheduleHandler scheduleHandler;
//
//    @Autowired
//    private UpdateHandler updateHandler;
//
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
//    private String cron;
//
//    private ExecutorService executor = Executors.newSingleThreadExecutor();
//    private ConfigLoader configLoader = new ConfigLoader();
//    private ConfigProperties configProperties = configLoader.loadConfig();
//    private ConfigProperties newConfigProperties =new ConfigProperties(configProperties.getUploadUrl(), configProperties.getFolderPath(), configProperties.getScheduleInterval());
//
//    public ConfigUpdater() throws IOException {
//    }
//
//    @Override
//    public void run(String... args) throws Exception {
//        // 输出当前配置
//
////        BoxUtil box = new BoxUtil(null,width);
//        System.out.print(Ansi.ansi().eraseScreen());
//        String msg = String.valueOf((Instant.now().atZone(ZoneId.systemDefault()))).split("\\.")[0].replace("T", "|");
//        msg += "\r\n欢迎使用 Save Client 配置更新工具！"
//                + "\r\n当前配置：" + configProperties.getUploadUrl()
//                + "\r\n" + "文件夹路径：" + configProperties.getFolderPath()
//                + "\r\n" + "自动检查间隔：" + configProperties.getScheduleInterval() + "分钟";
////        box.printBox(msg);
////        box = null;
//        System.out.println(msg+"\r\n");
//        updateHandler.checkUpdate();
//        BoxUtil box2 = new BoxUtil(null,width);
//        box2.setContent(
//                """
//                运行前配置：\r
//                1. 上传链接(别动！)\r
//                2. 文件夹路径\r
//                3. 自动检查间隔(分钟)\r
//                4. 保存并启动\r
//                5. 下载最新存档\r
//                6. 开启frp服务\r
//                7. 退出"""
//        );
//        box2.printBox(null);
////        box2 = null;
//        System.out.println();
//        Scanner scanner = new Scanner(System.in);
//        // 提供修改选项
//        label:
//        while (true) {
//            System.out.println();
//            System.out.print(Ansi.ansi().eraseLine().a("请选择需要修改的配置项："));
//            Future<String> future = executor.submit(scanner::nextLine);
//            try {
//                String choice = future.get(configHoldTime, TimeUnit.SECONDS);
//                System.out.print(Ansi.ansi().cursorUp(1).eraseLine());
//                switch (choice) {
//                    case "1":
//                        System.out.print("请输入新的上传链接: ");
//                        String newUploadUrl = scanner.nextLine();
//                        newConfigProperties.updateUploadUrl(newUploadUrl);
//                        System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("上传链接已更新为: " + newUploadUrl));
//                        break;
//                    case "2":
//                        System.out.print("请输入新的文件夹路径: ");
//                        String newFolderPath = scanner.nextLine();
//                        newConfigProperties.updateFolderPath(newFolderPath);
//                        System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("文件夹路径已更新为: " + newFolderPath));
//                        break;
//                    case "3":
//                        System.out.print("请输入新的自动检查间隔: ");
//                        String newScheduleInterval = scanner.nextLine();
//                        newConfigProperties.updateScheduleInterval(newScheduleInterval);
//                        System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("自动检查间隔已更新为: " + newScheduleInterval));
//                        break;
//                    case "4":
//                        if(this.SaveAndRun()) {
//                            future.cancel(true);
//                            break label;
//                        }
//                        break;
//                    case "5":
////                        if (!fileHandler.downloadFile(null))
//                        System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("正在下载最新存档，请稍候..."));
//                        String[] path = fileHandler.downloadFile(new URL(ossDownloadUrl), null);
//                        System.out.println(Ansi.ansi().cursorToColumn(0).eraseLine().a("下载完成：1、打开文件目录 2、解压新存档并替换旧存档 3、备份旧存档并解压新存档"));
//                        System.out.print("请选择：");
//                        String saveChoice = scanner.nextLine();
//                        switch (saveChoice) {
//                            case "1":
//                                System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("目录已打开"));
//                                break;
//                            case "2":
//                                FileHandler.unzipFolder(path[1]);
//                                System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("成功解压缩，旧存档已消失"));
//                                break;
//                            case "3":
//                                FileHandler.backupZipFolder(path[1], defaultFolderPath,null,null);
//                                System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("成功解压缩，旧存档已备份，请检查backup文件夹"));
//                                break;
//                        }
//                        Runtime.getRuntime().exec("explorer "+ path[0]);
//                        break;
//                    case "6":
//                        System.out.print(Ansi.ansi().cursorUp(2).eraseLine().a("正在开启frp服务，请稍候..."));
//                        FrpcService manager = new FrpcService();
//                        try{
//                            manager.startFrpc(userHome);
//                            System.out.print(Ansi.ansi().cursorToColumn(0).eraseLine().a("已开启frp服务"));
//                        }catch(Exception e){
//                            System.out.print(Ansi.ansi().cursorToColumn(0).eraseLine().a("开启失败，请检查日志"));
//                            log.error("开启frp服务失败",e);
//                        }
//                        break;
//                    case "7":
//                        System.exit(0);
//                    default:
//                        System.out.println("无效的选择，请重新输入");
//                        break;
//                }
//            }catch (TimeoutException e){
//                System.out.println(configHoldTime + "秒之期已知至，程序加载默认设置自启");
//                future.cancel(true);
//                this.SaveAndRun();
//                break;
//            }catch (NoSuchElementException e){
//                future.cancel(true);
//                this.SaveAndRun();
//                break;
//            }
//            future.cancel(true);
//        }
//        BoxUtil box3 = new BoxUtil(null,width);
//        box3.setContent(
//                """
//                运行时配置：\r
//                1. 退出\r
//                2. 重新启动\r
//                3. 停止\r
//                4. 启动\r
//                5. 显示状态\r
//                6. 重载配置\r
//                7. 立即上传"""
//        );
//        box3.printBox(null);
//        System.out.print("\r\n\r\n\r\n");
////        scanner = new Scanner(System.in);
//        // 在单独的线程中等待用户输入
//        label:
//        while (true) {
////            System.out.print(Ansi.ansi().cursorUp(1).eraseLine());
//            String choice = scanner.nextLine();
//            System.out.print(Ansi.ansi().cursorUp(1).eraseLine());// 移动到行首
//            switch (choice) {
//                case "1":
//                    System.exit(0);
//                    break label;
//                case "2":
//                    swt.clear();
//                    fwt.clear();
//                    scheduleHandler.restartTask(fwt,cron);
//                    scheduleHandler.restartTask(swt,"0/1 * * * * ?");
//                    break;
//                case "3":
//                    scheduleHandler.stopTask(fwt);
//                    scheduleHandler.stopTask(swt);
//                    fwt.clear();
//                    swt.clear();
//                    break;
//                case "4":
//                    scheduleHandler.startTask(fwt, cron);
//                    scheduleHandler.startTask(swt, "0/1 * * * * ?");
//                    break;
//                case "5":
//                    scheduleHandler.queryTask();
//                    break;
//                case "6":
//                    scheduleHandler.stopTask(fwt);
//                    scheduleHandler.stopTask(swt);
//                    fwt.clear();
//                    swt.clear();
//                    this.run();
//                    break label;
//                case "7":
//                    fwt.immediatelyUpload();
//                    break;
//                default:
//                    System.out.print("\r\n无效的选择，我生气了！！");
//                    Thread.sleep(2000);
//                    System.exit(0);
//                    break;
//            }
//        }
//        scanner.close();
//    }
//    private boolean SaveAndRun() {
//
//        double interval;
//        if (!newConfigProperties.equals(configProperties)) {
//
//            System.out.println(Ansi.ansi().cursorUp(1).eraseLine().a("配置已更新"));
//            fwt.setParams(newConfigProperties.getFolderPath(), newConfigProperties.getUploadUrl());
//            interval = Double.parseDouble(newConfigProperties.getScheduleInterval());
//            YamlConfigUtil.writeConfigToYaml(newConfigProperties);
//            log.info("程序启动且配置已更新，新配置为{}", newConfigProperties);
//        } else {
//            System.out.println(Ansi.ansi().cursorUp(1).eraseLine().a("配置未更新"));
//            fwt.setParams(defaultFolderPath, defaultUploadUrl);
//            interval = Double.parseDouble(defaultScheduleInterval);
//            log.info("程序启动且配置未更新，当前配置为{}", newConfigProperties);
//        }
//        try {
//
//            int intervalHours, intervalMinutes, intervalSeconds;
//            if (interval >= 60 * 24 || interval <= 0) {
//                return false;
//            }
//            if (interval < 1) {
//                intervalSeconds = (int) (interval * 60);
//                cron = "0/" + intervalSeconds + " * * * * ?";
//            } else if (interval >= 60) {
//                intervalHours = (int) interval / 60;
//                intervalSeconds = intervalHours * 60 * 60;
//                cron = "0 0 0/" + intervalHours + " * * ?";
//            } else {
//                intervalMinutes = (int) interval;
//                intervalSeconds = intervalMinutes * 60;
//                cron = "0 0/" + intervalMinutes + " * * * ?";
//            }
//            log.info("设置自动检查cron为：{}", cron);
////                        cron = "0/3 * * * * ?";
//            scheduleHandler.startTask(fwt, cron);
//            swt = new StatusWatcherTask(fwt, intervalSeconds, 1);
//            scheduleHandler.startTask(swt, "0/1 * * * * ?");
//            return true;
//        } catch (Exception e) {
//            e.printStackTrace();
//            return false;
//        }
//    }
//}
