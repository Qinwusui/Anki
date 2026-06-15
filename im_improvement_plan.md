# AnkiChat 即时通讯功能完善实施计划

为了将 AnkiChat 从目前的 Mock/骨架状态改造成一个可实际商用的即时通讯 (IM) 系统，我们需要分阶段对前端 (`:composeApp`)、共享逻辑 (`:shared`) 和后端 (`:server`) 进行重构与功能补全。以下是详细的实施计划：

---

## 阶段 1：账户鉴权与会话生命周期闭环

### 1.1 服务端 (server) 改造任务
1. **真实数据库对接**：
   - 在 [/server/src/main/kotlin/xyz/liusui/anki/routing/AuthRoutes.kt](file:///c:/Users/Lover/project/AnkiChat/server/src/main/kotlin/xyz/liusui/anki/routing/AuthRoutes.kt) 中引入真实的数据库查询，取代硬编码的 Mock 用户。
   - 接入短信网关（或通过 Redis/内存缓存生成 6 位临时验证码），实现真实的“验证码发送与校验”逻辑。
2. **JWT 校验与刷新机制**：
   - 完善 [TokenService.kt](file:///c:/Users/Lover/project/AnkiChat/server/src/main/kotlin/xyz/liusui/anki/service/TokenService.kt)，支持 Token 过期机制。
   - 提供 `/api/auth/refresh` 接口，用以刷新即将过期的 Token。

### 1.2 共享模块 (shared) 与客户端 (composeApp) 任务
1. **安全存储 Token**：
   - 引入 Multiplatform Settings 或 Kotlin Multiplatform DataStore，在客户端本地安全保存 JWT Token。
2. **自动登录与连接激活**：
   - 启动应用时检测本地是否存在有效的 JWT Token，若存在则跳过登录页直接进入主页。
   - 进入主页后，自动调用 `ChatRepository.connect()` 建立 WebSocket 长连接，并使用 Token 进行鉴权。

---

## 阶段 2：联系人与好友关系链管理

### 2.1 数据层设计
1. **服务端表结构**：
   - 增加 `Friendships` 表，管理双向或单向好友关系，包含字段：`user_id`、`friend_id`、`status`（申请中、已同意、已拒绝、已拉黑）、`created_at`。
2. **本地客户端数据库**：
   - 在 [AnkiChatDb.sq](file:///c:/Users/Lover/project/AnkiChat/shared/src/commonMain/sqldelight/xyz/liusui/anki/db/AnkiChatDb.sq) 中补充好友表及相关 CRUD 查询。

### 2.2 接口与交互逻辑
1. **好友申请流**：
   - 客户端实现“搜索用户（手机号/UID） -> 发送申请 -> 对方收到推送/通知 -> 对方同意/拒绝 -> 好友列表更新”的完整链路。
2. **首字母索引与排序**：
   - 改造 [ContactListScreen](file:///c:/Users/Lover/project/AnkiChat/composeApp/src/commonMain/kotlin/xyz/liusui/anki/ui/main/MainScreen.kt#L203)，对获取的联系人进行拼音/首字母分类排序，增加侧边栏快速索引。

---

## 阶段 3：群组功能开发与数据同步

### 3.1 后端业务补全
1. **群组管理路由**：
   - 实现创建群聊、解散群聊、退出群聊的 RESTful 接口或 WebSocket 控制帧。
   - 实现群成员管理接口（邀请成员、踢出成员、设置/取消管理员）。
2. **群聊消息广播优化**：
   - 在 [ChatWebSocket.kt](file:///c:/Users/Lover/project/AnkiChat/server/src/main/kotlin/xyz/liusui/anki/routing/ChatWebSocket.kt) 中接收到群消息后，通过群成员映射表，**仅**向该群内当前在线的成员进行消息转发。

### 3.2 客户端 UI & 状态绑定
1. **群组列表页**：
   - 替换 [GroupListScreen.kt](file:///c:/Users/Lover/project/AnkiChat/composeApp/src/commonMain/kotlin/xyz/liusui/anki/ui/main/GroupListScreen.kt) 的空白占位，新增群组列表展示。
2. **创建群聊弹窗**：
   - 支持多选好友，一键发起群聊。

---

## 阶段 4：消息定向路由、状态回执与多媒体支持

### 4.1 消息精准路由
- **摒弃全员广播**：服务端 `ChatWebSocket` 接收到消息后，需判断是单聊（ChatType.Single）还是群聊（ChatType.Group）：
  - **单聊**：查询发送方与接收方的连接 Session，双向发送（确保发送方多端同步，接收方实时收到）。
  - **群聊**：查询群内所有成员，遍历在线成员的 Session 进行分发。
  - **离线处理**：若接收方不在线，将消息状态设为“未送达（Delivered=false）”，并写入服务端 H2 数据库作为离线消息。

### 4.2 消息回执与已读
- 在 [WsMessage.kt](file:///c:/Users/Lover/project/AnkiChat/shared/src/commonMain/kotlin/xyz/liusui/anki/network/WsMessage.kt) 中激活 `MessageRead` 帧。
- 客户端滚动聊天页面时，自动触发“已读回执”上报；服务端收到回执后转发给发送方，发送方客户端将消息状态更新为“已读”。

### 4.3 多媒体消息发送逻辑
1. 客户端选择图片/语音文件 -> 调用 `/api/media/upload` 上传至服务器。
2. 服务器返回文件 URL。
3. 客户端组装一条 `MessageType.Image/Audio/File` 消息，将 URL 作为 `content` 填入，通过 WebSocket 发送。

---

## 5. 阶段 5：消息同步机制 (Sync) 与可靠性

### 5.1 增量同步 (Incremental Sync)
- **拉取离线消息**：
  - 客户端 WebSocket 连接成功后，发送 `SyncRequest(lastSequenceId / lastTimestamp)`。
  - 服务端根据客户端最后一条消息的时间戳，从数据库查询在此之后的所有未同步消息，分批次推送给客户端。
- **本地落库与通知**：
  - 客户端将增量消息写入 SQLDelight，并触发本地 Notification。

### 5.2 心跳包机制与断线重连
- 服务端和客户端均启用 Ping/Pong 心跳检测。
- 客户端检测到心跳丢失或连接断开后，启动退避算法（指数延迟）自动尝试重新连接并触发增量同步。
