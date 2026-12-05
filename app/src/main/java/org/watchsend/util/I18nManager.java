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
        // 1.13.1：52 种语言的词条全部在 assets/i18n/pack.bin，dex 只硬编码英文一份做最终兜底。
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
        // 1.22.0：会话核对码 / 安装包提醒 / 移动网络提醒。dex 里的英文是最终兜底，
        // 其余语言在 assets/i18n/pack.bin 里（tools/pack_i18n.py 追加）。
        en.put("session_code_title", "Verify code"); en.put("session_code_hint", "Must match the 4 digits on the other screen");
        en.put("session_code_mismatch", "Verify code mismatch, stopped — possible impersonation");
        en.put("recv_package_title", "Install package received"); en.put("recv_package_hint", "Confirm the source before installing");
        en.put("mobile_data_warn", "Sending %s over mobile data");
        en.put("cross_net_title", "Cross-net Transfer"); en.put("cross_net_desc", "Works on different networks: pick files, share a 6-digit code, peer enters it to receive.");
        en.put("advanced", "Advanced (IPv6 / NAT / Direct)");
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
        en.put("encrypting", "Encrypting..."); en.put("decrypting", "Decrypting...");
        en.put("cancel_transfer", "Cancel"); en.put("cancelled", "Cancelled");
        en.put("cross_too_big", "Over 8 MB, use LAN/Hotspot instead");
        en.put("direct_trying", "Setting up direct link..."); en.put("direct_fallback", "No peer address, using relay");
        en.put("direct_unreachable", "Direct link blocked, using relay"); en.put("direct_linked", "Direct link up, sending...");
        en.put("direct_speed_prefix", "Direct "); en.put("direct_failed_fallback", "Direct failed, using relay");
        en.put("direct_peer", "Peer (direct)"); en.put("direct_published", "Address published, waiting for peer");
        en.put("direct_no_hole", "Cannot open port, relay only");
        en.put("nat_cgnat", "Carrier-grade NAT (100.64/10)"); en.put("nat_no_router", "Router UPnP disabled");
        en.put("nat_conflict", "Port 53317 already mapped"); en.put("nat_none", "No public address found");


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
        en.put("pair_qr", "Web Address QR");
        en.put("pair_qr_desc", "Phone camera scan opens the page");
        en.put("web_off_hint", "Turn on Web Share first");
        // 1.14.0 传输行为开关 / 统计 / 自检（长尾语言走英文回退）
        en.put("notif_progress", "Progress in notification");
        en.put("notif_progress_desc", "Show file name and percentage during transfers");
        en.put("thumb_enable", "Thumbnails");
        en.put("thumb_enable_desc", "Show small previews for images in lists");
        en.put("wifi_only_recv", "Wi-Fi only");
        en.put("wifi_only_recv_desc", "Reject large files when not on Wi-Fi");
        en.put("wifi_only_limit", "Size limit");
        en.put("wifi_only_limit_all", "Reject all");
        en.put("auto_clean", "Auto clean");
        en.put("auto_clean_desc", "Delete old received files periodically");
        en.put("clean_days", "Keep days");
        en.put("clean_max", "Size cap");
        en.put("clean_unlimited", "No limit");
        en.put("days_fmt", "Keep %d days");
        en.put("mb_fmt", "%d MB");
        en.put("battery_pause", "Pause on low battery");
        en.put("battery_pause_desc", "Block a send when battery is low");
        en.put("battery_pause_th", "Battery threshold");
        en.put("pct_fmt", "Below %d%%");
        en.put("battery_pause_msg", "Battery %d%% is below the send threshold");
        en.put("resend_empty", "Queue is empty");
        en.put("stat_title", "Transfer stats");
        en.put("stat_sent", "Sent");
        en.put("stat_recv", "Received");
        en.put("stat_recent7", "Last 7 days");
        en.put("stat_reset", "Reset stats");
        en.put("stat_reset_confirm", "This cannot be undone");
        en.put("diag_title", "Network check");
        en.put("diag_service", "Service");
        en.put("diag_protocol", "Protocol");
        en.put("diag_local_ip", "Local address");
        en.put("diag_pin", "PIN");
        en.put("diag_on", "On");
        en.put("diag_off", "Off");
        en.put("diag_checking", "Checking…");
        en.put("diag_retest", "Run again");
        en.put("diag_tip", "If only others fail, suspect a different subnet or AP isolation");
        en.put("diag_ok_fmt", "Port reachable (%d ms)");
        en.put("diag_fail", "Port unreachable");
dict.put("en", en);
        // 1.13.1：其余 51 种语言不再硬编码，统一从 assets/i18n/pack.bin 按语言段懒加载；
        // en 留作最终兜底（assets 读取失败时界面至少是英文而不是裸 key）。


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
     *  格式（小端）：
     *   v1：uint32 段数；每段 uint8 codeLen + code + uint32 offset + uint32 length（offset 相对文件头）；
     *       每段正文是「键序号\t值」的 TSV，序号对应 "keys" 段的行号，值内 \\ \n \t 由 unescape 还原。
     *   v2（1.22.3 体积瘦身）：头部多 4 字节魔数 "WSI2"，语言段正文改成「按行序隐含索引」——
     *       第 i 行就是 keys 段第 i 行的键，不再写序号（52 份序号前缀共 104KB）；
     *       与英文相同、无需独立译文的行写一个 U+0001 占位，运行时按 get() 的 en 兜底返回，
     *       界面结果与 v1 完全一致。老档仍按 v1 解析，两种格式都认。 */
    private static final String PACK = "i18n/pack.bin";
    /** v2 魔数：v1 头是 uint32 段数，首字节不可能为 'W'，因此四字节比对即可区分。 */
    private static final byte[] PACK_MAGIC = {'W', 'S', 'I', '2'};
    /** v2 语言段里「本条语言无独立译文、请回落 en」的占位行（单字节 U+0001）。 */
    private static final String SEG_DEFAULT = "\u0001";

    /** 整包读进内存（约 620KB），只在首次/切换语言时读一次，解析完即丢弃。 */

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

    /** v2 档（魔数 "WSI2"）：其余内容与 v1 同构，只是头部多 4 字节、语言段正文改按行序解析。 */
    private static boolean isPackV2(byte[] p) {
        if (p == null || p.length < 8) return false;
        for (int i = 0; i < 4; i++) if (p[i] != PACK_MAGIC[i]) return false;
        return true;
    }

    /** 在包头索引里找 code 对应的段，返回 {offset, length}；找不到返回 null。 */
    private static int[] segOf(byte[] p, String code) {
        if (p == null || p.length < 4 || code == null) return null;
        boolean v2 = isPackV2(p);
        int count = readInt(p, v2 ? 4 : 0);
        int pos = v2 ? 8 : 4;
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
            boolean v2 = isPackV2(pack);
            r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.ByteArrayInputStream(pack, seg[0], seg[1]), "UTF-8"), 8192);
            java.util.Map<String, String> m = new java.util.HashMap<String, String>();
            if (v2) {
                // v2：第 i 行即 keys[i]，不再带序号。占位行 \u0001 表示「本语言无独立译文」，
                // 直接跳过——get() 会回落 en，与 v1 写全量译文时界面完全一致。
                int i = 0;
                String line;
                while ((line = r.readLine()) != null && i < keys.length) {
                    if (SEG_DEFAULT.equals(line)) {
                        i++;
                        continue;
                    }
                    m.put(keys[i], unescape(line));
                    i++;
                }
            } else {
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
        // 时间显示同时要跟随系统 12/24 小时制，这里顺带把 Context 交过去（1.19.0 对齐项）
        DateFmt.setContext(sCtx);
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
