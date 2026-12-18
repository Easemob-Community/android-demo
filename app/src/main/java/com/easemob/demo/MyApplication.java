package com.easemob.demo;

import android.app.Application;
import com.hyphenate.chat.EMClient;
import com.hyphenate.chat.EMOptions;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        EMOptions options = new EMOptions();
        options.setAppKey(getString(R.string.app_key));
        EMClient.getInstance().init(this, options);
    }
}
