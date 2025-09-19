package cn.lazylhxzzy.save_client.progress;

public interface ResultListener {
    void onSuccess(String response);
    void onFailure(Exception exception);
    void onFinish();
    void onStart();
}
