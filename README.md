# Tool_ORC - 批量OCR图片识别工具

## 📋 项目简介

这是一个基于百度AI OCR API的批量图片识别工具,可以自动识别游戏装备截图中的属性信息,并导出到Excel文件。

配套提供了AutoHotkey自动化截图脚本,可以快速批量获取游戏内装备截图。

## 🚀 快速开始

### 1. 前置要求

- JDK 8 或更高版本
- Maven 3.x
- 百度AI开放平台账号

### 2. 获取百度AI API密钥

1. 访问 [百度AI开放平台](https://ai.baidu.com/)
2. 注册/登录账号
3. 创建应用并获取 API Key 和 Secret Key
4. 确保开通了通用文字识别服务

### 3. 配置环境变量

#### Windows (PowerShell)

powershell
$env:BAIDU_OCR_API_KEY="your_api_key_here" 
$env:BAIDU_OCR_SECRET_KEY="your_secret_key_here" 
$env:OCR_INPUT_DIRECTORY="C:\path\to\images" 
$env:OCR_OUTPUT_PATH="C:\path\to\output"

#### Windows (CMD)

cmd 
set BAIDU_OCR_API_KEY=your_api_key_here 
set BAIDU_OCR_SECRET_KEY=your_secret_key_here 
set OCR_INPUT_DIRECTORY=C:\path\to\images 
set OCR_OUTPUT_PATH=C:\path\to\output

#### Linux/Mac

bash 
export BAIDU_OCR_API_KEY="your_api_key_here" 
export BAIDU_OCR_SECRET_KEY="your_secret_key_here" 
export OCR_INPUT_DIRECTORY="/path/to/images" 
export OCR_OUTPUT_PATH="/path/to/output"

**或者使用 `.env` 文件:**

1. 复制 `env.example` 为 `.env`
2. 编辑 `.env` 文件,填入你的配置
3. 在IDE中配置加载 `.env` 文件(如使用EnvFile插件)

### 4. 编译运行

bash 
mvn clean package 
java -jar target/tool-orc-2.0.0.jar

## ⚙️ 配置说明

### 环境变量列表

| 变量名 | 说明 | 必填 | 示例 |
|--------|------|------|------|
| `BAIDU_OCR_API_KEY` | 百度AI API Key | ✅ | `ut3e2NKOHs39J5KM0oZop6wD` |
| `BAIDU_OCR_SECRET_KEY` | 百度AI Secret Key | ✅ | `qWb5OjvvxAtb510Ct21PAPqbDBUkaOSw` |
| `OCR_INPUT_DIRECTORY` | 图片输入目录 | ✅ | `C:\Users\Desktop\images` |
| `OCR_OUTPUT_PATH` | Excel输出路径 | ❌ | `C:\Users\Desktop\output` |

## 🎮 自动化截图工具 (AutoHotkey)

本项目附带了 **绝区零驱动盘自动截图脚本**,可以快速批量截取游戏内装备图片。

### 脚本位置

AutoHotkey/ZZZ_DriveAutoScreenshot v2.ahk

### 功能特性

- ✨ 按照预设坐标自动点击驱动盘点位
- 📸 每次点击后自动调用Windows截图功能 (Win+Shift+PrintScreen)
- ⌨️ 支持随时按ESC终止脚本
- 🔄 支持无限循环模式,持续截图

### 使用方法

1. **安装 AutoHotkey v2.0**
   - 访问 [AutoHotkey官网](https://www.autohotkey.com/) 下载安装

2. **启动脚本**
   - 双击 `ZZZ_DriveAutoScreenshot v2.ahk` 运行
   - 或右键选择 "Run Script"

3. **开始截图**
   - 按下 `F1` 键启动自动截图流程
   - 脚本会依次点击预设的装备点位并自动截图

4. **终止脚本**
   - 任何时候按下 `ESC` 键即可终止

### 坐标配置

脚本预设了三排装备点位坐标:

autohotkey 
第一排 (y=260): [160, 300, 430, 560, 700, 840, 980, 1110, 1240] 
第二排 (y=440): [160, 300, 430, 560, 700, 840, 980, 1110, 1240] 
第三排 (y=610): [160, 300, 430, 560, 700, 840, 980, 1110, 1240]

如果你的屏幕分辨率不同,可以修改脚本中的坐标值来适配。

### 工作流程

1. 依次点击第一、二、三排的所有装备点位 (共27个点位)
2. 进入无限循环模式:
   - 点击底部刷新按钮 (160, 780)
   - 再次点击第三排所有点位
3. 按ESC键终止循环

### 延时配置

可以在脚本开头调整等待时间:

autohotkey 
global CLICK_DELAY := 1000 ; 点击后等待毫秒数 
global SCREENSHOT_DELAY := 500 ; 截图间隔毫秒数

## 🔒 安全提示

**重要:** 请勿将API密钥提交到代码仓库!

- ✅ 使用环境变量存储敏感信息
- ✅ 将 `.env` 文件添加到 `.gitignore`
- ❌ 不要在代码中硬编码密钥
- ❌ 不要提交包含真实密钥的配置文件

## 📝 功能特性

- ✨ 批量处理图片文件
- 🎯 智能识别装备属性
- 📊 自动导出Excel文件
- 🔄 支持重试机制
- 📈 实时进度显示
- 📸 配套自动化截图工具

## 🛠️ 技术栈

- Java 8
- Maven
- 百度AI OCR API
- Apache POI (Excel处理)
- SLF4J + Logback (日志)
- AutoHotkey v2.0 (自动化截图)

## 📄 License

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request!

---

**注意:** 本项目仅供学习交流使用,请遵守相关API使用条款和游戏用户协议。

创建 env.example 文件:

# 环境变量配置示例
# 复制此文件为 .env 并填入你的实际配置

# 百度AI OCR API密钥
BAIDU_OCR_API_KEY=your_api_key_here
BAIDU_OCR_SECRET_KEY=your_secret_key_here

# 图片输入目录（包含待识别图片的文件夹路径）
OCR_INPUT_DIRECTORY=C:\\Users\\YourName\\Desktop\\images

# Excel输出路径（可以是文件或目录）
OCR_OUTPUT_PATH=C:\\Users\\YourName\\Desktop\\output
