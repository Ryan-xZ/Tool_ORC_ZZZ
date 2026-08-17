# Tool_ORC - 批量OCR图片识别工具（本地化版）

## 📋 项目简介

这是一个基于 **RapidOCR (PP-OCRv4 ONNX)** 的批量图片识别工具，技术路线对齐 [BetterGI](https://github.com/babalae/better-genshin-impact)，完全本地化运行，无需网络连接和 API 密钥。

可以自动识别游戏装备截图中的属性信息，并导出到 Excel 文件。配套提供了 AutoHotkey 自动化截图脚本，可以快速批量获取游戏内装备截图。

## 🚀 快速开始

### 1. 前置要求

- JDK 8 或更高版本
- Maven 3.x

> ✅ 无需百度AI账号，无需网络连接，首次运行自动下载 OCR 模型到本地。

### 2. 配置路径

在 `Main.java` 中修改以下常量：

```java
private static final String INPUT_DIRECTORY = "C:\\path\\to\\images";
private static final String OUTPUT_PATH = "C:\\path\\to\\output";
```

### 3. 编译运行

bash 
mvn clean package 
java -jar target/tool-orc-3.0.0.jar

## ⚙️ 配置说明

### 环境变量列表（可选）

| 变量名 | 说明 | 必填 | 示例 |
|--------|------|------|------|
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

**本项目完全本地化运行，不涉及任何 API 密钥。** 所有 OCR 推理均在本地完成，数据不会上传到任何服务器。

## 📝 功能特性

- ✨ 批量处理图片文件
- 🎯 智能识别装备属性
- 📊 自动导出 Excel 文件
- 🔄 支持重试机制
- 📈 实时进度显示
- 📸 配套自动化截图工具
- 🌐 **完全本地化运行，无需网络**
- ⚡ **本地 ONNX 推理，单张 0.3-1 秒**

## 🛠️ 技术栈

- Java 8
- Maven
- **RapidOCR (PP-OCRv4 ONNX)** - 本地 OCR 引擎
- OpenCV - 图像处理
- Apache POI - Excel 处理
- SLF4J + Logback - 日志
- AutoHotkey v2.0 - 自动化截图

> 技术路线对齐 [BetterGI](https://github.com/babalae/better-genshin-impact)：PaddleOCR ONNX + OpenCV，完全离线部署。

## 📄 License

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request!

---

**注意:** 本项目仅供学习交流使用，请遵守相关开源协议和游戏用户协议。

OCR 模型首次运行时自动下载到 `models/rapidocr/` 目录，后续运行直接使用本地缓存。
