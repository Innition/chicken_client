package cn.lazylhxzzy.save_client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class SaveClientApplication extends Application {
    private ConfigurableApplicationContext springContext;

    @Override
    public void init() throws Exception {
        // 初始化 Spring 上下文
        springContext = new SpringApplicationBuilder(SpringApp.class).run();
    }


    @Override
    public void start(Stage primaryStage) throws Exception {
        // 加载 FXML 并设置控制器工厂为 Spring 上下文
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/MainLayout.fxml"));
        fxmlLoader.setControllerFactory(springContext::getBean); // 使用 Spring 管理控制器

        Parent root = fxmlLoader.load();

        Scene scene = new Scene(root, 1050, 600);
        scene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());

        primaryStage.initStyle(StageStyle.UTILITY);
        primaryStage.initStyle(StageStyle.TRANSPARENT);
//        primaryStage.setTitle("Save Client GUI");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() throws Exception {
        // 关闭 Spring 上下文
        springContext.close();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
