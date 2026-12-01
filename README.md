# MybatisLogTools · 开发辅助工具箱

一个基于 Java Swing 的桌面开发辅助工具集合，内置 JSON / Base64 / 哈希 / URL / UUID / 时间戳 / 颜色 / Crontab / CSV 转 SQL / SQL 格式化 / JWT 解析 / 正则测试 / MyBatis 日志还原 / 文本对比 / 命名转换 等常用工具，左侧分类导航、右侧卡片式工作区，开箱即用。

> 项目原名 MybatisLogTools，现已扩展为通用开发小工具箱，后续将持续补充更多实用工具。

## ✨ 功能特性

- **零依赖运行**：`mvn package` 后产出单个可执行 jar，双击或 `java -jar` 即可启动，无需安装。
- **分类导航**：左侧树形菜单按功能分类，点击即切换，无需在多个窗口间来回跳转。
- **即时转换**：输入即出结果，结果区可一键复制，部分工具支持语法高亮。
- **深色主题**：基于 FlatLaf 现代化 UI，长时间使用不刺眼。
- **中文友好**：内置微软雅黑等宽字体，SQL / JSON 等结果中的中文正常显示，无乱码。

## 🛠 内置工具一览

| 分类 | 工具 | 说明 |
|------|------|------|
| 开发工具 | JSON 解析 | 格式化 / 压缩 / 语法校验，支持语法高亮 |
| 开发工具 | Base64 工具 | 标准与 URL 安全两种模式编解码 |
| 开发工具 | MD5 / SHA 哈希 | MD5 / SHA-1 / SHA-256 / SHA-512 计算 |
| 开发工具 | URL 编解码 | URL 编码 / 解码 |
| 开发工具 | UUID 生成 | 批量生成 UUID |
| 开发工具 | SQL 格式化 | 子句换行、AND / OR 缩进、子查询内嵌缩进、关键字大写 |
| 开发工具 | JWT 解析 | Base64URL 解码 Header / Payload，显示签发与过期时间 |
| 开发工具 | 正则测试 | 列出全部匹配区间、匹配内容与捕获分组 |
| 时间戳 | 时间戳转换 | 秒 / 毫秒时间戳 ↔ 日期互转 |
| 颜色 | 颜色转换 / 拾取 | HEX ↔ RGB 互转，带颜色预览 |
| 定时任务 | Crontab 解析 | 解析 cron 表达式并给出自然语言描述 |
| 数据 | CSV 转 SQL | CSV 文本转 INSERT 语句，支持表头 / 分隔符 / 引号策略 |
| 数据 | MyBatis 日志转 SQL | Preparing + Parameters 日志还原为可直接执行的 SQL |
| 文本 | 文本对比 | 按行对比两段文本，绿色新增 / 红色删除 |
| 文本 | 命名风格转换 | 小驼峰 / 大驼峰 / 下划线 / 常量 / 短横线互转 |

## 🚀 快速开始

### 环境要求

- JDK 8 及以上
- Maven 3.x（仅用于构建）

### 构建

```bash
git clone <repo-url>
cd MybatisLogTools
mvn clean package
```

构建完成后，在 `target/` 目录下会生成可执行 jar，例如 `mybatis-log-tools-1.0.0.jar`。

### 运行

```bash
java -jar target/mybatis-log-tools-1.0.0.jar
```

启动后进入主界面，左侧为分类导航树，右侧为工具工作区：

![主界面](docs/screenshots/01-main.png)

## 📖 工具使用说明

### JSON 解析

支持 JSON 格式化（美化缩进）、压缩（去空白）与语法校验。粘贴 JSON 后点击对应按钮即可，错误会以状态条提示。`张三 / 李四` 等中文内容正常显示。

![JSON 解析](docs/screenshots/02-JSON%20解析.png)

### Base64 工具

切换「标准」或「URL 安全」模式，输入文本后一键编码 / 解码。

![Base64 工具](docs/screenshots/03-Base64%20工具.png)

### MD5 / SHA 哈希

选择算法（MD5 / SHA-1 / SHA-256 / SHA-512），输入文本实时计算摘要，可切换大小写。

![MD5/SHA 哈希](docs/screenshots/04-MD5_SHA%20哈希.png)

### URL 编解码

对查询参数、含中文的 URL 进行编码或解码。

![URL 编解码](docs/screenshots/05-URL%20编解码.png)

### UUID 生成

一键生成 UUID，支持批量生成多行。

![UUID 生成](docs/screenshots/06-UUID%20生成.png)

### 时间戳转换

支持秒级 / 毫秒级时间戳与日期互转，自动识别输入类型。

![时间戳转换](docs/screenshots/07-时间戳转换.png)

### 颜色转换 / 拾取

HEX 与 RGB 互转，输入后实时显示颜色预览块，方便核对配色。

![颜色转换 / 拾取](docs/screenshots/08-颜色转换%20_%20拾取.png)

### Crontab 解析

输入 cron 表达式（如 `0 0 2 * * ?`），自动解析并给出可读的下次执行描述。

![Crontab 解析](docs/screenshots/09-Crontab%20解析.png)

### CSV 转 SQL

将 CSV 文本转换为 `INSERT` 语句。可设置表名、字段分隔符、是否首行作为表头、引号包裹策略，并支持合并为单条多值 `INSERT`。中文数据正常保留。

![CSV 转 SQL](docs/screenshots/10-CSV%20转%20SQL.png)

### SQL 格式化

粘贴压缩成一行的 SQL，一键展开为多行结构：`SELECT / FROM / WHERE / GROUP BY …` 等主子句换行，`AND / OR / ON` 额外缩进，子查询括号内嵌缩进，关键字统一大写。也支持「压缩」把多行 SQL 压成单行。字符串字面量与注释内容原样保留，不会被误改。

![SQL 格式化](docs/screenshots/11-SQL%20格式化.png)

### JWT 解析

粘贴 JWT（可带 `Bearer ` 前缀），自动 Base64URL 解码 Header 与 Payload 并美化 JSON，顶部显示算法、签发时间、过期时间与剩余有效期；已过期时状态条转红。仅做解码展示，不校验签名。

![JWT 解析](docs/screenshots/12-JWT%20解析.png)

### 正则测试

输入正则与测试文本，列出全部匹配的区间 `[start, end)`、匹配内容与各捕获分组，支持「忽略大小写」「多行模式」开关。表达式写错时状态条给出语法错误原因。

![正则测试](docs/screenshots/13-正则测试.png)

### MyBatis 日志转 SQL

粘贴 MyBatis 控制台的 `Preparing` 与 `Parameters` 两行日志，自动把 `?` 替换为真实参数，得到可直接执行、可直接粘贴到客户端的 SQL。支持 `1(Integer)`、`张三(String)`、`null`、`2024-01-01 00:00:00.0(Timestamp)` 等参数格式；值内含逗号（如 `张三, 先生`）也能正确识别，字符串中的单引号会自动转义。占位符与参数数量不一致时会明确提示。

![MyBatis 日志转 SQL](docs/screenshots/14-MyBatis%20日志转%20SQL.png)

### 文本对比

把两段配置 / SQL / JSON 分别贴入左右两侧，按行做 LCS 对比：绿色 `+` 为新增行、红色 `-` 为删除行，状态条统计新增与删除行数。

![文本对比](docs/screenshots/15-文本对比.png)

### 命名风格转换

输入任意风格的名字（`user_login_name`、`userName`、`HTTPServer` 均可），实时输出小驼峰 / 大驼峰 / 下划线 / 常量 / 短横线五种结果，并展示拆分出的词根。`HTTPServer` 这类连续大写会正确拆成 `http` + `server`。

![命名风格转换](docs/screenshots/16-命名风格转换.png)

## 🧩 扩展新工具

工具均继承 `com.devtoolbox.core.ToolPanel`，并实现 `build(ToolShell)` 方法：

1. 在 `com.devtoolbox.tools` 包下新建工具类，继承 `ToolPanel`；
2. 在构造器中设置 `category`（分类）、`title`（名称）、`description`（说明）；
3. 在 `build(ToolShell shell)` 中实现 UI 与交互逻辑；
4. 在 `MainFrame#initRegistry()` 中调用 `ToolRegistry.register(new YourTool())` 完成登记。

纯算法建议放在 `com.devtoolbox.core.Algorithms`（静态方法），UI 委托调用，便于单元测试。

> **约定**：代码 / 文本区字体统一使用 `Ui.MONO_FONT`（微软雅黑），不要直接 `new Font("Consolas", ...)` —— Consolas 不含中文字形，会导致结果中的中文显示为乱码。
>
> **约定**：`seedDemo()` 会以 `shell = null` 调用工具内的转换方法（截图 / 演示路径），因此转换方法里写状态栏必须判空，否则 NPE 会清空刚生成的结果。

## 🧪 测试

```bash
mvn test
```

核心算法（JSON / Base64 / 哈希 / URL / UUID / 时间戳 / 颜色 / Crontab / CSV / SQL 格式化 / JWT / MyBatis 日志还原 / 正则 / 文本对比 / 命名转换 等）均有 JUnit 5 单元测试覆盖，入口为 `AlgorithmsTest`，当前共 31 个用例。

界面回归通过 `ScreenshotApp` 完成：它依次选中每个工具、调用 `seedDemo()` 填入示例并离屏渲染 PNG，可直接目视检查布局与中文渲染：

```bash
mvn test-compile
mvn dependency:build-classpath -Dmdep.outputFile=target/cp.txt
java -cp "target/classes;target/test-classes;$(cat target/cp.txt)" \
     com.devtoolbox.tools.ScreenshotApp docs/screenshots
```

## 📦 技术栈

- **语言 / 构建**：Java 8 / Maven
- **UI**：Swing + FlatLaf（主题）+ MigLayout（布局）+ RSyntaxTextArea（代码高亮）
- **JSON**：Gson

## 📁 目录结构

```
src/main/java/com/devtoolbox/
├── DevToolboxApp.java        # 启动入口
├── core/                     # 框架核心：Ui / ToolPanel / ToolShell / ToolRegistry / Algorithms / MainFrame
└── tools/                    # 各具体工具实现
src/test/java/...             # 单元测试 + 截图脚本
docs/screenshots/             # 工具界面截图
```

## 📄 许可证

内部开发工具，可自由使用与二次开发。
