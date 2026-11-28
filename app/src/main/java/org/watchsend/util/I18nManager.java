package org.watchsend.util;

import android.content.Context;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class I18nManager {
    private static final Map<String, Map<String, String>> dict = new HashMap<>();
    private static String currentLang = "en";
    /** assets 词条读取需要的 Context，init() 时保存（Activity/Service onCreate 都会调 init）。 */
    private static android.content.Context sCtx;

    static {
        // ============ 简体中文 (zh) ============
        Map<String, String> zh = new HashMap<>();
        zh.put("running", "运行中"); zh.put("stopped", "已停止"); zh.put("start", "启动"); zh.put("stop", "停止");
        zh.put("no_device", "暂无设备，请点击扫描"); zh.put("receive_history", "接收记录"); zh.put("settings", "设置");
        zh.put("send", "发送"); zh.put("receive", "接收"); zh.put("file", "文件"); zh.put("media", "媒体");
        zh.put("folder", "文件夹"); zh.put("app", "应用"); zh.put("text", "文本"); zh.put("clipboard", "剪贴板");
        zh.put("not_selected", "未选择文件"); zh.put("auto_save", "自动保存"); zh.put("save_album", "保存到相册");
        zh.put("save_history", "保存到历史记录"); zh.put("use_pin", "启用 PIN 密码"); zh.put("pin_off", "当前 PIN: 未启用");
        zh.put("pin_on", "当前 PIN 码: "); zh.put("network", "网络与自动化"); zh.put("web_enable", "启用网页传输");
        zh.put("auto_start", "开机自动启动"); zh.put("receive_notif", "通过通知栏接收"); zh.put("port", "端口");
        zh.put("timeout", "搜索设备超时"); zh.put("other", "其他"); zh.put("anim", "界面切换动画");
        zh.put("set_name", "修改设备名称"); zh.put("backup", "备份 / 恢复设置"); zh.put("about", "关于 WatchSend");
        zh.put("language", "语言 (Language)"); zh.put("follow_system", "跟随系统"); zh.put("cancel", "取消");
        zh.put("confirm", "确定"); zh.put("close", "关闭"); zh.put("clear", "清空"); zh.put("input_ip", "手动输入 IP"); zh.put("log_empty", "暂无日志");
        zh.put("voice_input", "🎤 语音"); zh.put("voice_unsupported", "当前设备不支持语音输入");
        zh.put("ip_format_error", "IP 格式错误"); zh.put("save_fail", "保存失败");
        zh.put("input_text", "发送文本"); zh.put("select_lang", "选择语言"); zh.put("restart_tip", "切换语言成功");
        zh.put("backup_title", "备份与恢复"); zh.put("backup_export", "导出设置到剪贴板"); zh.put("backup_import", "从剪贴板导入设置");
        zh.put("theme_mode", "主题模式"); zh.put("theme_auto", "跟随系统"); zh.put("theme_light", "浅色模式"); zh.put("theme_dark", "深色模式");
zh.put("dark_mode", "深色模式"); zh.put("dynamic_color", "动态取色"); zh.put("dynamic_color_desc", "跟随系统壁纸颜色"); zh.put("https_enable", "开启 HTTPS 加密");
        zh.put("about_desc", "WatchSend 是一款打破常规的极客级文件传输工具。\n1. 完美兼容 LocalSend 局域网协议，最低支持 Android 2.3。\n2. 独创 6 位密码跨网传输，突破局域网限制。\n3. 支持公网 P2P 极速直连，速度与安全尽在掌控。\n无需服务器，全平台通用。\n\nAI 辅助生成，开源协议: MIT License。");
        zh.put("about_credits", "作者\nstyisme\n\n贡献者\nAI 助手 (大语言模型)");
        zh.put("device_mobile", "手机"); zh.put("device_desktop", "电脑"); zh.put("device_web", "网页");
        zh.put("device_headless", "服务"); zh.put("device_server", "服务端");
        zh.put("sending", "正在发送文件"); zh.put("send_failed", "发送失败"); zh.put("send_success", "发送完成");
        zh.put("sending_title", "正在发送文件"); zh.put("receiving_title", "正在接收文件"); zh.put("total_progress", "总进度");
        zh.put("size", "大小"); zh.put("speed", "速度"); zh.put("received", "已接收");
        zh.put("completed", "已完成"); zh.put("failed", "已失败"); 
        zh.put("enter_pin", "请输入接收方 PIN 码"); zh.put("pin_incorrect", "PIN 码错误，请重试");
        zh.put("modify_pin", "修改 PIN 码"); zh.put("pin_code", "PIN 码");
        
        zh.put("add_ip", "加IP"); zh.put("cross_net", "跨网"); zh.put("auto_whitelist", "自动接收白名单文件");
        zh.put("general", "通用"); zh.put("save_dir_prefix", "保存目录: ");
        zh.put("recv_completed", "接收完成"); zh.put("send_completed", "发送完成");
        zh.put("interrupted", "已中断"); zh.put("unknown_device", "未知设备");
        zh.put("receive_request", "接收文件请求"); zh.put("reject", "拒绝");
        zh.put("filter_ext_title", "拦截危险后缀"); zh.put("manage_acl", "管理白/黑名单");
        zh.put("cross_net_title", "跨网传输"); zh.put("cross_net_desc", "无需连接同一Wi-Fi，极客通道直连。");
        zh.put("upnp_punch", "一键自动穿透"); zh.put("direct_mode", "启用极速直连");
        zh.put("send_file_title", "我要发送文件"); zh.put("recv_file_title", "我要接收文件");
        zh.put("gen_pin_btn", "选择文件并生成6位密码"); zh.put("input_pin_hint", "输入6位密码");
        zh.put("connect_recv_btn", "连接并接收"); zh.put("author", "作者"); zh.put("contributors", "贡献者");
        
        zh.put("ipv6_local", "本机公网 IPv6: [%s]:53317 (可用直连)"); zh.put("ipv6_none", "本机 IPv6: 未获取到公网 IPv6，仅限内网或穿透");
        zh.put("stun_wait", "STUN 探测中..."); zh.put("stun_fail", "NAT 穿透失败 (对称型NAT)");
        zh.put("stun_ok", "NAT公网地址: "); zh.put("stun_probe", "STUN探测");
        zh.put("stun_tip", "NAT公网地址: 点击右侧探测"); zh.put("advanced_tip", "高级玩法：可配合 FRP/Ngrok 或 ZeroTier 组网后，将生成的公网地址填入下方极速直连。");
        
        zh.put("file_count", "文件: %d");  zh.put("unknown_size", "未知大小");
        zh.put("manage", "管理"); zh.put("clear_all", "清空所有名单");
        zh.put("view_whitelist", "查看/移除 白名单"); zh.put("view_blacklist", "查看/移除 黑名单");
        zh.put("all_deleted", "已全部删除");
        zh.put("export_log", "导出日志"); zh.put("input_address", "输入地址"); zh.put("label", "标签"); zh.put("ip_address", "IP 地址");
                // ---- P1 新增 ----
        zh.put("general", "通用"); zh.put("save_dir_prefix", "保存目录: ");
        zh.put("recv_completed", "接收完成"); zh.put("send_completed", "发送完成");
        zh.put("interrupted", "已中断"); zh.put("unknown_device", "未知设备");
        zh.put("receive_request", "接收文件请求"); zh.put("reject", "拒绝"); zh.put("accept", "接受");
        zh.put("manage_list", "名单管理中心"); zh.put("list_empty", "当前名单为空");
        zh.put("remove_device_fmt", "点击移除设备 (%d个)"); zh.put("removed", "已移除");
        zh.put("added_to_list", "已加入名单"); zh.put("removed_from_list", "已移出名单");
        zh.put("add_files", "加入文件"); zh.put("manual_device", "手动设备");
        zh.put("share_log_missing", "日志文件不存在"); zh.put("share_failed", "分享失败");
        zh.put("clipboard_empty", "剪贴板为空");
        zh.put("filter_ext_hint", "拦截后缀 (逗号分隔, 留空为不拦截)");
        zh.put("filter_updated", "拦截规则已更新");
        zh.put("select_title", "选择"); zh.put("delete_all", "全部删除");
        zh.put("unknown_file", "未知文件");
        zh.put("service_running", "WatchSend 正在运行");
        zh.put("service_ready", "局域网文件传输已就绪，点击返回");
        zh.put("wants_to_send", "想要发送给你文件");
        zh.put("select_app", "选择应用 (APK)");
        zh.put("send_folder", ">> [发送此文件夹] <<");
        zh.put("folder_prefix", "[文件夹] "); zh.put("empty_folder", "空文件夹");
        zh.put("cn_status_packing", "正在打包文件...");
        zh.put("cn_status_packaged", "打包完成，正在建立极客通道...");
        zh.put("cn_status_sending_fmt", "正在发送... 已发送 %s KB");
        zh.put("cn_status_send_done", "发送完成！等待对方接收完毕。");
        zh.put("cn_status_send_failed_fmt", "发送失败: %s");
        zh.put("cn_status_connecting", "正在建立连接...");
        zh.put("cn_status_receiving_fmt", "接收中... 已接收 %s KB");
        zh.put("cn_status_recv_unzip", "接收完成，正在解压...");
        zh.put("cn_status_recv_done", "接收完成！已解压到 Download 目录");
        zh.put("cn_status_recv_failed_fmt", "接收失败: %s");
        zh.put("cn_status_upnp_req", "正在向路由器申请 UPnP 端口映射...");
        zh.put("cn_status_direct_read", "正在读取文件并准备直连...");
        zh.put("cn_status_prepare_failed", "准备失败");
        zh.put("cn_status_direct_send", "正在通过公网直连发送...");
        zh.put("cn_status_direct_pct_fmt", "极速发送中... %d%% (%s/%s KB)");
        zh.put("cn_status_direct_done", "公网极速直连发送完成！");
        zh.put("cn_status_direct_failed_fmt", "直连失败: %s");
        zh.put("cn_status_self", "直连失败: 无法通过公网IP直连本机，请使用另一台设备。");
        zh.put("cn_pin_prefix_fmt", "密码: %s");
        zh.put("cn_pin_invalid", "请输入6位纯数字密码");
        zh.put("cn_direct_invalid", "请输入对方公网IP和端口");
        zh.put("cn_selected_fmt", "已选择 %d 个文件, 总计 %s");
        zh.put("cn_read_failed", "读取文件失败");
        zh.put("cn_gen_pin_send", "生成密码并开始发送");
        zh.put("cn_direct_send", "直连发送已选文件");
        zh.put("cn_upnp_ok_fmt", "穿透成功！你的公网地址是: %s\n请让对方填入此地址。");
        zh.put("cn_upnp_off", "获取失败：路由器可能未开启 UPnP。");
        zh.put("cn_upnp_notfound", "获取失败：未找到支持 UPnP 的路由器。");
        zh.put("cn_upnp_api_err", "映射失败：路由器 UPnP 接口异常。");
        zh.put("cn_upnp_rejected_fmt", "穿透失败：路由器拒绝映射请求(%d)。");
        zh.put("cn_upnp_exception_fmt", "穿透异常: %s");
        zh.put("select_mode", "选择传输模式"); zh.put("nat_public_untested", "NAT公网地址: 未探测");
        zh.put("ipv6_format_direct", "本机公网 IPv6: [%s]:53317 (可用直连)");
        zh.put("stun_probe_btn", "STUN探测");
        zh.put("advanced_tip", "高级玩法：可配合 FRP/Ngrok 或 ZeroTier 组网后，将生成的公网地址填入下方极速直连。");

        zh.put("ui_size", "UI 大小"); zh.put("ui_size_small", "小"); zh.put("ui_size_medium", "标准"); zh.put("ui_size_large", "大");
        zh.put("update_success", "更新成功"); zh.put("export_ok", "导出成功"); zh.put("import_ok", "导入成功");
        zh.put("view_whitelist", "查看白名单"); zh.put("view_blacklist", "查看黑名单"); zh.put("clear_all", "清空所有");
        zh.put("list_empty", "名单为空");

        zh.put("recv_request", "接收请求"); zh.put("from_device", "来自设备"); zh.put("wants_to_send_you", "想要发送文件给你");
        zh.put("action", "操作"); zh.put("current_file", "当前文件"); zh.put("preparing", "准备中...");
        zh.put("transferring", "传输中..."); zh.put("calculating", "计算中..."); zh.put("saved_to_local", "已保存到本地");
        zh.put("transfer_success", "传输成功"); zh.put("local_ipv6", "本机 IPv6"); zh.put("getting", "正在获取...");
        zh.put("not_probed", "未探测"); zh.put("probing", "探测中..."); zh.put("nat_addr", "NAT 公网地址");
        zh.put("input_direct_ip", "对方公网 IP:端口"); zh.put("selected_prefix", "已选 "); zh.put("files_suffix", " 个文件\n");
        zh.put("select_file_gen_pin", "选择文件并生成密码"); zh.put("pin_prefix", "密码: "); zh.put("toast_input_ip", "请输入对方公网IP和端口");
        zh.put("toast_input_pin", "请输入6位纯数字密码"); zh.put("ipv6_not_found", "未获取到公网 IPv6"); zh.put("packing", "正在打包文件...");
        zh.put("packed_connecting", "打包完成，正在建立通道..."); zh.put("sending_prefix", "发送中... "); zh.put("send_done", "发送完成！");
        zh.put("failed_prefix", "失败: "); zh.put("direct_self", "直连失败: 无法通过公网IP直连本机。"); zh.put("preparing_direct", "准备直连...");
        zh.put("read_failed", "读取失败"); zh.put("prepare_failed", "准备失败"); zh.put("direct_sending", "正在直连发送...");
        zh.put("sending_percent", "发送中 "); zh.put("direct_send_done", "直连发送完成！"); zh.put("direct_failed", "直连失败: ");
        zh.put("connecting", "正在连接..."); zh.put("receiving_prefix", "接收中... "); zh.put("recv_unzipping", "接收完成，解压中...");
        zh.put("recv_done", "接收完成！已保存到下载。"); zh.put("recv_failed", "接收失败: ");


        zh.put("round_screen_opt", "圆屏优化"); zh.put("round_screen_opt_desc", "防止内容被圆形边缘遮挡");
        
        zh.put("dark_mode_desc", "黑白主题切换"); zh.put("transfer_settings", "传输");
        zh.put("auto_save_desc", "免确认直接接收"); zh.put("auto_whitelist_desc", "仅限白名单设备");
        zh.put("save_album_desc", "图片与视频放入图库"); zh.put("save_history_desc", "记录收发日志");
        zh.put("use_pin_desc", "增强接收安全性"); zh.put("https_enable_desc", "可能影响旧设备兼容性");
        zh.put("web_enable_desc", "浏览器互传"); zh.put("auto_start_desc", "后台常驻");
        zh.put("receive_notif_desc", "需系统权限"); zh.put("port_settings", "端口设置");
        zh.put("timeout_settings", "搜索超时"); zh.put("device_security", "设备与安全");
        zh.put("manage_acl_desc", "管理已信任设备"); zh.put("ui_scale_dialog_title", "无级缩放 UI");
        zh.put("about_title", "关于"); zh.put("pin_title_dialog", "修改 PIN");
        zh.put("port_dialog_title", "端口"); zh.put("timeout_dialog_title", "搜索超时(ms)");
        zh.put("filter_dialog_title", "拦截后缀"); zh.put("device_name_title", "设备名称");
        zh.put("lang_title", "语言设置"); zh.put("acl_dialog_title", "黑白名单");
        zh.put("whitelist_title", "白名单"); zh.put("blacklist_title", "黑名单");
        zh.put("about_desc_watchsend", "作者: styisme\nAI 辅助生成\nMIT License\n\n兼容 LocalSend v2.2");
    

        zh.put("start_service", "启动"); zh.put("stop_service", "停止"); zh.put("devices_nearby", "附近的设备");
        zh.put("no_device_scan", "暂无设备，请点击扫描"); zh.put("send_file", "发送文件"); zh.put("select_title_desc", "选择内容");
        zh.put("device", "设备"); zh.put("file", "文件"); zh.put("media", "媒体"); zh.put("app", "应用");
        zh.put("folder", "文件夹"); zh.put("text", "文本"); zh.put("clipboard", "剪贴板"); zh.put("record", "接收记录");
        zh.put("return_to_devices", "↩ 返回设备"); zh.put("no_record", "暂无记录"); zh.put("file_not_found", "文件不存在");
        zh.put("cannot_open", "无法打开"); zh.put("no_app", "无应用"); zh.put("empty_folder", "空文件夹");
        zh.put("add_files", "追加文件"); zh.put("select_folder_send", ">> [发送此文件夹] <<"); zh.put("unknown_file", "未知文件");
        zh.put("files_count_prefix", "文件: "); zh.put("size_label", "大小: "); zh.put("clear_all_files", "全部删除");
        zh.put("back_prev", "返回上一页");  zh.put("ip_prefix", "IP ");
    

        zh.put("web_qr", "网页端地址"); zh.put("web_qr_desc", "请在电脑浏览器输入此地址"); zh.put("open_file", "打开文件"); zh.put("install_apk", "一键安装"); zh.put("unzip", "解压到当前目录"); zh.put("unzipping", "正在后台解压..."); zh.put("unzip_ok", "解压完成"); zh.put("unzip_fail", "解压失败"); zh.put("geek_mode", "极客模式"); zh.put("silent_install", "静默安装"); zh.put("silent_install_desc", "需 Root 或 Shizuku"); zh.put("share_file", "分享文件"); zh.put("delete_record", "删除记录"); zh.put("delete_confirm", "确认删除这条记录吗？"); zh.put("copied_hint", "已复制到剪贴板");
zh.put("settings_title", "设置"); zh.put("clear_all_files_btn", "清空所有文件"); zh.put("add_whitelist", "加入白名单");
        zh.put("remove_whitelist", "移除白名单"); zh.put("add_blacklist", "加入黑名单"); zh.put("remove_blacklist", "移除黑名单");
    

        zh.put("edit_btn", "编辑"); zh.put("add_btn", "+ 追加");         zh.put("files_count_fmt", "%d 个文件"); zh.put("total_size_fmt", "共 %s"); zh.put("swipe_back_toast", "请滑动屏幕返回");
        zh.put("selected_files_fmt", "已选择 %d 个文件 (%s)");
    

        zh.put("low_perf_mode", "低性能模式"); zh.put("low_perf_desc", "减弱或关闭UI动画特效");
    

        zh.put("nearby_devices", "附近的设备"); zh.put("scan", "扫描"); zh.put("edit", "编辑"); zh.put("add", "追加");
        zh.put("empty_scanning", "扫描中..."); zh.put("add_ip", "加IP"); zh.put("no_device_scan", "暂无设备，请点击扫描");
    
zh.put("lang_switched", "语言已切换");
zh.put("screen_shape", "屏幕形状"); zh.put("shape_auto", "圆屏优化(自动)"); zh.put("shape_round", "强制圆屏"); zh.put("shape_square", "强制方屏"); zh.put("chin_padding", "底部避让"); zh.put("chin_padding_desc", "针对有下巴的圆表(如Moto 360)");
zh.put("save_dir_label", "保存目录: ");
        zh.put("saved_to_dir_toast", "已保存到相册/下载目录");
        zh.put("size_label", "大小: ");
        // 快速保存三态 / 收藏设备 / 共享下载（对齐官方 QuickSaveMode 与 download API）
        zh.put("quick_save", "快速保存"); zh.put("quick_save_off", "每次都询问"); zh.put("quick_save_on", "全部自动接收"); zh.put("quick_save_paired", "仅收藏设备自动接收");
        zh.put("favorites", "收藏的设备"); zh.put("favorites_empty", "还没有收藏的设备，长按设备即可收藏");
        zh.put("add_favorite", "收藏此设备"); zh.put("remove_favorite", "取消收藏"); zh.put("favorite_added", "已收藏"); zh.put("favorite_removed", "已取消收藏");
        zh.put("download_share", "共享下载"); zh.put("download_share_desc", "允许局域网设备通过 LocalSend 下载本机 OldSend 目录里的文件");
        zh.put("day_yesterday", "昨天"); zh.put("month_suffix", "月"); zh.put("day_suffix", "日"); zh.put("year_suffix", "年"); zh.put("selected_files", "待发送文件"); zh.put("send_n_files", "发送 %1 个文件"); zh.put("copy_fingerprint", "复制地址"); zh.put("direct_send", "直连发送"); zh.put("gen_pin_send", "生成 PIN 发送"); zh.put("log", "日志");
        zh.put("fingerprint_phrase", "核对短语"); zh.put("remaining", "剩余"); zh.put("device_details", "设备详情"); zh.put("protocol_label", "协议"); zh.put("fingerprint_label", "设备指纹");
        zh.put("remark_label", "备注名"); zh.put("not_set", "未设置");
        zh.put("resend", "重新发送"); zh.put("choose_device_to_send", "点选设备即可发送");
        zh.put("idle_stop_server", "熄屏空闲暂停服务"); zh.put("idle_stop_server_desc", "熄屏 3 分钟后暂停监听省电，亮屏自动恢复；可能漏接对方主动发送");
        zh.put("auto_wifi", "按 WiFi 自动启停"); zh.put("auto_wifi_desc", "连上已记住的网络自动开启监听，离开后自动暂停；省电，也省掉每次手动开关");
        zh.put("auto_wifi_list", "已记住的 WiFi"); zh.put("battery_stop", "低电量暂停服务"); zh.put("battery_stop_desc", "电量降到 15% 且未充电时暂停监听，充电或亮屏后恢复");
        zh.put("compress_image", "发送前压缩图片"); zh.put("compress_image_desc", "仅对图片生效：长边超过 720 时缩小并转 JPEG，传得更快，对方收到的仍是清晰小图");
        zh.put("send_all_devices", "发送给所有在线设备");
        zh.put("swipe_back", "启用软件内返回"); zh.put("swipe_back_desc", "开启后禁用系统返回，改用界面内滑动返回；关闭则系统返回照常，滑动返回不接管");
        zh.put("slow_mode", "低速模式");
        zh.put("slow_mode_desc", "限速 1.5 MB/s，减少发热与耗电");
        zh.put("quiet_hours", "夜间静默");
        zh.put("quiet_hours_desc", "时段内暂停接收，到点自动恢复");
        zh.put("quiet_start", "静默开始");
        zh.put("quiet_end", "静默结束");
        zh.put("service_guard", "服务自愈");
        zh.put("service_guard_desc", "被系统回收后自动拉起（约 15 分钟检查一次）");
        zh.put("low_space_refused", "存储空间不足，已拒绝接收");
        zh.put("resend_queue", "待重发");
        zh.put("resend_queue_fmt", "有 %d 个文件上次没发成功，现在重发？");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        zh.put("pause", "暂停");
        zh.put("resume", "继续");
        zh.put("recv_location", "接收位置");
        zh.put("recv_loc_auto", "自动分类");
        zh.put("recv_loc_received", "统一收件夹");
        zh.put("recv_loc_album", "保存到相册");
        zh.put("recv_by_date", "按日期分目录");
        zh.put("recv_by_date_desc", "接收的文件按收到日期放入子目录");
        zh.put("received_files", "已接收文件");
        zh.put("received_empty", "还没有收到文件");
        zh.put("delete", "删除");
        zh.put("delete_confirm", "确定删除这个文件？");
        zh.put("clear_all_confirm", "确定清空所有已接收文件？此操作不可撤销");
        zh.put("battery_opt", "电池优化白名单");
        zh.put("battery_opt_on", "已加入白名单");
        zh.put("battery_opt_off", "点击前往系统设置加入");
        // 1.13.0 配对二维码
        zh.put("pair_qr", "配对二维码");
        zh.put("pair_qr_desc", "扫码即得地址、端口与 PIN");
dict.put("zh", zh);

                // ============ 繁体中文 (zh_TW) ============
        Map<String, String> zhTW = new HashMap<>();
        zhTW.put("running", "執行中"); zhTW.put("stopped", "已停止"); zhTW.put("start", "啟動"); zhTW.put("stop", "停止"); zhTW.put("no_device", "暫無裝置，請點選掃描");
        zhTW.put("receive_history", "接收記錄"); zhTW.put("settings", "設定"); zhTW.put("send", "傳送"); zhTW.put("receive", "接收"); zhTW.put("file", "檔案");
        zhTW.put("media", "媒體"); zhTW.put("folder", "資料夾"); zhTW.put("app", "應用程式"); zhTW.put("text", "文字"); zhTW.put("clipboard", "剪貼簿");
        zhTW.put("not_selected", "未選擇檔案"); zhTW.put("auto_save", "自動儲存"); zhTW.put("save_album", "儲存到相簿"); zhTW.put("save_history", "儲存到歷史記錄");
        zhTW.put("use_pin", "啟用 PIN 密碼"); zhTW.put("pin_off", "目前 PIN: 未啟用"); zhTW.put("pin_on", "目前 PIN 碼: "); zhTW.put("network", "網路與自動化");
        zhTW.put("web_enable", "啟用網頁傳輸"); zhTW.put("auto_start", "開機自動啟動"); zhTW.put("receive_notif", "透過通知欄接收"); zhTW.put("port", "連接埠"); zhTW.put("timeout", "搜尋裝置逾時");
        zhTW.put("other", "其他"); zhTW.put("anim", "介面切換動畫"); zhTW.put("set_name", "修改裝置名稱"); zhTW.put("backup", "備份 / 還原設定"); zhTW.put("about", "關於 WatchSend");
        zhTW.put("language", "語言 (Language)"); zhTW.put("follow_system", "跟隨系統"); zhTW.put("cancel", "取消"); zhTW.put("confirm", "確定"); zhTW.put("close", "關閉");
        zhTW.put("clear", "清空"); zhTW.put("input_ip", "手動輸入 IP"); zhTW.put("log_empty", "暫無日誌"); zhTW.put("voice_input", "🎤 語音");
        zhTW.put("voice_unsupported", "目前裝置不支援語音輸入"); zhTW.put("ip_format_error", "IP 格式錯誤"); zhTW.put("save_fail", "儲存失敗"); zhTW.put("input_text", "傳送文字");
        zhTW.put("select_lang", "選擇語言"); zhTW.put("restart_tip", "切換語言成功"); zhTW.put("backup_title", "備份與還原"); zhTW.put("backup_export", "匯出設定到剪貼簿");
        zhTW.put("backup_import", "從剪貼簿匯入設定"); zhTW.put("theme_mode", "主題模式"); zhTW.put("theme_auto", "跟隨系統"); zhTW.put("theme_light", "淺色模式");
        zhTW.put("theme_dark", "深色模式"); zhTW.put("dark_mode", "深色模式"); zhTW.put("dynamic_color", "動態取色"); zhTW.put("dynamic_color_desc", "跟隨系統桌布顏色");
        zhTW.put("https_enable", "開啟 HTTPS 加密");
        zhTW.put("about_desc", "WatchSend 是一款打破常規的極客級檔案傳輸工具。\n1. 完美相容 LocalSend 區域網路協定，最低支援 Android 2.3。\n2. 獨創 6 位密碼跨網傳輸，突破區域網路限制。\n3. 支援公網 P2P 極速直連，速度與安全盡在掌控。\n無需伺服器，全平台通用。\n\nAI 輔助生成，開源協定: MIT License。");
        zhTW.put("about_credits", "作者\nstyisme\n\n貢獻者\nAI 助手 (大語言模型)"); zhTW.put("device_mobile", "手機"); zhTW.put("device_desktop", "電腦"); zhTW.put("device_web", "網頁");
        zhTW.put("device_headless", "服務"); zhTW.put("device_server", "服務端"); zhTW.put("sending", "正在傳送檔案"); zhTW.put("send_failed", "傳送失敗");
        zhTW.put("send_success", "傳送完成"); zhTW.put("sending_title", "正在傳送檔案"); zhTW.put("receiving_title", "正在接收檔案"); zhTW.put("total_progress", "總進度");
        zhTW.put("size", "大小"); zhTW.put("speed", "速度"); zhTW.put("received", "已接收"); zhTW.put("completed", "已完成"); zhTW.put("failed", "已失敗");
        zhTW.put("enter_pin", "請輸入接收方 PIN 碼"); zhTW.put("pin_incorrect", "PIN 碼錯誤，請重試"); zhTW.put("modify_pin", "修改 PIN 碼"); zhTW.put("pin_code", "PIN 碼");
        zhTW.put("add_ip", "加IP"); zhTW.put("cross_net", "跨網"); zhTW.put("auto_whitelist", "自動接收白名單檔案"); zhTW.put("general", "通用");
        zhTW.put("save_dir_prefix", "儲存目錄: "); zhTW.put("recv_completed", "接收完成"); zhTW.put("send_completed", "傳送完成"); zhTW.put("interrupted", "已中斷");
        zhTW.put("unknown_device", "未知裝置"); zhTW.put("receive_request", "接收檔案請求"); zhTW.put("reject", "拒絕"); zhTW.put("filter_ext_title", "攔截危險字尾");
        zhTW.put("manage_acl", "管理白/黑名單"); zhTW.put("cross_net_title", "跨網傳輸"); zhTW.put("cross_net_desc", "無需連線同一Wi-Fi，極客通道直連。"); zhTW.put("upnp_punch", "一鍵自動穿透");
        zhTW.put("direct_mode", "啟用極速直連"); zhTW.put("send_file_title", "我要傳送檔案"); zhTW.put("recv_file_title", "我要接收檔案"); zhTW.put("gen_pin_btn", "選擇檔案並生成6位密碼");
        zhTW.put("input_pin_hint", "輸入6位密碼"); zhTW.put("connect_recv_btn", "連線並接收"); zhTW.put("author", "作者"); zhTW.put("contributors", "貢獻者");
        zhTW.put("ipv6_local", "本機公網 IPv6: [%s]:53317 (可用直連)"); zhTW.put("ipv6_none", "本機 IPv6: 未獲取到公網 IPv6，僅限內網或穿透"); zhTW.put("stun_wait", "STUN 探測中...");
        zhTW.put("stun_fail", "NAT 穿透失敗 (對稱型NAT)"); zhTW.put("stun_ok", "NAT公網位址: "); zhTW.put("stun_probe", "STUN探測"); zhTW.put("stun_tip", "NAT公網位址: 點選右側探測");
        zhTW.put("advanced_tip", "高階玩法：可配合 FRP/Ngrok 或 ZeroTier 組網後，將生成的公網位址填入下方極速直連。"); zhTW.put("file_count", "檔案: %d"); zhTW.put("unknown_size", "未知大小");
        zhTW.put("manage", "管理"); zhTW.put("clear_all", "清空所有"); zhTW.put("view_whitelist", "檢視白名單"); zhTW.put("view_blacklist", "檢視黑名單");
        zhTW.put("all_deleted", "已全部刪除"); zhTW.put("export_log", "匯出日誌"); zhTW.put("input_address", "輸入位址"); zhTW.put("label", "標籤"); zhTW.put("ip_address", "IP 位址");
        zhTW.put("accept", "接受"); zhTW.put("manage_list", "名單管理中心"); zhTW.put("list_empty", "名單為空"); zhTW.put("remove_device_fmt", "點選移除裝置 (%d個)");
        zhTW.put("removed", "已移除"); zhTW.put("added_to_list", "已加入名單"); zhTW.put("removed_from_list", "已移出名單"); zhTW.put("add_files", "追加檔案");
        zhTW.put("manual_device", "手動裝置"); zhTW.put("share_log_missing", "日誌檔案不存在"); zhTW.put("share_failed", "分享失敗"); zhTW.put("clipboard_empty", "剪貼簿為空");
        zhTW.put("filter_ext_hint", "攔截字尾 (逗號分隔, 留空為不攔截)"); zhTW.put("filter_updated", "攔截規則已更新"); zhTW.put("select_title", "選擇"); zhTW.put("delete_all", "全部刪除");
        zhTW.put("unknown_file", "未知檔案"); zhTW.put("service_running", "WatchSend 正在執行"); zhTW.put("service_ready", "區域網路檔案傳輸已就緒，點選返回");
        zhTW.put("wants_to_send", "想要傳送給你檔案"); zhTW.put("select_app", "選擇應用程式 (APK)"); zhTW.put("send_folder", ">> [傳送此資料夾] <<"); zhTW.put("folder_prefix", "[資料夾] ");
        zhTW.put("empty_folder", "空資料夾"); zhTW.put("cn_status_packing", "正在打包檔案..."); zhTW.put("cn_status_packaged", "打包完成，正在建立極客通道...");
        zhTW.put("cn_status_sending_fmt", "正在傳送... 已傳送 %s KB"); zhTW.put("cn_status_send_done", "傳送完成！等待對方接收完畢。"); zhTW.put("cn_status_send_failed_fmt", "傳送失敗: %s");
        zhTW.put("cn_status_connecting", "正在建立連線..."); zhTW.put("cn_status_receiving_fmt", "接收中... 已接收 %s KB"); zhTW.put("cn_status_recv_unzip", "接收完成，正在解壓...");
        zhTW.put("cn_status_recv_done", "接收完成！已解壓到 Download 目錄"); zhTW.put("cn_status_recv_failed_fmt", "接收失敗: %s");
        zhTW.put("cn_status_upnp_req", "正在向路由器申請 UPnP 埠對映..."); zhTW.put("cn_status_direct_read", "正在讀取檔案並準備直連..."); zhTW.put("cn_status_prepare_failed", "準備失敗");
        zhTW.put("cn_status_direct_send", "正在透過公網直連傳送..."); zhTW.put("cn_status_direct_pct_fmt", "極速傳送中... %d%% (%s/%s KB)");
        zhTW.put("cn_status_direct_done", "公網極速直連傳送完成！"); zhTW.put("cn_status_direct_failed_fmt", "直連失敗: %s");
        zhTW.put("cn_status_self", "直連失敗: 無法透過公網IP直連本機，請使用另一臺裝置。"); zhTW.put("cn_pin_prefix_fmt", "密碼: %s"); zhTW.put("cn_pin_invalid", "請輸入6位純數字密碼");
        zhTW.put("cn_direct_invalid", "請輸入對方公網IP和埠"); zhTW.put("cn_selected_fmt", "已選擇 %d 個檔案, 總計 %s"); zhTW.put("cn_read_failed", "讀取檔案失敗");
        zhTW.put("cn_gen_pin_send", "生成密碼並開始傳送"); zhTW.put("cn_direct_send", "直連傳送已選檔案"); zhTW.put("cn_upnp_ok_fmt", "穿透成功！你的公網位址是: %s\n請讓對方填入此位址。");
        zhTW.put("cn_upnp_off", "獲取失敗：路由器可能未開啟 UPnP。"); zhTW.put("cn_upnp_notfound", "獲取失敗：未找到支援 UPnP 的路由器。"); zhTW.put("cn_upnp_api_err", "對映失敗：路由器 UPnP 介面異常。");
        zhTW.put("cn_upnp_rejected_fmt", "穿透失敗：路由器拒絕對映請求(%d)。"); zhTW.put("cn_upnp_exception_fmt", "穿透異常: %s"); zhTW.put("select_mode", "選擇傳輸模式");
        zhTW.put("nat_public_untested", "NAT公網位址: 未探測"); zhTW.put("ipv6_format_direct", "本機公網 IPv6: [%s]:53317 (可用直連)"); zhTW.put("stun_probe_btn", "STUN探測");
        zhTW.put("ui_size", "UI 大小"); zhTW.put("ui_size_small", "小"); zhTW.put("ui_size_medium", "標準"); zhTW.put("ui_size_large", "大");
        zhTW.put("update_success", "更新成功"); zhTW.put("export_ok", "匯出成功"); zhTW.put("import_ok", "匯入成功"); zhTW.put("recv_request", "接收請求");
        zhTW.put("from_device", "來自裝置"); zhTW.put("wants_to_send_you", "想要傳送檔案給你"); zhTW.put("action", "操作"); zhTW.put("current_file", "目前檔案");
        zhTW.put("preparing", "準備中..."); zhTW.put("transferring", "傳輸中..."); zhTW.put("calculating", "計算中..."); zhTW.put("saved_to_local", "已儲存到本地");
        zhTW.put("transfer_success", "傳輸成功"); zhTW.put("local_ipv6", "本機 IPv6"); zhTW.put("getting", "正在獲取..."); zhTW.put("not_probed", "未探測");
        zhTW.put("probing", "探測中..."); zhTW.put("nat_addr", "NAT 公網位址"); zhTW.put("input_direct_ip", "對方公網 IP:埠"); zhTW.put("selected_prefix", "已選 ");
        zhTW.put("files_suffix", " 個檔案\n"); zhTW.put("select_file_gen_pin", "選擇檔案並生成密碼"); zhTW.put("pin_prefix", "密碼: "); zhTW.put("toast_input_ip", "請輸入對方公網IP和埠");
        zhTW.put("toast_input_pin", "請輸入6位純數字密碼"); zhTW.put("ipv6_not_found", "未獲取到公網 IPv6"); zhTW.put("packing", "正在打包檔案...");
        zhTW.put("packed_connecting", "打包完成，正在建立通道..."); zhTW.put("sending_prefix", "傳送中... "); zhTW.put("send_done", "傳送完成！"); zhTW.put("failed_prefix", "失敗: ");
        zhTW.put("direct_self", "直連失敗: 無法透過公網IP直連本機。"); zhTW.put("preparing_direct", "準備直連..."); zhTW.put("read_failed", "讀取失敗"); zhTW.put("prepare_failed", "準備失敗");
        zhTW.put("direct_sending", "正在直連傳送..."); zhTW.put("sending_percent", "傳送中 "); zhTW.put("direct_send_done", "直連傳送完成！"); zhTW.put("direct_failed", "直連失敗: ");
        zhTW.put("connecting", "正在連線..."); zhTW.put("receiving_prefix", "接收中... "); zhTW.put("recv_unzipping", "接收完成，解壓中..."); zhTW.put("recv_done", "接收完成！已儲存到下載。");
        zhTW.put("recv_failed", "接收失敗: "); zhTW.put("round_screen_opt", "圓屏最佳化"); zhTW.put("round_screen_opt_desc", "防止內容被圓形邊緣遮擋");
        zhTW.put("dark_mode_desc", "黑白主題切換");
        zhTW.put("transfer_settings", "傳輸"); zhTW.put("auto_save_desc", "免確認直接接收"); zhTW.put("auto_whitelist_desc", "僅限白名單裝置"); zhTW.put("save_album_desc", "圖片與影片放入相簿");
        zhTW.put("save_history_desc", "記錄收發日誌"); zhTW.put("use_pin_desc", "增強接收安全性"); zhTW.put("https_enable_desc", "可能影響舊裝置相容性"); zhTW.put("web_enable_desc", "瀏覽器互傳");
        zhTW.put("auto_start_desc", "後臺常駐"); zhTW.put("receive_notif_desc", "需系統許可權"); zhTW.put("port_settings", "埠設定"); zhTW.put("timeout_settings", "搜尋逾時");
        zhTW.put("device_security", "裝置與安全"); zhTW.put("manage_acl_desc", "管理已信任裝置"); zhTW.put("ui_scale_dialog_title", "無級縮放 UI"); zhTW.put("about_title", "關於");
        zhTW.put("pin_title_dialog", "修改 PIN"); zhTW.put("port_dialog_title", "埠"); zhTW.put("timeout_dialog_title", "搜尋逾時(ms)");
        zhTW.put("filter_dialog_title", "攔截字尾"); zhTW.put("device_name_title", "裝置名稱"); zhTW.put("lang_title", "語言設定"); zhTW.put("acl_dialog_title", "黑白名單");
        zhTW.put("whitelist_title", "白名單"); zhTW.put("blacklist_title", "黑名單");
        zhTW.put("about_desc_watchsend", "作者: styisme\nAI 輔助生成\nMIT License\n\n相容 LocalSend v2.2"); zhTW.put("start_service", "啟動"); zhTW.put("stop_service", "停止");
        zhTW.put("devices_nearby", "附近的裝置"); zhTW.put("no_device_scan", "暫無裝置，請點選掃描"); zhTW.put("send_file", "傳送檔案"); zhTW.put("select_title_desc", "選擇內容");
        zhTW.put("device", "裝置"); zhTW.put("record", "接收記錄"); zhTW.put("return_to_devices", "↩ 返回裝置"); zhTW.put("no_record", "暫無記錄");
        zhTW.put("file_not_found", "檔案不存在"); zhTW.put("cannot_open", "無法開啟"); zhTW.put("no_app", "無應用程式"); zhTW.put("select_folder_send", ">> [傳送此資料夾] <<");
        zhTW.put("files_count_prefix", "檔案: "); zhTW.put("size_label", "大小: "); zhTW.put("clear_all_files", "全部刪除"); zhTW.put("back_prev", "返回上一頁");
        zhTW.put("ip_prefix", "IP "); zhTW.put("web_qr", "網頁端位址"); zhTW.put("web_qr_desc", "請在電腦瀏覽器輸入此位址"); zhTW.put("open_file", "開啟檔案");
        zhTW.put("install_apk", "一鍵安裝"); zhTW.put("unzip", "解壓到目前目錄"); zhTW.put("unzipping", "正在後臺解壓..."); zhTW.put("unzip_ok", "解壓完成"); zhTW.put("unzip_fail", "解壓失敗");
        zhTW.put("geek_mode", "極客模式"); zhTW.put("silent_install", "靜默安裝"); zhTW.put("silent_install_desc", "需 Root 或 Shizuku"); zhTW.put("share_file", "分享檔案");
        zhTW.put("delete_record", "刪除記錄"); zhTW.put("delete_confirm", "確認刪除這條記錄嗎？"); zhTW.put("copied_hint", "已複製到剪貼簿"); zhTW.put("settings_title", "設定");
        zhTW.put("clear_all_files_btn", "清空所有檔案"); zhTW.put("add_whitelist", "加入白名單"); zhTW.put("remove_whitelist", "移除白名單"); zhTW.put("add_blacklist", "加入黑名單");
        zhTW.put("remove_blacklist", "移除黑名單"); zhTW.put("edit_btn", "編輯"); zhTW.put("add_btn", "+ 追加"); zhTW.put("files_count_fmt", "%d 個檔案");
        zhTW.put("total_size_fmt", "共 %s"); zhTW.put("swipe_back_toast", "請滑動螢幕返回"); zhTW.put("selected_files_fmt", "已選擇 %d 個檔案 (%s)");
        zhTW.put("low_perf_mode", "低效能模式"); zhTW.put("low_perf_desc", "減弱或關閉UI動畫特效"); zhTW.put("nearby_devices", "附近的裝置"); zhTW.put("scan", "掃描");
        zhTW.put("edit", "編輯"); zhTW.put("add", "追加"); zhTW.put("empty_scanning", "掃描中..."); zhTW.put("lang_switched", "語言已切換"); zhTW.put("screen_shape", "螢幕形狀");
        zhTW.put("shape_auto", "圓屏最佳化(自動)"); zhTW.put("shape_round", "強制圓屏"); zhTW.put("shape_square", "強制方屏"); zhTW.put("chin_padding", "底部避讓");
        zhTW.put("chin_padding_desc", "針對有下巴的圓表(如Moto 360)"); zhTW.put("save_dir_label", "儲存目錄: "); zhTW.put("saved_to_dir_toast", "已儲存到相簿/下載目錄");
        zhTW.put("quick_save", "快速儲存"); zhTW.put("quick_save_off", "每次都詢問"); zhTW.put("quick_save_on", "全部自動接收"); zhTW.put("quick_save_paired", "僅收藏裝置自動接收");
        zhTW.put("favorites", "收藏的裝置"); zhTW.put("favorites_empty", "還沒有收藏的裝置，長按裝置即可收藏"); zhTW.put("add_favorite", "收藏此裝置"); zhTW.put("remove_favorite", "取消收藏");
        zhTW.put("favorite_added", "已收藏"); zhTW.put("favorite_removed", "已取消收藏"); zhTW.put("download_share", "共享下載");
        zhTW.put("download_share_desc", "允許區域網路裝置透過 LocalSend 下載本機 OldSend 目錄裡的檔案"); zhTW.put("day_yesterday", "昨天"); zhTW.put("month_suffix", "月");
        zhTW.put("day_suffix", "日"); zhTW.put("year_suffix", "年"); zhTW.put("selected_files", "待傳送檔案"); zhTW.put("send_n_files", "傳送 %1 個檔案");
        zhTW.put("copy_fingerprint", "複製位址"); zhTW.put("direct_send", "直連傳送"); zhTW.put("gen_pin_send", "生成 PIN 傳送"); zhTW.put("log", "日誌");
        zhTW.put("fingerprint_phrase", "核對短語"); zhTW.put("remaining", "剩餘"); zhTW.put("device_details", "裝置詳情"); zhTW.put("protocol_label", "協定");
        zhTW.put("fingerprint_label", "裝置指紋"); zhTW.put("remark_label", "備註名"); zhTW.put("not_set", "未設定");
        zhTW.put("resend", "重新傳送"); zhTW.put("choose_device_to_send", "點選裝置即可傳送");
        zhTW.put("idle_stop_server", "螢幕關閉時暫停服務"); zhTW.put("idle_stop_server_desc", "螢幕關閉 3 分鐘後暫停監聽省電，亮起自動恢復；可能漏接對方主動傳送");
        zhTW.put("auto_wifi", "依 Wi-Fi 自動啟停"); zhTW.put("auto_wifi_desc", "連上已記住的網路自動開啟監聽，離開後自動暫停；省電，也省去每次手動開關");
        zhTW.put("auto_wifi_list", "已記住的 Wi-Fi"); zhTW.put("battery_stop", "低電量暫停服務"); zhTW.put("battery_stop_desc", "電量降到 15% 且未充電時暫停監聽，充電或亮起後恢復");
        zhTW.put("compress_image", "傳送前壓縮圖片"); zhTW.put("compress_image_desc", "僅對圖片生效：長邊超過 720 時縮小並轉 JPEG，傳得更快，對方收到的仍是清晰小圖");
        zhTW.put("send_all_devices", "傳送給所有線上裝置");
        zhTW.put("swipe_back", "啟用軟體內返回"); zhTW.put("swipe_back_desc", "開啟後停用系統返回，改用介面內滑動返回；關閉則系統返回照常，滑動返回不接管");
        zhTW.put("slow_mode", "低速模式");
        zhTW.put("slow_mode_desc", "限速 1.5 MB/s，減少發熱與耗電");
        zhTW.put("quiet_hours", "夜間靜默");
        zhTW.put("quiet_hours_desc", "時段內暫停接收，到點自動恢復");
        zhTW.put("quiet_start", "靜默開始");
        zhTW.put("quiet_end", "靜默結束");
        zhTW.put("service_guard", "服務自癒");
        zhTW.put("service_guard_desc", "被系統回收後自動拉起（約 15 分鐘檢查一次）");
        zhTW.put("low_space_refused", "儲存空間不足，已拒絕接收");
        zhTW.put("resend_queue", "待重發");
        zhTW.put("resend_queue_fmt", "有 %d 個檔案上次沒發成功，現在重發？");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        zhTW.put("pause", "暫停");
        zhTW.put("resume", "繼續");
        zhTW.put("recv_location", "接收位置");
        zhTW.put("recv_loc_auto", "自動分類");
        zhTW.put("recv_loc_received", "統一收件匣");
        zhTW.put("recv_loc_album", "儲存到相簿");
        zhTW.put("recv_by_date", "按日期分目錄");
        zhTW.put("recv_by_date_desc", "接收的檔案依日期放入子目錄");
        zhTW.put("received_files", "已接收檔案");
        zhTW.put("received_empty", "還沒有收到檔案");
        zhTW.put("delete", "刪除");
        zhTW.put("delete_confirm", "確定刪除這個檔案？");
        zhTW.put("clear_all_confirm", "確定清空所有已接收檔案？此操作無法復原");
        zhTW.put("battery_opt", "電池優化白名單");
        zhTW.put("battery_opt_on", "已加入白名單");
        zhTW.put("battery_opt_off", "點擊前往系統設定加入");
        // 1.13.0 配对二维码
        zhTW.put("pair_qr", "配對二維碼");
        zhTW.put("pair_qr_desc", "掃碼即得位址、連接埠與 PIN");
dict.put("zh_TW", zhTW);
// ============ 英语 (en) ============
        Map<String, String> en = new HashMap<>();
        en.put("running", "Running"); en.put("stopped", "Stopped"); en.put("start", "Start"); en.put("stop", "Stop");
        en.put("no_device", "No devices, tap scan"); en.put("receive_history", "Receive History"); en.put("settings", "Settings");
        en.put("send", "Send"); en.put("receive", "Receive"); en.put("file", "File"); en.put("media", "Media");
        en.put("folder", "Folder"); en.put("app", "App"); en.put("text", "Text"); en.put("clipboard", "Clipboard");
        en.put("not_selected", "No file selected"); en.put("auto_save", "Auto Save"); en.put("save_album", "Save to Album");
        en.put("save_history", "Save to History"); en.put("use_pin", "Enable PIN"); en.put("pin_off", "PIN: Disabled");
        en.put("pin_on", "Current PIN: "); en.put("network", "Network & Automation"); en.put("web_enable", "Enable Web Share");
        en.put("auto_start", "Auto Start on Boot"); en.put("receive_notif", "Receive via Notification"); en.put("port", "Port");
        en.put("timeout", "Discovery Timeout"); en.put("other", "Other"); en.put("anim", "UI Animation");
        en.put("set_name", "Device Name"); en.put("backup", "Backup / Restore"); en.put("about", "About WatchSend");
        en.put("language", "Language"); en.put("follow_system", "Follow System"); en.put("cancel", "Cancel");
        en.put("confirm", "OK"); en.put("close", "Close"); en.put("clear", "Clear"); en.put("input_ip", "Manual IP"); en.put("log_empty", "No logs yet");
        en.put("voice_input", "🎤 Voice"); en.put("voice_unsupported", "Voice input not supported");
        en.put("ip_format_error", "Invalid IP format"); en.put("save_fail", "Save failed");
        en.put("input_text", "Send Text"); en.put("select_lang", "Select Language"); en.put("restart_tip", "Language changed");
        en.put("backup_title", "Backup & Restore"); en.put("backup_export", "Export to Clipboard"); en.put("backup_import", "Import from Clipboard");
        en.put("theme_mode", "Theme Mode"); en.put("theme_auto", "Follow System"); en.put("theme_light", "Light Mode"); en.put("theme_dark", "Dark Mode");
en.put("dark_mode", "Dark Mode"); en.put("dynamic_color", "Dynamic Color"); en.put("dynamic_color_desc", "Follow system wallpaper colors"); en.put("https_enable", "Enable HTTPS");
        en.put("about_desc", "WatchSend is a geek-level file transfer tool that breaks conventions.\n1. Fully compatible with LocalSend LAN protocol, supporting Android 2.3+.\n2. Original 6-digit password cross-network transfer, breaking LAN limits.\n3. Supports public P2P direct connection, speed and security in your hands.\nNo server needed, cross-platform.\n\nAI-assisted generation, open source: MIT License.");
        en.put("about_credits", "Author\nstyisme\n\nContributors\nAI Assistant (LLM)");
        en.put("device_mobile", "Mobile"); en.put("device_desktop", "PC"); en.put("device_web", "Web");
        en.put("device_headless", "Service"); en.put("device_server", "Server");
        en.put("sending", "Sending..."); en.put("send_failed", "Send Failed"); en.put("send_success", "Sent");
        en.put("sending_title", "Sending File"); en.put("receiving_title", "Receiving File"); en.put("total_progress", "Progress");
        en.put("size", "Size"); en.put("speed", "Speed"); en.put("received", "Received");
        en.put("completed", "Completed"); en.put("failed", "Failed"); 
        en.put("enter_pin", "Enter Receiver PIN"); en.put("pin_incorrect", "Incorrect PIN, try again");
        en.put("modify_pin", "Modify PIN"); en.put("pin_code", "PIN Code");
        
        en.put("add_ip", "Add IP"); en.put("cross_net", "Cross-net"); en.put("auto_whitelist", "Auto save favorites");
        en.put("general", "General"); en.put("save_dir_prefix", "Save to: ");
        en.put("recv_completed", "Received"); en.put("send_completed", "Sent");
        en.put("interrupted", "Interrupted"); en.put("unknown_device", "Unknown Device");
        en.put("receive_request", "Incoming File Request"); en.put("reject", "Reject");
        en.put("filter_ext_title", "Block dangerous exts"); en.put("manage_acl", "Manage White/Blacklist");
        en.put("cross_net_title", "Cross-net Transfer"); en.put("cross_net_desc", "No need for same Wi-Fi, geek channel direct connect.");
        en.put("upnp_punch", "Auto UPnP"); en.put("direct_mode", "Direct P2P Mode");
        en.put("send_file_title", "Send File"); en.put("recv_file_title", "Receive File");
        en.put("gen_pin_btn", "Select File & Gen PIN"); en.put("input_pin_hint", "Enter 6-digit PIN");
        en.put("connect_recv_btn", "Connect & Receive"); en.put("author", "Author"); en.put("contributors", "Contributors");
        
        en.put("ipv6_local", "Local IPv6: [%s]:53317 (Direct connect)"); en.put("ipv6_none", "Local IPv6: Not found. LAN or tunnel only");
        en.put("stun_wait", "STUN Probing..."); en.put("stun_fail", "STUN Failed (Symmetric NAT)");
        en.put("stun_ok", "NAT Public Addr: "); en.put("stun_probe", "STUN Probe");
        en.put("stun_tip", "NAT Addr: Click probe on the right"); en.put("advanced_tip", "Pro Tip: Combine with FRP/Ngrok or ZeroTier, and fill the generated public address into Direct Connect.");
        
        en.put("file_count", "Files: %d");  en.put("unknown_size", "Unknown Size");
        en.put("manage", "Manage"); en.put("clear_all", "Clear all lists");
        en.put("view_whitelist", "View/Remove Whitelist"); en.put("view_blacklist", "View/Remove Blacklist");
        en.put("all_deleted", "All cleared");
        en.put("export_log", "Export Log"); en.put("input_address", "Input Address"); en.put("label", "Label"); en.put("ip_address", "IP Address");
                // ---- P1 新增 ----
        en.put("general", "General"); en.put("save_dir_prefix", "Save to: ");
        en.put("recv_completed", "Received"); en.put("send_completed", "Sent");
        en.put("interrupted", "Interrupted"); en.put("unknown_device", "Unknown Device");
        en.put("receive_request", "Incoming File Request"); en.put("reject", "Reject"); en.put("accept", "Accept");
        en.put("manage_list", "List Manager"); en.put("list_empty", "List is empty");
        en.put("remove_device_fmt", "Tap to remove (%d)"); en.put("removed", "Removed");
        en.put("added_to_list", "Added to list"); en.put("removed_from_list", "Removed from list");
        en.put("add_files", "Add Files"); en.put("manual_device", "Manual Device");
        en.put("share_log_missing", "Log file not found"); en.put("share_failed", "Share failed");
        en.put("clipboard_empty", "Clipboard is empty");
        en.put("filter_ext_hint", "Block extensions (comma separated, empty to disable)");
        en.put("filter_updated", "Filter updated");
        en.put("select_title", "Select"); en.put("delete_all", "Delete All");
        en.put("unknown_file", "Unknown");
        en.put("service_running", "WatchSend Running");
        en.put("service_ready", "LAN file transfer ready, tap to return");
        en.put("wants_to_send", "Wants to send you files");
        en.put("select_app", "Select App (APK)");
        en.put("send_folder", ">> [Send this folder] <<");
        en.put("folder_prefix", "[Folder] "); en.put("empty_folder", "Empty folder");
        en.put("cn_status_packing", "Packing files...");
        en.put("cn_status_packaged", "Packed, establishing channel...");
        en.put("cn_status_sending_fmt", "Sending... %s KB sent");
        en.put("cn_status_send_done", "Sent! Waiting for peer.");
        en.put("cn_status_send_failed_fmt", "Send failed: %s");
        en.put("cn_status_connecting", "Connecting...");
        en.put("cn_status_receiving_fmt", "Receiving... %s KB");
        en.put("cn_status_recv_unzip", "Received, extracting...");
        en.put("cn_status_recv_done", "Received! Extracted to Download");
        en.put("cn_status_recv_failed_fmt", "Receive failed: %s");
        en.put("cn_status_upnp_req", "Requesting UPnP port mapping...");
        en.put("cn_status_direct_read", "Reading files for direct send...");
        en.put("cn_status_prepare_failed", "Prepare failed");
        en.put("cn_status_direct_send", "Sending via public direct...");
        en.put("cn_status_direct_pct_fmt", "Direct sending... %d%% (%s/%s KB)");
        en.put("cn_status_direct_done", "Direct send complete!");
        en.put("cn_status_direct_failed_fmt", "Direct send failed: %s");
        en.put("cn_status_self", "Cannot direct-connect to self, use another device.");
        en.put("cn_pin_prefix_fmt", "PIN: %s");
        en.put("cn_pin_invalid", "Enter 6-digit PIN");
        en.put("cn_direct_invalid", "Enter peer public IP and port");
        en.put("cn_selected_fmt", "%d files selected, total %s");
        en.put("cn_read_failed", "Read files failed");
        en.put("cn_gen_pin_send", "Generate PIN and Send");
        en.put("cn_direct_send", "Direct Send Selected");
        en.put("cn_upnp_ok_fmt", "Punched! Your public addr: %s\nLet peer fill this in.");
        en.put("cn_upnp_off", "Failed: router may have UPnP disabled.");
        en.put("cn_upnp_notfound", "Failed: no UPnP router found.");
        en.put("cn_upnp_api_err", "Failed: router UPnP API error.");
        en.put("cn_upnp_rejected_fmt", "Failed: router rejected mapping (%d).");
        en.put("cn_upnp_exception_fmt", "Error: %s");
        en.put("select_mode", "Select Transfer Mode"); en.put("nat_public_untested", "NAT Public Addr: Untested");
        en.put("ipv6_format_direct", "Local IPv6: [%s]:53317 (Direct connect)");
        en.put("stun_probe_btn", "STUN Probe");
        en.put("advanced_tip", "Pro Tip: Combine with FRP/Ngrok or ZeroTier, and fill the generated public address into Direct Connect.");

        en.put("ui_size", "UI Size"); en.put("ui_size_small", "Small"); en.put("ui_size_medium", "Medium"); en.put("ui_size_large", "Large");
        en.put("update_success", "Updated"); en.put("export_ok", "Exported"); en.put("import_ok", "Imported");
        en.put("view_whitelist", "View Whitelist"); en.put("view_blacklist", "View Blacklist"); en.put("clear_all", "Clear all");
        en.put("list_empty", "List is empty");

        en.put("recv_request", "Receive Request"); en.put("from_device", "From Device"); en.put("wants_to_send_you", "Wants to send you files");
        en.put("action", "Action"); en.put("current_file", "Current File"); en.put("preparing", "Preparing...");
        en.put("transferring", "Transferring..."); en.put("calculating", "Calculating..."); en.put("saved_to_local", "Saved locally");
        en.put("transfer_success", "Success"); en.put("local_ipv6", "Local IPv6"); en.put("getting", "Getting...");
        en.put("not_probed", "Not probed"); en.put("probing", "Probing..."); en.put("nat_addr", "NAT Addr");
        en.put("input_direct_ip", "Peer IP:Port"); en.put("selected_prefix", "Selected "); en.put("files_suffix", " files\n");
        en.put("select_file_gen_pin", "Select File & Gen PIN"); en.put("pin_prefix", "PIN: "); en.put("toast_input_ip", "Please enter peer IP and port");
        en.put("toast_input_pin", "Please enter 6-digit PIN"); en.put("ipv6_not_found", "Public IPv6 not found"); en.put("packing", "Packing files...");
        en.put("packed_connecting", "Packed, connecting..."); en.put("sending_prefix", "Sending... "); en.put("send_done", "Sent!");
        en.put("failed_prefix", "Failed: "); en.put("direct_self", "Cannot connect to self."); en.put("preparing_direct", "Preparing direct...");
        en.put("read_failed", "Read failed"); en.put("prepare_failed", "Prepare failed"); en.put("direct_sending", "Direct sending...");
        en.put("sending_percent", "Sending "); en.put("direct_send_done", "Direct send complete!"); en.put("direct_failed", "Direct failed: ");
        en.put("connecting", "Connecting..."); en.put("receiving_prefix", "Receiving... "); en.put("recv_unzipping", "Received, extracting...");
        en.put("recv_done", "Received! Saved to Downloads."); en.put("recv_failed", "Receive failed: ");


        en.put("round_screen_opt", "Round Screen Opt"); en.put("round_screen_opt_desc", "Prevent edge cutoff");
        
        en.put("dark_mode_desc", "Black/White theme"); en.put("transfer_settings", "Transfer");
        en.put("auto_save_desc", "Auto accept files"); en.put("auto_whitelist_desc", "Only whitelisted devices");
        en.put("save_album_desc", "Save pics/vids to gallery"); en.put("save_history_desc", "Record transfer logs");
        en.put("use_pin_desc", "Enhance receive security"); en.put("https_enable_desc", "Might affect old devices");
        en.put("web_enable_desc", "Browser transfer"); en.put("auto_start_desc", "Run in background");
        en.put("receive_notif_desc", "Requires system permission"); en.put("port_settings", "Port Settings");
        en.put("timeout_settings", "Search Timeout"); en.put("device_security", "Device & Security");
        en.put("manage_acl_desc", "Manage trusted devices"); en.put("ui_scale_dialog_title", "Scale UI");
        en.put("about_title", "About"); en.put("pin_title_dialog", "Modify PIN");
        en.put("port_dialog_title", "Port"); en.put("timeout_dialog_title", "Timeout(ms)");
        en.put("filter_dialog_title", "Block Exts"); en.put("device_name_title", "Device Name");
        en.put("lang_title", "Language Settings"); en.put("acl_dialog_title", "Whitelist/Blacklist");
        en.put("whitelist_title", "Whitelist"); en.put("blacklist_title", "Blacklist");
        en.put("about_desc_watchsend", "Author: styisme\nAI Assisted\nMIT License\n\nCompatible with LocalSend v2.2");
    

        en.put("start_service", "Start"); en.put("stop_service", "Stop"); en.put("devices_nearby", "Nearby Devices");
        en.put("no_device_scan", "No devices, tap to scan"); en.put("send_file", "Send File"); en.put("select_title_desc", "Select Content");
        en.put("device", "Device"); en.put("file", "File"); en.put("media", "Media"); en.put("app", "App");
        en.put("folder", "Folder"); en.put("text", "Text"); en.put("clipboard", "Clipboard"); en.put("record", "Receive History");
        en.put("return_to_devices", "↩ Back to Devices"); en.put("no_record", "No records"); en.put("file_not_found", "File not found");
        en.put("cannot_open", "Cannot open"); en.put("no_app", "No apps"); en.put("empty_folder", "Empty folder");
        en.put("add_files", "Append Files"); en.put("select_folder_send", ">> [Send this folder] <<"); en.put("unknown_file", "Unknown file");
        en.put("files_count_prefix", "Files: "); en.put("size_label", "Size: "); en.put("clear_all_files", "Delete All");
        en.put("back_prev", "Go Back");  en.put("ip_prefix", "IP ");
    

        en.put("web_qr", "Web URL"); en.put("web_qr_desc", "Type this URL in your PC browser"); en.put("open_file", "Open File"); en.put("install_apk", "Install"); en.put("unzip", "Unzip to current dir"); en.put("unzipping", "Unzipping..."); en.put("unzip_ok", "Unzip success"); en.put("unzip_fail", "Unzip failed"); en.put("geek_mode", "Geek Mode"); en.put("silent_install", "Silent Install"); en.put("silent_install_desc", "Requires Root/Shizuku"); en.put("share_file", "Share File"); en.put("delete_record", "Delete Record"); en.put("delete_confirm", "Delete this record?"); en.put("copied_hint", "Copied to clipboard");
en.put("settings_title", "Settings"); en.put("clear_all_files_btn", "Clear All Files"); en.put("add_whitelist", "Add Whitelist");
        en.put("remove_whitelist", "Remove Whitelist"); en.put("add_blacklist", "Add Blacklist"); en.put("remove_blacklist", "Remove Blacklist");
    

        en.put("edit_btn", "Edit"); en.put("add_btn", "+ Add");         en.put("files_count_fmt", "%d Files"); en.put("total_size_fmt", "Total %s"); en.put("swipe_back_toast", "Swipe to go back");
        en.put("selected_files_fmt", "Selected %d files (%s)");
    

        en.put("low_perf_mode", "Low Performance"); en.put("low_perf_desc", "Reduce UI animations");
    

        en.put("nearby_devices", "Nearby Devices"); en.put("scan", "Scan"); en.put("edit", "Edit"); en.put("add", "Add");
        en.put("empty_scanning", "Scanning..."); en.put("add_ip", "Add IP"); en.put("no_device_scan", "No devices, tap to scan");
    
en.put("lang_switched", "Language changed");
en.put("screen_shape", "Screen Shape"); en.put("shape_auto", "Round Opt (Auto)"); en.put("shape_round", "Force Round"); en.put("shape_square", "Force Square"); en.put("chin_padding", "Chin Padding"); en.put("chin_padding_desc", "For round watches with a chin (e.g. Moto 360)");
en.put("save_dir_label", "Save to: ");
        en.put("saved_to_dir_toast", "Saved to Album/Downloads");
        en.put("size_label", "Size: ");
        en.put("quick_save", "Quick Save"); en.put("quick_save_off", "Ask every time"); en.put("quick_save_on", "Auto accept all"); en.put("quick_save_paired", "Auto accept favorites");
        en.put("favorites", "Favorite devices"); en.put("favorites_empty", "No favorites yet, long-press a device to add");
        en.put("add_favorite", "Add to favorites"); en.put("remove_favorite", "Remove from favorites"); en.put("favorite_added", "Added to favorites"); en.put("favorite_removed", "Removed from favorites");
        en.put("download_share", "Share for download"); en.put("download_share_desc", "Let LAN devices pull files from your OldSend folders via LocalSend");
        en.put("day_yesterday", "Yesterday"); en.put("month_suffix", "/"); en.put("day_suffix", ""); en.put("year_suffix", "/"); en.put("selected_files", "Selected Files"); en.put("send_n_files", "Send %1 file(s)"); en.put("copy_fingerprint", "Copy address"); en.put("direct_send", "Direct Send"); en.put("gen_pin_send", "Generate PIN & Send"); en.put("log", "Log");
        en.put("fingerprint_phrase", "Verify Phrase"); en.put("remaining", "ETA"); en.put("device_details", "Device Details"); en.put("protocol_label", "Protocol"); en.put("fingerprint_label", "Fingerprint");
        en.put("remark_label", "Nickname"); en.put("not_set", "Not set");
        en.put("resend", "Resend"); en.put("choose_device_to_send", "Tap a device to send");
        en.put("idle_stop_server", "Pause service when idle"); en.put("idle_stop_server_desc", "Stop listening 3 min after screen off to save power; resumes when screen on. May miss incoming pushes");
        en.put("auto_wifi", "Auto start by Wi-Fi"); en.put("auto_wifi_desc", "Start listening when connected to a remembered network, pause when you leave; saves battery and manual toggling");
        en.put("auto_wifi_list", "Remembered Wi-Fi"); en.put("battery_stop", "Pause on low battery"); en.put("battery_stop_desc", "Pause listening when battery drops to 15% while unplugged; resumes on charge or screen-on");
        en.put("compress_image", "Compress images before sending"); en.put("compress_image_desc", "Images only: downscale to 720px long edge and re-encode as JPEG for faster transfer, still clear on a watch");
        en.put("send_all_devices", "Send to all online devices");
        en.put("swipe_back", "Enable In-App Back"); en.put("swipe_back_desc", "Turn on to block the system back and use the in-app swipe gesture; turn off to restore system back and stop capturing swipes");
        en.put("slow_mode", "Slow Mode");
        en.put("slow_mode_desc", "Cap transfer at 1.5 MB/s to reduce heat and power draw");
        en.put("quiet_hours", "Quiet Hours");
        en.put("quiet_hours_desc", "Pause receiving during the set hours, resume automatically");
        en.put("quiet_start", "Quiet from");
        en.put("quiet_end", "Quiet until");
        en.put("service_guard", "Service Guard");
        en.put("service_guard_desc", "Restarts the service if the system kills it (checks every ~15 min)");
        en.put("low_space_refused", "Not enough storage, transfer refused");
        en.put("resend_queue", "Pending resend");
        en.put("resend_queue_fmt", "%d file(s) failed last time. Resend now?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        en.put("pause", "Pause");
        en.put("resume", "Resume");
        en.put("recv_location", "Receive location");
        en.put("recv_loc_auto", "Automatic");
        en.put("recv_loc_received", "Unified inbox");
        en.put("recv_loc_album", "Save to album");
        en.put("recv_by_date", "Split by date");
        en.put("recv_by_date_desc", "Put received files into date subfolders");
        en.put("received_files", "Received files");
        en.put("received_empty", "No received files yet");
        en.put("delete", "Delete");
        en.put("delete_confirm", "Delete this file?");
        en.put("clear_all_confirm", "Clear all received files? This cannot be undone");
        en.put("battery_opt", "Battery optimization whitelist");
        en.put("battery_opt_on", "Already whitelisted");
        en.put("battery_opt_off", "Tap to open system settings");
        // 1.13.0 配对二维码
        en.put("pair_qr", "Pairing QR");
        en.put("pair_qr_desc", "Scan to pair: address, port and PIN in one code");
dict.put("en", en);

        // ============ 日语 (ja) ============
        Map<String, String> ja = new HashMap<>(en);
        ja.put("running", "実行中"); ja.put("stopped", "停止"); ja.put("start", "開始"); ja.put("stop", "停止");
        ja.put("no_device", "デバイスなし、スキャンしてください"); ja.put("receive_history", "受信履歴"); ja.put("settings", "設定");
        ja.put("send", "送信"); ja.put("receive", "受信"); ja.put("file", "ファイル"); ja.put("media", "メディア");
        ja.put("folder", "フォルダ"); ja.put("app", "アプリ"); ja.put("text", "テキスト"); ja.put("clipboard", "クリップボード");
        ja.put("not_selected", "ファイル未選択"); ja.put("auto_save", "自動保存"); ja.put("save_album", "アルバムに保存");
        ja.put("save_history", "履歴に保存"); ja.put("use_pin", "PINを有効化"); ja.put("pin_off", "PIN: 無効");
        ja.put("pin_on", "現在のPIN: "); ja.put("network", "ネットワークと自動化"); ja.put("web_enable", "Web共有を有効化");
        ja.put("auto_start", "起動時に自動開始"); ja.put("receive_notif", "通知から受信"); ja.put("port", "ポート");
        ja.put("timeout", "検索タイムアウト"); ja.put("other", "その他"); ja.put("anim", "UIアニメーション");
        ja.put("set_name", "デバイス名"); ja.put("backup", "バックアップ / 復元"); ja.put("about", "WatchSendについて");
        ja.put("language", "言語"); ja.put("follow_system", "システムに従う"); ja.put("cancel", "キャンセル");
        ja.put("confirm", "OK"); ja.put("close", "閉じる"); ja.put("clear", "クリア"); ja.put("input_ip", "手動IP入力");
        ja.put("input_text", "テキスト送信"); ja.put("select_lang", "言語を選択"); ja.put("restart_tip", "言語を変更しました");
        ja.put("add_ip", "IP追加"); ja.put("cross_net", "クロスネット"); ja.put("auto_whitelist", "お気に入りからの自動保存");
        ja.put("filter_ext_title", "危険な拡張子をブロック"); ja.put("manage_acl", "ホワイト/ブラックリスト管理");
        ja.put("cross_net_title", "クロスネット転送"); ja.put("cross_net_desc", "同じWi-Fiに接続する必要はありません。ギークチャネル直接接続。");
        ja.put("upnp_punch", "自動UPnP"); ja.put("direct_mode", "直接P2Pモード");
        ja.put("send_file_title", "ファイルを送信"); ja.put("recv_file_title", "ファイルを受信");
        ja.put("gen_pin_btn", "ファイルを選択して6桁のPINを生成"); ja.put("input_pin_hint", "6桁のPINを入力");
        ja.put("connect_recv_btn", "接続して受信");
        ja.put("ipv6_local", "ローカル IPv6: [%s]:53317 (直接接続可能)"); ja.put("ipv6_none", "ローカル IPv6: 見つかりません。LAN またはトンネルのみ");
        ja.put("stun_wait", "STUN プローブ中..."); ja.put("stun_fail", "STUN 失敗 (対称型 NAT)");
        ja.put("stun_ok", "NAT パブリックアドレス: "); ja.put("stun_probe", "STUN プローブ");
        ja.put("stun_tip", "NAT アドレス: 右側のプローブをクリック"); ja.put("advanced_tip", "プロのヒント: FRP/Ngrok または ZeroTier と組み合わせ、生成されたパブリックアドレスを直接接続に入力してください。");
        ja.put("file_count", "ファイル: %d"); ja.put("size_label", "サイズ: %s"); ja.put("unknown_size", "不明なサイズ");
        ja.put("manage", "管理"); ja.put("clear_all", "すべてのリストをクリア");
        ja.put("view_whitelist", "ホワイトリストを表示/削除"); ja.put("view_blacklist", "ブラックリストを表示/削除");
        ja.put("all_deleted", "すべてクリア"); ja.put("export_log", "ログをエクスポート");
        ja.put("input_address", "アドレスを入力"); ja.put("label", "ラベル"); ja.put("ip_address", "IPアドレス");
                // ---- P1 高频词条 ----
        ja.put("general", "一般"); ja.put("accept", "受け入れる"); ja.put("reject", "拒否");
        ja.put("recv_completed", "受信完了"); ja.put("send_completed", "送信完了"); ja.put("interrupted", "中断");
        ja.put("unknown_device", "不明なデバイス"); ja.put("unknown_file", "不明なファイル");
        ja.put("save_dir_prefix", "保存先: "); ja.put("wants_to_send", "ファイルを送信したい");
        ja.put("receive_request", "ファイル受信リクエスト"); ja.put("service_running", "WatchSend 実行中");
        ja.put("cn_gen_pin_send", "パスワード生成して送信"); ja.put("cn_direct_send", "直接送信 (選択済み)");
        ja.put("cn_status_packing", "パッキング中..."); ja.put("cn_status_connecting", "接続中...");
        ja.put("cn_status_send_done", "送信完了！相手の受信を待っています。");
        ja.put("cn_status_recv_done", "受信完了！Downloadに解凍しました");
        ja.put("cn_pin_invalid", "6桁の数字パスワードを入力してください");
        ja.put("cn_direct_invalid", "相手の公衆IPとポートを入力してください");
        ja.put("manage_list", "リスト管理"); ja.put("add_files", "ファイル追加");
        ja.put("delete_all", "すべて削除"); ja.put("select_title", "選択");
        ja.put("select_app", "アプリ選択 (APK)");
        ja.put("dark_mode", "ダークモード"); ja.put("dynamic_color", "ダイナミックカラー"); ja.put("dynamic_color_desc", "システムの壁紙の色に従う"); ja.put("modify_pin", "PINを変更");
        ja.put("https_enable", "HTTPSを有効化"); ja.put("auto_save", "自動保存");
        ja.put("save_album", "アルバムに保存"); ja.put("save_history", "履歴に保存");
        ja.put("use_pin", "PINを有効化"); ja.put("web_enable", "Web共有を有効化");
        ja.put("auto_start", "起動時に自動開始"); ja.put("receive_notif", "通知から受信");
        ja.put("port", "ポート"); ja.put("timeout", "検索タイムアウト");
        ja.put("language", "言語"); ja.put("anim", "UIアニメーション");
        ja.put("set_name", "デバイス名"); ja.put("backup", "バックアップ / 復元");
        ja.put("about", "WatchSendについて"); ja.put("manage_acl", "ホワイト/ブラックリスト管理");

        ja.put("recv_request", "受信リクエスト"); ja.put("from_device", "送信元デバイス"); ja.put("wants_to_send_you", "ファイルを送信したい");
        ja.put("action", "操作"); ja.put("current_file", "現在のファイル"); ja.put("preparing", "準備中...");
        ja.put("transferring", "転送中..."); ja.put("calculating", "計算中..."); ja.put("saved_to_local", "ローカルに保存されました");
        ja.put("transfer_success", "転送成功"); ja.put("local_ipv6", "ローカル IPv6"); ja.put("getting", "取得中...");
        ja.put("not_probed", "未プローブ"); ja.put("probing", "プローブ中..."); ja.put("nat_addr", "NAT パブリックアドレス");
        ja.put("input_direct_ip", "相手のIP:ポート"); ja.put("selected_prefix", "選択済み "); ja.put("files_suffix", "個のファイル\n");
        ja.put("select_file_gen_pin", "ファイルを選択してPINを生成"); ja.put("pin_prefix", "PIN: "); ja.put("toast_input_ip", "相手のIPとポートを入力してください");
        ja.put("toast_input_pin", "6桁の数字PINを入力してください"); ja.put("ipv6_not_found", "パブリックIPv6が見つかりません"); ja.put("packing", "パッキング中...");
        ja.put("packed_connecting", "パッキング完了、接続中..."); ja.put("sending_prefix", "送信中... "); ja.put("send_done", "送信完了！");
        ja.put("failed_prefix", "失敗: "); ja.put("direct_self", "直接接続失敗: 自分自身には接続できません。"); ja.put("preparing_direct", "直接接続の準備中...");
        ja.put("read_failed", "読み取り失敗"); ja.put("prepare_failed", "準備失敗"); ja.put("direct_sending", "直接送信中...");
        ja.put("sending_percent", "送信中 "); ja.put("direct_send_done", "直接送信完了！"); ja.put("direct_failed", "直接送信失敗: ");
        ja.put("connecting", "接続中..."); ja.put("receiving_prefix", "受信中... "); ja.put("recv_unzipping", "受信完了、解凍中...");
        ja.put("recv_done", "受信完了！ダウンロードに保存しました。"); ja.put("recv_failed", "受信失敗: ");
    

        ja.put("round_screen_opt", "丸型画面最適化"); ja.put("round_screen_opt_desc", "端の見切れを防ぐ");
        
        ja.put("dark_mode_desc", "白黒テーマ切替"); ja.put("transfer_settings", "転送");
        ja.put("auto_save_desc", "自動的に受け入れる"); ja.put("auto_whitelist_desc", "ホワイトリストのみ");
        ja.put("save_album_desc", "ギャラリーに保存"); ja.put("save_history_desc", "履歴を記録する");
        ja.put("use_pin_desc", "セキュリティを強化"); ja.put("https_enable_desc", "古い端末に影響する可能性");
        ja.put("web_enable_desc", "ブラウザ転送"); ja.put("auto_start_desc", "バックグラウンド実行");
        ja.put("receive_notif_desc", "システム権限が必要"); ja.put("port_settings", "ポート設定");
        ja.put("timeout_settings", "検索タイムアウト"); ja.put("device_security", "デバイスとセキュリティ");
        ja.put("manage_acl_desc", "信頼済みデバイスの管理"); ja.put("ui_scale_dialog_title", "UIスケール");
        ja.put("about_title", "情報"); ja.put("pin_title_dialog", "PIN変更");
        ja.put("port_dialog_title", "ポート"); ja.put("timeout_dialog_title", "タイムアウト(ms)");
        ja.put("filter_dialog_title", "拡張子ブロック"); ja.put("device_name_title", "デバイス名");
        ja.put("lang_title", "言語設定"); ja.put("acl_dialog_title", "ホワイト/ブラックリスト");
        ja.put("whitelist_title", "ホワイトリスト"); ja.put("blacklist_title", "ブラックリスト");
        ja.put("about_desc_watchsend", "作者: styisme\nAI アシスト\nMIT License\n\nLocalSend v2.2 互換");
    

        ja.put("start_service", "開始"); ja.put("stop_service", "停止"); ja.put("devices_nearby", "近くのデバイス");
        ja.put("no_device_scan", "デバイスなし、スキャンしてください"); ja.put("send_file", "ファイル送信"); ja.put("select_title_desc", "コンテンツを選択");
        ja.put("device", "デバイス"); ja.put("file", "ファイル"); ja.put("media", "メディア"); ja.put("app", "アプリ");
        ja.put("folder", "フォルダ"); ja.put("text", "テキスト"); ja.put("clipboard", "クリップボード"); ja.put("record", "受信履歴");
        ja.put("return_to_devices", "↩ デバイスに戻る"); ja.put("no_record", "履歴なし"); ja.put("file_not_found", "ファイルが見つかりません");
        ja.put("cannot_open", "開けません"); ja.put("no_app", "アプリなし"); ja.put("empty_folder", "空のフォルダ");
        ja.put("add_files", "ファイルを追加"); ja.put("select_folder_send", ">> [このフォルダを送信] <<"); ja.put("unknown_file", "不明なファイル");
        ja.put("files_count_prefix", "ファイル: "); ja.put("size_label", "サイズ: "); ja.put("clear_all_files", "すべて削除");
        ja.put("back_prev", "戻る"); ja.put("save_to_dir", "保存先: "); ja.put("ip_prefix", "IP ");
    

        ja.put("web_qr", "Web URL"); ja.put("web_qr_desc", "Open in PC browser"); ja.put("open_file", "Open"); ja.put("install_apk", "Install"); ja.put("unzip", "Unzip"); ja.put("unzipping", "Unzipping..."); ja.put("unzip_ok", "Success"); ja.put("unzip_fail", "Failed"); ja.put("geek_mode", "Geek Mode"); ja.put("silent_install", "Silent Install"); ja.put("silent_install_desc", "Requires Root/Shizuku"); ja.put("share_file", "Share"); ja.put("delete_record", "Delete"); ja.put("delete_confirm", "Confirm delete?"); ja.put("copied_hint", "Copied");
ja.put("settings_title", "設定"); ja.put("clear_all_files_btn", "すべてのファイルを消去"); ja.put("add_whitelist", "ホワイトリストに追加");
        ja.put("remove_whitelist", "ホワイトリストから削除"); ja.put("add_blacklist", "ブラックリストに追加"); ja.put("remove_blacklist", "ブラックリストから削除");
    

        ja.put("edit_btn", "編集"); ja.put("add_btn", "+ 追加");         ja.put("files_count_fmt", "%d 個のファイル"); ja.put("total_size_fmt", "合計 %s"); ja.put("swipe_back_toast", "スワイプして戻る");
        ja.put("selected_files_fmt", "%d 個のファイルを選択 (%s)");
    

        ja.put("low_perf_mode", "低パフォーマンス"); ja.put("low_perf_desc", "UIアニメーションを減らす");
    

        ja.put("nearby_devices", "近くのデバイス"); ja.put("scan", "スキャン"); ja.put("edit", "編集"); ja.put("add", "追加");
        ja.put("empty_scanning", "スキャン中..."); ja.put("add_ip", "IP追加"); ja.put("no_device_scan", "デバイスなし、スキャンしてください");
    
ja.put("lang_switched", "言語を変更しました");
ja.put("screen_shape", "画面の形状"); ja.put("shape_auto", "自動検出"); ja.put("shape_round", "丸型を強制"); ja.put("shape_square", "角型を強制");
ja.put("ui_size", "UIサイズ"); ja.put("ui_size_small", "小"); ja.put("ui_size_medium", "標準"); ja.put("ui_size_large", "大");
        ja.put("dynamic_color", "ダイナミックカラー");
        ja.put("dynamic_color_desc", "システムの壁紙の色に従う");
        ja.put("web_qr", "ウェブアドレス");
        ja.put("web_qr_desc", "PCのブラウザでこのアドレスを入力してください");
        ja.put("open_file", "ファイルを開く");
        ja.put("install_apk", "インストール");
        ja.put("unzip", "解凍");
        ja.put("unzipping", "解凍中...");
        ja.put("unzip_ok", "解凍完了");
        ja.put("unzip_fail", "解凍失敗");
        ja.put("share_file", "ファイルを共有");
        ja.put("delete_record", "記録を削除");
        ja.put("delete_confirm", "この記録を削除しますか？");
        ja.put("copied_hint", "クリップボードにコピーしました");
        ja.put("geek_mode", "ギークモード");
        ja.put("silent_install", "サイレントインストール");
        ja.put("silent_install_desc", "RootまたはShizukuが必要");
ja.put("chin_padding", "底部の余白"); ja.put("chin_padding_desc", "Moto 360など、画面下部に黒い縁がある丸型時計用");
                ja.put("theme_mode", "テーマモード"); ja.put("theme_auto", "システムに従う"); ja.put("theme_light", "ライトモード"); ja.put("theme_dark", "ダークモード");
        ja.put("save_dir_label", "保存先: "); ja.put("saved_to_dir_toast", "アルバム/ダウンロードに保存しました");
        ja.put("backup_title", "バックアップと復元"); ja.put("backup_export", "クリップボードにエクスポート"); ja.put("backup_import", "クリップボードからインポート");
        ja.put("enter_pin", "受信者のPINを入力"); ja.put("pin_incorrect", "PINが間違っています"); ja.put("modify_pin", "PINを変更");
        ja.put("about_desc", "WatchSend は常識を超えたファイル転送ツールです。\n1. LocalSend LAN プロトコル完全対応（Android 2.3+）。\n2. 独自 6 桁パスワードでネットワーク越し転送。\n3. 公衆 P2P 直結に対応。\nサーバー不要、クロスプラットフォーム。\n\nAI 支援生成、オープンソース: MIT License。");
        ja.put("add_favorite", "お気に入りに追加");
        ja.put("added_to_list", "リストに追加しました");
        ja.put("author", "作者");
        ja.put("clipboard_empty", "クリップボードは空です");
        ja.put("completed", "完了");
        ja.put("contributors", "貢献者");
        ja.put("copy_fingerprint", "アドレスをコピー");
        ja.put("day_suffix", "日");
        ja.put("day_yesterday", "昨日");
        ja.put("device_desktop", "PC");
        ja.put("device_details", "デバイス詳細");
        ja.put("device_headless", "サービス");
        ja.put("device_mobile", "スマホ");
        ja.put("device_server", "サーバー");
        ja.put("device_web", "Web");
        ja.put("direct_send", "直結送信");
        ja.put("download_share", "ダウンロード共有");
        ja.put("download_share_desc", "LAN 内の端末が LocalSend 経由で OldSend のフォルダを取得できます");
        ja.put("export_ok", "エクスポートしました");
        ja.put("favorite_added", "お気に入りに追加しました");
        ja.put("favorite_removed", "お気に入りから削除しました");
        ja.put("favorites", "お気に入り端末");
        ja.put("favorites_empty", "お気に入りはまだありません。端末を長押しで追加");
        ja.put("fingerprint_label", "指紋");
        ja.put("fingerprint_phrase", "照合フレーズ");
        ja.put("folder_prefix", "[フォルダ] ");
        ja.put("gen_pin_send", "PIN を生成して送信");
        ja.put("import_ok", "インポートしました");
        ja.put("ip_format_error", "IP アドレスの形式が不正です");
        ja.put("list_empty", "リストは空です");
        ja.put("log", "ログ");
        ja.put("log_empty", "ログはまだありません");
        ja.put("manual_device", "手動デバイス");
        ja.put("month_suffix", "月");
        ja.put("not_set", "未設定");
        ja.put("protocol_label", "プロトコル");
        ja.put("quick_save", "クイック保存");
        ja.put("quick_save_off", "毎回確認");
        ja.put("quick_save_on", "すべて自動受信");
        ja.put("quick_save_paired", "お気に入りのみ自動受信");
        ja.put("receiving_title", "ファイルを受信中");
        ja.put("remaining", "残り");
        ja.put("remark_label", "ニックネーム");
        ja.put("remove_favorite", "お気に入りから削除");
        ja.put("removed", "削除しました");
        ja.put("save_fail", "保存に失敗しました");
        ja.put("selected_files", "送信するファイル");
        ja.put("send_failed", "送信に失敗しました");
        ja.put("send_n_files", "%1 件のファイルを送信");
        ja.put("sending_title", "ファイルを送信中");
        ja.put("service_ready", "LAN 転送の準備ができました。タップで戻る");
        ja.put("speed", "速度");
        ja.put("total_progress", "進捗");
        ja.put("voice_input", "🎤 音声");
        ja.put("voice_unsupported", "音声入力は非対応です");
        ja.put("year_suffix", "年");
        ja.put("resend", "再送信"); ja.put("choose_device_to_send", "デバイスをタップして送信");
        ja.put("idle_stop_server", "消灯時にサービスを一時停止"); ja.put("idle_stop_server_desc", "消灯から3分後に待ち受けを停止して省電力。点灯で自動再開。相手からの送信を取り逃す場合があります");
        ja.put("swipe_back", "アプリ内戻るを有効化"); ja.put("swipe_back_desc", "オンでシステム戻るを無効にし画面内スワイプで戻る。オフでシステム戻るを復元しスワイプを奪わない");
        ja.put("auto_wifi", "Wi-Fi で自動起動");
        ja.put("auto_wifi_desc", "登録したネットワークに接続すると待ち受けを開始し、離れると一時停止します");
        ja.put("auto_wifi_list", "登録済みの Wi-Fi");
        ja.put("battery_stop", "低電力時に一時停止");
        ja.put("battery_stop_desc", "充電していない状態で 15% 以下になると停止します");
        ja.put("compress_image", "送信前に画像を圧縮");
        ja.put("compress_image_desc", "長辺 720px を超える画像を縮小します");
        ja.put("send_all_devices", "すべてのデバイスに送信");
        ja.put("slow_mode", "低速モード");
        ja.put("slow_mode_desc", "1.5 MB/s に制限し、発熱と消費電力を抑えます");
        ja.put("quiet_hours", "夜間サイレント");
        ja.put("quiet_hours_desc", "設定時間は受信を停止し、時間が来たら自動で再開します");
        ja.put("quiet_start", "開始時刻");
        ja.put("quiet_end", "終了時刻");
        ja.put("service_guard", "サービス自動復旧");
        ja.put("service_guard_desc", "システムに終了されても自動で再起動します（約15分ごとに確認）");
        ja.put("low_space_refused", "空き容量が足りないため受信を拒否しました");
        ja.put("resend_queue", "再送待ち");
        ja.put("resend_queue_fmt", "前回送れなかったファイルが %d 件あります。今すぐ再送しますか？");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        ja.put("pause", "一時停止");
        ja.put("resume", "再開");
        ja.put("recv_location", "保存先");
        ja.put("recv_loc_auto", "自動分類");
        ja.put("recv_loc_received", "受信トレイに統一");
        ja.put("recv_loc_album", "アルバムに保存");
        ja.put("recv_by_date", "日付別フォルダー");
        ja.put("recv_by_date_desc", "受信ファイルを日付ごとのサブフォルダーに保存");
        ja.put("received_files", "受信したファイル");
        ja.put("received_empty", "まだ受信していません");
        ja.put("delete", "削除");
        ja.put("delete_confirm", "このファイルを削除しますか？");
        ja.put("clear_all_confirm", "すべての受信ファイルを消去しますか？元に戻せません");
        ja.put("battery_opt", "バッテリー最適化の除外");
        ja.put("battery_opt_on", "除外済み");
        ja.put("battery_opt_off", "システム設定で追加");
        // 1.13.0 配对二维码
        ja.put("pair_qr", "ペアリングQR");
        ja.put("pair_qr_desc", "アドレス・ポート・PINを1つのコードに");
dict.put("ja", ja);

        // ============ 韩语 (ko) ============
        Map<String, String> ko = new HashMap<>(en);
        ko.put("running", "실행 중"); ko.put("stopped", "중지됨"); ko.put("start", "시작"); ko.put("stop", "중지");
        ko.put("no_device", "기기가 없습니다. 스캔하세요"); ko.put("receive_history", "수신 기록"); ko.put("settings", "설정");
        ko.put("send", "보내기"); ko.put("receive", "받기"); ko.put("file", "파일"); ko.put("media", "미디어");
        ko.put("folder", "폴더"); ko.put("app", "앱"); ko.put("text", "텍스트"); ko.put("clipboard", "클립보드");
        ko.put("not_selected", "파일 선택 안 됨"); ko.put("auto_save", "자동 저장"); ko.put("save_album", "앨범에 저장");
        ko.put("save_history", "기록에 저장"); ko.put("use_pin", "PIN 활성화"); ko.put("pin_off", "PIN: 비활성화");
        ko.put("pin_on", "현재 PIN: "); ko.put("network", "네트워크 및 자동화"); ko.put("web_enable", "웹 공유 활성화");
        ko.put("auto_start", "부팅 시 자동 시작"); ko.put("receive_notif", "알림으로 받기"); ko.put("port", "포트");
        ko.put("timeout", "검색 시간 초과"); ko.put("other", "기타"); ko.put("anim", "UI 애니메이션");
        ko.put("set_name", "기기 이름"); ko.put("backup", "백업 / 복원"); ko.put("about", "WatchSend 정보");
        ko.put("language", "언어"); ko.put("follow_system", "시스템 설정 따름"); ko.put("cancel", "취소");
        ko.put("confirm", "확인"); ko.put("close", "닫기"); ko.put("clear", "지우기"); ko.put("input_ip", "수동 IP 입력");
        ko.put("input_text", "텍스트 보내기"); ko.put("select_lang", "언어 선택"); ko.put("restart_tip", "언어가 변경되었습니다");
        ko.put("add_ip", "IP 추가"); ko.put("cross_net", "크로스넷"); ko.put("auto_whitelist", "즐겨찾기에서 자동 저장");
        ko.put("filter_ext_title", "위험한 확장자 차단"); ko.put("manage_acl", "화이트/블랙리스트 관리");
        ko.put("cross_net_title", "크로스넷 전송"); ko.put("cross_net_desc", "동일한 Wi-Fi에 연결할 필요 없습니다. 긱 채널 직접 연결.");
        ko.put("upnp_punch", "자동 UPnP"); ko.put("direct_mode", "직접 P2P 모드");
        ko.put("send_file_title", "파일 보내기"); ko.put("recv_file_title", "파일 받기");
        ko.put("gen_pin_btn", "파일 선택 및 6자리 PIN 생성"); ko.put("input_pin_hint", "6자리 PIN 입력");
        ko.put("connect_recv_btn", "연결 및 받기");
        ko.put("ipv6_local", "로컬 IPv6: [%s]:53317 (직접 연결 가능)"); ko.put("ipv6_none", "로컬 IPv6: 찾을 수 없음. LAN 또는 터널만 가능");
        ko.put("stun_wait", "STUN 프로빙 중..."); ko.put("stun_fail", "STUN 실패 (대칭형 NAT)");
        ko.put("stun_ok", "NAT 공인 주소: "); ko.put("stun_probe", "STUN 프로브");
        ko.put("stun_tip", "NAT 주소: 오른쪽 프로브 클릭"); ko.put("advanced_tip", "고급 팁: FRP/Ngrok 또는 ZeroTier와 결합하고 생성된 공인 주소를 직접 연결에 입력하세요.");
        ko.put("file_count", "파일: %d"); ko.put("size_label", "크기: %s"); ko.put("unknown_size", "알 수 없는 크기");
        ko.put("manage", "관리"); ko.put("clear_all", "모든 목록 지우기");
        ko.put("view_whitelist", "화이트리스트 보기/제거"); ko.put("view_blacklist", "블랙리스트 보기/제거");
        ko.put("all_deleted", "모두 지워짐"); ko.put("export_log", "로그 내보내기");
        ko.put("input_address", "주소 입력"); ko.put("label", "라벨"); ko.put("ip_address", "IP 주소");
                // ---- P1 高频词条 ----
        ko.put("general", "일반"); ko.put("accept", "수락"); ko.put("reject", "거절");
        ko.put("recv_completed", "수신 완료"); ko.put("send_completed", "전송 완료"); ko.put("interrupted", "중단됨");
        ko.put("unknown_device", "알 수 없는 기기"); ko.put("unknown_file", "알 수 없는 파일");
        ko.put("save_dir_prefix", "저장 위치: "); ko.put("wants_to_send", "파일을 보내려 합니다");
        ko.put("receive_request", "파일 수신 요청"); ko.put("service_running", "WatchSend 실행 중");
        ko.put("cn_gen_pin_send", "비밀번호 생성 후 전송"); ko.put("cn_direct_send", "선택 항목 직접 전송");
        ko.put("cn_status_packing", "파일 패킹 중..."); ko.put("cn_status_connecting", "연결 중...");
        ko.put("cn_status_send_done", "전송 완료! 상대방 수신 대기 중.");
        ko.put("cn_status_recv_done", "수신 완료! Download에 압축 해제됨");
        ko.put("cn_pin_invalid", "6자리 숫자 비밀번호를 입력하세요");
        ko.put("cn_direct_invalid", "상대방 공인 IP와 포트를 입력하세요");
        ko.put("manage_list", "목록 관리"); ko.put("add_files", "파일 추가");
        ko.put("delete_all", "전체 삭제"); ko.put("select_title", "선택");
        ko.put("select_app", "앱 선택 (APK)");
        ko.put("dark_mode", "다크 모드"); ko.put("dynamic_color", "다이내믹 컬러"); ko.put("dynamic_color_desc", "시스템 배경 화면 색상 따르기"); ko.put("modify_pin", "PIN 변경");
        ko.put("https_enable", "HTTPS 활성화"); ko.put("auto_save", "자동 저장");
        ko.put("save_album", "앨범에 저장"); ko.put("save_history", "기록에 저장");
        ko.put("use_pin", "PIN 활성화"); ko.put("web_enable", "웹 공유 활성화");
        ko.put("auto_start", "부팅 시 자동 시작"); ko.put("receive_notif", "알림으로 받기");
        ko.put("port", "포트"); ko.put("timeout", "검색 시간 초과");
        ko.put("language", "언어"); ko.put("anim", "UI 애니메이션");
        ko.put("set_name", "기기 이름"); ko.put("backup", "백업 / 복원");
        ko.put("about", "WatchSend 정보"); ko.put("manage_acl", "화이트/블랙리스트 관리");

        ko.put("recv_request", "수신 요청"); ko.put("from_device", "보낸 기기"); ko.put("wants_to_send_you", "파일을 보내려 합니다");
        ko.put("action", "작업"); ko.put("current_file", "현재 파일"); ko.put("preparing", "준비 중...");
        ko.put("transferring", "전송 중..."); ko.put("calculating", "계산 중..."); ko.put("saved_to_local", "로컬에 저장됨");
        ko.put("transfer_success", "전송 성공"); ko.put("local_ipv6", "로컬 IPv6"); ko.put("getting", "가져오는 중...");
        ko.put("not_probed", "프로브 안 됨"); ko.put("probing", "프로브 중..."); ko.put("nat_addr", "NAT 공인 주소");
        ko.put("input_direct_ip", "상대 IP:포트"); ko.put("selected_prefix", "선택됨 "); ko.put("files_suffix", "개 파일\n");
        ko.put("select_file_gen_pin", "파일 선택 및 PIN 생성"); ko.put("pin_prefix", "PIN: "); ko.put("toast_input_ip", "상대 IP와 포트를 입력하세요");
        ko.put("toast_input_pin", "6자리 숫자 PIN을 입력하세요"); ko.put("ipv6_not_found", "공인 IPv6를 찾을 수 없음"); ko.put("packing", "파일 패킹 중...");
        ko.put("packed_connecting", "패킹 완료, 연결 중..."); ko.put("sending_prefix", "전송 중... "); ko.put("send_done", "전송 완료!");
        ko.put("failed_prefix", "실패: "); ko.put("direct_self", "직접 연결 실패: 자신에게 연결할 수 없습니다."); ko.put("preparing_direct", "직접 연결 준비 중...");
        ko.put("read_failed", "읽기 실패"); ko.put("prepare_failed", "준비 실패"); ko.put("direct_sending", "직접 전송 중...");
        ko.put("sending_percent", "전송 중 "); ko.put("direct_send_done", "직접 전송 완료!"); ko.put("direct_failed", "직접 전송 실패: ");
        ko.put("connecting", "연결 중..."); ko.put("receiving_prefix", "수신 중... "); ko.put("recv_unzipping", "수신 완료, 압축 해제 중...");
        ko.put("recv_done", "수신 완료! 다운로드에 저장됨."); ko.put("recv_failed", "수신 실패: ");
    

        ko.put("round_screen_opt", "원형 화면 최적화"); ko.put("round_screen_opt_desc", "가장자리 잘림 방지");
        
        ko.put("dark_mode_desc", "흑백 테마 전환"); ko.put("transfer_settings", "전송");
        ko.put("auto_save_desc", "자동으로 받기"); ko.put("auto_whitelist_desc", "화이트리스트만");
        ko.put("save_album_desc", "갤러리에 저장"); ko.put("save_history_desc", "기록 저장");
        ko.put("use_pin_desc", "보안 강화"); ko.put("https_enable_desc", "구형 기기에 영향 줄 수 있음");
        ko.put("web_enable_desc", "브라우저 전송"); ko.put("auto_start_desc", "백그라운드 실행");
        ko.put("receive_notif_desc", "시스템 권한 필요"); ko.put("port_settings", "포트 설정");
        ko.put("timeout_settings", "검색 시간 초과"); ko.put("device_security", "기기 및 보안");
        ko.put("manage_acl_desc", "신뢰할 수 있는 기기 관리"); ko.put("ui_scale_dialog_title", "UI 크기 조절");
        ko.put("about_title", "정보"); ko.put("pin_title_dialog", "PIN 변경");
        ko.put("port_dialog_title", "포트"); ko.put("timeout_dialog_title", "시간 초과(ms)");
        ko.put("filter_dialog_title", "확장자 차단"); ko.put("device_name_title", "기기 이름");
        ko.put("lang_title", "언어 설정"); ko.put("acl_dialog_title", "화이트/블랙리스트");
        ko.put("whitelist_title", "화이트리스트"); ko.put("blacklist_title", "블랙리스트");
        ko.put("about_desc_watchsend", "제작: styisme\nAI 지원\nMIT License\n\nLocalSend v2.2 호환");
    

        ko.put("start_service", "시작"); ko.put("stop_service", "중지"); ko.put("devices_nearby", "주변 기기");
        ko.put("no_device_scan", "기기가 없습니다. 스캔하세요"); ko.put("send_file", "파일 보내기"); ko.put("select_title_desc", "콘텐츠 선택");
        ko.put("device", "기기"); ko.put("file", "파일"); ko.put("media", "미디어"); ko.put("app", "앱");
        ko.put("folder", "폴더"); ko.put("text", "텍스트"); ko.put("clipboard", "클립보드"); ko.put("record", "수신 기록");
        ko.put("return_to_devices", "↩ 기기로 돌아가기"); ko.put("no_record", "기록 없음"); ko.put("file_not_found", "파일을 찾을 수 없음");
        ko.put("cannot_open", "열 수 없음"); ko.put("no_app", "앱 없음"); ko.put("empty_folder", "빈 폴더");
        ko.put("add_files", "파일 추가"); ko.put("select_folder_send", ">> [이 폴더 보내기] <<"); ko.put("unknown_file", "알 수 없는 파일");
        ko.put("files_count_prefix", "파일: "); ko.put("size_label", "크기: "); ko.put("clear_all_files", "전체 삭제");
        ko.put("back_prev", "뒤로 가기"); ko.put("save_to_dir", "저장 위치: "); ko.put("ip_prefix", "IP ");
    

        ko.put("web_qr", "Web URL"); ko.put("web_qr_desc", "Open in PC browser"); ko.put("open_file", "Open"); ko.put("install_apk", "Install"); ko.put("unzip", "Unzip"); ko.put("unzipping", "Unzipping..."); ko.put("unzip_ok", "Success"); ko.put("unzip_fail", "Failed"); ko.put("geek_mode", "Geek Mode"); ko.put("silent_install", "Silent Install"); ko.put("silent_install_desc", "Requires Root/Shizuku"); ko.put("share_file", "Share"); ko.put("delete_record", "Delete"); ko.put("delete_confirm", "Confirm delete?"); ko.put("copied_hint", "Copied");
ko.put("settings_title", "설정"); ko.put("clear_all_files_btn", "모든 파일 삭제"); ko.put("add_whitelist", "화이트리스트 추가");
        ko.put("remove_whitelist", "화이트리스트 제거"); ko.put("add_blacklist", "블랙리스트 추가"); ko.put("remove_blacklist", "블랙리스트 제거");
    

        ko.put("edit_btn", "편집"); ko.put("add_btn", "+ 추가");         ko.put("files_count_fmt", "%d개 파일"); ko.put("total_size_fmt", "총 %s"); ko.put("swipe_back_toast", "스와이프하여 돌아가기");
        ko.put("selected_files_fmt", "%d개 파일 선택됨 (%s)");
    

        ko.put("low_perf_mode", "저성능 모드"); ko.put("low_perf_desc", "UI 애니메이션 감소");
    

        ko.put("nearby_devices", "주변 기기"); ko.put("scan", "검색"); ko.put("edit", "편집"); ko.put("add", "추가");
        ko.put("empty_scanning", "스캔 중..."); ko.put("add_ip", "IP 추가"); ko.put("no_device_scan", "기기가 없습니다. 스캔하세요");
    
ko.put("lang_switched", "언어가 변경되었습니다");
ko.put("screen_shape", "화면 모양"); ko.put("shape_auto", "자동 감지"); ko.put("shape_round", "원형 강제"); ko.put("shape_square", "사각형 강제");
ko.put("ui_size", "UI 크기"); ko.put("ui_size_small", "작게"); ko.put("ui_size_medium", "보통"); ko.put("ui_size_large", "크게");
        ko.put("dynamic_color", "다이내믹 컬러");
        ko.put("dynamic_color_desc", "시스템 배경 화면 색상 따르기");
        ko.put("web_qr", "웹 주소");
        ko.put("web_qr_desc", "PC 브라우저에 이 주소를 입력하세요");
        ko.put("open_file", "파일 열기");
        ko.put("install_apk", "설치");
        ko.put("unzip", "압축 해제");
        ko.put("unzipping", "압축 해제 중...");
        ko.put("unzip_ok", "압축 해제 완료");
        ko.put("unzip_fail", "압축 해제 실패");
        ko.put("share_file", "파일 공유");
        ko.put("delete_record", "기록 삭제");
        ko.put("delete_confirm", "이 기록을 삭제하시겠습니까?");
        ko.put("copied_hint", "클립보드에 복사됨");
        ko.put("geek_mode", "긱 모드");
        ko.put("silent_install", "자동 설치");
        ko.put("silent_install_desc", "Root 또는 Shizuku 필요");
ko.put("chin_padding", "하단 여백"); ko.put("chin_padding_desc", "Moto 360과 같이 화면 하단에 검은색 테두리가 있는 원형 시계용");
                ko.put("theme_mode", "테마 모드"); ko.put("theme_auto", "시스템 설정 따름"); ko.put("theme_light", "라이트 모드"); ko.put("theme_dark", "다크 모드");
        ko.put("save_dir_label", "저장 위치: "); ko.put("saved_to_dir_toast", "앨범/다운로드에 저장됨");
        ko.put("backup_title", "백업 및 복원"); ko.put("backup_export", "클립보드로 내보내기"); ko.put("backup_import", "클립보드에서 가져오기");
        ko.put("enter_pin", "수신자 PIN 입력"); ko.put("pin_incorrect", "PIN이 잘못되었습니다"); ko.put("modify_pin", "PIN 변경");
        ko.put("about_desc", "WatchSend는 상식을 넘어선 파일 전송 도구입니다.\n1. LocalSend LAN 프로토콜 완전 호환(Android 2.3+).\n2. 자체 6자리 비밀번호로 네트워크 간 전송.\n3. 공용 P2P 직접 연결 지원.\n서버 불필요, 크로스 플랫폼.\n\nAI 지원 생성, 오픈소스: MIT License.");
        ko.put("add_favorite", "즐겨찾기에 추가");
        ko.put("added_to_list", "목록에 추가됨");
        ko.put("author", "작성자");
        ko.put("clipboard_empty", "클립보드가 비어 있습니다");
        ko.put("completed", "완료");
        ko.put("contributors", "기여자");
        ko.put("copy_fingerprint", "주소 복사");
        ko.put("day_suffix", "일");
        ko.put("day_yesterday", "어제");
        ko.put("device_desktop", "PC");
        ko.put("device_details", "기기 정보");
        ko.put("device_headless", "서비스");
        ko.put("device_mobile", "휴대폰");
        ko.put("device_server", "서버");
        ko.put("device_web", "웹");
        ko.put("direct_send", "직접 전송");
        ko.put("download_share", "다운로드 공유");
        ko.put("download_share_desc", "LAN 기기가 LocalSend로 OldSend 폴더를 가져갈 수 있습니다");
        ko.put("export_ok", "내보냈습니다");
        ko.put("favorite_added", "즐겨찾기에 추가됨");
        ko.put("favorite_removed", "즐겨찾기에서 삭제됨");
        ko.put("favorites", "즐겨찾기 기기");
        ko.put("favorites_empty", "즐겨찾기가 없습니다. 기기를 길게 눌러 추가");
        ko.put("fingerprint_label", "지문");
        ko.put("fingerprint_phrase", "확인 문구");
        ko.put("folder_prefix", "[폴더] ");
        ko.put("gen_pin_send", "PIN 생성 후 전송");
        ko.put("import_ok", "가져왔습니다");
        ko.put("ip_format_error", "IP 형식이 올바르지 않습니다");
        ko.put("list_empty", "목록이 비어 있습니다");
        ko.put("log", "로그");
        ko.put("log_empty", "로그가 없습니다");
        ko.put("manual_device", "수동 기기");
        ko.put("month_suffix", "월");
        ko.put("not_set", "설정 안 됨");
        ko.put("protocol_label", "프로토콜");
        ko.put("quick_save", "빠른 저장");
        ko.put("quick_save_off", "매번 확인");
        ko.put("quick_save_on", "모두 자동 수락");
        ko.put("quick_save_paired", "즐겨찾기만 자동 수락");
        ko.put("receiving_title", "파일 받는 중");
        ko.put("remaining", "남은 시간");
        ko.put("remark_label", "별명");
        ko.put("remove_favorite", "즐겨찾기 해제");
        ko.put("removed", "삭제됨");
        ko.put("save_fail", "저장 실패");
        ko.put("selected_files", "보낼 파일");
        ko.put("send_failed", "전송 실패");
        ko.put("send_n_files", "파일 %1개 전송");
        ko.put("sending_title", "파일 보내는 중");
        ko.put("service_ready", "LAN 전송 준비 완료, 눌러서 돌아가기");
        ko.put("speed", "속도");
        ko.put("total_progress", "진행");
        ko.put("voice_input", "🎤 음성");
        ko.put("voice_unsupported", "음성 입력을 지원하지 않습니다");
        ko.put("year_suffix", "년");
        ko.put("resend", "다시 보내기"); ko.put("choose_device_to_send", "기기를 탭하면 전송됩니다");
        ko.put("idle_stop_server", "화면 꺼짐 시 서비스 일시 중지"); ko.put("idle_stop_server_desc", "화면이 꺼진 뒤 3분이 지나면 수신을 중지해 전력을 아낍니다. 화면을 켜면 자동 재개됩니다. 상대방 전송을 놓칠 수 있습니다");
        ko.put("swipe_back", "앱 내 뒤로 사용"); ko.put("swipe_back_desc", "켜면 시스템 뒤로 가기를 막고 화면 스와이프로 돌아갑니다. 끄면 시스템 뒤로 가기를 복원하고 스와이프를 가로채지 않습니다");
        ko.put("auto_wifi", "Wi-Fi에 따라 자동 시작");
        ko.put("auto_wifi_desc", "저장된 네트워크에 연결되면 수신을 시작하고, 벗어나면 일시 중지합니다");
        ko.put("auto_wifi_list", "저장된 Wi-Fi");
        ko.put("battery_stop", "배터리 부족 시 일시 중지");
        ko.put("battery_stop_desc", "충전 중이 아닐 때 15% 이하이면 중지합니다");
        ko.put("compress_image", "보내기 전 이미지 압축");
        ko.put("compress_image_desc", "긴 변이 720px를 넘는 이미지를 축소합니다");
        ko.put("send_all_devices", "모든 기기에 보내기");
        ko.put("slow_mode", "저속 모드");
        ko.put("slow_mode_desc", "1.5 MB/s로 제한해 발열과 소모를 줄입니다");
        ko.put("quiet_hours", "야간 무음");
        ko.put("quiet_hours_desc", "설정한 시간에는 수신을 멈추고, 시간이 되면 자동으로 다시 시작합니다");
        ko.put("quiet_start", "시작 시각");
        ko.put("quiet_end", "종료 시각");
        ko.put("service_guard", "서비스 자동 복구");
        ko.put("service_guard_desc", "시스템이 종료해도 자동으로 다시 실행합니다(약 15분마다 확인)");
        ko.put("low_space_refused", "저장 공간이 부족해 수신을 거부했습니다");
        ko.put("resend_queue", "재전송 대기");
        ko.put("resend_queue_fmt", "지난번에 실패한 파일이 %d개 있습니다. 지금 재전송할까요?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        ko.put("pause", "일시정지");
        ko.put("resume", "계속");
        ko.put("recv_location", "저장 위치");
        ko.put("recv_loc_auto", "자동 분류");
        ko.put("recv_loc_received", "통합 받은 편지함");
        ko.put("recv_loc_album", "앨범에 저장");
        ko.put("recv_by_date", "날짜별 폴더");
        ko.put("recv_by_date_desc", "받은 파일을 날짜별 하위 폴더에 저장");
        ko.put("received_files", "받은 파일");
        ko.put("received_empty", "아직 받은 파일이 없습니다");
        ko.put("delete", "삭제");
        ko.put("delete_confirm", "이 파일을 삭제할까요?");
        ko.put("clear_all_confirm", "받은 파일을 모두 지울까요? 되돌릴 수 없습니다");
        ko.put("battery_opt", "배터리 최적화 예외");
        ko.put("battery_opt_on", "예외 목록에 있음");
        ko.put("battery_opt_off", "시스템 설정에서 추가");
        // 1.13.0 配对二维码
        ko.put("pair_qr", "페어링 QR");
        ko.put("pair_qr_desc", "주소·포트·PIN을 하나의 코드로");
dict.put("ko", ko);

        // ============ 德语 (de) ============
        Map<String, String> de = new HashMap<>(en);
        de.put("running", "Läuft"); de.put("stopped", "Gestoppt"); de.put("start", "Start"); de.put("stop", "Stopp");
        de.put("no_device", "Keine Geräte, scannen"); de.put("receive_history", "Empfangsverlauf"); de.put("settings", "Einstellungen");
        de.put("send", "Senden"); de.put("receive", "Empfangen"); de.put("file", "Datei"); de.put("media", "Medien");
        de.put("folder", "Ordner"); de.put("app", "App"); de.put("text", "Text"); de.put("clipboard", "Zwischenablage");
        de.put("not_selected", "Keine Datei gewählt"); de.put("auto_save", "Automatisch speichern"); de.put("save_album", "Im Album speichern");
        de.put("save_history", "Im Verlauf speichern"); de.put("use_pin", "PIN aktivieren"); de.put("pin_off", "PIN: Inaktiv");
        de.put("pin_on", "Aktuelle PIN: "); de.put("network", "Netzwerk & Automatisierung"); de.put("web_enable", "Web-Freigabe");
        de.put("auto_start", "Autostart"); de.put("receive_notif", "Über Benachrichtigung"); de.put("port", "Port");
        de.put("timeout", "Such-Timeout"); de.put("other", "Andere"); de.put("anim", "UI-Animation");
        de.put("set_name", "Gerätename"); de.put("backup", "Sicherung / Wiederherstellung"); de.put("about", "Über WatchSend");
        de.put("language", "Sprache"); de.put("follow_system", "Systemsprache"); de.put("cancel", "Abbrechen");
        de.put("confirm", "OK"); de.put("close", "Schließen"); de.put("clear", "Löschen"); de.put("input_ip", "Manuelle IP");
        de.put("input_text", "Text senden"); de.put("select_lang", "Sprache wählen"); de.put("restart_tip", "Sprache geändert");
        de.put("add_ip", "IP hinzufügen"); de.put("cross_net", "Cross-Netz"); de.put("auto_whitelist", "Automatisch von Favoriten speichern");
        de.put("filter_ext_title", "Gefährliche Endungen blockieren"); de.put("manage_acl", "Weiß-/Schwarzliste verwalten");
        de.put("cross_net_title", "Cross-Netz-Übertragung"); de.put("cross_net_desc", "Kein gleiches Wi-Fi erforderlich, Geek-Kanal direkt verbinden.");
        de.put("upnp_punch", "Auto UPnP"); de.put("direct_mode", "Direkter P2P-Modus");
        de.put("send_file_title", "Datei senden"); de.put("recv_file_title", "Datei empfangen");
        de.put("gen_pin_btn", "Datei auswählen & PIN generieren"); de.put("input_pin_hint", "6-stellige PIN eingeben");
        de.put("connect_recv_btn", "Verbinden & Empfangen");
        de.put("ipv6_local", "Lokale IPv6: [%s]:53317 (Direktverbindung)"); de.put("ipv6_none", "Lokale IPv6: Nicht gefunden. Nur LAN oder Tunnel");
        de.put("stun_wait", "STUN-Sonde läuft..."); de.put("stun_fail", "STUN fehlgeschlagen (Symmetrisches NAT)");
        de.put("stun_ok", "NAT öffentliche Adresse: "); de.put("stun_probe", "STUN-Sonde");
        de.put("stun_tip", "NAT-Adresse: Klicken Sie rechts auf Sonde"); de.put("advanced_tip", "Profi-Tipp: Kombinieren Sie mit FRP/Ngrok oder ZeroTier und geben Sie die generierte öffentliche Adresse in Direktverbindung ein.");
        de.put("file_count", "Dateien: %d"); de.put("size_label", "Größe: %s"); de.put("unknown_size", "Unbekannte Größe");
        de.put("manage", "Verwalten"); de.put("clear_all", "Alle Listen löschen");
        de.put("view_whitelist", "Whitelist anzeigen/entfernen"); de.put("view_blacklist", "Blacklist anzeigen/entfernen");
        de.put("all_deleted", "Alle gelöscht"); de.put("export_log", "Protokoll exportieren");
        de.put("input_address", "Adresse eingeben"); de.put("label", "Etikett"); de.put("ip_address", "IP-Adresse");
                // ---- P1 高频词条 ----
        de.put("general", "Allgemein"); de.put("accept", "Annehmen"); de.put("reject", "Ablehnen");
        de.put("recv_completed", "Empfangen"); de.put("send_completed", "Gesendet"); de.put("interrupted", "Unterbrochen");
        de.put("unknown_device", "Unbekanntes Gerät"); de.put("unknown_file", "Unbekannte Datei");
        de.put("save_dir_prefix", "Speichern unter: "); de.put("wants_to_send", "Möchte dir Dateien senden");
        de.put("receive_request", "Dateiempfangsanfrage"); de.put("service_running", "WatchSend läuft");
        de.put("cn_gen_pin_send", "PIN erzeugen & senden"); de.put("cn_direct_send", "Auswahl direkt senden");
        de.put("cn_status_packing", "Dateien werden gepackt..."); de.put("cn_status_connecting", "Verbinden...");
        de.put("cn_status_send_done", "Gesendet! Warte auf Peer.");
        de.put("cn_status_recv_done", "Empfangen! In Download entpackt");
        de.put("cn_pin_invalid", "6-stellige PIN eingeben");
        de.put("cn_direct_invalid", "Peer Public-IP und Port eingeben");
        de.put("manage_list", "Listenverwaltung"); de.put("add_files", "Dateien hinzufügen");
        de.put("delete_all", "Alle löschen"); de.put("select_title", "Auswählen");
        de.put("select_app", "App auswählen (APK)");
        de.put("dark_mode", "Dunkelmodus"); de.put("dynamic_color", "Dynamische Farbe"); de.put("dynamic_color_desc", "Systemhintergrundfarben folgen"); de.put("modify_pin", "PIN ändern");
        de.put("https_enable", "HTTPS aktivieren"); de.put("auto_save", "Automatisch speichern");
        de.put("save_album", "Im Album speichern"); de.put("save_history", "Im Verlauf speichern");
        de.put("use_pin", "PIN aktivieren"); de.put("web_enable", "Web-Freigabe");
        de.put("auto_start", "Autostart"); de.put("receive_notif", "Über Benachrichtigung");
        de.put("port", "Port"); de.put("timeout", "Such-Timeout");
        de.put("language", "Sprache"); de.put("anim", "UI-Animation");
        de.put("set_name", "Gerätename"); de.put("backup", "Sicherung / Wiederherstellung");
        de.put("about", "Über WatchSend"); de.put("manage_acl", "Weiß-/Schwarzliste verwalten");

        de.put("recv_request", "Empfangsanfrage"); de.put("from_device", "Von Gerät"); de.put("wants_to_send_you", "Möchte dir Dateien senden");
        de.put("action", "Aktion"); de.put("current_file", "Aktuelle Datei"); de.put("preparing", "Vorbereiten...");
        de.put("transferring", "Übertragen..."); de.put("calculating", "Berechnen..."); de.put("saved_to_local", "Lokal gespeichert");
        de.put("transfer_success", "Erfolg"); de.put("local_ipv6", "Lokale IPv6"); de.put("getting", "Abrufen...");
        de.put("not_probed", "Nicht geprüft"); de.put("probing", "Prüfen..."); de.put("nat_addr", "NAT-Adresse");
        de.put("input_direct_ip", "Peer IP:Port"); de.put("selected_prefix", "Ausgewählt "); de.put("files_suffix", "Dateien\n");
        de.put("select_file_gen_pin", "Datei wählen & PIN generieren"); de.put("pin_prefix", "PIN: "); de.put("toast_input_ip", "Bitte Peer-IP und Port eingeben");
        de.put("toast_input_pin", "Bitte 6-stellige PIN eingeben"); de.put("ipv6_not_found", "Öffentliche IPv6 nicht gefunden"); de.put("packing", "Dateien packen...");
        de.put("packed_connecting", "Gepackt, verbinden..."); de.put("sending_prefix", "Senden... "); de.put("send_done", "Gesendet!");
        de.put("failed_prefix", "Fehlgeschlagen: "); de.put("direct_self", "Direktverbindung fehlgeschlagen: Nicht zu sich selbst."); de.put("preparing_direct", "Direktverbindung vorbereiten...");
        de.put("read_failed", "Lesen fehlgeschlagen"); de.put("prepare_failed", "Vorbereiten fehlgeschlagen"); de.put("direct_sending", "Direkt senden...");
        de.put("sending_percent", "Senden "); de.put("direct_send_done", "Direkt gesendet!"); de.put("direct_failed", "Direkt fehlgeschlagen: ");
        de.put("connecting", "Verbinden..."); de.put("receiving_prefix", "Empfangen... "); de.put("recv_unzipping", "Empfangen, entpacken...");
        de.put("recv_done", "Empfangen! In Downloads gespeichert."); de.put("recv_failed", "Empfangen fehlgeschlagen: ");
    

        de.put("round_screen_opt", "Rundbildschirm-Opt"); de.put("round_screen_opt_desc", "Randabschnitt verhindern");
        
        de.put("dark_mode_desc", "Schwarz/Weiß-Thema"); de.put("transfer_settings", "Übertragung");
        de.put("auto_save_desc", "Automatisch annehmen"); de.put("auto_whitelist_desc", "Nur Whitelist-Geräte");
        de.put("save_album_desc", "In Galerie speichern"); de.put("save_history_desc", "Verlauf aufzeichnen");
        de.put("use_pin_desc", "Sicherheit erhöhen"); de.put("https_enable_desc", "Kann alte Geräte beeinträchtigen");
        de.put("web_enable_desc", "Browser-Übertragung"); de.put("auto_start_desc", "Im Hintergrund ausführen");
        de.put("receive_notif_desc", "Systemberechtigung erforderlich"); de.put("port_settings", "Port-Einstellungen");
        de.put("timeout_settings", "Such-Timeout"); de.put("device_security", "Gerät & Sicherheit");
        de.put("manage_acl_desc", "Vertrauenswürdige Geräte verwalten"); de.put("ui_scale_dialog_title", "UI skalieren");
        de.put("about_title", "Über"); de.put("pin_title_dialog", "PIN ändern");
        de.put("port_dialog_title", "Port"); de.put("timeout_dialog_title", "Timeout(ms)");
        de.put("filter_dialog_title", "Endungen blockieren"); de.put("device_name_title", "Gerätename");
        de.put("lang_title", "Spracheinstellungen"); de.put("acl_dialog_title", "Weiß-/Schwarzliste");
        de.put("whitelist_title", "Whitelist"); de.put("blacklist_title", "Blacklist");
        de.put("about_desc_watchsend", "Autor: styisme\nKI-unterstützt\nMIT License\n\nKompatibel mit LocalSend v2.2");
    

        de.put("start_service", "Start"); de.put("stop_service", "Stopp"); de.put("devices_nearby", "Geräte in der Nähe");
        de.put("no_device_scan", "Keine Geräte, scannen"); de.put("send_file", "Datei senden"); de.put("select_title_desc", "Inhalt wählen");
        de.put("device", "Gerät"); de.put("file", "Datei"); de.put("media", "Medien"); de.put("app", "App");
        de.put("folder", "Ordner"); de.put("text", "Text"); de.put("clipboard", "Zwischenablage"); de.put("record", "Empfangsverlauf");
        de.put("return_to_devices", "↩ Zurück zu Geräten"); de.put("no_record", "Keine Einträge"); de.put("file_not_found", "Datei nicht gefunden");
        de.put("cannot_open", "Kann nicht öffnen"); de.put("no_app", "Keine Apps"); de.put("empty_folder", "Leerer Ordner");
        de.put("add_files", "Dateien anfügen"); de.put("select_folder_send", ">> [Diesen Ordner senden] <<"); de.put("unknown_file", "Unbekannte Datei");
        de.put("files_count_prefix", "Dateien: "); de.put("size_label", "Größe: "); de.put("clear_all_files", "Alle löschen");
        de.put("back_prev", "Zurück"); de.put("save_to_dir", "Speichern unter: "); de.put("ip_prefix", "IP ");
    

        de.put("web_qr", "Web URL"); de.put("web_qr_desc", "Open in PC browser"); de.put("open_file", "Open"); de.put("install_apk", "Install"); de.put("unzip", "Unzip"); de.put("unzipping", "Unzipping..."); de.put("unzip_ok", "Success"); de.put("unzip_fail", "Failed"); de.put("geek_mode", "Geek Mode"); de.put("silent_install", "Silent Install"); de.put("silent_install_desc", "Requires Root/Shizuku"); de.put("share_file", "Share"); de.put("delete_record", "Delete"); de.put("delete_confirm", "Confirm delete?"); de.put("copied_hint", "Copied");
de.put("settings_title", "Einstellungen"); de.put("clear_all_files_btn", "Alle Dateien löschen"); de.put("add_whitelist", "Zur Whitelist");
        de.put("remove_whitelist", "Von Whitelist entfernen"); de.put("add_blacklist", "Zur Blacklist"); de.put("remove_blacklist", "Von Blacklist entfernen");
    

        de.put("edit_btn", "Bearbeiten"); de.put("add_btn", "+ Hinzufügen");         de.put("files_count_fmt", "%d Dateien"); de.put("total_size_fmt", "Gesamt %s"); de.put("swipe_back_toast", "Wischen zum Zurückgehen");
        de.put("selected_files_fmt", "%d Dateien ausgewählt (%s)");
    

        de.put("low_perf_mode", "Geringe Leistung"); de.put("low_perf_desc", "UI-Animationen reduzieren");
    

        de.put("nearby_devices", "Geräte in der Nähe"); de.put("scan", "Scannen"); de.put("edit", "Bearbeiten"); de.put("add", "Hinzufügen");
        de.put("empty_scanning", "Scannen..."); de.put("add_ip", "IP hinzufügen"); de.put("no_device_scan", "Keine Geräte, scannen");
    
de.put("lang_switched", "Sprache geändert");
de.put("screen_shape", "Bildschirmform"); de.put("shape_auto", "Auto-Erkennung"); de.put("shape_round", "Rund erzwingen"); de.put("shape_square", "Eckig erzwingen");
de.put("ui_size", "UI-Größe"); de.put("ui_size_small", "Klein"); de.put("ui_size_medium", "Mittel"); de.put("ui_size_large", "Groß");
        de.put("dynamic_color", "Dynamische Farbe");
        de.put("dynamic_color_desc", "Systemhintergrundfarben folgen");
        de.put("web_qr", "Web-Adresse");
        de.put("web_qr_desc", "Geben Sie diese Adresse im PC-Browser ein");
        de.put("open_file", "Datei öffnen");
        de.put("install_apk", "Installieren");
        de.put("unzip", "Entpacken");
        de.put("unzipping", "Entpacken...");
        de.put("unzip_ok", "Entpacken erfolgreich");
        de.put("unzip_fail", "Entpacken fehlgeschlagen");
        de.put("share_file", "Datei teilen");
        de.put("delete_record", "Eintrag löschen");
        de.put("delete_confirm", "Diesen Eintrag löschen?");
        de.put("copied_hint", "In Zwischenablage kopiert");
        de.put("geek_mode", "Geek-Modus");
        de.put("silent_install", "Stille Installation");
        de.put("silent_install_desc", "Root oder Shizuku erforderlich");
de.put("chin_padding", "Kinn-Polsterung"); de.put("chin_padding_desc", "Für runde Uhren mit einem Kinn (z.B. Moto 360)");
                de.put("theme_mode", "Design-Modus"); de.put("theme_auto", "Systemeinstellung"); de.put("theme_light", "Heller Modus"); de.put("theme_dark", "Dunkler Modus");
        de.put("save_dir_label", "Speichern unter: "); de.put("saved_to_dir_toast", "In Album/Downloads gespeichert");
        de.put("backup_title", "Sichern & Wiederherstellen"); de.put("backup_export", "In Zwischenablage exportieren"); de.put("backup_import", "Aus Zwischenablage importieren");
        de.put("enter_pin", "Empfänger-PIN eingeben"); de.put("pin_incorrect", "Falsche PIN"); de.put("modify_pin", "PIN ändern");
        de.put("about_desc", "WatchSend ist ein Dateiübertragungstool für Geek-Ansprüche.\n1. Voll kompatibel mit dem LocalSend-LAN-Protokoll (Android 2.3+).\n2. Eigenes 6-stelliges Passwort für Übertragung über Netze.\n3. Öffentliche P2P-Direktverbindung.\nKein Server nötig, plattformübergreifend.\n\nKI-unterstützt erstellt, Open Source: MIT License.");
        de.put("add_favorite", "Zu Favoriten");
        de.put("added_to_list", "Zur Liste hinzugefügt");
        de.put("author", "Autor");
        de.put("clipboard_empty", "Zwischenablage ist leer");
        de.put("completed", "Fertig");
        de.put("contributors", "Mitwirkende");
        de.put("copy_fingerprint", "Adresse kopieren");
        de.put("day_suffix", "");
        de.put("day_yesterday", "Gestern");
        de.put("device_desktop", "PC");
        de.put("device_details", "Gerätedetails");
        de.put("device_headless", "Dienst");
        de.put("device_mobile", "Handy");
        de.put("device_server", "Server");
        de.put("device_web", "Web");
        de.put("direct_send", "Direkt senden");
        de.put("download_share", "Download-Freigabe");
        de.put("download_share_desc", "LAN-Geräte können OldSend-Ordner per LocalSend abrufen");
        de.put("export_ok", "Exportiert");
        de.put("favorite_added", "Zu Favoriten hinzugefügt");
        de.put("favorite_removed", "Aus Favoriten entfernt");
        de.put("favorites", "Favoriten");
        de.put("favorites_empty", "Noch keine Favoriten. Gerät lange drücken");
        de.put("fingerprint_label", "Fingerabdruck");
        de.put("fingerprint_phrase", "Prüfphrase");
        de.put("folder_prefix", "[Ordner] ");
        de.put("gen_pin_send", "PIN erzeugen & senden");
        de.put("import_ok", "Importiert");
        de.put("ip_format_error", "Ungültiges IP-Format");
        de.put("list_empty", "Liste ist leer");
        de.put("log", "Protokoll");
        de.put("log_empty", "Noch keine Einträge");
        de.put("manual_device", "Manuelles Gerät");
        de.put("month_suffix", "/");
        de.put("not_set", "Nicht gesetzt");
        de.put("protocol_label", "Protokoll");
        de.put("quick_save", "Schnellspeichern");
        de.put("quick_save_off", "Jedes Mal fragen");
        de.put("quick_save_on", "Alles automatisch annehmen");
        de.put("quick_save_paired", "Nur Favoriten annehmen");
        de.put("receiving_title", "Datei wird empfangen");
        de.put("remaining", "Restzeit");
        de.put("remark_label", "Spitzname");
        de.put("remove_favorite", "Aus Favoriten entfernen");
        de.put("removed", "Entfernt");
        de.put("save_fail", "Speichern fehlgeschlagen");
        de.put("selected_files", "Ausgewählte Dateien");
        de.put("send_failed", "Senden fehlgeschlagen");
        de.put("send_n_files", "%1 Datei(en) senden");
        de.put("sending_title", "Datei wird gesendet");
        de.put("service_ready", "LAN-Übertragung bereit, zum Zurück tippen");
        de.put("speed", "Geschwindigkeit");
        de.put("total_progress", "Fortschritt");
        de.put("voice_input", "🎤 Sprache");
        de.put("voice_unsupported", "Spracheingabe nicht unterstützt");
        de.put("year_suffix", "/");
        de.put("resend", "Erneut senden"); de.put("choose_device_to_send", "Gerät antippen zum Senden");
        de.put("idle_stop_server", "Dienst bei Inaktivität pausieren"); de.put("idle_stop_server_desc", "Stoppt das Lauschen 3 Min. nach Bildschirm-aus zum Stromsparen; startet beim Einschalten neu. Eingehende Sendungen können verpasst werden");
        de.put("swipe_back", "In-App-Zurück aktivieren"); de.put("swipe_back_desc", "An: System-Zurück wird gesperrt, zurück per Wischen im Bild. Aus: System-Zurück gilt wieder, Wischen wird nicht abgefangen");
        de.put("auto_wifi", "Autostart je nach Wi-Fi");
        de.put("auto_wifi_desc", "Beginnt bei verbundenem gemerkten Netzwerk zu lauschen, pausiert beim Verlassen");
        de.put("auto_wifi_list", "Gemerkte Wi-Fi-Netze");
        de.put("battery_stop", "Bei niedrigem Akku pausieren");
        de.put("battery_stop_desc", "Stoppt unter 15 %, wenn nicht geladen wird");
        de.put("compress_image", "Bilder vor dem Senden komprimieren");
        de.put("compress_image_desc", "Bilder über 720 px verkleinern");
        de.put("send_all_devices", "An alle Geräte senden");
        de.put("slow_mode", "Niedrige Geschwindigkeit");
        de.put("slow_mode_desc", "Übertragung auf 1,5 MB/s begrenzen, weniger Hitze und Akkuverbrauch");
        de.put("quiet_hours", "Ruhezeit");
        de.put("quiet_hours_desc", "Empfang in diesem Zeitraum pausieren, danach automatisch fortsetzen");
        de.put("quiet_start", "Ruhe ab");
        de.put("quiet_end", "Ruhe bis");
        de.put("service_guard", "Dienst-Wache");
        de.put("service_guard_desc", "Startet den Dienst neu, wenn das System ihn beendet (Prüfung ca. alle 15 Min.)");
        de.put("low_space_refused", "Zu wenig Speicher, Übertragung abgelehnt");
        de.put("resend_queue", "Warten auf erneutes Senden");
        de.put("resend_queue_fmt", "%d Datei(en) sind letztes Mal fehlgeschlagen. Jetzt erneut senden?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        de.put("pause", "Pause");
        de.put("resume", "Fortsetzen");
        de.put("recv_location", "Empfangsort");
        de.put("recv_loc_auto", "Automatisch");
        de.put("recv_loc_received", "Posteingang");
        de.put("recv_loc_album", "In Galerie speichern");
        de.put("recv_by_date", "Nach Datum trennen");
        de.put("recv_by_date_desc", "Empfangene Dateien nach Datum ablegen");
        de.put("received_files", "Empfangene Dateien");
        de.put("received_empty", "Noch keine Dateien");
        de.put("delete", "Löschen");
        de.put("delete_confirm", "Diese Datei löschen?");
        de.put("clear_all_confirm", "Alle empfangenen Dateien löschen? Nicht rückgängig");
        de.put("battery_opt", "Akku-Optimierung");
        de.put("battery_opt_on", "Bereits ausgenommen");
        de.put("battery_opt_off", "In Systemeinstellungen hinzufügen");
        // 1.13.0 配对二维码
        de.put("pair_qr", "Kopplungs-QR");
        de.put("pair_qr_desc", "Adresse, Port und PIN in einem Code");
dict.put("de", de);

        // ============ 法语 (fr) ============
        Map<String, String> fr = new HashMap<>(en);
        fr.put("running", "En cours"); fr.put("stopped", "Arrêté"); fr.put("start", "Démarrer"); fr.put("stop", "Arrêter");
        fr.put("no_device", "Aucun appareil, scannez"); fr.put("receive_history", "Historique"); fr.put("settings", "Paramètres");
        fr.put("send", "Envoyer"); fr.put("receive", "Recevoir"); fr.put("file", "Fichier"); fr.put("media", "Média");
        fr.put("folder", "Dossier"); fr.put("app", "Appli"); fr.put("text", "Texte"); fr.put("clipboard", "Presse-papiers");
        fr.put("not_selected", "Aucun fichier"); fr.put("auto_save", "Sauvegarde auto"); fr.put("save_album", "Sauver dans l'album");
        fr.put("save_history", "Sauver dans l'historique"); fr.put("use_pin", "Activer le PIN"); fr.put("pin_off", "PIN : Désactivé");
        fr.put("pin_on", "PIN actuel : "); fr.put("network", "Réseau & Automatisation"); fr.put("web_enable", "Partage Web");
        fr.put("auto_start", "Démarrage auto"); fr.put("receive_notif", "Via notification"); fr.put("port", "Port");
        fr.put("timeout", "Délai de recherche"); fr.put("other", "Autre"); fr.put("anim", "Animations");
        fr.put("set_name", "Nom de l'appareil"); fr.put("backup", "Sauvegarde / Restauration"); fr.put("about", "À propos d'WatchSend");
        fr.put("language", "Langue"); fr.put("follow_system", "Système"); fr.put("cancel", "Annuler");
        fr.put("confirm", "OK"); fr.put("close", "Fermer"); fr.put("clear", "Effacer"); fr.put("input_ip", "IP manuelle");
        fr.put("input_text", "Envoyer texte"); fr.put("select_lang", "Choisir la langue"); fr.put("restart_tip", "Langue modifiée");
        fr.put("add_ip", "Ajouter IP"); fr.put("cross_net", "Réseau croisé"); fr.put("auto_whitelist", "Sauvegarde auto depuis les favoris");
        fr.put("filter_ext_title", "Bloquer les extensions dangereuses"); fr.put("manage_acl", "Gérer liste blanche/noire");
        fr.put("cross_net_title", "Transfert réseau croisé"); fr.put("cross_net_desc", "Pas besoin du même Wi-Fi, connexion directe du canal geek.");
        fr.put("upnp_punch", "Auto UPnP"); fr.put("direct_mode", "Mode P2P direct");
        fr.put("send_file_title", "Envoyer un fichier"); fr.put("recv_file_title", "Recevoir un fichier");
        fr.put("gen_pin_btn", "Sélectionner le fichier et générer un code PIN"); fr.put("input_pin_hint", "Entrez le code PIN à 6 chiffres");
        fr.put("connect_recv_btn", "Connecter et recevoir");
        fr.put("ipv6_local", "IPv6 locale : [%s]:53317 (Connexion directe)"); fr.put("ipv6_none", "IPv6 locale : Non trouvée. LAN ou tunnel uniquement");
        fr.put("stun_wait", "Sonde STUN en cours..."); fr.put("stun_fail", "Échec STUN (NAT symétrique)");
        fr.put("stun_ok", "Adresse publique NAT : "); fr.put("stun_probe", "Sonde STUN");
        fr.put("stun_tip", "Adresse NAT : Cliquez sur la sonde à droite"); fr.put("advanced_tip", "Astuce pro : Combinez avec FRP/Ngrok ou ZeroTier et saisissez l'adresse publique générée dans Connexion directe.");
        fr.put("file_count", "Fichiers : %d"); fr.put("size_label", "Taille : %s"); fr.put("unknown_size", "Taille inconnue");
        fr.put("manage", "Gérer"); fr.put("clear_all", "Effacer toutes les listes");
        fr.put("view_whitelist", "Voir/Supprimer la liste blanche"); fr.put("view_blacklist", "Voir/Supprimer la liste noire");
        fr.put("all_deleted", "Tout effacé"); fr.put("export_log", "Exporter le journal");
        fr.put("input_address", "Entrez l'adresse"); fr.put("label", "Étiquette"); fr.put("ip_address", "Adresse IP");
                // ---- P1 高频词条 ----
        fr.put("general", "Général"); fr.put("accept", "Accepter"); fr.put("reject", "Refuser");
        fr.put("recv_completed", "Reçu"); fr.put("send_completed", "Envoyé"); fr.put("interrupted", "Interrompu");
        fr.put("unknown_device", "Appareil inconnu"); fr.put("unknown_file", "Fichier inconnu");
        fr.put("save_dir_prefix", "Enregistrer dans : "); fr.put("wants_to_send", "Veut t'envoyer des fichiers");
        fr.put("receive_request", "Demande de réception"); fr.put("service_running", "WatchSend en cours");
        fr.put("cn_gen_pin_send", "Générer PIN et envoyer"); fr.put("cn_direct_send", "Envoi direct sélection");
        fr.put("cn_status_packing", "Empaquetage..."); fr.put("cn_status_connecting", "Connexion...");
        fr.put("cn_status_send_done", "Envoyé ! En attente du pair.");
        fr.put("cn_status_recv_done", "Reçu ! Extrait dans Download");
        fr.put("cn_pin_invalid", "Entrez le PIN à 6 chiffres");
        fr.put("cn_direct_invalid", "Entrez l'IP publique et le port");
        fr.put("manage_list", "Gestion des listes"); fr.put("add_files", "Ajouter fichiers");
        fr.put("delete_all", "Tout supprimer"); fr.put("select_title", "Sélectionner");
        fr.put("select_app", "Choisir l'appli (APK)");
        fr.put("dark_mode", "Mode sombre"); fr.put("dynamic_color", "Couleur dynamique"); fr.put("dynamic_color_desc", "Suivre les couleurs du fond d'écran"); fr.put("modify_pin", "Modifier le PIN");
        fr.put("https_enable", "Activer HTTPS"); fr.put("auto_save", "Sauvegarde auto");
        fr.put("save_album", "Sauver dans l'album"); fr.put("save_history", "Sauver dans l'historique");
        fr.put("use_pin", "Activer le PIN"); fr.put("web_enable", "Partage Web");
        fr.put("auto_start", "Démarrage auto"); fr.put("receive_notif", "Via notification");
        fr.put("port", "Port"); fr.put("timeout", "Délai de recherche");
        fr.put("language", "Langue"); fr.put("anim", "Animations");
        fr.put("set_name", "Nom de l'appareil"); fr.put("backup", "Sauvegarde / Restauration");
        fr.put("about", "À propos d'WatchSend"); fr.put("manage_acl", "Gérer liste blanche/noire");

        fr.put("recv_request", "Demande de réception"); fr.put("from_device", "De l'appareil"); fr.put("wants_to_send_you", "Veut t'envoyer des fichiers");
        fr.put("action", "Action"); fr.put("current_file", "Fichier actuel"); fr.put("preparing", "Préparation...");
        fr.put("transferring", "Transfert..."); fr.put("calculating", "Calcul..."); fr.put("saved_to_local", "Sauvegardé localement");
        fr.put("transfer_success", "Succès"); fr.put("local_ipv6", "IPv6 locale"); fr.put("getting", "Obtention...");
        fr.put("not_probed", "Non sondé"); fr.put("probing", "Sondage..."); fr.put("nat_addr", "Adresse NAT");
        fr.put("input_direct_ip", "IP:Port du pair"); fr.put("selected_prefix", "Sélectionné "); fr.put("files_suffix", "fichiers\n");
        fr.put("select_file_gen_pin", "Choisir fichier & générer PIN"); fr.put("pin_prefix", "PIN : "); fr.put("toast_input_ip", "Entrez l'IP et le port du pair");
        fr.put("toast_input_pin", "Entrez le PIN à 6 chiffres"); fr.put("ipv6_not_found", "IPv6 publique introuvable"); fr.put("packing", "Empaquetage...");
        fr.put("packed_connecting", "Empaqueté, connexion..."); fr.put("sending_prefix", "Envoi... "); fr.put("send_done", "Envoyé !");
        fr.put("failed_prefix", "Échec : "); fr.put("direct_self", "Échec direct : Impossible de se connecter à soi-même."); fr.put("preparing_direct", "Préparation directe...");
        fr.put("read_failed", "Échec de lecture"); fr.put("prepare_failed", "Échec de préparation"); fr.put("direct_sending", "Envoi direct...");
        fr.put("sending_percent", "Envoi "); fr.put("direct_send_done", "Envoi direct terminé !"); fr.put("direct_failed", "Échec direct : ");
        fr.put("connecting", "Connexion..."); fr.put("receiving_prefix", "Réception... "); fr.put("recv_unzipping", "Reçu, extraction...");
        fr.put("recv_done", "Reçu ! Sauvegardé dans Téléchargements."); fr.put("recv_failed", "Échec de réception : ");
    

        fr.put("round_screen_opt", "Opt. écran rond"); fr.put("round_screen_opt_desc", "Éviter la coupe des bords");
        
        fr.put("dark_mode_desc", "Thème noir/blanc"); fr.put("transfer_settings", "Transfert");
        fr.put("auto_save_desc", "Accepter automatiquement"); fr.put("auto_whitelist_desc", "Appareils en liste blanche uniquement");
        fr.put("save_album_desc", "Enregistrer dans la galerie"); fr.put("save_history_desc", "Enregistrer l'historique");
        fr.put("use_pin_desc", "Améliorer la sécurité"); fr.put("https_enable_desc", "Peut affecter les anciens appareils");
        fr.put("web_enable_desc", "Transfert par navigateur"); fr.put("auto_start_desc", "Exécuter en arrière-plan");
        fr.put("receive_notif_desc", "Nécessite une autorisation système"); fr.put("port_settings", "Paramètres du port");
        fr.put("timeout_settings", "Délai de recherche"); fr.put("device_security", "Appareil & Sécurité");
        fr.put("manage_acl_desc", "Gérer les appareils de confiance"); fr.put("ui_scale_dialog_title", "Échelle de l'UI");
        fr.put("about_title", "À propos"); fr.put("pin_title_dialog", "Modifier le PIN");
        fr.put("port_dialog_title", "Port"); fr.put("timeout_dialog_title", "Délai(ms)");
        fr.put("filter_dialog_title", "Bloquer les extensions"); fr.put("device_name_title", "Nom de l'appareil");
        fr.put("lang_title", "Paramètres de langue"); fr.put("acl_dialog_title", "Liste blanche/noire");
        fr.put("whitelist_title", "Liste blanche"); fr.put("blacklist_title", "Liste noire");
        fr.put("about_desc_watchsend", "Auteur : styisme\nAssisté par IA\nMIT License\n\nCompatible avec LocalSend v2.2");
    

        fr.put("start_service", "Démarrer"); fr.put("stop_service", "Arrêter"); fr.put("devices_nearby", "Appareils à proximité");
        fr.put("no_device_scan", "Aucun appareil, scannez"); fr.put("send_file", "Envoyer fichier"); fr.put("select_title_desc", "Sélectionner");
        fr.put("device", "Appareil"); fr.put("file", "Fichier"); fr.put("media", "Média"); fr.put("app", "Appli");
        fr.put("folder", "Dossier"); fr.put("text", "Texte"); fr.put("clipboard", "Presse-papiers"); fr.put("record", "Historique");
        fr.put("return_to_devices", "↩ Retour aux appareils"); fr.put("no_record", "Aucun historique"); fr.put("file_not_found", "Fichier introuvable");
        fr.put("cannot_open", "Impossible d'ouvrir"); fr.put("no_app", "Aucune appli"); fr.put("empty_folder", "Dossier vide");
        fr.put("add_files", "Ajouter des fichiers"); fr.put("select_folder_send", ">> [Envoyer ce dossier] <<"); fr.put("unknown_file", "Fichier inconnu");
        fr.put("files_count_prefix", "Fichiers : "); fr.put("size_label", "Taille : "); fr.put("clear_all_files", "Tout supprimer");
        fr.put("back_prev", "Retour"); fr.put("save_to_dir", "Enregistrer dans : "); fr.put("ip_prefix", "IP ");
    

        fr.put("web_qr", "Web URL"); fr.put("web_qr_desc", "Open in PC browser"); fr.put("open_file", "Open"); fr.put("install_apk", "Install"); fr.put("unzip", "Unzip"); fr.put("unzipping", "Unzipping..."); fr.put("unzip_ok", "Success"); fr.put("unzip_fail", "Failed"); fr.put("geek_mode", "Geek Mode"); fr.put("silent_install", "Silent Install"); fr.put("silent_install_desc", "Requires Root/Shizuku"); fr.put("share_file", "Share"); fr.put("delete_record", "Delete"); fr.put("delete_confirm", "Confirm delete?"); fr.put("copied_hint", "Copied");
fr.put("settings_title", "Paramètres"); fr.put("clear_all_files_btn", "Effacer tous les fichiers"); fr.put("add_whitelist", "Ajouter à la liste blanche");
        fr.put("remove_whitelist", "Retirer de la liste blanche"); fr.put("add_blacklist", "Ajouter à la liste noire"); fr.put("remove_blacklist", "Retirer de la liste noire");
    

        fr.put("edit_btn", "Modifier"); fr.put("add_btn", "+ Ajouter");         fr.put("files_count_fmt", "%d fichiers"); fr.put("total_size_fmt", "Total %s"); fr.put("swipe_back_toast", "Glissez pour revenir");
        fr.put("selected_files_fmt", "%d fichiers sélectionnés (%s)");
    

        fr.put("low_perf_mode", "Basses performances"); fr.put("low_perf_desc", "Réduire les animations");
    

        fr.put("nearby_devices", "Appareils à proximité"); fr.put("scan", "Scanner"); fr.put("edit", "Modifier"); fr.put("add", "Ajouter");
        fr.put("empty_scanning", "Scan..."); fr.put("add_ip", "Ajouter IP"); fr.put("no_device_scan", "Aucun appareil, scannez");
    
fr.put("lang_switched", "Langue modifiée");
fr.put("screen_shape", "Forme de l'écran"); fr.put("shape_auto", "Détection auto"); fr.put("shape_round", "Forcer rond"); fr.put("shape_square", "Forcer carré");
fr.put("ui_size", "Taille de l'UI"); fr.put("ui_size_small", "Petit"); fr.put("ui_size_medium", "Moyen"); fr.put("ui_size_large", "Grand");
        fr.put("dynamic_color", "Couleur dynamique");
        fr.put("dynamic_color_desc", "Suivre les couleurs du fond d'écran");
        fr.put("web_qr", "Adresse Web");
        fr.put("web_qr_desc", "Entrez cette adresse dans le navigateur PC");
        fr.put("open_file", "Ouvrir le fichier");
        fr.put("install_apk", "Installer");
        fr.put("unzip", "Décompresser");
        fr.put("unzipping", "Décompression...");
        fr.put("unzip_ok", "Décompression réussie");
        fr.put("unzip_fail", "Échec de la décompression");
        fr.put("share_file", "Partager le fichier");
        fr.put("delete_record", "Supprimer l'enregistrement");
        fr.put("delete_confirm", "Supprimer cet enregistrement ?");
        fr.put("copied_hint", "Copié dans le presse-papiers");
        fr.put("geek_mode", "Mode Geek");
        fr.put("silent_install", "Installation silencieuse");
        fr.put("silent_install_desc", "Nécessite Root ou Shizuku");
fr.put("chin_padding", "Remplissage du menton"); fr.put("chin_padding_desc", "Pour les montres rondes avec un menton (ex: Moto 360)");
                fr.put("theme_mode", "Mode de thème"); fr.put("theme_auto", "Suivre le système"); fr.put("theme_light", "Mode clair"); fr.put("theme_dark", "Mode sombre");
        fr.put("save_dir_label", "Enregistrer dans : "); fr.put("saved_to_dir_toast", "Enregistré dans l'album/Téléchargements");
        fr.put("backup_title", "Sauvegarde & Restauration"); fr.put("backup_export", "Exporter vers le presse-papiers"); fr.put("backup_import", "Importer du presse-papiers");
        fr.put("enter_pin", "Entrez le PIN du destinataire"); fr.put("pin_incorrect", "PIN incorrect"); fr.put("modify_pin", "Modifier le PIN");
        fr.put("about_desc", "WatchSend est un outil de transfert de fichiers sans conventions.\n1. Compatible avec le protocole LAN LocalSend (Android 2.3+).\n2. Mot de passe à 6 chiffres pour transférer entre réseaux.\n3. Connexion directe P2P publique.\nAucun serveur, multiplateforme.\n\nGénéré avec l'IA, open source : MIT License.");
        fr.put("add_favorite", "Ajouter aux favoris");
        fr.put("added_to_list", "Ajouté à la liste");
        fr.put("author", "Auteur");
        fr.put("clipboard_empty", "Presse-papiers vide");
        fr.put("completed", "Terminé");
        fr.put("contributors", "Contributeurs");
        fr.put("copy_fingerprint", "Copier l'adresse");
        fr.put("day_suffix", "");
        fr.put("day_yesterday", "Hier");
        fr.put("device_desktop", "PC");
        fr.put("device_details", "Détails de l'appareil");
        fr.put("device_headless", "Service");
        fr.put("device_mobile", "Mobile");
        fr.put("device_server", "Serveur");
        fr.put("device_web", "Web");
        fr.put("direct_send", "Envoi direct");
        fr.put("download_share", "Partage de téléchargement");
        fr.put("download_share_desc", "Les appareils du LAN peuvent récupérer vos dossiers OldSend via LocalSend");
        fr.put("export_ok", "Exporté");
        fr.put("favorite_added", "Ajouté aux favoris");
        fr.put("favorite_removed", "Retiré des favoris");
        fr.put("favorites", "Appareils favoris");
        fr.put("favorites_empty", "Aucun favori. Appuyez longuement sur un appareil");
        fr.put("fingerprint_label", "Empreinte");
        fr.put("fingerprint_phrase", "Phrase de vérification");
        fr.put("folder_prefix", "[Dossier] ");
        fr.put("gen_pin_send", "Générer un PIN et envoyer");
        fr.put("import_ok", "Importé");
        fr.put("ip_format_error", "Format IP invalide");
        fr.put("list_empty", "La liste est vide");
        fr.put("log", "Journal");
        fr.put("log_empty", "Aucun journal");
        fr.put("manual_device", "Appareil manuel");
        fr.put("month_suffix", "/");
        fr.put("not_set", "Non défini");
        fr.put("protocol_label", "Protocole");
        fr.put("quick_save", "Enregistrement rapide");
        fr.put("quick_save_off", "Demander à chaque fois");
        fr.put("quick_save_on", "Tout accepter");
        fr.put("quick_save_paired", "Accepter les favoris uniquement");
        fr.put("receiving_title", "Réception du fichier");
        fr.put("remaining", "Restant");
        fr.put("remark_label", "Surnom");
        fr.put("remove_favorite", "Retirer des favoris");
        fr.put("removed", "Retiré");
        fr.put("save_fail", "Échec de sauvegarde");
        fr.put("selected_files", "Fichiers sélectionnés");
        fr.put("send_failed", "Échec de l'envoi");
        fr.put("send_n_files", "Envoyer %1 fichier(s)");
        fr.put("sending_title", "Envoi du fichier");
        fr.put("service_ready", "Transfert LAN prêt, touchez pour revenir");
        fr.put("speed", "Vitesse");
        fr.put("total_progress", "Progression");
        fr.put("voice_input", "🎤 Voix");
        fr.put("voice_unsupported", "Saisie vocale non prise en charge");
        fr.put("year_suffix", "/");
        fr.put("resend", "Renvoyer"); fr.put("choose_device_to_send", "Touchez un appareil pour envoyer");
        fr.put("idle_stop_server", "Suspendre le service en veille"); fr.put("idle_stop_server_desc", "Coupe l'écoute 3 min après extinction de l'écran pour économiser la batterie ; reprise à l'allumage. Des envois entrants peuvent être manqués");
        fr.put("swipe_back", "Activer le retour intégré"); fr.put("swipe_back_desc", "Activé : le retour système est bloqué, on revient par glissement dans l’interface. Désactivé : retour système rétabli, le glissement n’est plus capté");
        fr.put("auto_wifi", "Démarrage auto selon le Wi-Fi");
        fr.put("auto_wifi_desc", "Écoute dès la connexion à un réseau mémorisé, pause en le quittant");
        fr.put("auto_wifi_list", "Réseaux Wi-Fi mémorisés");
        fr.put("battery_stop", "Pause si batterie faible");
        fr.put("battery_stop_desc", "S'arrête sous 15 % hors charge");
        fr.put("compress_image", "Compresser les images avant l'envoi");
        fr.put("compress_image_desc", "Réduire les images au-delà de 720 px");
        fr.put("send_all_devices", "Envoyer à tous les appareils");
        fr.put("slow_mode", "Mode lent");
        fr.put("slow_mode_desc", "Limiter le transfert à 1,5 MB/s pour réduire chauffe et consommation");
        fr.put("quiet_hours", "Heures calmes");
        fr.put("quiet_hours_desc", "Suspend la réception pendant la plage définie, reprise automatique");
        fr.put("quiet_start", "Calme dès");
        fr.put("quiet_end", "Calme jusqu'à");
        fr.put("service_guard", "Surveillance du service");
        fr.put("service_guard_desc", "Relance le service si le système l'arrête (contrôle toutes les 15 min environ)");
        fr.put("low_space_refused", "Stockage insuffisant, réception refusée");
        fr.put("resend_queue", "En attente de renvoi");
        fr.put("resend_queue_fmt", "%d fichier(s) ont échoué la dernière fois. Renvoyer maintenant ?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        fr.put("pause", "Pause");
        fr.put("resume", "Reprendre");
        fr.put("recv_location", "Emplacement");
        fr.put("recv_loc_auto", "Automatique");
        fr.put("recv_loc_received", "Boîte de réception");
        fr.put("recv_loc_album", "Enregistrer dans l'album");
        fr.put("recv_by_date", "Trier par date");
        fr.put("recv_by_date_desc", "Classer par date de réception");
        fr.put("received_files", "Fichiers reçus");
        fr.put("received_empty", "Aucun fichier reçu");
        fr.put("delete", "Supprimer");
        fr.put("delete_confirm", "Supprimer ce fichier ?");
        fr.put("clear_all_confirm", "Supprimer tous les fichiers reçus ? Irréversible");
        fr.put("battery_opt", "Optimisation de la batterie");
        fr.put("battery_opt_on", "Déjà exempté");
        fr.put("battery_opt_off", "Ajouter dans les réglages");
        // 1.13.0 配对二维码
        fr.put("pair_qr", "QR d'appairage");
        fr.put("pair_qr_desc", "Adresse, port et PIN en un code");
dict.put("fr", fr);

        // ============ 西班牙语 (es) ============
        Map<String, String> es = new HashMap<>(en);
        es.put("running", "Ejecutando"); es.put("stopped", "Detenido"); es.put("start", "Iniciar"); es.put("stop", "Detener");
        es.put("no_device", "Sin dispositivos, escanea"); es.put("receive_history", "Historial"); es.put("settings", "Ajustes");
        es.put("send", "Enviar"); es.put("receive", "Recibir"); es.put("file", "Archivo"); es.put("media", "Multimedia");
        es.put("folder", "Carpeta"); es.put("app", "App"); es.put("text", "Texto"); es.put("clipboard", "Portapapeles");
        es.put("not_selected", "Sin archivo"); es.put("auto_save", "Guardar auto"); es.put("save_album", "Guardar en álbum");
        es.put("save_history", "Guardar en historial"); es.put("use_pin", "Activar PIN"); es.put("pin_off", "PIN: Inactivo");
        es.put("pin_on", "PIN actual: "); es.put("network", "Red y Automatización"); es.put("web_enable", "Compartir Web");
        es.put("auto_start", "Inicio automático"); es.put("receive_notif", "Vía notificación"); es.put("port", "Puerto");
        es.put("timeout", "Tiempo de búsqueda"); es.put("other", "Otros"); es.put("anim", "Animaciones");
        es.put("set_name", "Nombre del dispositivo"); es.put("backup", "Copia / Restaurar"); es.put("about", "Acerca de WatchSend");
        es.put("language", "Idioma"); es.put("follow_system", "Sistema"); es.put("cancel", "Cancelar");
        es.put("confirm", "Aceptar"); es.put("close", "Cerrar"); es.put("clear", "Limpiar"); es.put("input_ip", "IP manual");
        es.put("input_text", "Enviar texto"); es.put("select_lang", "Seleccionar idioma"); es.put("restart_tip", "Idioma cambiado");
        es.put("add_ip", "Añadir IP"); es.put("cross_net", "Red cruzada"); es.put("auto_whitelist", "Guardar auto desde favoritos");
        es.put("filter_ext_title", "Bloquear extensiones peligrosas"); es.put("manage_acl", "Gestionar lista blanca/negra");
        es.put("cross_net_title", "Transferencia red cruzada"); es.put("cross_net_desc", "No se necesita la misma Wi-Fi, conexión directa del canal geek.");
        es.put("upnp_punch", "Auto UPnP"); es.put("direct_mode", "Modo P2P directo");
        es.put("send_file_title", "Enviar archivo"); es.put("recv_file_title", "Recibir archivo");
        es.put("gen_pin_btn", "Seleccionar archivo y generar PIN"); es.put("input_pin_hint", "Ingrese el PIN de 6 dígitos");
        es.put("connect_recv_btn", "Conectar y recibir");
        es.put("ipv6_local", "IPv6 local: [%s]:53317 (Conexión directa)"); es.put("ipv6_none", "IPv6 local: No encontrada. Solo LAN o túnel");
        es.put("stun_wait", "Sondeo STUN..."); es.put("stun_fail", "Error de STUN (NAT simétrico)");
        es.put("stun_ok", "Dirección pública NAT: "); es.put("stun_probe", "Sonda STUN");
        es.put("stun_tip", "Dirección NAT: Haz clic en la sonda a la derecha"); es.put("advanced_tip", "Consejo pro: Combina con FRP/Ngrok o ZeroTier y rellena la dirección pública generada en Conexión directa.");
        es.put("file_count", "Archivos: %d"); es.put("size_label", "Tamaño: %s"); es.put("unknown_size", "Tamaño desconocido");
        es.put("manage", "Gestionar"); es.put("clear_all", "Borrar todas las listas");
        es.put("view_whitelist", "Ver/Eliminar lista blanca"); es.put("view_blacklist", "Ver/Eliminar lista negra");
        es.put("all_deleted", "Todo borrado"); es.put("export_log", "Exportar registro");
        es.put("input_address", "Ingresar dirección"); es.put("label", "Etiqueta"); es.put("ip_address", "Dirección IP");
                // ---- P1 高频词条 ----
        es.put("general", "General"); es.put("accept", "Aceptar"); es.put("reject", "Rechazar");
        es.put("recv_completed", "Recibido"); es.put("send_completed", "Enviado"); es.put("interrupted", "Interrumpido");
        es.put("unknown_device", "Dispositivo desconocido"); es.put("unknown_file", "Archivo desconocido");
        es.put("save_dir_prefix", "Guardar en: "); es.put("wants_to_send", "Quiere enviarte archivos");
        es.put("receive_request", "Solicitud de recepción"); es.put("service_running", "WatchSend en ejecución");
        es.put("cn_gen_pin_send", "Generar PIN y enviar"); es.put("cn_direct_send", "Envío directo selección");
        es.put("cn_status_packing", "Empaquetando..."); es.put("cn_status_connecting", "Conectando...");
        es.put("cn_status_send_done", "¡Enviado! Esperando al par.");
        es.put("cn_status_recv_done", "¡Recibido! Extraído en Download");
        es.put("cn_pin_invalid", "Ingrese el PIN de 6 dígitos");
        es.put("cn_direct_invalid", "Ingrese IP pública y puerto");
        es.put("manage_list", "Gestión de listas"); es.put("add_files", "Añadir archivos");
        es.put("delete_all", "Eliminar todo"); es.put("select_title", "Seleccionar");
        es.put("select_app", "Elegir app (APK)");
        es.put("dark_mode", "Modo oscuro"); es.put("dynamic_color", "Color dinámico"); es.put("dynamic_color_desc", "Seguir colores del fondo de pantalla"); es.put("modify_pin", "Modificar PIN");
        es.put("https_enable", "Activar HTTPS"); es.put("auto_save", "Guardar auto");
        es.put("save_album", "Guardar en álbum"); es.put("save_history", "Guardar en historial");
        es.put("use_pin", "Activar PIN"); es.put("web_enable", "Compartir Web");
        es.put("auto_start", "Inicio automático"); es.put("receive_notif", "Vía notificación");
        es.put("port", "Puerto"); es.put("timeout", "Tiempo de búsqueda");
        es.put("language", "Idioma"); es.put("anim", "Animaciones");
        es.put("set_name", "Nombre del dispositivo"); es.put("backup", "Copia / Restaurar");
        es.put("about", "Acerca de WatchSend"); es.put("manage_acl", "Gestionar lista blanca/negra");

        es.put("recv_request", "Solicitud de recepción"); es.put("from_device", "Del dispositivo"); es.put("wants_to_send_you", "Quiere enviarte archivos");
        es.put("action", "Acción"); es.put("current_file", "Archivo actual"); es.put("preparing", "Preparando...");
        es.put("transferring", "Transfiriendo..."); es.put("calculating", "Calculando..."); es.put("saved_to_local", "Guardado localmente");
        es.put("transfer_success", "Éxito"); es.put("local_ipv6", "IPv6 local"); es.put("getting", "Obteniendo...");
        es.put("not_probed", "No probado"); es.put("probing", "Probando..."); es.put("nat_addr", "Dirección NAT");
        es.put("input_direct_ip", "IP:Puerto del par"); es.put("selected_prefix", "Seleccionado "); es.put("files_suffix", "archivos\n");
        es.put("select_file_gen_pin", "Elegir archivo y gen. PIN"); es.put("pin_prefix", "PIN: "); es.put("toast_input_ip", "Ingrese IP y puerto del par");
        es.put("toast_input_pin", "Ingrese PIN de 6 dígitos"); es.put("ipv6_not_found", "IPv6 pública no encontrada"); es.put("packing", "Empaquetando...");
        es.put("packed_connecting", "Empaquetado, conectando..."); es.put("sending_prefix", "Enviando... "); es.put("send_done", "¡Enviado!");
        es.put("failed_prefix", "Falló: "); es.put("direct_self", "Falló directo: No se puede conectar a sí mismo."); es.put("preparing_direct", "Preparando directo...");
        es.put("read_failed", "Falló lectura"); es.put("prepare_failed", "Falló preparación"); es.put("direct_sending", "Enviando directo...");
        es.put("sending_percent", "Enviando "); es.put("direct_send_done", "¡Envío directo completado!"); es.put("direct_failed", "Falló directo: ");
        es.put("connecting", "Conectando..."); es.put("receiving_prefix", "Recibiendo... "); es.put("recv_unzipping", "Recibido, extrayendo...");
        es.put("recv_done", "¡Recibido! Guardado en Descargas."); es.put("recv_failed", "Falló recepción: ");
    

        es.put("round_screen_opt", "Opt. pantalla redonda"); es.put("round_screen_opt_desc", "Evitar corte de bordes");
        
        es.put("dark_mode_desc", "Tema blanco/negro"); es.put("transfer_settings", "Transferencia");
        es.put("auto_save_desc", "Aceptar archivos automáticamente"); es.put("auto_whitelist_desc", "Solo dispositivos de lista blanca");
        es.put("save_album_desc", "Guardar en galería"); es.put("save_history_desc", "Guardar historial");
        es.put("use_pin_desc", "Mejorar seguridad"); es.put("https_enable_desc", "Puede afectar a dispositivos antiguos");
        es.put("web_enable_desc", "Transferencia por navegador"); es.put("auto_start_desc", "Ejecutar en segundo plano");
        es.put("receive_notif_desc", "Requiere permiso del sistema"); es.put("port_settings", "Ajustes de puerto");
        es.put("timeout_settings", "Tiempo de búsqueda"); es.put("device_security", "Dispositivo y Seguridad");
        es.put("manage_acl_desc", "Gestionar dispositivos de confianza"); es.put("ui_scale_dialog_title", "Escala de IU");
        es.put("about_title", "Acerca de"); es.put("pin_title_dialog", "Modificar PIN");
        es.put("port_dialog_title", "Puerto"); es.put("timeout_dialog_title", "Tiempo(ms)");
        es.put("filter_dialog_title", "Bloquear extensiones"); es.put("device_name_title", "Nombre del dispositivo");
        es.put("lang_title", "Ajustes de idioma"); es.put("acl_dialog_title", "Lista blanca/negra");
        es.put("whitelist_title", "Lista blanca"); es.put("blacklist_title", "Lista negra");
        es.put("about_desc_watchsend", "Autor: styisme\nAsistido por IA\nMIT License\n\nCompatible con LocalSend v2.2");
    

        es.put("start_service", "Iniciar"); es.put("stop_service", "Detener"); es.put("devices_nearby", "Dispositivos cercanos");
        es.put("no_device_scan", "Sin dispositivos, escanea"); es.put("send_file", "Enviar archivo"); es.put("select_title_desc", "Seleccionar");
        es.put("device", "Dispositivo"); es.put("file", "Archivo"); es.put("media", "Multimedia"); es.put("app", "App");
        es.put("folder", "Carpeta"); es.put("text", "Texto"); es.put("clipboard", "Portapapeles"); es.put("record", "Historial");
        es.put("return_to_devices", "↩ Volver a disp."); es.put("no_record", "Sin registros"); es.put("file_not_found", "Archivo no encontrado");
        es.put("cannot_open", "No se puede abrir"); es.put("no_app", "Sin apps"); es.put("empty_folder", "Carpeta vacía");
        es.put("add_files", "Añadir archivos"); es.put("select_folder_send", ">> [Enviar esta carpeta] <<"); es.put("unknown_file", "Archivo desconocido");
        es.put("files_count_prefix", "Archivos: "); es.put("size_label", "Tamaño: "); es.put("clear_all_files", "Borrar todo");
        es.put("back_prev", "Volver"); es.put("save_to_dir", "Guardar en: "); es.put("ip_prefix", "IP ");
    

        es.put("web_qr", "Web URL"); es.put("web_qr_desc", "Open in PC browser"); es.put("open_file", "Open"); es.put("install_apk", "Install"); es.put("unzip", "Unzip"); es.put("unzipping", "Unzipping..."); es.put("unzip_ok", "Success"); es.put("unzip_fail", "Failed"); es.put("geek_mode", "Geek Mode"); es.put("silent_install", "Silent Install"); es.put("silent_install_desc", "Requires Root/Shizuku"); es.put("share_file", "Share"); es.put("delete_record", "Delete"); es.put("delete_confirm", "Confirm delete?"); es.put("copied_hint", "Copied");
es.put("settings_title", "Ajustes"); es.put("clear_all_files_btn", "Borrar todos los archivos"); es.put("add_whitelist", "Añadir a lista blanca");
        es.put("remove_whitelist", "Quitar de lista blanca"); es.put("add_blacklist", "Añadir a lista negra"); es.put("remove_blacklist", "Quitar de lista negra");
    

        es.put("edit_btn", "Editar"); es.put("add_btn", "+ Añadir");         es.put("files_count_fmt", "%d archivos"); es.put("total_size_fmt", "Total %s"); es.put("swipe_back_toast", "Desliza para volver");
        es.put("selected_files_fmt", "%d archivos seleccionados (%s)");
    

        es.put("low_perf_mode", "Bajo rendimiento"); es.put("low_perf_desc", "Reducir animaciones");
    

        es.put("nearby_devices", "Dispositivos cercanos"); es.put("scan", "Escanear"); es.put("edit", "Editar"); es.put("add", "Añadir");
        es.put("empty_scanning", "Escaneando..."); es.put("add_ip", "Añadir IP"); es.put("no_device_scan", "Sin dispositivos, escanea");
    
es.put("lang_switched", "Idioma cambiado");
es.put("screen_shape", "Forma de pantalla"); es.put("shape_auto", "Detección automática"); es.put("shape_round", "Forzar redonda"); es.put("shape_square", "Forzar cuadrada");
es.put("ui_size", "Tamaño de IU"); es.put("ui_size_small", "Pequeño"); es.put("ui_size_medium", "Mediano"); es.put("ui_size_large", "Grande");
        es.put("dynamic_color", "Color dinámico");
        es.put("dynamic_color_desc", "Seguir colores del fondo de pantalla");
        es.put("web_qr", "Dirección Web");
        es.put("web_qr_desc", "Ingrese esta dirección en el navegador de PC");
        es.put("open_file", "Abrir archivo");
        es.put("install_apk", "Instalar");
        es.put("unzip", "Descomprimir");
        es.put("unzipping", "Descomprimiendo...");
        es.put("unzip_ok", "Descompresión exitosa");
        es.put("unzip_fail", "Error al descomprimir");
        es.put("share_file", "Compartir archivo");
        es.put("delete_record", "Eliminar registro");
        es.put("delete_confirm", "¿Eliminar este registro?");
        es.put("copied_hint", "Copiado al portapapeles");
        es.put("geek_mode", "Modo Geek");
        es.put("silent_install", "Instalación silenciosa");
        es.put("silent_install_desc", "Requiere Root o Shizuku");
es.put("chin_padding", "Relleno inferior"); es.put("chin_padding_desc", "Para relojes redondos con mentón (ej. Moto 360)");
                es.put("theme_mode", "Modo de tema"); es.put("theme_auto", "Seguir sistema"); es.put("theme_light", "Modo claro"); es.put("theme_dark", "Modo oscuro");
        es.put("save_dir_label", "Guardar en: "); es.put("saved_to_dir_toast", "Guardado en Álbum/Descargas");
        es.put("backup_title", "Copia y Restauración"); es.put("backup_export", "Exportar al portapapeles"); es.put("backup_import", "Importar del portapapeles");
        es.put("enter_pin", "Ingrese PIN del receptor"); es.put("pin_incorrect", "PIN incorrecto"); es.put("modify_pin", "Modificar PIN");
        es.put("about_desc", "WatchSend es una herramienta de transferencia de archivos sin convenciones.\n1. Totalmente compatible con el protocolo LAN de LocalSend (Android 2.3+).\n2. Contraseña de 6 dígitos para transferir entre redes.\n3. Conexión directa P2P pública.\nSin servidor, multiplataforma.\n\nGenerado con IA, código abierto: MIT License.");
        es.put("add_favorite", "Añadir a favoritos");
        es.put("added_to_list", "Añadido a la lista");
        es.put("author", "Autor");
        es.put("clipboard_empty", "El portapapeles está vacío");
        es.put("completed", "Completado");
        es.put("contributors", "Colaboradores");
        es.put("copy_fingerprint", "Copiar dirección");
        es.put("day_suffix", "");
        es.put("day_yesterday", "Ayer");
        es.put("device_desktop", "PC");
        es.put("device_details", "Detalles del dispositivo");
        es.put("device_headless", "Servicio");
        es.put("device_mobile", "Móvil");
        es.put("device_server", "Servidor");
        es.put("device_web", "Web");
        es.put("direct_send", "Envío directo");
        es.put("download_share", "Compartir para descarga");
        es.put("download_share_desc", "Los dispositivos de la LAN pueden descargar tus carpetas OldSend vía LocalSend");
        es.put("export_ok", "Exportado");
        es.put("favorite_added", "Añadido a favoritos");
        es.put("favorite_removed", "Eliminado de favoritos");
        es.put("favorites", "Dispositivos favoritos");
        es.put("favorites_empty", "Sin favoritos. Mantén pulsado un dispositivo");
        es.put("fingerprint_label", "Huella");
        es.put("fingerprint_phrase", "Frase de verificación");
        es.put("folder_prefix", "[Carpeta] ");
        es.put("gen_pin_send", "Generar PIN y enviar");
        es.put("import_ok", "Importado");
        es.put("ip_format_error", "Formato de IP inválido");
        es.put("list_empty", "La lista está vacía");
        es.put("log", "Registro");
        es.put("log_empty", "Sin registros");
        es.put("manual_device", "Dispositivo manual");
        es.put("month_suffix", "/");
        es.put("not_set", "Sin definir");
        es.put("protocol_label", "Protocolo");
        es.put("quick_save", "Guardado rápido");
        es.put("quick_save_off", "Preguntar siempre");
        es.put("quick_save_on", "Aceptar todo");
        es.put("quick_save_paired", "Aceptar solo favoritos");
        es.put("receiving_title", "Recibiendo archivo");
        es.put("remaining", "Restante");
        es.put("remark_label", "Alias");
        es.put("remove_favorite", "Quitar de favoritos");
        es.put("removed", "Eliminado");
        es.put("save_fail", "Error al guardar");
        es.put("selected_files", "Archivos seleccionados");
        es.put("send_failed", "Error al enviar");
        es.put("send_n_files", "Enviar %1 archivo(s)");
        es.put("sending_title", "Enviando archivo");
        es.put("service_ready", "Transferencia LAN lista, toca para volver");
        es.put("speed", "Velocidad");
        es.put("total_progress", "Progreso");
        es.put("voice_input", "🎤 Voz");
        es.put("voice_unsupported", "Entrada de voz no compatible");
        es.put("year_suffix", "/");
        es.put("resend", "Reenviar"); es.put("choose_device_to_send", "Toca un dispositivo para enviar");
        es.put("idle_stop_server", "Pausar servicio en reposo"); es.put("idle_stop_server_desc", "Detiene la escucha 3 min después de apagar la pantalla para ahorrar batería; se reanuda al encenderla. Puede perder envíos entrantes");
        es.put("swipe_back", "Activar retroceso interno"); es.put("swipe_back_desc", "Activado: se bloquea el retroceso del sistema y se usa el gesto dentro de la app. Desactivado: vuelve el retroceso del sistema y el gesto no se intercepta");
        es.put("auto_wifi", "Inicio automático por Wi-Fi");
        es.put("auto_wifi_desc", "Empieza a escuchar en una red recordada y se pausa al salir");
        es.put("auto_wifi_list", "Redes Wi-Fi recordadas");
        es.put("battery_stop", "Pausar con batería baja");
        es.put("battery_stop_desc", "Se detiene por debajo del 15 % sin carga");
        es.put("compress_image", "Comprimir imágenes antes de enviar");
        es.put("compress_image_desc", "Reducir imágenes de más de 720 px");
        es.put("send_all_devices", "Enviar a todos los dispositivos");
        es.put("slow_mode", "Modo lento");
        es.put("slow_mode_desc", "Limitar la transferencia a 1,5 MB/s para reducir calor y consumo");
        es.put("quiet_hours", "Horas silenciosas");
        es.put("quiet_hours_desc", "Pausa la recepción en ese horario y se reanuda sola");
        es.put("quiet_start", "Silencio desde");
        es.put("quiet_end", "Silencio hasta");
        es.put("service_guard", "Vigilancia del servicio");
        es.put("service_guard_desc", "Reinicia el servicio si el sistema lo cierra (comprueba cada ~15 min)");
        es.put("low_space_refused", "Espacio insuficiente, recepción rechazada");
        es.put("resend_queue", "Pendiente de reenvío");
        es.put("resend_queue_fmt", "%d archivo(s) fallaron la última vez. ¿Reenviar ahora?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        es.put("pause", "Pausar");
        es.put("resume", "Reanudar");
        es.put("recv_location", "Ubicación");
        es.put("recv_loc_auto", "Automático");
        es.put("recv_loc_received", "Bandeja unificada");
        es.put("recv_loc_album", "Guardar en álbum");
        es.put("recv_by_date", "Separar por fecha");
        es.put("recv_by_date_desc", "Guardar por fecha de recepción");
        es.put("received_files", "Archivos recibidos");
        es.put("received_empty", "Aún no hay archivos");
        es.put("delete", "Eliminar");
        es.put("delete_confirm", "¿Eliminar este archivo?");
        es.put("clear_all_confirm", "¿Borrar todos los recibidos? Irreversible");
        es.put("battery_opt", "Optimización de batería");
        es.put("battery_opt_on", "Ya excluido");
        es.put("battery_opt_off", "Añadir en ajustes");
        // 1.13.0 配对二维码
        es.put("pair_qr", "QR de emparejamiento");
        es.put("pair_qr_desc", "Dirección, puerto y PIN en un código");
dict.put("es", es);

        // ============ 俄语 (ru) ============
        Map<String, String> ru = new HashMap<>(en);
        ru.put("running", "Работает"); ru.put("stopped", "Остановлен"); ru.put("start", "Старт"); ru.put("stop", "Стоп");
        ru.put("no_device", "Нет устройств, сканируйте"); ru.put("receive_history", "История"); ru.put("settings", "Настройки");
        ru.put("send", "Отправить"); ru.put("receive", "Получить"); ru.put("file", "Файл"); ru.put("media", "Медиа");
        ru.put("folder", "Папка"); ru.put("app", "Прил."); ru.put("text", "Текст"); ru.put("clipboard", "Буфер");
        ru.put("not_selected", "Файл не выбран"); ru.put("auto_save", "Автосохранение"); ru.put("save_album", "В альбом");
        ru.put("save_history", "В историю"); ru.put("use_pin", "Включить PIN"); ru.put("pin_off", "PIN: Выкл");
        ru.put("pin_on", "Текущий PIN: "); ru.put("network", "Сеть и Автоматизация"); ru.put("web_enable", "Веб-обмен");
        ru.put("auto_start", "Автозапуск"); ru.put("receive_notif", "Через уведомление"); ru.put("port", "Порт");
        ru.put("timeout", "Таймаут поиска"); ru.put("other", "Другое"); ru.put("anim", "Анимации");
        ru.put("set_name", "Имя устройства"); ru.put("backup", "Резервная копия"); ru.put("about", "О WatchSend");
        ru.put("language", "Язык"); ru.put("follow_system", "Системный"); ru.put("cancel", "Отмена");
        ru.put("confirm", "ОК"); ru.put("close", "Закрыть"); ru.put("clear", "Очистить"); ru.put("input_ip", "Ввести IP");
        ru.put("input_text", "Отправить текст"); ru.put("select_lang", "Выбрать язык"); ru.put("restart_tip", "Язык изменен");
        ru.put("add_ip", "Добавить IP"); ru.put("cross_net", "Кросс-сеть"); ru.put("auto_whitelist", "Автосохранение из избранного");
        ru.put("filter_ext_title", "Блокировать опасные расширения"); ru.put("manage_acl", "Управление белым/черным списком");
        ru.put("cross_net_title", "Кросс-сетевая передача"); ru.put("cross_net_desc", "Не нужно подключаться к тому же Wi-Fi, прямое подключение гик-канала.");
        ru.put("upnp_punch", "Авто UPnP"); ru.put("direct_mode", "Прямой режим P2P");
        ru.put("send_file_title", "Отправить файл"); ru.put("recv_file_title", "Получить файл");
        ru.put("gen_pin_btn", "Выбрать файл и сгенерировать PIN"); ru.put("input_pin_hint", "Введите 6-значный PIN");
        ru.put("connect_recv_btn", "Подключиться и получить");
        ru.put("ipv6_local", "Локальный IPv6: [%s]:53317 (Прямое подключение)"); ru.put("ipv6_none", "Локальный IPv6: Не найден. Только LAN или туннель");
        ru.put("stun_wait", "STUN-зондирование..."); ru.put("stun_fail", "Ошибка STUN (Симметричный NAT)");
        ru.put("stun_ok", "Публичный адрес NAT: "); ru.put("stun_probe", "STUN-зонд");
        ru.put("stun_tip", "Адрес NAT: Нажмите на зонд справа"); ru.put("advanced_tip", "Совет профи: Объедините с FRP/Ngrok или ZeroTier и введите сгенерированный публичный адрес в Прямое подключение.");
        ru.put("file_count", "Файлы: %d"); ru.put("size_label", "Размер: %s"); ru.put("unknown_size", "Неизвестный размер");
        ru.put("manage", "Управление"); ru.put("clear_all", "Очистить все списки");
        ru.put("view_whitelist", "Просмотр/Удаление белого списка"); ru.put("view_blacklist", "Просмотр/Удаление черного списка");
        ru.put("all_deleted", "Все очищено"); ru.put("export_log", "Экспорт журнала");
        ru.put("input_address", "Введите адрес"); ru.put("label", "Метка"); ru.put("ip_address", "IP-адрес");
                // ---- P1 高频词条 ----
        ru.put("general", "Общие"); ru.put("accept", "Принять"); ru.put("reject", "Отклонить");
        ru.put("recv_completed", "Получено"); ru.put("send_completed", "Отправлено"); ru.put("interrupted", "Прервано");
        ru.put("unknown_device", "Неизвестное устройство"); ru.put("unknown_file", "Неизвестный файл");
        ru.put("save_dir_prefix", "Сохранить в: "); ru.put("wants_to_send", "Хочет отправить тебе файлы");
        ru.put("receive_request", "Запрос на получение файла"); ru.put("service_running", "WatchSend работает");
        ru.put("cn_gen_pin_send", "Создать PIN и отправить"); ru.put("cn_direct_send", "Прямая отправка выбранного");
        ru.put("cn_status_packing", "Упаковка файлов..."); ru.put("cn_status_connecting", "Подключение...");
        ru.put("cn_status_send_done", "Отправлено! Ждём получателя.");
        ru.put("cn_status_recv_done", "Получено! Распаковано в Download");
        ru.put("cn_pin_invalid", "Введите 6-значный PIN");
        ru.put("cn_direct_invalid", "Введите публичный IP и порт");
        ru.put("manage_list", "Управление списками"); ru.put("add_files", "Добавить файлы");
        ru.put("delete_all", "Удалить всё"); ru.put("select_title", "Выбрать");
        ru.put("select_app", "Выбрать приложение (APK)");
        ru.put("dark_mode", "Темная тема"); ru.put("dynamic_color", "Динамический цвет"); ru.put("dynamic_color_desc", "Следовать цветам обоев системы"); ru.put("modify_pin", "Изменить PIN");
        ru.put("https_enable", "Включить HTTPS"); ru.put("auto_save", "Автосохранение");
        ru.put("save_album", "В альбом"); ru.put("save_history", "В историю");
        ru.put("use_pin", "Включить PIN"); ru.put("web_enable", "Веб-обмен");
        ru.put("auto_start", "Автозапуск"); ru.put("receive_notif", "Через уведомление");
        ru.put("port", "Порт"); ru.put("timeout", "Таймаут поиска");
        ru.put("language", "Язык"); ru.put("anim", "Анимации");
        ru.put("set_name", "Имя устройства"); ru.put("backup", "Резервная копия");
        ru.put("about", "О WatchSend"); ru.put("manage_acl", "Управление белым/черным списком");

        ru.put("recv_request", "Запрос на получение"); ru.put("from_device", "От устройства"); ru.put("wants_to_send_you", "Хочет отправить тебе файлы");
        ru.put("action", "Действие"); ru.put("current_file", "Текущий файл"); ru.put("preparing", "Подготовка...");
        ru.put("transferring", "Передача..."); ru.put("calculating", "Вычисление..."); ru.put("saved_to_local", "Сохранено локально");
        ru.put("transfer_success", "Успех"); ru.put("local_ipv6", "Локальный IPv6"); ru.put("getting", "Получение...");
        ru.put("not_probed", "Не проверено"); ru.put("probing", "Проверка..."); ru.put("nat_addr", "Адрес NAT");
        ru.put("input_direct_ip", "IP:Порт пира"); ru.put("selected_prefix", "Выбрано "); ru.put("files_suffix", "файлов\n");
        ru.put("select_file_gen_pin", "Выбрать файл и создать PIN"); ru.put("pin_prefix", "PIN: "); ru.put("toast_input_ip", "Введите IP и порт пира");
        ru.put("toast_input_pin", "Введите 6-значный PIN"); ru.put("ipv6_not_found", "Публичный IPv6 не найден"); ru.put("packing", "Упаковка файлов...");
        ru.put("packed_connecting", "Упаковано, подключение..."); ru.put("sending_prefix", "Отправка... "); ru.put("send_done", "Отправлено!");
        ru.put("failed_prefix", "Ошибка: "); ru.put("direct_self", "Ошибка: Нельзя подключиться к себе."); ru.put("preparing_direct", "Подготовка прямого подключения...");
        ru.put("read_failed", "Ошибка чтения"); ru.put("prepare_failed", "Ошибка подготовки"); ru.put("direct_sending", "Прямая отправка...");
        ru.put("sending_percent", "Отправка "); ru.put("direct_send_done", "Прямая отправка завершена!"); ru.put("direct_failed", "Ошибка прямого подключения: ");
        ru.put("connecting", "Подключение..."); ru.put("receiving_prefix", "Получение... "); ru.put("recv_unzipping", "Получено, распаковка...");
        ru.put("recv_done", "Получено! Сохранено в Загрузки."); ru.put("recv_failed", "Ошибка получения: ");
    

        ru.put("round_screen_opt", "Опт. круглого экрана"); ru.put("round_screen_opt_desc", "Предотвратить обрезку краев");
        
        ru.put("dark_mode_desc", "Черно-белая тема"); ru.put("transfer_settings", "Передача");
        ru.put("auto_save_desc", "Автоматически принимать"); ru.put("auto_whitelist_desc", "Только из белого списка");
        ru.put("save_album_desc", "Сохранить в галерею"); ru.put("save_history_desc", "Записывать историю");
        ru.put("use_pin_desc", "Повысить безопасность"); ru.put("https_enable_desc", "Может повлиять на старые устройства");
        ru.put("web_enable_desc", "Передача через браузер"); ru.put("auto_start_desc", "Работать в фоне");
        ru.put("receive_notif_desc", "Требуется разрешение"); ru.put("port_settings", "Настройки порта");
        ru.put("timeout_settings", "Таймаут поиска"); ru.put("device_security", "Устройство и безопасность");
        ru.put("manage_acl_desc", "Управление доверенными устройствами"); ru.put("ui_scale_dialog_title", "Масштаб UI");
        ru.put("about_title", "О программе"); ru.put("pin_title_dialog", "Изменить PIN");
        ru.put("port_dialog_title", "Порт"); ru.put("timeout_dialog_title", "Таймаут(мс)");
        ru.put("filter_dialog_title", "Блокировать расширения"); ru.put("device_name_title", "Имя устройства");
        ru.put("lang_title", "Настройки языка"); ru.put("acl_dialog_title", "Белый/Черный список");
        ru.put("whitelist_title", "Белый список"); ru.put("blacklist_title", "Черный список");
        ru.put("about_desc_watchsend", "Автор: styisme\nС поддержкой ИИ\nMIT License\n\nСовместимо с LocalSend v2.2");
    

        ru.put("start_service", "Старт"); ru.put("stop_service", "Стоп"); ru.put("devices_nearby", "Устройства рядом");
        ru.put("no_device_scan", "Нет устройств, сканируйте"); ru.put("send_file", "Отправить файл"); ru.put("select_title_desc", "Выбрать контент");
        ru.put("device", "Устройство"); ru.put("file", "Файл"); ru.put("media", "Медиа"); ru.put("app", "Прил.");
        ru.put("folder", "Папка"); ru.put("text", "Текст"); ru.put("clipboard", "Буфер"); ru.put("record", "История");
        ru.put("return_to_devices", "↩ К устройствам"); ru.put("no_record", "Нет записей"); ru.put("file_not_found", "Файл не найден");
        ru.put("cannot_open", "Не удается открыть"); ru.put("no_app", "Нет приложений"); ru.put("empty_folder", "Пустая папка");
        ru.put("add_files", "Добавить файлы"); ru.put("select_folder_send", ">> [Отправить эту папку] <<"); ru.put("unknown_file", "Неизвестный файл");
        ru.put("files_count_prefix", "Файлы: "); ru.put("size_label", "Размер: "); ru.put("clear_all_files", "Удалить всё");
        ru.put("back_prev", "Назад"); ru.put("save_to_dir", "Сохранить в: "); ru.put("ip_prefix", "IP ");
    

        ru.put("web_qr", "Web URL"); ru.put("web_qr_desc", "Open in PC browser"); ru.put("open_file", "Open"); ru.put("install_apk", "Install"); ru.put("unzip", "Unzip"); ru.put("unzipping", "Unzipping..."); ru.put("unzip_ok", "Success"); ru.put("unzip_fail", "Failed"); ru.put("geek_mode", "Geek Mode"); ru.put("silent_install", "Silent Install"); ru.put("silent_install_desc", "Requires Root/Shizuku"); ru.put("share_file", "Share"); ru.put("delete_record", "Delete"); ru.put("delete_confirm", "Confirm delete?"); ru.put("copied_hint", "Copied");
ru.put("settings_title", "Настройки"); ru.put("clear_all_files_btn", "Очистить все файлы"); ru.put("add_whitelist", "В белый список");
        ru.put("remove_whitelist", "Из белого списка"); ru.put("add_blacklist", "В черный список"); ru.put("remove_blacklist", "Из черного списка");
    

        ru.put("edit_btn", "Изменить"); ru.put("add_btn", "+ Добавить");         ru.put("files_count_fmt", "%d файлов"); ru.put("total_size_fmt", "Всего %s"); ru.put("swipe_back_toast", "Свайп для возврата");
        ru.put("selected_files_fmt", "Выбрано %d файлов (%s)");
    

        ru.put("low_perf_mode", "Низкая производительность"); ru.put("low_perf_desc", "Меньше анимаций");
    

        ru.put("nearby_devices", "Устройства рядом"); ru.put("scan", "Сканировать"); ru.put("edit", "Изменить"); ru.put("add", "Добавить");
        ru.put("empty_scanning", "Сканирование..."); ru.put("add_ip", "Добавить IP"); ru.put("no_device_scan", "Нет устройств, сканируйте");
    
ru.put("lang_switched", "Язык изменен");
ru.put("screen_shape", "Форма экрана"); ru.put("shape_auto", "Авто-определение"); ru.put("shape_round", "Круглый принудительно"); ru.put("shape_square", "Квадратный принудительно");
ru.put("ui_size", "Размер интерфейса"); ru.put("ui_size_small", "Маленький"); ru.put("ui_size_medium", "Средний"); ru.put("ui_size_large", "Большой");
        ru.put("dynamic_color", "Динамический цвет");
        ru.put("dynamic_color_desc", "Следовать цветам обоев системы");
        ru.put("web_qr", "Веб-адрес");
        ru.put("web_qr_desc", "Введите этот адрес в браузере ПК");
        ru.put("open_file", "Открыть файл");
        ru.put("install_apk", "Установить");
        ru.put("unzip", "Распаковать");
        ru.put("unzipping", "Распаковка...");
        ru.put("unzip_ok", "Успешно распаковано");
        ru.put("unzip_fail", "Ошибка распаковки");
        ru.put("share_file", "Поделиться файлом");
        ru.put("delete_record", "Удалить запись");
        ru.put("delete_confirm", "Удалить эту запись?");
        ru.put("copied_hint", "Скопировано в буфер обмена");
        ru.put("geek_mode", "Гик-режим");
        ru.put("silent_install", "Тихая установка");
        ru.put("silent_install_desc", "Требуется Root или Shizuku");
ru.put("chin_padding", "Отступ снизу"); ru.put("chin_padding_desc", "Для круглых часов с подбородком (например, Moto 360)");
                ru.put("theme_mode", "Режим темы"); ru.put("theme_auto", "Следовать системе"); ru.put("theme_light", "Светлая тема"); ru.put("theme_dark", "Темная тема");
        ru.put("save_dir_label", "Сохранить в: "); ru.put("saved_to_dir_toast", "Сохранено в Альбом/Загрузки");
        ru.put("backup_title", "Резервное копирование"); ru.put("backup_export", "Экспорт в буфер"); ru.put("backup_import", "Импорт из буфера");
        ru.put("enter_pin", "Введите PIN получателя"); ru.put("pin_incorrect", "Неверный PIN"); ru.put("modify_pin", "Изменить PIN");
        ru.put("about_desc", "WatchSend — инструмент передачи файлов без условностей.\n1. Полная совместимость с LAN-протоколом LocalSend (Android 2.3+).\n2. Собственный 6-значный пароль для передачи между сетями.\n3. Прямое публичное P2P-соединение.\nБез сервера, кроссплатформенно.\n\nСоздано с помощью ИИ, открытый код: MIT License.");
        ru.put("add_favorite", "В избранное");
        ru.put("added_to_list", "Добавлено в список");
        ru.put("author", "Автор");
        ru.put("clipboard_empty", "Буфер обмена пуст");
        ru.put("completed", "Готово");
        ru.put("contributors", "Участники");
        ru.put("copy_fingerprint", "Копировать адрес");
        ru.put("day_suffix", "");
        ru.put("day_yesterday", "Вчера");
        ru.put("device_desktop", "ПК");
        ru.put("device_details", "Сведения об устройстве");
        ru.put("device_headless", "Служба");
        ru.put("device_mobile", "Телефон");
        ru.put("device_server", "Сервер");
        ru.put("device_web", "Веб");
        ru.put("direct_send", "Прямая отправка");
        ru.put("download_share", "Общий доступ к скачиванию");
        ru.put("download_share_desc", "Устройства в LAN могут скачивать папки OldSend через LocalSend");
        ru.put("export_ok", "Экспортировано");
        ru.put("favorite_added", "Добавлено в избранное");
        ru.put("favorite_removed", "Удалено из избранного");
        ru.put("favorites", "Избранные устройства");
        ru.put("favorites_empty", "Избранного нет. Удерживайте устройство");
        ru.put("fingerprint_label", "Отпечаток");
        ru.put("fingerprint_phrase", "Фраза для сверки");
        ru.put("folder_prefix", "[Папка] ");
        ru.put("gen_pin_send", "Создать PIN и отправить");
        ru.put("import_ok", "Импортировано");
        ru.put("ip_format_error", "Неверный формат IP");
        ru.put("list_empty", "Список пуст");
        ru.put("log", "Журнал");
        ru.put("log_empty", "Записей нет");
        ru.put("manual_device", "Устройство вручную");
        ru.put("month_suffix", ".");
        ru.put("not_set", "Не задано");
        ru.put("protocol_label", "Протокол");
        ru.put("quick_save", "Быстрое сохранение");
        ru.put("quick_save_off", "Спрашивать всегда");
        ru.put("quick_save_on", "Принимать всё");
        ru.put("quick_save_paired", "Принимать только избранные");
        ru.put("receiving_title", "Получение файла");
        ru.put("remaining", "Осталось");
        ru.put("remark_label", "Псевдоним");
        ru.put("remove_favorite", "Убрать из избранного");
        ru.put("removed", "Удалено");
        ru.put("save_fail", "Не удалось сохранить");
        ru.put("selected_files", "Выбранные файлы");
        ru.put("send_failed", "Отправка не удалась");
        ru.put("send_n_files", "Отправить %1 файл(ов)");
        ru.put("sending_title", "Отправка файла");
        ru.put("service_ready", "Передача в LAN готова, нажмите для возврата");
        ru.put("speed", "Скорость");
        ru.put("total_progress", "Прогресс");
        ru.put("voice_input", "🎤 Голос");
        ru.put("voice_unsupported", "Голосовой ввод не поддерживается");
        ru.put("year_suffix", " г.");
        ru.put("resend", "Отправить снова"); ru.put("choose_device_to_send", "Нажмите на устройство для отправки");
        ru.put("idle_stop_server", "Пауза службы в простое"); ru.put("idle_stop_server_desc", "Прекращает прослушивание через 3 мин после выключения экрана для экономии; возобновляется при включении. Входящие отправки могут быть пропущены");
        ru.put("swipe_back", "Включить возврат в приложении"); ru.put("swipe_back_desc", "Вкл.: системный возврат блокируется, назад — свайпом внутри приложения. Выкл.: системный возврат работает, свайп не перехватывается");
        ru.put("auto_wifi", "Автозапуск по Wi-Fi");
        ru.put("auto_wifi_desc", "Начинает слушать в запомненной сети, при выходе пауза");
        ru.put("auto_wifi_list", "Запомненные сети Wi-Fi");
        ru.put("battery_stop", "Пауза при низком заряде");
        ru.put("battery_stop_desc", "Останавливается ниже 15% без зарядки");
        ru.put("compress_image", "Сжимать изображения перед отправкой");
        ru.put("compress_image_desc", "Уменьшать изображения больше 720 px");
        ru.put("send_all_devices", "Отправить всем устройствам");
        ru.put("slow_mode", "Медленный режим");
        ru.put("slow_mode_desc", "Ограничить передачу 1,5 МБ/с, чтобы снизить нагрев и расход");
        ru.put("quiet_hours", "Тихие часы");
        ru.put("quiet_hours_desc", "Приём приостанавливается в заданное время и включается автоматически");
        ru.put("quiet_start", "Тихо с");
        ru.put("quiet_end", "Тихо до");
        ru.put("service_guard", "Сторож службы");
        ru.put("service_guard_desc", "Перезапускает службу, если система её завершила (проверка примерно раз в 15 мин)");
        ru.put("low_space_refused", "Недостаточно места, приём отклонён");
        ru.put("resend_queue", "Ожидают повторной отправки");
        ru.put("resend_queue_fmt", "%d файл(ов) не удалось отправить. Отправить снова?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        ru.put("pause", "Пауза");
        ru.put("resume", "Продолжить");
        ru.put("recv_location", "Место сохранения");
        ru.put("recv_loc_auto", "Автоматически");
        ru.put("recv_loc_received", "Единая папка");
        ru.put("recv_loc_album", "Сохранять в галерею");
        ru.put("recv_by_date", "По датам");
        ru.put("recv_by_date_desc", "Раскладывать по дате получения");
        ru.put("received_files", "Полученные файлы");
        ru.put("received_empty", "Пока ничего не получено");
        ru.put("delete", "Удалить");
        ru.put("delete_confirm", "Удалить этот файл?");
        ru.put("clear_all_confirm", "Удалить все полученные файлы? Необратимо");
        ru.put("battery_opt", "Оптимизация батареи");
        ru.put("battery_opt_on", "Уже в списке");
        ru.put("battery_opt_off", "Добавить в настройках");
        // 1.13.0 配对二维码
        ru.put("pair_qr", "QR для сопряжения");
        ru.put("pair_qr_desc", "Адрес, порт и PIN в одном коде");
dict.put("ru", ru);

        // ============ 葡萄牙语 (pt) ============
        Map<String, String> pt = new HashMap<>(en);
        pt.put("running", "Rodando"); pt.put("stopped", "Parado"); pt.put("start", "Iniciar"); pt.put("stop", "Parar");
        pt.put("no_device", "Nenhum dispositivo, escaneie"); pt.put("receive_history", "Histórico"); pt.put("settings", "Configurações");
        pt.put("send", "Enviar"); pt.put("receive", "Receber"); pt.put("file", "Arquivo"); pt.put("media", "Mídia");
        pt.put("folder", "Pasta"); pt.put("app", "App"); pt.put("text", "Texto"); pt.put("clipboard", "Área de transferência");
        pt.put("not_selected", "Nenhum arquivo"); pt.put("auto_save", "Salvar auto"); pt.put("save_album", "Salvar no álbum");
        pt.put("save_history", "Salvar no histórico"); pt.put("use_pin", "Ativar PIN"); pt.put("pin_off", "PIN: Inativo");
        pt.put("pin_on", "PIN atual: "); pt.put("network", "Rede e Automação"); pt.put("web_enable", "Compartilhar Web");
        pt.put("auto_start", "Início automático"); pt.put("receive_notif", "Via notificação"); pt.put("port", "Porta");
        pt.put("timeout", "Tempo de busca"); pt.put("other", "Outros"); pt.put("anim", "Animações");
        pt.put("set_name", "Nome do dispositivo"); pt.put("backup", "Backup / Restaurar"); pt.put("about", "Sobre o WatchSend");
        pt.put("language", "Idioma"); pt.put("follow_system", "Sistema"); pt.put("cancel", "Cancelar");
        pt.put("confirm", "OK"); pt.put("close", "Fechar"); pt.put("clear", "Limpar"); pt.put("input_ip", "IP manual");
        pt.put("input_text", "Enviar texto"); pt.put("select_lang", "Selecionar idioma"); pt.put("restart_tip", "Idioma alterado");
        pt.put("add_ip", "Adicionar IP"); pt.put("cross_net", "Rede cruzada"); pt.put("auto_whitelist", "Salvar auto dos favoritos");
        pt.put("filter_ext_title", "Bloquear extensões perigosas"); pt.put("manage_acl", "Gerenciar lista branca/negra");
        pt.put("cross_net_title", "Transferência de rede cruzada"); pt.put("cross_net_desc", "Não precisa do mesmo Wi-Fi, conexão direta do canal geek.");
        pt.put("upnp_punch", "Auto UPnP"); pt.put("direct_mode", "Modo P2P direto");
        pt.put("send_file_title", "Enviar arquivo"); pt.put("recv_file_title", "Receber arquivo");
        pt.put("gen_pin_btn", "Selecionar arquivo e gerar PIN"); pt.put("input_pin_hint", "Digite o PIN de 6 dígitos");
        pt.put("connect_recv_btn", "Conectar e receber");
        pt.put("ipv6_local", "IPv6 local: [%s]:53317 (Conexão direta)"); pt.put("ipv6_none", "IPv6 local: Não encontrado. Apenas LAN ou túnel");
        pt.put("stun_wait", "Sondagem STUN..."); pt.put("stun_fail", "Falha STUN (NAT simétrico)");
        pt.put("stun_ok", "Endereço público NAT: "); pt.put("stun_probe", "Sonda STUN");
        pt.put("stun_tip", "Endereço NAT: Clique na sonda à direita"); pt.put("advanced_tip", "Dica pro: Combine com FRP/Ngrok ou ZeroTier e insira o endereço público gerado em Conexão direta.");
        pt.put("file_count", "Arquivos: %d"); pt.put("size_label", "Tamanho: %s"); pt.put("unknown_size", "Tamanho desconhecido");
        pt.put("manage", "Gerenciar"); pt.put("clear_all", "Limpar todas as listas");
        pt.put("view_whitelist", "Ver/Remover lista branca"); pt.put("view_blacklist", "Ver/Remover lista negra");
        pt.put("all_deleted", "Tudo limpo"); pt.put("export_log", "Exportar log");
        pt.put("input_address", "Digite o endereço"); pt.put("label", "Rótulo"); pt.put("ip_address", "Endereço IP");
                // ---- P1 高频词条 ----
        pt.put("general", "Geral"); pt.put("accept", "Aceitar"); pt.put("reject", "Rejeitar");
        pt.put("recv_completed", "Recebido"); pt.put("send_completed", "Enviado"); pt.put("interrupted", "Interrompido");
        pt.put("unknown_device", "Dispositivo desconhecido"); pt.put("unknown_file", "Arquivo desconhecido");
        pt.put("save_dir_prefix", "Salvar em: "); pt.put("wants_to_send", "Quer te enviar arquivos");
        pt.put("receive_request", "Pedido de recebimento"); pt.put("service_running", "WatchSend em execução");
        pt.put("cn_gen_pin_send", "Gerar PIN e enviar"); pt.put("cn_direct_send", "Envio direto seleção");
        pt.put("cn_status_packing", "Empacotando..."); pt.put("cn_status_connecting", "Conectando...");
        pt.put("cn_status_send_done", "Enviado! Aguardando o par.");
        pt.put("cn_status_recv_done", "Recebido! Extraído em Download");
        pt.put("cn_pin_invalid", "Digite o PIN de 6 dígitos");
        pt.put("cn_direct_invalid", "Digite o IP público e a porta");
        pt.put("manage_list", "Gerenciar listas"); pt.put("add_files", "Adicionar arquivos");
        pt.put("delete_all", "Excluir tudo"); pt.put("select_title", "Selecionar");
        pt.put("select_app", "Escolher app (APK)");
        pt.put("dark_mode", "Modo escuro"); pt.put("dynamic_color", "Cor dinâmica"); pt.put("dynamic_color_desc", "Seguir cores do papel de parede"); pt.put("modify_pin", "Modificar PIN");
        pt.put("https_enable", "Ativar HTTPS"); pt.put("auto_save", "Salvar auto");
        pt.put("save_album", "Salvar no álbum"); pt.put("save_history", "Salvar no histórico");
        pt.put("use_pin", "Ativar PIN"); pt.put("web_enable", "Compartilhar Web");
        pt.put("auto_start", "Início automático"); pt.put("receive_notif", "Via notificação");
        pt.put("port", "Porta"); pt.put("timeout", "Tempo de busca");
        pt.put("language", "Idioma"); pt.put("anim", "Animações");
        pt.put("set_name", "Nome do dispositivo"); pt.put("backup", "Backup / Restaurar");
        pt.put("about", "Sobre o WatchSend"); pt.put("manage_acl", "Gerenciar lista branca/negra");

        pt.put("recv_request", "Pedido de recebimento"); pt.put("from_device", "Do dispositivo"); pt.put("wants_to_send_you", "Quer te enviar arquivos");
        pt.put("action", "Ação"); pt.put("current_file", "Arquivo atual"); pt.put("preparing", "Preparando...");
        pt.put("transferring", "Transferindo..."); pt.put("calculating", "Calculando..."); pt.put("saved_to_local", "Salvo localmente");
        pt.put("transfer_success", "Sucesso"); pt.put("local_ipv6", "IPv6 local"); pt.put("getting", "Obtendo...");
        pt.put("not_probed", "Não sondado"); pt.put("probing", "Sondando..."); pt.put("nat_addr", "Endereço NAT");
        pt.put("input_direct_ip", "IP:Porta do par"); pt.put("selected_prefix", "Selecionado "); pt.put("files_suffix", "arquivos\n");
        pt.put("select_file_gen_pin", "Escolher arquivo e gerar PIN"); pt.put("pin_prefix", "PIN: "); pt.put("toast_input_ip", "Digite o IP e a porta do par");
        pt.put("toast_input_pin", "Digite o PIN de 6 dígitos"); pt.put("ipv6_not_found", "IPv6 pública não encontrada"); pt.put("packing", "Empacotando...");
        pt.put("packed_connecting", "Empacotado, conectando..."); pt.put("sending_prefix", "Enviando... "); pt.put("send_done", "Enviado!");
        pt.put("failed_prefix", "Falhou: "); pt.put("direct_self", "Falha direta: Não é possível conectar a si mesmo."); pt.put("preparing_direct", "Preparando direto...");
        pt.put("read_failed", "Falha na leitura"); pt.put("prepare_failed", "Falha na preparação"); pt.put("direct_sending", "Enviando direto...");
        pt.put("sending_percent", "Enviando "); pt.put("direct_send_done", "Envio direto concluído!"); pt.put("direct_failed", "Falha direta: ");
        pt.put("connecting", "Conectando..."); pt.put("receiving_prefix", "Recebendo... "); pt.put("recv_unzipping", "Recebido, extraindo...");
        pt.put("recv_done", "Recebido! Salvo em Downloads."); pt.put("recv_failed", "Falha no recebimento: ");
    

        pt.put("round_screen_opt", "Otim. tela redonda"); pt.put("round_screen_opt_desc", "Evitar corte de bordas");
        
        pt.put("dark_mode_desc", "Tema preto/branco"); pt.put("transfer_settings", "Transferência");
        pt.put("auto_save_desc", "Aceitar automaticamente"); pt.put("auto_whitelist_desc", "Apenas dispositivos da lista branca");
        pt.put("save_album_desc", "Salvar na galeria"); pt.put("save_history_desc", "Registrar histórico");
        pt.put("use_pin_desc", "Aumentar segurança"); pt.put("https_enable_desc", "Pode afetar dispositivos antigos");
        pt.put("web_enable_desc", "Transferência via navegador"); pt.put("auto_start_desc", "Executar em segundo plano");
        pt.put("receive_notif_desc", "Requer permissão do sistema"); pt.put("port_settings", "Configurações de porta");
        pt.put("timeout_settings", "Tempo de busca"); pt.put("device_security", "Dispositivo e Segurança");
        pt.put("manage_acl_desc", "Gerenciar dispositivos confiáveis"); pt.put("ui_scale_dialog_title", "Escala da UI");
        pt.put("about_title", "Sobre"); pt.put("pin_title_dialog", "Modificar PIN");
        pt.put("port_dialog_title", "Porta"); pt.put("timeout_dialog_title", "Tempo(ms)");
        pt.put("filter_dialog_title", "Bloquear extensões"); pt.put("device_name_title", "Nome do dispositivo");
        pt.put("lang_title", "Configurações de idioma"); pt.put("acl_dialog_title", "Lista branca/negra");
        pt.put("whitelist_title", "Lista branca"); pt.put("blacklist_title", "Lista negra");
        pt.put("about_desc_watchsend", "Autor: styisme\nAssistido por IA\nMIT License\n\nCompatível com LocalSend v2.2");
    

        pt.put("start_service", "Iniciar"); pt.put("stop_service", "Parar"); pt.put("devices_nearby", "Dispositivos próximos");
        pt.put("no_device_scan", "Nenhum dispositivo, escaneie"); pt.put("send_file", "Enviar arquivo"); pt.put("select_title_desc", "Selecionar");
        pt.put("device", "Dispositivo"); pt.put("file", "Arquivo"); pt.put("media", "Mídia"); pt.put("app", "App");
        pt.put("folder", "Pasta"); pt.put("text", "Texto"); pt.put("clipboard", "Área de transf."); pt.put("record", "Histórico");
        pt.put("return_to_devices", "↩ Voltar aos disp."); pt.put("no_record", "Sem registros"); pt.put("file_not_found", "Arquivo não encontrado");
        pt.put("cannot_open", "Não é possível abrir"); pt.put("no_app", "Sem apps"); pt.put("empty_folder", "Pasta vazia");
        pt.put("add_files", "Adicionar arquivos"); pt.put("select_folder_send", ">> [Enviar esta pasta] <<"); pt.put("unknown_file", "Arquivo desconhecido");
        pt.put("files_count_prefix", "Arquivos: "); pt.put("size_label", "Tamanho: "); pt.put("clear_all_files", "Excluir tudo");
        pt.put("back_prev", "Voltar"); pt.put("save_to_dir", "Salvar em: "); pt.put("ip_prefix", "IP ");
    

        pt.put("web_qr", "Web URL"); pt.put("web_qr_desc", "Open in PC browser"); pt.put("open_file", "Open"); pt.put("install_apk", "Install"); pt.put("unzip", "Unzip"); pt.put("unzipping", "Unzipping..."); pt.put("unzip_ok", "Success"); pt.put("unzip_fail", "Failed"); pt.put("geek_mode", "Geek Mode"); pt.put("silent_install", "Silent Install"); pt.put("silent_install_desc", "Requires Root/Shizuku"); pt.put("share_file", "Share"); pt.put("delete_record", "Delete"); pt.put("delete_confirm", "Confirm delete?"); pt.put("copied_hint", "Copied");
pt.put("settings_title", "Configurações"); pt.put("clear_all_files_btn", "Limpar todos os arquivos"); pt.put("add_whitelist", "Adicionar à lista branca");
        pt.put("remove_whitelist", "Remover da lista branca"); pt.put("add_blacklist", "Adicionar à lista negra"); pt.put("remove_blacklist", "Remover da lista negra");
    

        pt.put("edit_btn", "Editar"); pt.put("add_btn", "+ Adicionar");         pt.put("files_count_fmt", "%d arquivos"); pt.put("total_size_fmt", "Total %s"); pt.put("swipe_back_toast", "Deslize para voltar");
        pt.put("selected_files_fmt", "%d arquivos selecionados (%s)");
    

        pt.put("low_perf_mode", "Baixo desempenho"); pt.put("low_perf_desc", "Reduzir animações");
    

        pt.put("nearby_devices", "Dispositivos próximos"); pt.put("scan", "Escanear"); pt.put("edit", "Editar"); pt.put("add", "Adicionar");
        pt.put("empty_scanning", "Escaneando..."); pt.put("add_ip", "Adicionar IP"); pt.put("no_device_scan", "Nenhum dispositivo, escaneie");
    
pt.put("lang_switched", "Idioma alterado");
pt.put("screen_shape", "Forma da tela"); pt.put("shape_auto", "Detecção automática"); pt.put("shape_round", "Forçar redonda"); pt.put("shape_square", "Forçar quadrada");
pt.put("ui_size", "Tamanho da UI"); pt.put("ui_size_small", "Pequeno"); pt.put("ui_size_medium", "Médio"); pt.put("ui_size_large", "Grande");
        pt.put("dynamic_color", "Cor dinâmica");
        pt.put("dynamic_color_desc", "Seguir cores do papel de parede");
        pt.put("web_qr", "Endereço Web");
        pt.put("web_qr_desc", "Digite este endereço no navegador do PC");
        pt.put("open_file", "Abrir arquivo");
        pt.put("install_apk", "Instalar");
        pt.put("unzip", "Descompactar");
        pt.put("unzipping", "Descompactando...");
        pt.put("unzip_ok", "Descompactado com sucesso");
        pt.put("unzip_fail", "Falha ao descompactar");
        pt.put("share_file", "Compartilhar arquivo");
        pt.put("delete_record", "Excluir registro");
        pt.put("delete_confirm", "Excluir este registro?");
        pt.put("copied_hint", "Copiado para a área de transferência");
        pt.put("geek_mode", "Modo Geek");
        pt.put("silent_install", "Instalação silenciosa");
        pt.put("silent_install_desc", "Requer Root ou Shizuku");
pt.put("chin_padding", "Preenchimento inferior"); pt.put("chin_padding_desc", "Para relógios redondos com queixo (ex: Moto 360)");
                pt.put("theme_mode", "Modo de Tema"); pt.put("theme_auto", "Seguir Sistema"); pt.put("theme_light", "Modo Claro"); pt.put("theme_dark", "Modo Escuro");
        pt.put("save_dir_label", "Salvar em: "); pt.put("saved_to_dir_toast", "Salvo em Álbum/Downloads");
        pt.put("backup_title", "Backup e Restauração"); pt.put("backup_export", "Exportar para área de transferência"); pt.put("backup_import", "Importar da área de transferência");
        pt.put("enter_pin", "Digite o PIN do destinatário"); pt.put("pin_incorrect", "PIN incorreto"); pt.put("modify_pin", "Modificar PIN");
        pt.put("about_desc", "WatchSend é uma ferramenta de transferência de arquivos sem convenções.\n1. Totalmente compatível com o protocolo LAN do LocalSend (Android 2.3+).\n2. Senha própria de 6 dígitos para transferir entre redes.\n3. Conexão direta P2P pública.\nSem servidor, multiplataforma.\n\nGerado com IA, código aberto: MIT License.");
        pt.put("add_favorite", "Adicionar aos favoritos");
        pt.put("added_to_list", "Adicionado à lista");
        pt.put("author", "Autor");
        pt.put("clipboard_empty", "A área de transferência está vazia");
        pt.put("completed", "Concluído");
        pt.put("contributors", "Colaboradores");
        pt.put("copy_fingerprint", "Copiar endereço");
        pt.put("day_suffix", "");
        pt.put("day_yesterday", "Ontem");
        pt.put("device_desktop", "PC");
        pt.put("device_details", "Detalhes do dispositivo");
        pt.put("device_headless", "Serviço");
        pt.put("device_mobile", "Celular");
        pt.put("device_server", "Servidor");
        pt.put("device_web", "Web");
        pt.put("direct_send", "Envio direto");
        pt.put("download_share", "Compartilhar para download");
        pt.put("download_share_desc", "Dispositivos da LAN podem baixar suas pastas OldSend via LocalSend");
        pt.put("export_ok", "Exportado");
        pt.put("favorite_added", "Adicionado aos favoritos");
        pt.put("favorite_removed", "Removido dos favoritos");
        pt.put("favorites", "Dispositivos favoritos");
        pt.put("favorites_empty", "Sem favoritos. Pressione e segure um dispositivo");
        pt.put("fingerprint_label", "Impressão");
        pt.put("fingerprint_phrase", "Frase de verificação");
        pt.put("folder_prefix", "[Pasta] ");
        pt.put("gen_pin_send", "Gerar PIN e enviar");
        pt.put("import_ok", "Importado");
        pt.put("ip_format_error", "Formato de IP inválido");
        pt.put("list_empty", "A lista está vazia");
        pt.put("log", "Registro");
        pt.put("log_empty", "Sem registros");
        pt.put("manual_device", "Dispositivo manual");
        pt.put("month_suffix", "/");
        pt.put("not_set", "Não definido");
        pt.put("protocol_label", "Protocolo");
        pt.put("quick_save", "Salvamento rápido");
        pt.put("quick_save_off", "Perguntar sempre");
        pt.put("quick_save_on", "Aceitar tudo");
        pt.put("quick_save_paired", "Aceitar só favoritos");
        pt.put("receiving_title", "Recebendo arquivo");
        pt.put("remaining", "Restante");
        pt.put("remark_label", "Apelido");
        pt.put("remove_favorite", "Remover dos favoritos");
        pt.put("removed", "Removido");
        pt.put("save_fail", "Falha ao salvar");
        pt.put("selected_files", "Arquivos selecionados");
        pt.put("send_failed", "Falha ao enviar");
        pt.put("send_n_files", "Enviar %1 arquivo(s)");
        pt.put("sending_title", "Enviando arquivo");
        pt.put("service_ready", "Transferência LAN pronta, toque para voltar");
        pt.put("speed", "Velocidade");
        pt.put("total_progress", "Progresso");
        pt.put("voice_input", "🎤 Voz");
        pt.put("voice_unsupported", "Entrada de voz não suportada");
        pt.put("year_suffix", "/");
        pt.put("resend", "Reenviar"); pt.put("choose_device_to_send", "Toque em um dispositivo para enviar");
        pt.put("idle_stop_server", "Pausar serviço em repouso"); pt.put("idle_stop_server_desc", "Para a escuta 3 min após a tela apagar para economizar bateria; retoma ao acender. Pode perder envios recebidos");
        pt.put("swipe_back", "Ativar voltar no app"); pt.put("swipe_back_desc", "Ligado: bloqueia o voltar do sistema e usa o gesto dentro do app. Desligado: o voltar do sistema volta e o gesto não é interceptado");
        pt.put("auto_wifi", "Início automático por Wi-Fi");
        pt.put("auto_wifi_desc", "Começa a escutar na rede memorizada e pausa ao sair");
        pt.put("auto_wifi_list", "Redes Wi-Fi memorizadas");
        pt.put("battery_stop", "Pausar com bateria fraca");
        pt.put("battery_stop_desc", "Para abaixo de 15% sem carregar");
        pt.put("compress_image", "Comprimir imagens antes de enviar");
        pt.put("compress_image_desc", "Reduzir imagens acima de 720 px");
        pt.put("send_all_devices", "Enviar para todos os dispositivos");
        pt.put("slow_mode", "Modo lento");
        pt.put("slow_mode_desc", "Limitar a transferência a 1,5 MB/s para reduzir aquecimento e consumo");
        pt.put("quiet_hours", "Horário silencioso");
        pt.put("quiet_hours_desc", "Pausa a receção nesse período e retoma automaticamente");
        pt.put("quiet_start", "Silêncio desde");
        pt.put("quiet_end", "Silêncio até");
        pt.put("service_guard", "Vigia do serviço");
        pt.put("service_guard_desc", "Reinicia o serviço se o sistema o encerrar (verifica a cada ~15 min)");
        pt.put("low_space_refused", "Armazenamento insuficiente, receção recusada");
        pt.put("resend_queue", "A aguardar reenvio");
        pt.put("resend_queue_fmt", "%d ficheiro(s) falharam da última vez. Reenviar agora?");
                // 1.13.0 新增：暂停/接收位置/文件管理/电池优化（长尾语言沿用英文回退）
        pt.put("pause", "Pausar");
        pt.put("resume", "Retomar");
        pt.put("recv_location", "Local de receção");
        pt.put("recv_loc_auto", "Automático");
        pt.put("recv_loc_received", "Caixa unificada");
        pt.put("recv_loc_album", "Guardar no álbum");
        pt.put("recv_by_date", "Separar por data");
        pt.put("recv_by_date_desc", "Guardar por data de receção");
        pt.put("received_files", "Ficheiros recebidos");
        pt.put("received_empty", "Ainda sem ficheiros");
        pt.put("delete", "Eliminar");
        pt.put("delete_confirm", "Eliminar este ficheiro?");
        pt.put("clear_all_confirm", "Eliminar todos os recebidos? Sem retorno");
        pt.put("battery_opt", "Otimização de bateria");
        pt.put("battery_opt_on", "Já isento");
        pt.put("battery_opt_off", "Adicionar nas definições");
        // 1.13.0 配对二维码
        pt.put("pair_qr", "QR de emparelhamento");
        pt.put("pair_qr_desc", "Endereço, porta e PIN num código");
dict.put("pt", pt);


        // 语言包按需加载：52 种全量共 18,363 条，启动即全建会白占约 1MB 堆、并多花几十毫秒冷启动。
        // 这里只常驻 en / zh 等基础包（供兜底），其余在当前语言确定后由 ensureLoaded() 建一次。

    }


    /**
     * 按需把某个语言包的全量词条装进 dict（幂等、线程安全）。
     * 基础包（zh / zh_TW / en / ja / ko / de / fr / es / ru / pt）在 static 块里已常驻，这里直接命中返回。
     */
    private static void ensureLoaded(String code) {
        if (code == null) return;
        if (dict.containsKey(code)) return;
        synchronized (dict) {
            if (dict.containsKey(code)) return;
            // 1.13.0：42 个长尾语言从 assets/i18n/<code>.tsv 读，dex 里只保留下面 10 个基础包。
            // 读失败（首次启动被裁剪的系统、assets 损坏）就整包回退英文，绝不出现裸 key。
            java.util.Map<String, String> loaded = loadAsset(code);
            if (loaded != null) dict.put(code, loaded);
            else if (!"en".equals(code)) dict.put(code, dict.get("en"));
        }
    }

    /** 1.13.1：52 个语言的 TSV 与键表合并成单个 assets/i18n/pack.bin。
     *  分开存时每个文件各自 deflate，跨语言重复内容压不到一起；合并后压缩后再省约 37KB。
     *  格式（小端）：uint32 段数；每段 uint8 codeLen + code + uint32 offset + uint32 length（offset 相对文件头）。
     *  每段正文仍是「键序号\t值」的 TSV，序号对应 "keys" 段的行号，值内的 \\ \n \t 由 unescape 还原。 */
    private static final String PACK = "i18n/pack.bin";

    /** 整包读进内存（约 620KB），只在首次/切换语言时读一次，解析完即丢弃。 */
    private static byte[] readPack(android.content.Context ctx) {
        if (ctx == null) return null;
        java.io.InputStream is = null;
        try {
            is = ctx.getAssets().open(PACK);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(640 * 1024);
            byte[] buf = new byte[16384];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (is != null) try { is.close(); } catch (Throwable ignored) {}
        }
    }

    private static int readInt(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8) | ((b[off + 2] & 0xFF) << 16) | ((b[off + 3] & 0xFF) << 24);
    }

    /** 在包头索引里找 code 对应的段，返回 {offset, length}；找不到返回 null。 */
    private static int[] segOf(byte[] p, String code) {
        if (p == null || p.length < 4 || code == null) return null;
        int count = readInt(p, 0);
        int pos = 4;
        for (int i = 0; i < count; i++) {
            if (pos + 1 > p.length) return null;
            int cl = p[pos] & 0xFF;
            if (pos + 1 + cl + 8 > p.length) return null;
            if (cl == code.length() && p.length >= pos + 1 + cl) {
                String c = new String(p, pos + 1, cl, java.nio.charset.Charset.forName("UTF-8"));
                int off = readInt(p, pos + 1 + cl);
                int len = readInt(p, pos + 1 + cl + 4);
                if (off < 0 || len < 0 || off + len > p.length) return null;
                if (c.equals(code)) return new int[]{off, len};
            }
            pos += 1 + cl + 8;
        }
        return null;
    }

    private static java.util.Map<String, String> loadAsset(String code) {
        java.io.BufferedReader r = null;
        try {
            byte[] pack = readPack(sCtx);
            if (pack == null) return null;
            String[] keys = keyOrderFrom(pack);
            if (keys == null) return null;
            int[] seg = segOf(pack, code);
            if (seg == null) return null;
            r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.ByteArrayInputStream(pack, seg[0], seg[1]), "UTF-8"), 8192);
            java.util.Map<String, String> m = new java.util.HashMap<String, String>();
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int i;
                try {
                    i = Integer.parseInt(line.substring(0, tab));
                } catch (Throwable t) {
                    continue;
                }
                if (i < 0 || i >= keys.length) continue;
                m.put(keys[i], unescape(line.substring(tab + 1)));
            }
            return m.isEmpty() ? null : m;
        } catch (Throwable t) {
            return null;
        } finally {
            if (r != null) try { r.close(); } catch (Throwable ignored) {}
        }
    }

    /** 键序表只读一次（394 行，几 KB），从包内的 "keys" 段取。 */
    private static String[] KEY_ORDER;

    private static synchronized String[] keyOrderFrom(byte[] pack) {
        if (KEY_ORDER != null) return KEY_ORDER;
        java.io.BufferedReader r = null;
        try {
            if (pack == null) pack = readPack(sCtx);
            int[] seg = segOf(pack, "keys");
            if (seg == null) {
                KEY_ORDER = null;
                return null;
            }
            r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.ByteArrayInputStream(pack, seg[0], seg[1]), "UTF-8"), 4096);
            java.util.ArrayList<String> list = new java.util.ArrayList<String>();
            String line;
            while ((line = r.readLine()) != null) {
                if (line.length() > 0) list.add(line);
            }
            KEY_ORDER = list.toArray(new String[0]);
        } catch (Throwable t) {
            KEY_ORDER = null;
        } finally {
            if (r != null) try { r.close(); } catch (Throwable ignored) {}
        }
        return KEY_ORDER;
    }

    private static String unescape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'n') b.append('\n');
                else if (n == 'r') b.append('\r');
                else if (n == 't') b.append('\t');
                else b.append(n);
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    /** 语言选择页的代码表（顺序即展示顺序，"system" 恒为第一项）。 */
    public static final String[] CODES = {"system","zh","zh_TW","en","ja","ko","de","fr","es","ru","pt","it","ar","az","bg","bn","bs","ca","cs","da","el","et","eu","fa","fi","fil","he","hi","hr","hu","id","is","lt","lv","mk","ms","nb","ne","nl","pl","ro","sk","sl","sq","sr","sv","sw","th","tr","uk","ur","uz","vi"};
    /** 各语言的自称（第一项由 follow_system 词条替换）。 */
    public static final String[] LABELS = {"system","简体中文","繁體中文","English","日本語","한국어","Deutsch","Français","Español","Русский","Português","Italiano","العربية","Azərbaycan","Български","বাংলা","Bosanski","Català","Čeština","Dansk","Ελληνικά","Eesti","Euskara","فارسی","Suomi","Filipino","עברית","हिन्दी","Hrvatski","Magyar","Bahasa Indonesia","Íslenska","Lietuvių","Latviešu","Македонски","Bahasa Melayu","Norsk bokmål","नेपाली","Nederlands","Polski","Română","Slovenčina","Slovenščina","Shqip","Српски","Svenska","Kiswahili","ไทย","Türkçe","Українська","اردو","Oʻzbekcha","Tiếng Việt"};

    public static int langCount() { return CODES.length; }
    public static String codeAt(int i) { return CODES[i]; }
    public static String labelAt(int i) { return i == 0 ? get("follow_system") : LABELS[i]; }

    /** 系统 Locale 的 language 代码归一化到我们的 code（iw/in/tl/no 这类历史代码要换算）。 */
    private static boolean isSupported(String lang) {
        for (String c : CODES) if (c.equals(lang)) return true;
        return false;
    }

    private static String normalizeCode(String lang) {
        if (lang == null) return "en";
        if ("iw".equals(lang)) return "he";
        if ("in".equals(lang)) return "id";
        if ("tl".equals(lang)) return "fil";
        if ("no".equals(lang)) return "nb";
        if ("zh".equals(lang)) return "zh";
        return isSupported(lang) ? lang : "en";
    }

    public static void init(Context ctx) {
        sCtx = ctx != null && ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        String lang = ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getString("app_lang", "system");
        if ("system".equals(lang)) {
            String sysLang = Locale.getDefault().getLanguage();
            String sysCountry = Locale.getDefault().getCountry();
            if ("zh".equals(sysLang)) {
                currentLang = "TW".equals(sysCountry) || "HK".equals(sysCountry) ? "zh_TW" : "zh";
            } else {
                currentLang = normalizeCode(sysLang);
            }
        } else {
            currentLang = lang;
        }
        ensureLoaded(currentLang);
    }

    /** 当前生效的语言代码（zh / zh_TW / en / ja ...），供随语言变化的文案使用。 */
    public static String current() { return currentLang; }

        // 扩展语言包：继承英文全量，覆盖最常用界面文案；未覆盖的长尾词条自动回退英文，
        // 因此任何新语言都不会出现裸 key。世界语言数千种，这里按人口覆盖优先铺开主要语种。

    private static void installExtra1() {
        Map<String, String> en = dict.get("en");
        // ===== 扩展语言包（v1.7.7）=====
        // 世界语言约 7000 种，逐条维护全量译文不现实。这里按"覆盖全球绝大多数人口"的主要语种铺开：
        // 每个新语言都继承英文全量词条，再覆盖首页/传输/设置里最关键的界面文案；
        // 未覆盖的长尾词条自动回退英文，因此界面上不会出现裸 key。
    }

    private static void installExtra2() {
        Map<String, String> en = dict.get("en");
    }

    private static void installExtra3() {
        Map<String, String> en = dict.get("en");
    }

    /** ar 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** az 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** bg 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** bn 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** bs 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** ca 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** cs 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** da 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** el 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** et 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** eu 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** fa 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** fi 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** fil 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** he 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** hi 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** hr 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** hu 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** is 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** lt 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** lv 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** mk 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** ms 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** nb 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** ne 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** ro 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sk 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sl 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sq 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sr 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sv 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** sw 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** th 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** uk 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** ur 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** uz 全量 353 条（合并官方人工译文 / 既有核心文案 / 离线机翻）。 */
    /** it 全量词条（353 条，不再继承英文，避免中英混排）。 */
    /** nl 全量词条（353 条，不再继承英文，避免中英混排）。 */
    /** pl 全量词条（353 条，不再继承英文，避免中英混排）。 */
    /** tr 全量词条（353 条，不再继承英文，避免中英混排）。 */
    /** id 全量词条（353 条，不再继承英文，避免中英混排）。 */
    /** vi 全量词条（353 条，不再继承英文，避免中英混排）。 */
    public static String get(String key) {
        // 开发者模式：直接显示 Key
        if ("key".equals(currentLang)) {
            return key;
        }
        // 懒加载兜底：init() 之外（如静态初始化阶段）也可能先取词条
        if (!dict.containsKey(currentLang)) ensureLoaded(currentLang);
        // 1. 当前语言
        if (dict.containsKey(currentLang) && dict.get(currentLang).containsKey(key)) {
            return dict.get(currentLang).get(key);
        }
        // 2. 英文兜底
        if (dict.containsKey("en") && dict.get("en").containsKey(key)) {
            return dict.get("en").get(key);
        }
        // 3. 中文兜底
        if (dict.containsKey("zh") && dict.get("zh").containsKey(key)) {
            return dict.get("zh").get(key);
        }
        // 4. 返回 key 本身
        return key;
    }
}
