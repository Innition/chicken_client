package cn.lazylhxzzy.save_client.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.stereotype.Service;

@Service
public class ConfigRefreshService {

    private final ContextRefresher contextRefresher;

    @Autowired
    public ConfigRefreshService(@Qualifier("configDataContextRefresher") ContextRefresher contextRefresher) {
        this.contextRefresher = contextRefresher;
    }

    public void refreshConfigurations() {
        contextRefresher.refresh();
        System.out.println("配置已刷新");
    }
}