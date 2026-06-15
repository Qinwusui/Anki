# AnkiChat 后端服务接口规范文档 (API Specifications)

本文档定义了 AnkiChat 后端服务需要实现的 HTTP API 接口和 WebSocket 控制协议，用以支持前端的多端即时通讯业务。

---

## 1. 全局约定
* **Base URL**: `http://<server-ip>:8080/api`
* **Content-Type**: `application/json`
* **身份鉴权**: 除登录注册外，所有 HTTP 请求均需在 Header 中携带 JWT Token:
  ```http
  Authorization: Bearer <your_jwt_token>
  ```

---

## 2. 用户与账户模块 (REST API)

### 2.1 请求验证码
* **URL**: `/auth/send-code`
* **Method**: `POST`
* **Request Body**:
  ```json
  {
    "phone": "13800138000"
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "success": true,
    "message": "Verification code sent."
  }
  ```

### 2.2 注册 / 登录
* **URL**: `/auth/login`
* **Method**: `POST`
* **Request Body**:
  ```json
  {
    "phone": "13800138000",
    "smsCode": "123456"
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": "user_13800138000",
      "nickname": "User_8000",
      "avatar": "http://.../avatar.jpg",
      "signature": "Hello AnkiChat",
      "status": "Online"
    }
  }
  ```

### 2.3 获取 / 更新个人资料
* **URL**: `/user/profile`
* **Method**: `GET` (查看) | `PUT` (修改)
* **Request Body (仅 PUT)**:
  ```json
  {
    "nickname": "全新昵称",
    "avatar": "http://.../new_avatar.jpg",
    "signature": "新个性签名"
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "id": "user_13800138000",
    "nickname": "全新昵称",
    "avatar": "http://.../new_avatar.jpg",
    "signature": "新个性签名",
    "status": "Online"
  }
  ```

---

## 3. 联系人与社交模块 (REST API)

### 3.1 获取好友列表
* **URL**: `/contacts`
* **Method**: `GET`
* **Response (200 OK)**:
  ```json
  [
    {
      "id": "user_111111",
      "nickname": "Alice",
      "avatar": "http://...",
      "status": "Online"
    },
    {
      "id": "user_222222",
      "nickname": "Bob",
      "avatar": "http://...",
      "status": "Offline"
    }
  ]
  ```

### 3.2 发送好友申请
* **URL**: `/contacts/request`
* **Method**: `POST`
* **Request Body**:
  ```json
  {
    "targetUserId": "user_222222",
    "greeting": "我是 Sui，加个好友吧！"
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "success": true,
    "requestId": "req_998877"
  }
  ```

### 3.3 处理好友申请
* **URL**: `/contacts/request/handle`
* **Method**: `PUT`
* **Request Body**:
  ```json
  {
    "requestId": "req_998877",
    "action": "ACCEPT" // ACCEPT or REJECT
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "success": true
  }
  ```

---

## 4. 群组模块 (REST API)

### 4.1 创建群聊
* **URL**: `/groups`
* **Method**: `POST`
* **Request Body**:
  ```json
  {
    "name": "Anki 核心开发群",
    "avatar": "http://...",
    "members": ["user_111111", "user_222222"]
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "id": "group_333444",
    "name": "Anki 核心开发群",
    "ownerId": "user_me",
    "announcement": null,
    "avatar": "http://..."
  }
  ```

### 4.2 踢人 / 邀请新成员
* **URL**: `/groups/{groupId}/members`
* **Method**: `POST` (邀请) | `DELETE` (移除)
* **Request Body**:
  ```json
  {
    "userIds": ["user_555555"]
  }
  ```
* **Response (200 OK)**:
  ```json
  {
    "success": true
  }
  ```

---

## 5. 多媒体文件服务 (REST API)
* **URL**: `/media/upload`
* **Method**: `POST`
* **Content-Type**: `multipart/form-data`
* **Response (200 OK)**:
  ```json
  {
    "url": "/uploads/a3f2d9-11c2.jpg"
  }
  ```

---

## 6. 即时通讯与信令服务 (WebSocket)
* **WebSocket 入口**: `ws://<server-ip>:8080/chat`

连接成功后，所有的业务交互通过统一的 `WsMessage` 进行封装，格式为 JSON 字符串。

### 6.1 鉴权认证帧 (Auth)
连接建立后，客户端必须发送的第一帧：
* **Client -> Server**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.Auth",
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }
  ```

### 6.2 发送与接收聊天消息 (SendMessage / NewMessage)
* **Client -> Server (发送消息)**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.SendMessage",
    "chatId": "group_333444", // 或是好友的 userId
    "content": "大家开会了",
    "type": "Text" // Text, Image, Audio, Video, File
  }
  ```
* **Server -> Client (转发新消息)**:
  后端需要将生成好 ID 和时间戳的消息体推送给目标接收者：
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.NewMessage",
    "message": {
      "id": "msg_88776655",
      "senderId": "user_me",
      "chatId": "group_333444",
      "content": "大家开会了",
      "timestamp": 1781534947000,
      "status": "Sent",
      "type": "Text"
    }
  }
  ```

### 6.3 消息已读回执 (MessageRead)
当用户进入聊天界面或滚动查看了消息：
* **Client -> Server**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.MessageRead",
    "messageId": "msg_88776655",
    "chatId": "group_333444"
  }
  ```
* **Server -> Client**: 服务端转发该已读动作给消息发送者，以便发送者 UI 更新状态。

### 6.4 WebRTC 呼叫信令转发
音视频呼叫双方，信令由服务端进行无状态的转发：
* **Client A -> Server -> Client B (呼叫请求)**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.CallOffer",
    "targetUserId": "user_222222",
    "sdp": "v=0\r\no=- 42398472 2 IN IP4...",
    "mode": "P2P"
  }
  ```
* **Client B -> Server -> Client A (应答请求)**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.CallAnswer",
    "targetUserId": "user_111111",
    "sdp": "v=0\r\no=- 42398473 2 IN IP4..."
  }
  ```
* **ICE 穿透候选信息交换 (IceCandidate)**:
  ```json
  {
    "type": "xyz.liusui.anki.network.WsMessage.IceCandidate",
    "targetUserId": "user_222222",
    "sdp": "candidate:842130438 1 udp 16777215 192.168.1.10...",
    "sdpMid": "0",
    "sdpMLineIndex": 0
  }
  ```
