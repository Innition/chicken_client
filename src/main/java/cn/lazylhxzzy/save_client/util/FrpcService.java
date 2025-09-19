package cn.lazylhxzzy.save_client.util;


import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinBase.*;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinDef.*;
import com.sun.jna.platform.win32.WinUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
@Slf4j
public class FrpcService {

    private PROCESS_INFORMATION pi;

    /**
     * 从资源中提取文件到临时目录，并保留文件扩展名
     *
     * @param resourcePath 资源文件路径，例如 "frpc/frpc.exe"
     * @param suffix       临时文件的后缀，例如 ".exe" 或 ".toml"
     * @return 提取后的临时文件
     * @throws IOException 如果资源未找到或文件写入失败
     */

    /**
     * 启动 frpc.exe 并隐藏其窗口，同时绑定其生命周期到主进程
     *
     * @throws IOException 如果启动进程失败
     */
    public void startFrpc(String resourcePath) throws IOException {

        STARTUPINFO si = new STARTUPINFO();
        si.cb = new DWORD(si.size());
        si.dwFlags = WinBase.STARTF_USESHOWWINDOW; // 修正这里
        si.wShowWindow = new WORD(WinUser.SW_HIDE); // 隐藏窗口
        PROCESS_INFORMATION pi = new PROCESS_INFORMATION();
        String frpcPathStr = resourcePath + "/.chicken_upload/frp/frpc.exe";
        String frpcTomlStr = resourcePath + "/.chicken_upload/frp/frpc.toml";
        String scriptPath = (resourcePath + "/.chicken_upload/frp/autoclose.vbs");
        File frpcPath = new File(frpcPathStr);
        File frpcToml = new File(frpcTomlStr);
        File scriptFile = new File(scriptPath);
        if (!frpcPath.exists() || !frpcToml.exists() || !scriptFile.exists()) {
            log.error("frp丢失");
            throw new IOException("frp文件丢失，请手动获取或者等待作者给你加个自动下载功能");
        }
        String cmd = frpcPathStr + " -c " + frpcTomlStr;
        DWORD dwCreationFlags = new DWORD(WinBase.CREATE_NO_WINDOW);
        boolean success = Kernel32.INSTANCE.CreateProcess(
                null,           // 应用程序名称
                cmd,            // 命令行
                null,           // 进程安全属性
                null,           // 线程安全属性
                false,          // 继承句柄
                dwCreationFlags, // 创建标志
                null,           // 环境变量
                null,           // 当前目录
                si,             // STARTUPINFO
                pi              // PROCESS_INFORMATION
        );
        if (!success) {
            int error = Kernel32.INSTANCE.GetLastError();
            throw new IOException("启动 frpc.exe 失败。错误代码: " + error);
        }
        this.pi = pi;
        log.info("frpc.exe 已启动，PID: " + pi.dwProcessId);
        ProcessBuilder processBuilder = new ProcessBuilder("wscript", scriptPath);

        try {
            Process process = processBuilder.start();
            // 如果需要等待脚本完成，可以使用：
            // int exitCode = process.waitFor();
            // System.out.println("VBScript exited with code: " + exitCode);
        } catch (IOException e) {
            e.printStackTrace();
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try{
                Kernel32.INSTANCE.TerminateProcess(pi.hProcess, 0);
                Kernel32.INSTANCE.CloseHandle(pi.hProcess);
                Kernel32.INSTANCE.CloseHandle(pi.hThread);
                log.info("frpc.exe 已终止");
            }catch (Exception e){
                log.error("frpc.exe 终止失败", e);
            }
        }));

    }
}
