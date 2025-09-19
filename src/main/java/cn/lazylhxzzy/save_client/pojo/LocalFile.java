package cn.lazylhxzzy.save_client.pojo;

import javafx.beans.property.SimpleStringProperty;

public class LocalFile {
    private final SimpleStringProperty name;
    private final SimpleStringProperty type;
    private final SimpleStringProperty relativeModifyTime;
    private final SimpleStringProperty absolutePath;


    public LocalFile(String name, String type, String relativeModifyTime, String absolutePath) {
        this.name = new SimpleStringProperty(name);
        this.type = new SimpleStringProperty(type);
        this.relativeModifyTime = new SimpleStringProperty(relativeModifyTime);
        this.absolutePath = new SimpleStringProperty(absolutePath);
    }

    public String getAbsolutePath() {
        return absolutePath.get();
    }
    public void setAbsolutePath(String absolutePath) {
        this.absolutePath.set(absolutePath);
    }
    public SimpleStringProperty absolutePathProperty() {
        return absolutePath;
    }
    public String getName() {
        return name.get();
    }

    public SimpleStringProperty nameProperty() {
        return name;
    }

    public String getType() {
        return type.get();
    }

    public SimpleStringProperty typeProperty() {
        return type;
    }

    public String getRelativeModifyTime() {
        return relativeModifyTime.get();
    }

    public SimpleStringProperty relativeModifyTimeProperty() {
        return relativeModifyTime;
    }
}
