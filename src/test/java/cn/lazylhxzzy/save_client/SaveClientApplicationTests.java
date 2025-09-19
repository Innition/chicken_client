package cn.lazylhxzzy.save_client;

import cn.lazylhxzzy.save_client.util.YamlConfigUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.io.IOException;

@SpringBootTest
class SaveClientApplicationTests {
@Autowired
private YamlConfigUtil yamlConfigUtil;
    @Test
    void contextLoads() throws IOException {
        yamlConfigUtil.ResetConfig();
    }

}
