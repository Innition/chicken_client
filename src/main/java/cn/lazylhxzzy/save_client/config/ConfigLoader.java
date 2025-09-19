//package cn.lazylhxzzy.save_client.config;
//
//import cn.lazylhxzzy.save_client.pojo.ConfigProperties;
//import cn.lazylhxzzy.save_client.util.YamlCustomConfig;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
//import org.springframework.core.io.ClassPathResource;
//import org.springframework.core.io.FileSystemResource;
//
//import java.io.File;
//import java.io.IOException;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//
//@Slf4j
//public class ConfigLoader {
////    private static final String DEFAULT_CONFIG = "/src/main/config/application.yml"; // JAR 中默认配置
//    private static final String DEFAULT_CONFIG = "./config/application.yml"; // JAR 中默认配置
////    private static final String CONFIG_PATH = System.getProperty("user.home") + "/.chicken_upload/application.yml";
//    private static final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
//
//    public static ConfigProperties loadConfig() throws IOException {
//        ConfigProperties configProperties = new ConfigProperties();
////        Properties properties = new Properties();
//        Path externalConfigPath = Paths.get(DEFAULT_CONFIG);
//        YamlPropertiesFactoryBean yamlFactory = new YamlPropertiesFactoryBean();
//        try{
//            if (Files.exists(externalConfigPath)) {
//                yamlFactory.setResources(new FileSystemResource(DEFAULT_CONFIG)); // 指定 YAML 文件路径
//
//                configProperties.setParams(yamlFactory.getObject());
//                log.info("加载外部配置文件成功: {}", DEFAULT_CONFIG);
//                log.info("加载外部配置文件内容: {}", configProperties);
//                if(configProperties != null){
//                    return configProperties;
//                }
//                else{
//                    throw new RuntimeException("Yaml config file not found."+DEFAULT_CONFIG);
//                }
//            }
//
////                properties.load(Files.newInputStream(externalConfigPath));
//            else {
//                // 如果外部配置不存在，加载默认配置
//                yamlFactory.setResources(new ClassPathResource(DEFAULT_CONFIG)); // 指定 YAML 文件路径
//                log.info("加载默认配置文件成功: {}", DEFAULT_CONFIG);
//                log.info("加载默认配置文件内容: {}", configProperties);
//                configProperties.setParams(yamlFactory.getObject());
//                if(configProperties != null){
//                    return configProperties;
//                }
//                else{
//                    throw new RuntimeException("Yaml config file not found."+DEFAULT_CONFIG);
//                }
////                properties.load(getClass().getResourceAsStream(DEFAULT_CONFIG));
////            return properties;
//            }
//        }
//        catch (Exception e){
//            e.printStackTrace();
//            throw new RuntimeException("Error loading yaml config file."+e.getMessage());
//        }
//    }
//
//
//    public static void writeConfigToYaml(ConfigProperties config) {
//        ConfigProperties oldConfig = new ConfigProperties();
//
//        try {
//            // 自定义格式化：调整为目标 YAML 格式
//            YamlCustomConfig customConfig = new YamlCustomConfig();
//            customConfig.getUpload().setUrl(config.getUploadUrl());
//            customConfig.getFolder().setPath(config.getFolderPath());
//            customConfig.getSchedule().setInterval(config.getScheduleInterval());
//            File outsideConfigFile = new File(DEFAULT_CONFIG);
//            String path = outsideConfigFile.exists() ? DEFAULT_CONFIG : DEFAULT_CONFIG;
//            yamlMapper.writeValue(new File(DEFAULT_CONFIG), customConfig);
//            log.info("配置文件已成功写入: {}", path);
//        } catch (IOException e) {
//            e.printStackTrace();
//            log.error("写入配置文件时出错: {}", e.getMessage());
//        }
//    }
//}
