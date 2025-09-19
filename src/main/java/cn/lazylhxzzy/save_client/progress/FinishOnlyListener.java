package cn.lazylhxzzy.save_client.progress;

public class FinishOnlyListener implements ResultListener {
    @Override
    public void onSuccess(String response){};
    @Override
    public void onFailure(Exception exception){};
    @Override
    public void onFinish(){};
    @Override
    public void onStart(){};
}
