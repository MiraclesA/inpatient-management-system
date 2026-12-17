# 微信小程序端（miniprogram/）

住院病人管理系统的微信小程序端，与网页端（`src/`）共用同一个 Spring Boot 后端。

## 覆盖的需求条目（来自需求文档）

| 需求 | 页面 | 说明 |
| --- | --- | --- |
| 4. 病人在小程序申请住院 | `pages/apply` | 提交个人信息，管理员在网页端审核分床 |
| 5. 病人申请出院 | `pages/discharge` | 按床位提交，医生、管理员依次审核 |
| 8. 病人在小程序呼叫医生/护士 | `pages/call` | 选床位和呼叫对象，消息进消息中心 |
| 9. 护士在小程序看呼叫和定时消息 | `pages/messages` | 呼叫 + 定时提醒，支持已读、全部已读 |
| 10. 医生在小程序写检查结果 | `pages/check` | 选病人填写，可对照历史记录 |

## 怎么跑起来

1. **先启动后端**：在项目根目录双击 `启动系统.cmd`，或手动
   `java -jar backend/target/inpatient-backend-1.0.0.jar`（端口 8080）。
2. **安装微信开发者工具**：官网 <https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html>
   下载「稳定版 Stable Build」Windows 64 位，安装后用微信扫码登录。
3. **导入项目**：开发者工具首页 →「导入项目」→ 目录选本文件夹（`miniprogram/`）→
   AppID 点「测试号」（配置里已填 `touristappid`）→ 确定。
4. 编译通过后就能看到首页。`project.config.json` 里已关闭域名校验（`urlCheck: false`），
   所以 `http://127.0.0.1:8080` 可以直接用，不需要配置合法域名。

## 演示账号（密码统一 123456）

- 医生：`doctor`（张三，可写检查结果）
- 护士：`nurse`（李梅，可看呼叫和定时消息）

病人端三个功能（申请住院 / 呼叫医护 / 申请出院）不需要登录。

## 手机真机预览

1. 电脑和手机连同一个 Wi-Fi。
2. 命令行运行 `ipconfig`，找到电脑的 IPv4 地址（如 192.168.1.8）。
3. 把 `utils/config.js` 里的 `BASE_URL` 改成 `http://192.168.1.8:8080/api`。
4. 开发者工具点「预览」，手机微信扫码即可。

## 代码结构

```
miniprogram/
├── app.json / app.js / app.wxss   # 页面注册、登录态恢复、全局样式（医疗蓝）
├── utils/
│   ├── config.js                  # 后端地址（真机预览时改这里）
│   └── request.js                 # 统一请求封装，与网页端同一套后端约定
└── pages/
    ├── index/                     # 首页：病人服务 + 医护入口
    ├── apply/                     # 住院申请（校验规则与网页端一致）
    ├── call/                      # 呼叫医护
    ├── discharge/                 # 出院申请
    ├── login/                     # 医护登录（含演示账号一键填入）
    ├── messages/                  # 消息中心：呼叫 + 定时提醒
    └── check/                     # 医生写检查结果
```
