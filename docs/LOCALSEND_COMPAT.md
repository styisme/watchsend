# LocalSend 协议兼容矩阵

本文件记录 WatchSend 对 LocalSend 协议各版本的实现状态，用于每次与上游同步后核对。
上游基线：`localsend/localsend` commit `44f48f18a5503c43873570ff489d27ff1983e198`（CHANGELOG 最新版 1.19.0 / 2026-11-23）。

## 一、路由矩阵

服务端路由权威来源：`packages/localsend_isolates/lib/api_route_builder.dart`（v1 为 legacy 别名，v2 为主路径）。
状态含义：**已实现** = 有 handler 且参与实际收发；**仅发现** = 只返回设备信息，不参与传输；**404** = 未注册，对该路径返回 Not Found。

| endpoint | v1 路径 | v2 路径 | v1 状态 | v2 状态 | v3 状态 |
|---|---|---|---|---|---|
| info | `/api/localsend/v1/info` | `/api/localsend/v2/info` | 已实现 | 已实现 | 仅发现 |
| register | `/api/localsend/v1/register` | `/api/localsend/v2/register` | 已实现 | 已实现 | 仅发现 |
| prepare-upload | `/api/localsend/v1/send-request` | `/api/localsend/v2/prepare-upload` | 已实现 | 已实现 | 404 |
| upload | `/api/localsend/v1/send` | `/api/localsend/v2/upload` | 已实现 | 已实现 | 404 |
| cancel | `/api/localsend/v1/cancel` | `/api/localsend/v2/cancel` | 已实现 | 已实现 | 404 |
| show | `/api/localsend/v1/show` | `/api/localsend/v2/show` | 404 | 404 | 404 |
| prepare-download | `/api/localsend/v1/prepare-download` | `/api/localsend/v2/prepare-download` | 404 | 已实现 | 404 |
| download | `/api/localsend/v1/download` | `/api/localsend/v2/download` | 404 | 已实现 | 404 |

说明：
- v1 侧只实现了"能收能发"的必需路径（info / register / send-request / send / cancel），v1 的下载与 show 未实现。老客户端以 v1 发送文件不受影响；v1 客户端反向拉取文件会拿到 404。
- show 在上游 `v2.rs` 中同样没有服务端实现（只在路由表里保留声明），因此手表端不实现不会影响与官方客户端的互通。
- prepare-download / download 是 WatchSend 主动提供的能力（官方 2.x 客户端作为接收方时的取件接口），上游 v2 服务端未实现该分支，属单向扩展。

## 二、v3 现状（重要）

上游 `packages/core/src/http/server/v3.rs` 目前只有两个函数：`nonce_exchange` 与 `register`，且源码中保留 `// TODO: not wired up yet`，尚未接入路由。v3 的语义与 v2 不同（nonce 挑战 + 证书校验），因此：

- WatchSend 只提前开放 `/api/localsend/v3/info` 与 `/api/localsend/v3/register`（无副作用的发现接口），供将来客户端探测时拿到有效响应。
- **不**把 v3 的上传/下载映射到 v2 handler。那样会让 v3 客户端跳过 nonce 校验直接进 v2 逻辑，等于绕过 v3 的安全设计。
- 其余 v3 路径一律 404，客户端会按自身逻辑回退到 v2。

等上游把 v3 真正接入路由后，再按 `nonce_exchange → register → 传输` 的时序实现。

## 三、v2 字段契约（`packages/core/src/http/dto_v2.rs`）

| DTO | 字段 | WatchSend 处理 |
|---|---|---|
| `RegisterDtoV2` | alias / version / deviceModel / deviceType / fingerprint / port / protocol / download | 全部解析；deviceModel、deviceType 缺失容错 |
| `RegisterResponseDtoV2` | alias / version / deviceModel / deviceType / fingerprint / download | 全部输出；version 取真实安装包 versionName |
| `InfoResponseDtoV2` | 同上（不含 port/protocol） | 全部输出 |
| `PrepareUploadRequestDtoV2` | info + files（fileId → FileDto） | 解析；files 为空时返回明确错误而非异常 |
| `PrepareUploadResponseDtoV2` | sessionId + files（fileId → token） | 输出；拒绝时返回 401/403 语义 |
| `PrepareDownloadResponseDtoV2` | info + sessionId + files | 输出（WatchSend 自有扩展） |

字段容错约定：可选字段缺失按空处理，类型不符不抛异常，未知字段忽略（不因新增字段崩溃）。

## 四、错误码

| 场景 | 返回 |
|---|---|
| 会话不存在 / 已过期 | 404 |
| PIN 校验失败 | 401 |
| 对端拒绝接收 | 403 |
| 存储空间不足 | 507 |
| 未实现的 endpoint | 404 |
| 请求体无法解析 | 400 |

## 五、维护约定

每次与上游同步（本文件所在 PR）必须同步更新本矩阵：新增路由、字段变化、协议版本接入状态都在同一 PR 内改。上游基线 commit sha 一并更新。
