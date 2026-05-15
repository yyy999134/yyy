# 股票投资策略预测系统 - 前端应用

基于 Vue 3 的股票投资策略预测系统前端应用，采用 VSCode 风格的 IDE 界面设计。

## 技术栈

- Vue 3.4+
- Vue Router 4.3+
- Vite 5.1+
- ECharts 5.5+
- Lucide Vue Next (图标库)
- Axios (HTTP客户端)
- SCSS

## 功能特性

### 界面特点
- VSCode风格的深色主题界面
- 侧边栏导航和标签页系统
- 实时股票监视列表
- 响应式布局设计

### 核心功能
1. **Dashboard** - 市场概览和关键指标展示
2. **Stock Analysis** - 股票详情分析和技术指标
3. **Strategy Management** - 策略管理（增删改查）
4. **Prediction Results** - 预测结果展示和筛选

## 快速开始

### 环境要求
- Node.js 18+
- npm 9+

### 安装依赖

```bash
cd frontend
npm install
```

### 开发模式

```bash
npm run dev
```

访问 http://localhost:5173

### 生产构建

```bash
npm run build
```

### 预览构建结果

```bash
npm run preview
```

## 项目结构

```
frontend/
├── src/
│   ├── components/          # 可复用组件
│   ├── views/              # 页面视图
│   │   ├── Dashboard.vue
│   │   ├── StockAnalysis.vue
│   │   ├── StrategyManagement.vue
│   │   └── PredictionResults.vue
│   ├── services/           # API服务
│   │   └── api.js
│   ├── utils/              # 工具函数
│   │   └── helpers.js
│   ├── router/             # 路由配置
│   │   └── index.js
│   ├── App.vue             # 根组件
│   ├── main.js             # 入口文件
│   └── style.css           # 全局样式
├── public/                 # 静态资源
├── index.html              # HTML模板
├── vite.config.js          # Vite配置
└── package.json            # 项目配置
```

## 界面预览

### 配色方案
```
背景色: #1e1e1e (VSCode主题色)
侧边栏: #252526
卡片背景: #2d2d30
边框色: #3c3c3c
文字色: #d4d4d4
强调色: #007acc (蓝色)
```

### 图标库
使用 Lucide Vue Next 图标库，包含：
- 导航图标
- 操作按钮图标
- 状态指示图标

## API 接口

前端通过以下接口与后端通信：

| 模块 | 方法 | 路径 | 描述 |
|------|------|------|------|
| 股票数据 | GET | /api/stocks/{symbol} | 获取股票历史数据 |
| 股票数据 | POST | /api/stocks/{symbol}/generate | 生成模拟数据 |
| 策略管理 | GET | /api/strategies | 获取所有策略 |
| 策略管理 | POST | /api/strategies | 创建策略 |
| 策略管理 | PUT | /api/strategies/{id} | 更新策略 |
| 策略管理 | DELETE | /api/strategies/{id} | 删除策略 |
| 预测分析 | POST | /api/predictions/analyze | 运行分析 |
| 预测分析 | POST | /api/predictions | 运行预测 |
| 预测分析 | GET | /api/predictions | 获取预测结果 |

## 开发指南

### 添加新页面
1. 在 `src/views/` 目录创建新组件
2. 在 `src/router/index.js` 注册路由
3. 在 `src/App.vue` 添加导航项

### 添加新组件
1. 在 `src/components/` 目录创建组件
2. 在需要的页面中导入使用

### 样式规范
- 使用 CSS 变量定义颜色和尺寸
- 遵循 BEM 命名规范
- 使用 scoped 样式避免冲突

## License

MIT License