# 住院病人管理系统

基于 **Vue 3 + Vite + Vue Router** 实现的前后端分离架构前端系统，覆盖住院病人管理核心业务：医护登录、病人总览筛选、病房病床可视化（右键快捷菜单 / 治疗疗程 / 排痰定时器）、住院申请审核、出院三级审核、病人呼叫、消息中心、检查记录等。

## 快速开始

后端使用 Spring Boot 3.5，需 JDK 17 或更高版本及 Maven；前端需 Node.js。Windows 用户可双击 `启动系统.cmd` 同时启动两端，保持窗口开启。浏览器访问 `http://127.0.0.1:5173`。

```bash
npm install     # 安装依赖
npm run start:all # 构建并启动 Spring Boot 与 Vite
npm run dev     # 启动开发服务 http://localhost:5173
npm run build    # 生产构建（输出 dist/）
```

## 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 医生（张三 · 主治医生） | `doctor` | `123456` |
| 护士（李梅） | `nurse` | `123456` |
| 住院管理人员（王强） | `admin` | `123456` |

病人端页面（无需登录）：`/apply` 住院申请、`/request-discharge` 出院申请、`/call` 呼叫医护。

## 微信小程序端

`miniprogram/` 是微信小程序端，与网页端共用同一个 Spring Boot 后端：病人可以申请住院、呼叫医护、申请出院；
护士可在小程序看病人呼叫和定时提醒，医生可写检查结果。用微信开发者工具导入 `miniprogram/` 目录即可运行
（AppID 选「测试号」），详见 [miniprogram/README.md](miniprogram/README.md)。

## 与后端对接（Spring Boot）

Spring Boot 实现位于 `backend/`。前端默认连接真实接口；`backend/data/state.json` 保存本机演示数据。`backend/src/main/resources/seed.json` 用于首次初始化，不会覆盖已有数据。

要点速览：

- 统一响应：`{ "code": 200, "message": "ok", "data": … }`，**code=200 成功**；错误码 400/401/403/404/409/500，`message` 为可直接展示的中文文案
- 鉴权：JWT，请求头 `Authorization: Bearer <token>`；收到 401 前端自动登出并跳转登录页
- 开发期代理：`vite.config.js` 已默认将 `/api` 代理至 `http://localhost:8080`，后端无需配置 CORS

如需切换回 Mock：

1. 复制 `.env.example` 为 `.env.local`，设置 `VITE_USE_MOCK=true`。
2. 重启 Vite。Mock 数据仅用于页面演示。

## 目录结构

```
├── index.html
├── vite.config.js
└── src
    ├── api/                  # 数据层
    │   ├── config.js         # 接口地址 / Mock 开关
    │   ├── request.js        # 统一请求封装（超时 / 错误 / 鉴权头）
    │   ├── modules/          # 按业务域拆分的接口定义（占位）
    │   └── mock/             # 模拟数据与路由（可整体移除）
    ├── assets/styles/        # 全局样式（设计变量 / 工具类）
    ├── components/
    │   ├── ui/               # 通用组件：Button/Input/Select/Modal/Tag/Empty/Spinner/Toast…
    │   └── common/           # 业务通用组件：病床平面图 / 右键菜单 / 治疗计划 / 定时器
    ├── router/               # 路由（含登录态与角色守卫）
    ├── stores/               # 全局状态：登录态 / 消息提示
    ├── utils/                # 表单校验规则
    └── views/                # 页面
        ├── layout/           # 侧边导航布局（响应式抽屉）
        ├── patient/          # 病人端：住院申请 / 呼叫医护
        ├── LoginView.vue
        ├── PatientsView.vue      # 病人总览（按病名/过敏/科室筛选）
        ├── WardView.vue          # 病房视图（病床方框 + 右键菜单）
        ├── AdmissionReviewView.vue  # 住院审核（分配病床）
        ├── DischargeView.vue     # 出院管理（医生+管理员三级审核）
        ├── MessagesView.vue      # 消息中心（呼叫/定时提醒）
        └── CheckRecordsView.vue  # 检查记录（医生书写）
```

## 功能与需求对照

| 需求 | 实现位置 |
|---|---|
| 医生/护士登录管理界面 | `LoginView` + 路由守卫（角色可见菜单） |
| 全楼病人情况 / 按病名、药物过敏、住院科筛选 | `PatientsView` |
| 病房图 + 病床方框显示病人姓名 + 右键快捷菜单（姓名/年龄/症状/病名/治疗情况） | `WardView` + `BedGrid` + `ContextMenu` |
| 治疗疗程计划表（横向天数、纵向项目、完成状态、可否出院） | `TreatmentPlanModal` |
| 排痰等项目定时器，到时通知护士“{房间}房{床}床排痰结束” | `TimerButton` + 消息中心 |
| 住院申请（病人提交 → 管理员审核 → 分配病床，通过后床位显示姓名） | `ApplyView` + `AdmissionReviewView` |
| 出院申请（费用缴清 + 主治医生同意 + 管理员终审；未治愈协商可出院） | `DischargeView` |
| 病人床旁呼叫医生/护士 | `CallView` |
| 护士查看呼叫与定时器消息 | `MessagesView` |
| 医生书写检查结果 | `CheckRecordsView` |

## 说明

- 样式为简洁风格，桌面端侧边导航、移动端抽屉导航，表格横向滚动适配小屏。
- 真实模式的定时器由后端持久化和调度，服务重启后可恢复；Mock 模式不具备持久化保证。
- 本项目仅供本机演示：病人入口没有身份核验，费用为模拟数据，不能用于真实医疗业务。

## 交互式架构图

在浏览器打开 [交互式架构图](public/architecture-source.html)，可查看前端、Spring Boot 后端与本地数据的关系，并通过节点中的源码链接了解实现。源码链接固定到图中说明的初始版本；项目结构发生变化后需要重新生成。图的编辑数据保存在 `docs/architecture-source.json`。
