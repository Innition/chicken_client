package cn.lazylhxzzy.save_client.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;

@Component
@Slf4j
@RefreshScope
public class YamlConfigUtil {
    private final ObjectMapper yamlMapper;
    private final Environment environment;
    //    private static final String CONFIG_PATH = System.getProperty("user.home") + "/.chicken_upload/application.yml";
//    private static final String CONFIG_PATH = "/src/main/config/application.yml";
    private static final String CONFIG_PATH = "./config/application.yml";
    private static final String DEFAULT_CONFIG_PATH = "src/main/resources/default_config.yml";
    @Getter
    private ObjectNode root = null;
    @Getter
    private ObjectNode rootResolved = null;
    @Autowired
    public YamlConfigUtil(Environment env) {
        this.environment = env;
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        this.root = getConfigFromYaml(null);
        this.rootResolved = this.root.deepCopy();
        resolvePlaceholders(this.rootResolved);
    }

    public void ResetConfig() throws IOException {
        this.root = getConfigFromYaml(DEFAULT_CONFIG_PATH);
        this.rootResolved = this.root.deepCopy();
        resolvePlaceholders(this.rootResolved);
        yamlMapper.writerWithDefaultPrettyPrinter().writeValue(new File(CONFIG_PATH), this.root);
    }
    public Object getConfig(String key) {
        return rootResolved.at(key).asText();
    }


    public void generateSingleUpdate(String key, Object value) {
        Map<String, Object> update = Map.of(key, value);
        updateConfigToYaml(update, null);
    }

    public ObjectNode getConfigFromYaml(@Nullable String path) {
        try{
            String configPath = path == null ? CONFIG_PATH : path;
            JsonNode root = null;
            File file = new File(configPath);
            if (file.exists()) {
                root = yamlMapper.readTree(file);
            }
            else{
                Resource resource = new ClassPathResource(configPath);
                if (resource.exists()) {
                    root = yamlMapper.readValue(resource.getInputStream(), ObjectNode.class);
                }
                else{
                    log.error("配置文件不存在: {}", configPath);
                    throw new Exception("配置文件不存在: " + configPath);
                }
            }

            if (root instanceof ObjectNode) {
                return (ObjectNode) root;
            } else {
                log.error("YAML根节点不是对象类型");
                throw new Exception("YAML根节点不是对象类型");
            }
        } catch (Exception e) {
            log.error("读取配置文件时出错: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }
    public void updateConfigToYaml(Map<String, Object> updates, @Nullable String path) {
        String configPath = path == null ? CONFIG_PATH : path;
        try{
            File file = new File(configPath);
            if (!file.exists()) {
                log.error("配置文件不存在: {}", configPath);
                return;
            }

                // 更新属性值
                for (Map.Entry<String, Object> entry : updates.entrySet()) {
                    setNestedProperty(root, entry.getKey(), entry.getValue());
                }
                // 将修改后的树形结构写回文件
                yamlMapper.writerWithDefaultPrettyPrinter().writeValue(file, root);
                log.info("配置文件已成功更新: {}", configPath);
        } catch (IOException e) {
            log.error("更新配置文件时出错: {}", e.getMessage());
        }
    }

    /**
     * 设置嵌套属性，如果中间节点不存在，则创建它们。
     *
     * @param root      根节点
     * @param path      属性路径，使用点分隔（例如："my.upload.url"）
     * @param value     要设置的值
     */
    private void setNestedProperty(ObjectNode root, String path, Object value) {
        String[] parts = path.split("\\.");
        ObjectNode current = root;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            JsonNode child = current.get(part);
            if (child == null || !child.isObject()) {
                // 如果中间节点不存在或不是对象类型，则创建一个新的ObjectNode
                ObjectNode childNode = current.objectNode();
                current.set(part, childNode);
                current = childNode;
            } else {
                current = (ObjectNode) child;
            }
        }

        String lastPart = parts[parts.length - 1];
        if (value instanceof String) {
            current.put(lastPart, (String) value);
        } else if (value instanceof Integer) {
            current.put(lastPart, (Integer) value);
        } else if (value instanceof Boolean) {
            current.put(lastPart, (Boolean) value);
        } else if (value instanceof Double) {
            current.put(lastPart, (Double) value);
        } else {
            // 处理其他类型，使用ObjectMapper转换为JsonNode
            JsonNode valueNode = yamlMapper.valueToTree(value);
            current.set(lastPart, valueNode);
        }
    }

    /**
     * 解析 ObjectNode 中的所有字符串值中的占位符
     *
     * @param node 要解析的节点
     */
    private void resolvePlaceholders(JsonNode node) {
        if (node.isObject()) {
            ObjectNode objNode = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = objNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                JsonNode child = entry.getValue();
                if (child.isTextual()) {
                    String resolved = environment.resolvePlaceholders(child.asText());
                    objNode.put(entry.getKey(), resolved);
                } else {
                    resolvePlaceholders(child);
                }
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                resolvePlaceholders(item);
            }
        }
    }
}
