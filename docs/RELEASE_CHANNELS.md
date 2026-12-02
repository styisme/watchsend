# 发版与三渠道刊登手册

**适用对象**：本仓库的维护者（每次发布新版本时按此执行），以及接手发版工作的 AI Agent 或协作者——本文件可直接当作操作手册使用，不必再到各渠道后台现场读页面源码或试错。

本文件记录 WatchSend 的版本号规则、签名约定，以及 GitHub / HiWear / 微思三个渠道的刊登步骤与已知故障的兜底处理。踩过的坑都写在对应章节，按此执行可避免重复返工。

---

## 1. 版本号与提交规范

- 语义化：修 bug 只升 PATCH，新增功能或文档升 MINOR，破坏兼容才升 MAJOR。
- `versionCode = 主 * 10000 + 次 * 100 + 修订`，由 `tools/sync_version.py` 同步到 `app/build.gradle`。
- 每个版本在 `CHANGELOG.md` 顶部加一条，包含 Fixed / Added 分类与 Notes（体积、签名、已知限制）。
- 提交信息用 `chore(release): 1.22.1 — 统一使用 NAS 正式签名出包` 这类格式。

---

## 2. 签名：只认 CI 的 NAS 证书

历史上有两套证书，**必须使用 NAS 正式签名**：

| 证书 | DN | SHA-256 | 适用版本 |
|---|---|---|---|
| NAS 正式 | `CN=Android NAS, O=AndroidNAS, C=CN` | `c94feff5…5083d8b` | 1.15.0–1.19.0、1.22.1 起 |
| debug | `C=US, O=Android, CN=Android Debug` | `5ccc81ec…c5b405` | 1.20.0–1.22.0（历史事故） |

- CI 的 `Build & Auto Release` 用 `NAS_KEYSTORE_*` 环境变量签名，push main 后自动出包并发布 Release。
- **不要用本地 `assembleRelease` 的产物作为发行包**：没有配置 NAS 环境变量时它会回落到 `signingConfigs.debug`，装过 1.19.0 及更早版本的手表会拒绝覆盖安装，报「更新包与已安装应用的签名不一致」。
- 取 CI 产物：`gh run download <run-id> -n watchsend-apk`。
- 出包后必须验签：`apksigner verify --print-certs app-release.apk`，确认 DN 是 `CN=Android NAS`。

---

## 3. GitHub

1. push main，CI 触发 `Build & Auto Release`。
2. `gh release view v<version> --repo styisme/watchsend --json assets,tagName` 确认资产大小与 tag。
3. 若资产不是 NAS 签名包，用 `gh release upload v<version> <apk> --clobber` 覆盖（1.22.1 起 CI 已正确，一般不需要）。

---

## 4. HiWear

页面：资源 `https://bbs.hiwear.net/resources/2537/`，发版 `.../post-update`，改文案 `.../edit`。

表单要点：

- 换主文件：勾 `new_version` + 填 `version_string` + 给版本文件 input 塞 APK；**不勾** `new_update`（那是"同时发一条更新记录"）。
- 想额外发一条更新动态：再勾 `new_update`，填 `update_title` 与 `update_message_html`（Froala 编辑器，需同时写 `textarea[name=update_message_html]` 和 `.fr-element.innerHTML`）。
- 附件必须在**当前表单页**用 `bu.upload_file` 塞进隐藏 input；不要去 attachments/upload 页，那里没有 opener，回填不了。
- 保存前移除 `.notice-content` 遮挡，否则点击被挡。
- 资源若转载自微思商店，按站点规则不收积分。

---

## 5. 微思（dash.apk.wysteam.cn）

应用 ID `2879`，更新页 `https://dash.apk.wysteam.cn/app_update.html?id=2879`，审核列表 `.../app_list.html?type=audit`。

### 5.1 正常流程

上传 APK → 等页面解析出 `版本名 / 版本号 / 大小` → 填「更新内容 uplog」「上传者留言 upnote」→ 点「提交更新」。

### 5.2 已知故障：页面脚本不执行

症状：按钮 `onclick` 为 `null`；`typeof app_update_submit`、`typeof validateDeviceType`、`typeof calculateFileHash`、`typeof sha256` 全为 `undefined`；调用提交函数后控制台报 `ReferenceError: validateDeviceType is not defined`，无任何网络请求发出。

原因：inline `<script>` 被 CSP 拦截，外部 `app.js` / `sha256` 库在本机 Chrome 中亦未完成执行，页面只剩展示层。

**绝对不要整份 eval `app.js`**：会重复初始化页面，导致白屏，并连带浏览器桥接会话失联（`AHA_CDP_SESSION_LOST`），比不提交更糟。

### 5.3 兜底：直接走页面自己的三个接口

前提：APK 已通过 `bu.upload_file('input#apkFile', <path>)` 选入，`new_version` 等字段已解析，uplog / upnote 已填。

固定值：`pack = "org.watchsend"`（应用包名）、`id = "2879"`、`default_abi` 取 `input[name=default_abi]:checked`（默认 universal）、`device_types` 取 `#device_types`（JSON 数组，1=手表 2=手机）、`sys`/`display`/`cpu`/`access` 取同名隐藏 input。

流程：

1. 本地算 SHA-256：`crypto.subtle.digest('SHA-256', await file.arrayBuffer())`。
2. `POST ./api/app/upload_filetoken.php`，字段 `sha256`、`name`（应用名）、`version`、`pack` → 返回 `{code:200, token}`。
3. `POST https://111.229.138.199:1145/app_upload_file.php?t=<ts>`，FormData 字段 `apkFile`、`token` → 返回 `{code:200, file}`。
4. `POST ./api/app/update_submit.php`，FormData 字段：
   `id`、`apk`(上一步的 file)、`packages`(`[]`)、`default_abi`、`name`、`version`、`verid`、`sys`、`display`、`device_types`、`is_pure_ai`、`cpu`、`access`、`content`、`uplog`、`upnote`、`minsdk`、`tarsdk`、`keywords`。
5. 成功返回 `{"code":200,"msg":"更新提交成功，等待审核"}`，到审核列表确认新单 ID 与状态「有更新」。

注意：`verid` 必须大于线上当前值，否则服务端拒绝（页面会提示「新版本号必须大于当前版本号」）。同一时间不要留两单在审，会按最后过审的覆盖。

### 5.4 提交后

审核通过后自动覆盖旧版本。发布后核对线上版本号与包体积是否与提交一致。

---

## 6. 浏览器通道故障处理

- 症状：所有 `bu` 调用返回 `AHA_CDP_SESSION_LOST`，错误文本 `this Python worker cannot be reused`。
- 先确认浏览器本身是否存活：`ps -eo pid,args | grep chrome`、`ss -ltnp | grep 9222`。浏览器活着说明坏的是桥接进程。
- 桥接进程形态：`python3.10 -m aha_browser_use_cdp.bridge --cdp http://127.0.0.1:9222 --endpoint /run/user/<uid>/aha-bua/bridge.json`，`ppid=1`，不在 supervisord 管理列表内。
- 处理：`kill -TERM <bridge pid>`。`gac_runtime/transport/cdp.py` 的 `reconnect()` 在遇到 `FileNotFoundError` / `ConnectionRefusedError` 时会自动 `_start_bridge()` 拉起新进程，下一次工具调用即恢复；Chrome、cookie、`/home/user` 都不受影响。
- 恢复后先 `bu.page_info()` 确认，再重新导航到目标页，不沿用旧 ref。

---

## 7. 发版检查清单

- [ ] `sync_version.py` 已同步版本号与 versionCode
- [ ] `CHANGELOG.md` 顶部有新版本条目
- [ ] 编译通过，APK 体积未超上限
- [ ] CI 出包并验签为 `CN=Android NAS`
- [ ] GitHub Release 资产大小与 sha256 记录在 changelog
- [ ] HiWear 主文件与更新记录均已更新，概览/描述体积同步
- [ ] 微思审核单已生成，状态「有更新」
- [ ] 三渠道版本号与体积一致
