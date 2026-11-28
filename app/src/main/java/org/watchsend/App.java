package org.watchsend;

import android.app.Application;
import org.watchsend.util.I18nManager;

/** 1.13.2：进程启动即初始化 i18n。
 *  1.13.1 起 dex 只硬编码英文，其余语言从 assets/i18n/pack.bin 读，
 *  开机自启的 Service / 通知栏文案必须在 Application.onCreate 就拿到 Context 并确定语言，
 *  否则服务先起、Activity 后开时通知会回退成英文。 */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        I18nManager.init(this);
    }
}
