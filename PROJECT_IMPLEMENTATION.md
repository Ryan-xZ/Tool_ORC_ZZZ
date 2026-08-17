# Tool_ORC 项目实现文档

## 项目概述

Tool_ORC 是一个**本地化批量 OCR 工具**，专为《绝区零》驱动盘（装备）截图设计。基于 RapidOCR (PP-OCRv4 ONNX) 实现完全离线运行。

**核心流程：** 截图输入 → 4区域裁剪 → OCR识别 → 文本解析 → 三层校验 → Excel输出

## 项目结构

```
Tool_ORC/
├── src/main/java/com/toolorc/
│   ├── Main.java                          # 主入口（CLI模式）
│   ├── config/
│   │   └── AppConfig.java                 # 所有配置常量（正则、坐标、游戏规则）
│   ├── model/
│   │   ├── AttributeEntry.java            # 单属性条目模型（含校验状态字段）
│   │   └── DriveData.java                 # 驱动盘完整数据模型（含可靠性字段）
│   ├── service/
│   │   ├── RapidOcrService.java           # OCR引擎封装（单例，TextBlock位置重建）
│   │   ├── OcrTextParser.java             # 文本解析器（裁剪+解析+装备名纠错）
│   │   ├── ImageProcessingService.java    # 核心业务编排（4区域处理+校验集成）
│   │   └── ExcelExportService.java        # Excel导出（智能数值格式）
│   └── util/
│       └── AttributeVerifyUtil.java       # 三层属性校验工具
├── src/main/resources/
│   └── logback.xml                        # 日志配置
├── KNOWN_DRIVE_NAMES.txt                  # 装备名称表（外部配置，可编辑）
├── pom.xml                                # Maven构建配置
└── AutoHotkey/
    └── ZZZ_DriveAutoScreenshot v2.ahk     # 自动截图脚本
```

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 8 |
| 构建 | Maven | - |
| OCR引擎 | RapidOCR (PP-OCRv4 ONNX) | 0.0.7 |
| 图像处理 | OpenCV (openpnp) | 4.7.0-0 |
| Excel | Apache POI | 5.2.5 |
| 日志 | SLF4J + Logback | 2.0.9 / 1.4.11 |

## 核心模块详解

### 1. 图像裁剪与 OCR（OcrTextParser + RapidOcrService）

**裁剪模型：** 左上角坐标(X,Y) + 宽度(W) + 高度(H)，4个独立区域：

| 区域 | 用途 | 坐标配置 |
|------|------|----------|
| 名称区 | 装备名称+分区 | REGION_NAME_X/Y/W/H |
| 等级区 | 当前等级 | REGION_LEVEL_X/Y/W/H |
| 主属性区 | 主属性名+值 | REGION_MAIN_X/Y/W/H |
| 副属性区×4 | 4条副属性 | REGION_SUB1~4_X/Y/W/H |

**OCR 文本重建：** RapidOcrService 使用 TextBlock 的包围盒坐标，按 Y 坐标分行（容差20px），同行内按 X 排序，重建正确的多行文本。解决了 PP-OCRv4 的 `getStrRes()` 简单拼接导致的行序混乱问题。

**装备名称纠错：** 基于编辑距离（Levenshtein Distance）匹配 `KNOWN_DRIVE_NAMES.txt` 中的已知名称表。距离≤2自动纠正，≥3标记`*`前缀。

### 2. 副属性解析（OcrTextParser.parseSingleSubAttribute）

**解析流程（v3.1 两阶段方案）：**
1. **OCR 文本预处理**（AttributeVerifyUtil.normalizeOcrText）：
   - 全角符号归一（＋→+, ％→%, ．→.）
   - 字符混淆修正（O→0, l→1, S→5 等）
   - 去除"副属性"前缀
   - **去除所有空格**（OCR输出本身无空格，偶尔出现的空格是噪声）
2. **终止标记检测**（套装效果/查看）
3. **顺序归一化**（normalizeOrder）：
   - 格式A（词条名在前，77%）: `防御力+19.6%` → 不变
   - 格式B（数值在前，23%）: `18异常精通+1` → `异常精通+1 18`
4. **提取词条名**（已知词条名正则贪婪匹配）
5. **智能分割命中数与数值**（findBestSplit）：
   - 候选分割点：命中数取1位或2位
   - 用游戏规则验证：(1+plus)×base ≈ value
   - 例如 `防御力+19.6%` → plus=1, val=9.6% → (1+1)×4.8=9.6 ✓
6. **词条名标准化**（normalizeTraitName(name, isPercent)）
7. **数值校验反推**（verifyAndInfer）
8. 词条名匹配失败时回退到旧式 ATTRIBUTE_PATTERN 解析（Legacy 兜底）

**核心算法：**
```
findBestSplit(traitName, numPart)
  → 尝试命中数取1位或2位
  → 用 getBaseValuesFor(traitName) 获取所有可能的基础值
  → 计算 (1+plus) × base 与 val 的误差
  → 误差最小的分割点即为正确结果

getBaseValuesFor("攻击力") → [3.0, 19.0]  // 攻击% 或 固定攻击
getBaseValuesFor("生命值") → [3.0, 112.0]  // 生命% 或 固定生命
getBaseValuesFor("防御力") → [4.8, 15.0]  // 防御% 或 固定防御
```

**关键修复（v3.1）：**
| 问题 | 根因 | 修复 |
|------|------|------|
| 穿透值/异常精通 100% 空值 | 旧正则不支持无空格粘连 | 两阶段解析 + findBestSplit |
| 命中数识别率 0% | 三步走非互斥导致覆盖 | findBestSplit 用游戏规则验证分割点 |
| 数值在前格式不支持 | 旧正则假设词条名在前 | normalizeOrder 顺序归一化 |
| 词条名含+N后缀 | +N被当作词条名一部分 | 已知词条名正则精确提取 |
| 固定值词条错标为百分比 | TRAIT_ALIAS_MAP 无条件映射 | normalizeTraitName(name, isPercent) |

### 3. 三层属性校验（AttributeVerifyUtil）

| 层级 | 校验内容 | 规则 |
|------|----------|------|
| 第一层 | 单词条数值 | 理论值 = (强化次数+1) × 单档基础值，误差≤0.05 |
| 第二层 | 全局掷点总和 | 满级盘: sum=4(3词条) 或 sum=5(4词条) |
| 第三层 | 业务规则 | 副属性≤4、无重复词条、单条命中≤上限 |

**校验结果：**
- `reliability`: high（全部通过）/ warning（部分异常可修复）/ low（无法修复）
- 每个 AttributeEntry 记录 `plusOcr`/`plusInfer`/`verifyOk`/`autoFixed` 状态

**数值反推：** 当 OCR 命中数与数值不匹配时，通过 `displayValue / baseValue` 反推正确的强化次数。

### 4. Excel 导出（ExcelExportService）

**智能数值格式：**
- 百分数（如 "9.6%"）→ 转为小数 0.096，以百分比格式显示
- 纯数字（如 "500"）→ 以数字格式存储
- 带 `+` 前缀的值 → 自动去掉 `+` 再解析为数字
- 其他 → 保持文本格式

**可靠性列：** 最后一列显示 high/warning/low，low 级别用红色加粗标记。

### 5. 处理流程编排（ImageProcessingService）

```
processImage(File)
  ├── 1. 读取图片
  ├── 2. 裁剪+OCR 名称区 → parseDriveName + parseDriveZone
  ├── 3. 裁剪+OCR 等级区 → parseLevel
  ├── 4. 裁剪+OCR 主属性区 → parseMainAttribute
  ├── 5. 裁剪+OCR 副属性区×4 → parseSingleSubAttribute ×4
  ├── 6. 三层校验 → AttributeVerifyUtil.verify()
  │     └── 回写校验结果到 AttributeEntry 和 DriveData
  └── 7. 分区异常时重试名称区（最多2次）
```

**批量处理特性：**
- 单区域OCR为空时自动重试2次（间隔200ms）
- 单图片处理失败时重试3次（递增间隔）
- 连续失败5次自动开启调试图片保存
- 每100张输出进度报告
- 批量结束后统计可靠性分布

## 配置说明

### AppConfig 关键配置

| 配置项 | 说明 | 示例 |
|--------|------|------|
| REGION_*_X/Y/W/H | 4区域裁剪坐标 | 针对1920×1080分辨率 |
| TRAIT_BASE_VALUE_MAP | 词条单档基础值 | 暴击率=2.4, 攻击%=3.0 |
| TRAIT_ALIAS_MAP | 词条别名映射 | "攻击"→"攻击%"（攻击力/生命值/防御力已移除，由上下文判断） |
| PERCENTAGE_TRAITS | 百分比词条集合 | 暴击率, 暴击伤害, 攻击%... |
| MAX_DRIVE_LEVEL | 满级等级 | 15 |
| SUM_PLUS_3/4_TRAITS | 满级盘强化总和 | 3词条=4, 4词条=5 |

### 外部配置文件

- **KNOWN_DRIVE_NAMES.txt**：装备名称表，每行一个名称，`#`开头为注释

## 已知 Bug 与修复记录

| Bug | 根因 | 修复方案 |
|-----|------|----------|
| 副属性数值识别为空 | ATTRIBUTE_PATTERN 不支持`+`号前缀 | 正则加`[+-]?` |
| Excel中数值显示为文本 | NUMBER_PATTERN 不匹配`+9.6%` | setSmartCellValue 先去掉`+` |
| 命中数只能识别1-9 | HIT_PATTERN 只匹配1位数字 | 改为`\d{1,2}` |
| OCR字符混淆 | 数字与字母形近 | normalizeOcrText 预处理 |
| 校验工具未集成 | AttributeVerifyUtil 未被调用 | ImageProcessingService 中集成 |
| 项目目录结构混乱 | `com.toolorc/`点号文件夹 | 统一到 `com/toolorc/` |
| 穿透值/异常精通 100% 空值 | 旧正则不支持无空格粘连 | 两阶段解析 + findBestSplit |
| 命中数识别率 0% | 三步走非互斥导致覆盖 | findBestSplit 游戏规则验证分割点 |
| 数值在前格式不支持(23%) | 旧正则假设词条名在前 | normalizeOrder 顺序归一化 |
| 词条名含+N后缀 | +N被当作词条名一部分 | 已知词条名正则精确提取 |
| 固定值词条错标为百分比 | TRAIT_ALIAS_MAP 无条件映射 | normalizeTraitName(name, isPercent) |
| 日志文件过大（10+MB） | DEBUG全量写入文件 | FILE appender加ThresholdFilter(INFO)+滚动策略 |

## 给其他 AI 的优化建议

### 当前可优化方向

1. **GUI 界面**：当前仅 CLI 模式，可添加 Swing GUI（进度条、结果预览、可靠性颜色标记）
2. **多线程处理**：批量处理时可用线程池并行（OCR引擎是单例，需要注意线程安全）
3. **坐标自适应**：当前坐标固定为1920×1080，可根据图片尺寸自动缩放
4. **单元测试**：为 AttributeVerifyUtil 和 OcrTextParser 添加测试用例
5. **校验规则完善**：当前 TRAIT_BASE_VALUE_MAP 中的基础值可能需要根据游戏版本更新

### 修改注意事项

- 坐标配置在 AppConfig 中集中管理，修改时注意联动
- 装备名称表 KNOWN_DRIVE_NAMES.txt 是外部文件，不要硬编码到代码中
- RapidOCR 引擎是单例模式（双重检查锁），不要创建多个实例
- 修改正则时注意覆盖所有边界场景（无强化、双位数命中、中英文混合等）
- 日志配置：CONSOLE 输出 DEBUG，FILE 只写 INFO+（由 ThresholdFilter 控制）
- 修改日志级别时注意：per-image 详情用 DEBUG，批量统计/错误用 INFO/WARN
