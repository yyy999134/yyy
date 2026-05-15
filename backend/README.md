# 股票投资策略预测系统 - 后端服务

基于 Spring Boot 的股票投资策略预测系统后端服务。

## 技术栈

- Java 21
- Spring Boot 3.2.0
- Spring Data JPA
- H2 Database
- Lombok

## 功能特性

### 多Agent架构
- **DataCollectorAgent**: 数据收集代理
- **TechnicalAnalysisAgent**: 技术分析代理
- **FundamentalAnalysisAgent**: 基本面分析代理
- **SentimentAnalysisAgent**: 情绪分析代理
- **StrategyOptimizationAgent**: 策略优化代理

### REST API

#### 股票数据
- `GET /api/stocks/{symbol}` - 获取股票历史数据
- `GET /api/stocks/{symbol}/range` - 获取指定日期范围的数据
- `POST /api/stocks/{symbol}/generate` - 生成模拟数据
- `POST /api/stocks` - 批量保存股票数据

#### 策略管理
- `GET /api/strategies` - 获取所有策略
- `GET /api/strategies/{id}` - 获取单个策略
- `POST /api/strategies` - 创建策略
- `PUT /api/strategies/{id}` - 更新策略
- `DELETE /api/strategies/{id}` - 删除策略

#### 预测分析
- `POST /api/predictions/analyze` - 运行单只股票分析
- `POST /api/predictions` - 运行多股票预测
- `GET /api/predictions` - 获取所有预测结果
- `GET /api/predictions/{symbol}` - 获取指定股票的预测结果

## 快速开始

### 环境要求
- JDK 21+
- Maven 3.8+

### 运行项目

```bash
cd backend
mvn spring-boot:run
```

### 访问服务

- API: http://localhost:8080/api/
- H2 Console: http://localhost:8080/h2-console

### 默认数据

系统启动时会自动创建：
- 5只股票的模拟数据 (AAPL, GOOGL, MSFT, AMZN, TSLA)
- 4个默认策略

## 项目结构

```
backend/
├── src/main/java/com/example/stock/
│   ├── controller/          # REST API 控制层
│   ├── service/             # 业务逻辑层
│   ├── repository/          # 数据访问层
│   ├── entity/              # 数据库实体
│   ├── dto/                 # 数据传输对象
│   ├── agent/               # Agent 模块
│   ├── config/              # 配置类
│   └── Application.java     # 启动类
├── src/main/resources/
│   └── application.yml      # 应用配置
└── pom.xml                  # Maven 配置
```

## 架构设计

```
┌─────────────────────────────────────────────────────────────┐
│                     前端应用 (Vue)                          │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   REST API Controller                       │
│  (StockDataController, StrategyController,                 │
│   PredictionController)                                    │
└─────────────────────────────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        ▼                     ▼                     ▼
┌───────────────┐   ┌─────────────────┐   ┌─────────────────┐
│ StockDataService │   │ StrategyService │   │ PredictionService │
└───────────────┘   └─────────────────┘   └─────────────────┘
        │                     │                     │
        ▼                     ▼                     ▼
┌───────────────┐   ┌─────────────────┐   ┌─────────────────┐
│ StockDataRepo │   │ StrategyRepo    │   │ PredictionRepo  │
└───────────────┘   └─────────────────┘   └─────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                     H2 Database                             │
└─────────────────────────────────────────────────────────────┘
```

## Agent 架构

```
                    AgentManager
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│DataCollector │  │ Technical    │  │ Fundamental  │
│   Agent      │  │ Analysis     │  │ Analysis     │
└──────────────┘  └──────────────┘  └──────────────┘
        │                │                │
        └────────────────┼────────────────┘
                         ▼
                    Aggregated
                    Result
```

## License

MIT License