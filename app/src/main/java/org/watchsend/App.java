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
        // 1.22.5：崩溃落盘必须最先装——i18n 初始化失败、服务在通知阶段抛异常这类问题
        // 都发生在业务代码跑起来之前，晚装一步就抓不到。装完再初始化 i18n。
        org.watchsend.util.CrashLog.install(this);
        I18nManager.init(this);
    }
}
