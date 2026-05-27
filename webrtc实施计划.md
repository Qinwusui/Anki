# AnkiChat WebRTC 音视频会议实施计划

本计划旨在为 AnkiChat 增加高可靠、低延迟的音视频通话和会议功能，支持 Android、桌面端和 Web 端。

## 1. 技术选型 (Tech Stack)

### 1.1 核心协议
- **WebRTC (Web Real-Time Communication)**: 用于点对点 (P2P) 或多点音视频传输。
- **信令协议 (Signaling)**: 使用现有的 **Ktor WebSocket** 链路进行 SDP (Session Description) 和 ICE Candidate 的交换。

### 1.2 客户端 SDK
- **Web 端**: 原生 Browser WebRTC API。
- **Android 端**: `google-webrtc` (Android 官方库)。
- **桌面端 (JVM)**: 采用 `dev.baseio:kmp-webrtc` 或通过 JNI 封装的 WebRTC Native 库。
- **跨平台封装**: 在 `shared` 模块中定义 `expect/actual` 接口，屏蔽底层各平台的 API 差异。

### 1.4 架构演进：SFU 与 P2P 动态切换
- **P2P (Peer-to-Peer)**: 用于 1对1 通话，降低服务器带宽压力和延迟。
- **SFU (Selective Forwarding Unit)**: 用于 3人及以上群组会议。客户端仅需上传一路流到服务器，由服务器转发给其他参与者，大幅节省上行带宽。
- **切换策略**: 
  - 呼叫发起时，根据参与人数自动选择模式。
  - 会议中途有人加入导致人数 > 2 时，触发从 P2P 到 SFU 的平滑迁移。

---

## 2. 架构设计 (Architecture)

### 2.1 增强型信令流程
- **Mode Negotiation**: `CallOffer` 包含 `mode: ConferenceMode` 字段。
- **SFU Orchestrator**: 服务端维护会议房间状态，当处于 SFU 模式时，服务端充当虚拟 Peer。

### 2.2 MVI 状态扩展 (Conferencing MVI)
- **State**: `MeetingState` (Idle, Calling, Connected, Reconnecting, Ended), `RemoteStream` (远程流对象), `LocalStream` (本地流对象), `IsMicMuted`, `IsCameraOff`。
- **Intent**: `StartCall`, `AcceptCall`, `RejectCall`, `ToggleMic`, `ToggleCamera`, `HangUp`。
- **Effect**: `ShowInboundCallNotification`, `NavigateToConferenceScreen`。

---

## 3. 实施阶段 (Implementation Phases)

### 第一阶段：信令链路搭建 (Signaling Layer)
- [ ] **Shared**: 在 `WsMessage` 中增加信令相关帧：`CallOffer`, `CallAnswer`, `IceCandidate`, `CallEnd`。
- [ ] **Server**: 实现信令转发逻辑（一对一转发，或群组广播）。
- [ ] **Repository**: 在 `ChatRepository` 中增加信令监听接口。

### 第二阶段：跨平台媒体引擎 (Media Engine)
- [ ] **Shared**: 定义 `PeerConnection` 和 `MediaStream` 的 `expect` 接口。
- [ ] **Android**: 实现 `actual` 调用 Android WebRTC 库。
- [ ] **Desktop**: 集成 JVM 版本的 WebRTC 运行环境。
- [ ] **Web**: 实现 `actual` 包装浏览器的 `RTCPeerConnection`。

### 第三阶段：UI 与 交互实现 (User Interface)
- [ ] **会议预览组件**: 实现本地摄像头画面的渲染（`LocalVideoSurface`）。
- [ ] **会议主界面**:
  - 动态网格布局（针对多人会议）。
  - 控制栏：静音、开关摄像头、挂断、翻转镜头。
- [ ] **深色/浅色适配**: 确保会议 UI 符合 AnkiChat 全局风格。

### 第四阶段：优化与进阶 (Optimization)
- [ ] **NAT 穿透**: 配置并测试 TURN 服务器。
- [ ] **重连机制**: 处理网络切换时的 ICE 重启 (ICE Restart)。
- [ ] **SFU 演进 (可选)**: 如果需要支持 10 人以上大规模会议，计划引入 **Mediasoup** 或 **Janus**。

---

## 4. 关键任务与排期 (Timeline)

1. **Week 1**: 信令协议联调，确保 SDP 和 ICE 能在多端间正确传递。
2. **Week 2**: 完成 Android 和 Web 端的音视频采集与渲染。
3. **Week 3**: 攻克桌面端 JNI/Native 运行环境，实现全平台互通。
4. **Week 4**: 压力测试与弱网优化，撰写自动化测试用例。

---

## 5. 风险评估
- **桌面端兼容性**: JVM 调用 Native WebRTC 较复杂，需重点调试。
- **权限管理**: 各平台（尤其是 Android 和浏览器）对摄像头/麦克风的动态权限申请需严谨处理。
- **延迟抖动**: P2P 在复杂网络下表现不稳定，需依赖 TURN 服务器兜底。
