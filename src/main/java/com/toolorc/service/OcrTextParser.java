package com.toolorc.service;

import com.toolorc.config.AppConfig;
import com.toolorc.model.AttributeEntry;
import com.toolorc.util.AttributeVerifyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OCR 文本解析器
 * <p>
 * 负责图像区域裁剪和 OCR 文本的结构化解析。
 * 将"区域裁剪"与"文本解析"职责分离。
 * </p>
 */
public class OcrTextParser {
    private static final Logger logger = LoggerFactory.getLogger(OcrTextParser.class);

    /** 装备名称匹配正则：中文名称 + 可选数字分区 */
    private static final Pattern DRIVE_NAME_PATTERN = Pattern.compile(AppConfig.DRIVE_NAME_PATTERN);

    /** 等级匹配正则：等级 x/y 格式 */
    private static final Pattern LEVEL_PATTERN = Pattern.compile(AppConfig.LEVEL_PATTERN);

    /** 属性值匹配正则：中文/英文属性名 + 数值（支持+号前缀） */
    private static final Pattern ATTRIBUTE_PATTERN = Pattern.compile(AppConfig.ATTRIBUTE_PATTERN);

    /** 命中数匹配正则：末尾的 +数字 */
    private static final Pattern HIT_PATTERN = Pattern.compile(AppConfig.HIT_PATTERN);

    /** 副属性单行统一解析正则（一次提取词条名、命中数、数值、百分号） */
    private static final Pattern ZZZ_SUB_ATTR_PATTERN = Pattern.compile(AppConfig.ZZZ_SUB_ATTR_PATTERN);

    /** 已知装备名称表缓存（懒加载，首次调用时从文件读取） */
    private volatile List<String> knownDriveNamesCache;

    // ==================== 图像裁剪 ====================

    /**
     * 按指定坐标裁剪图像区域
     *
     * @param image 原始图像
     * @param x     左上角X坐标
     * @param y     左上角Y坐标
     * @param w     X偏移（裁剪宽度）
     * @param h     Y偏移（裁剪高度）
     * @return 裁剪后的区域图像
     */
    public BufferedImage cropRegion(BufferedImage image, int x, int y, int w, int h) {
        if (x + w > image.getWidth()) {
            w = image.getWidth() - x;
            logger.warn("裁剪宽度超出图像边界，自动调整为: {}", w);
        }
        if (y + h > image.getHeight()) {
            h = image.getHeight() - y;
            logger.warn("裁剪高度超出图像边界，自动调整为: {}", h);
        }
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException(
                    "裁剪起始坐标无效: x=" + x + ", y=" + y);
        }

        BufferedImage region = image.getSubimage(x, y, w, h);
        logger.debug("图像裁剪完成: 区域({}, {}, {}, {})", x, y, w, h);
        return region;
    }

    // ==================== 驱动名称区域解析 ====================

    /**
     * 从驱动名称区域 OCR 文本中提取装备名称
     *
     * @param ocrText 驱动名称区域的 OCR 文本
     * @return 装备名称，未找到时返回 "未知装备"
     */
    public String parseDriveName(String ocrText) {
        String[] lines = ocrText.split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Matcher matcher = DRIVE_NAME_PATTERN.matcher(trimmed);
            if (matcher.find()) {
                String name = matcher.group(1).trim();
                if (!isInvalidLine(name) && name.length() >= 2) {
                    String corrected = correctDriveName(name);
                    if (corrected.startsWith("*")) {
                        logger.warn("装备名称未匹配已知列表(差>2字): \"{}\" -> \"{}\"", name, corrected);
                    } else if (!corrected.equals(name)) {
                        logger.info("装备名称纠错: \"{}\" -> \"{}\"", name, corrected);
                    } else {
                        logger.debug("提取到装备名称: {}", name);
                    }
                    return corrected;
                }
            }
        }
        logger.warn("未能从 OCR 文本中提取装备名称, 原文: {}", ocrText);
        return "未知装备";
    }

    private String correctDriveName(String ocrName) {
        List<String> knownNames = getKnownDriveNames();
        if (knownNames.isEmpty()) {
            return ocrName;
        }

        String bestMatch = null;
        int bestDist = Integer.MAX_VALUE;

        for (String known : knownNames) {
            int dist = editDistance(ocrName, known);
            if (dist < bestDist) {
                bestDist = dist;
                bestMatch = known;
            }
        }

        if (bestDist == 0) {
            return ocrName;
        }
        if (bestDist <= 2) {
            return bestMatch;
        }
        return "*" + ocrName;
    }

    private int editDistance(String s, String t) {
        int m = s.length(), n = t.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (s.charAt(i - 1) == t.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],
                            Math.min(dp[i - 1][j], dp[i][j - 1]));
                }
            }
        }
        return dp[m][n];
    }

    private List<String> getKnownDriveNames() {
        if (knownDriveNamesCache != null) {
            return knownDriveNamesCache;
        }
        synchronized (this) {
            if (knownDriveNamesCache != null) {
                return knownDriveNamesCache;
            }
            knownDriveNamesCache = loadKnownDriveNames();
            return knownDriveNamesCache;
        }
    }

    private List<String> loadKnownDriveNames() {
        File file = new File(AppConfig.KNOWN_DRIVE_NAMES_FILE);
        if (!file.exists()) {
            logger.warn("已知装备名称表文件不存在: {}，名称纠错功能未启用", file.getAbsolutePath());
            return Collections.emptyList();
        }

        List<String> names = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    names.add(trimmed);
                }
            }
        } catch (Exception e) {
            logger.error("加载已知装备名称表失败: {}", file.getAbsolutePath(), e);
            return Collections.emptyList();
        }

        logger.info("已加载 {} 个已知装备名称（来自 {}）", names.size(), file.getName());
        return Collections.unmodifiableList(names);
    }

    /**
     * 从驱动名称区域 OCR 文本中提取装备分区号
     *
     * @param ocrText 驱动名称区域的 OCR 文本
     * @return 装备分区号（1-6），未找到时返回 0
     */
    public int parseDriveZone(String ocrText) {
        String[] lines = ocrText.split("\n");
        Pattern zonePattern = Pattern.compile("[\\[\\[【](\\d)[\\]\\]】]");
        for (String line : lines) {
            Matcher matcher = zonePattern.matcher(line.trim());
            if (matcher.find()) {
                try {
                    int zone = Integer.parseInt(matcher.group(1));
                    if (zone >= AppConfig.ZONE_MIN_VALUE && zone <= AppConfig.ZONE_MAX_VALUE) {
                        logger.debug("从名称行提取分区号: {}", zone);
                        return zone;
                    }
                } catch (NumberFormatException e) {
                    logger.debug("名称行分区号解析失败");
                }
            }
        }

        Matcher levelMatcher = LEVEL_PATTERN.matcher(ocrText);
        if (levelMatcher.find()) {
            try {
                int zone = Integer.parseInt(levelMatcher.group(2));
                if (zone >= AppConfig.ZONE_MIN_VALUE && zone <= AppConfig.ZONE_MAX_VALUE) {
                    logger.debug("从等级行提取分区号: {}", zone);
                    return zone;
                }
            } catch (NumberFormatException e) {
                logger.debug("等级行分区号解析失败");
            }
        }

        logger.warn("未能从 OCR 文本中提取装备分区号, 原文: {}", ocrText);
        return 0;
    }

    // ==================== 等级区域解析 ====================

    /**
     * 从等级区域 OCR 文本中提取装备等级
     *
     * @param ocrText 等级区域的 OCR 文本
     * @return 装备当前等级，未找到时返回 0
     */
    public int parseLevel(String ocrText) {
        Matcher matcher = LEVEL_PATTERN.matcher(ocrText);
        if (matcher.find()) {
            try {
                int level = Integer.parseInt(matcher.group(1));
                logger.debug("提取到装备等级: {}/{}", level, matcher.group(2));
                return level;
            } catch (NumberFormatException e) {
                logger.warn("等级数字解析失败: {}", matcher.group(1));
            }
        }
        String trimmed = safeTrim(ocrText);
        Matcher numMatcher = Pattern.compile("\\d+").matcher(trimmed);
        if (numMatcher.find()) {
            try {
                int level = Integer.parseInt(numMatcher.group());
                logger.debug("从纯数字提取装备等级: {}", level);
                return level;
            } catch (NumberFormatException e) {
                logger.debug("纯数字等级解析失败");
            }
        }
        logger.warn("未能从 OCR 文本中提取装备等级, 原文: {}", ocrText);
        return 0;
    }

    // ==================== 主属性区域解析 ====================

    /**
     * 从主属性区域 OCR 文本中提取主属性信息
     *
     * @param ocrText 主属性区域的 OCR 文本
     * @return 长度为2的数组 [属性名, 属性值]；未找到时返回 ["", ""]
     */
    public String[] parseMainAttribute(String ocrText) {
        String[] result = {"", ""};
        String[] lines = ocrText.split("\n");

        boolean foundMarker = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.contains(AppConfig.MAIN_ATTRIBUTE_MARKER)) {
                foundMarker = true;
                String afterMarker = trimmed.substring(
                        trimmed.indexOf(AppConfig.MAIN_ATTRIBUTE_MARKER) + AppConfig.MAIN_ATTRIBUTE_MARKER.length()
                ).trim();
                if (!afterMarker.isEmpty()) {
                    String[] parts = parseAttributeValue(afterMarker);
                    if (!parts[0].isEmpty() && !parts[1].isEmpty()) {
                        return parts;
                    }
                }
                continue;
            }
            if (foundMarker && !isInvalidLine(trimmed)) {
                String[] parts = parseAttributeValue(trimmed);
                if (!parts[0].isEmpty() && !parts[1].isEmpty()) {
                    return parts;
                }
            }
        }

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || isInvalidLine(trimmed)) {
                continue;
            }
            String[] parts = parseAttributeValue(trimmed);
            if (!parts[0].isEmpty() && !parts[1].isEmpty()) {
                return parts;
            }
        }

        logger.warn("未能从 OCR 文本中提取主属性, 原文: {}", ocrText);
        return result;
    }

    // ==================== 副属性区域解析（v3.1 两阶段方案） ====================

    /** 已知词条名匹配正则（贪婪匹配最长已知词条名） */
    private static final Pattern TRAIT_NAME_PATTERN =
            Pattern.compile("^(" + AppConfig.KNOWN_TRAITS + ")(.*)$");

    /** 数值在前格式匹配正则（如 "18异常精通+1"） */
    private static final Pattern VALUE_FIRST_PATTERN =
            Pattern.compile("^([\\d.]+%?)(.+)$");

    /**
     * 从单个副属性区域的 OCR 文本中解析属性条目（v3.1 两阶段方案）
     * <p>
     * 阶段1：顺序归一化（不管什么顺序，先转成"词条名+命中数+数值"标准格式）<br>
     * 阶段2：智能分割命中数与数值（用游戏规则验证分割点）
     * </p>
     *
     * @param ocrText 单个副属性区域的 OCR 文本
     * @return 解析出的属性条目；解析失败时返回 null
     */
    public AttributeEntry parseSingleSubAttribute(String ocrText) {
        // Step 1: OCR 文本预处理（去空格、字符混淆修正、去"副属性"前缀）
        String text = AttributeVerifyUtil.normalizeOcrText(ocrText);
        if (text == null || text.isEmpty() || isInvalidLine(text)) {
            return null;
        }

        // Step 2: 终止标记检测
        if (text.startsWith(AppConfig.SET_EFFECT_MARKER) || text.startsWith(AppConfig.VIEW_MARKER)) {
            return null;
        }

        // Step 3: 顺序归一化（数值在前 → 转成词条名在前）
        text = normalizeOrder(text);

        // Step 4: 提取词条名（贪婪匹配最长已知词条名）
        String traitName = null;
        String remainder = null;
        Matcher tm = TRAIT_NAME_PATTERN.matcher(text);
        if (tm.matches()) {
            traitName = tm.group(1);
            remainder = tm.group(2);
        } else {
            // 词条名匹配失败，回退到旧式解析
            return parseSingleSubAttributeLegacy(ocrText);
        }

        // Step 5: remainder 为空 → OCR 漏识别数值
        if (remainder.isEmpty()) {
            logger.warn("OCR漏识别数值: 词条=[{}], 原始文本=[{}]", traitName, ocrText);
            String stdName = AttributeVerifyUtil.normalizeTraitName(traitName, false);
            return AttributeEntry.missingValue(stdName, ocrText);
        }

        // Step 6: 智能分割命中数与数值
        int plusOcr = 0;
        String valueStr = remainder;

        if (remainder.startsWith("+")) {
            // 去掉+号，后面是粘连的命中数+数值（如 "19.6%" 或 "1224"）
            String numPart = remainder.substring(1);
            // 用游戏规则验证找到正确的分割点
            int[] splitResult = findBestSplit(traitName, numPart);
            plusOcr = splitResult[0];
            valueStr = numPart.substring(String.valueOf(plusOcr).length());
        }
        // 不以+开头 → 无命中数，valueStr = remainder

        // Step 7: 解析数值
        double displayValue;
        boolean isPercent;
        try {
            if (valueStr.endsWith("%")) {
                displayValue = Double.parseDouble(valueStr.substring(0, valueStr.length() - 1));
                isPercent = true;
            } else {
                displayValue = Double.parseDouble(valueStr);
                isPercent = false;
            }
        } catch (NumberFormatException e) {
            logger.debug("数值解析失败: valueStr=[{}], 原始文本=[{}]", valueStr, ocrText);
            return AttributeEntry.failed(ocrText, "VALUE_PARSE_ERROR: " + valueStr);
        }

        // Step 8: 词条名标准化（根据 isPercent 区分固定值/百分比）
        String stdName = AttributeVerifyUtil.normalizeTraitName(traitName, isPercent);

        // Step 9: 构建结果
        String formattedValue = isPercent ? String.valueOf(displayValue) + "%" : String.valueOf(displayValue);
        AttributeEntry entry = new AttributeEntry(stdName, plusOcr, formattedValue, isPercent);
        entry.setRawName(traitName);
        entry.setRawText(ocrText);
        entry.setStatus("OK");

        logger.debug("副属性解析成功: {} +{} = {} (原始: {})", stdName, plusOcr, formattedValue, ocrText);

        // Step 10: 数值校验反推（兜底）
        AttributeVerifyUtil.verifyAndInfer(entry);

        return entry;
    }

    /**
     * 顺序归一化：将数值在前格式转为词条名在前
     * <p>
     * 支持两种 OCR 输出格式：
     * <ul>
     *   <li>格式A（词条名在前，77%）: "防御力+19.6%" → 不变</li>
     *   <li>格式B（数值在前，23%）: "18异常精通+1" → "异常精通+1 18"</li>
     * </ul>
     */
    private static String normalizeOrder(String text) {
        text = text.trim();

        // 数值在前：以数字或数字%开头
        Matcher vm = VALUE_FIRST_PATTERN.matcher(text);
        if (vm.matches()) {
            String value = vm.group(1);
            String rest = vm.group(2).trim();
            // rest 包含词条名（可能带+N），value 是数值
            // 返回 "词条名+N 数值"，中间用空格分隔
            return rest + " " + value;
        }

        // 词条名在前，直接返回
        return text;
    }

    /**
     * 在粘连的命中数和数值中找到正确的分割点
     * <p>
     * 利用游戏规则：总命中数 × 单档基础值 ≈ 显示数值，验证各候选分割点。
     * 例如 "19.6%" → plus=1, val=9.6% → (1+1)×4.8=9.6 ✓
     * </p>
     *
     * @param traitName 词条名（如"防御力"）
     * @param numPart   命中数和数值粘连的字符串（如"19.6%" 或 "1224"）
     * @return int[2]：[0]=命中数plus, [1]=0百分比/1百分比
     */
    private static int[] findBestSplit(String traitName, String numPart) {
        // 候选分割点：命中数取1位或2位
        int bestPlus = 0;
        double bestError = Double.MAX_VALUE;
        int bestIsPercent = 0;

        for (int digits = 1; digits <= 2; digits++) {
            if (digits >= numPart.length()) continue;

            int plus;
            try {
                plus = Integer.parseInt(numPart.substring(0, digits));
            } catch (NumberFormatException e) {
                continue;
            }
            // plus=0 表示无强化（初始词条也是1次命中），plus 1-5 为强化次数
            if (plus < 0 || plus > 5) continue;

            String valStr = numPart.substring(digits);
            boolean isPercent = valStr.endsWith("%");
            double val;
            try {
                val = isPercent
                        ? Double.parseDouble(valStr.substring(0, valStr.length() - 1))
                        : Double.parseDouble(valStr);
            } catch (NumberFormatException e) {
                continue;
            }

            // 用该词条的所有可能基础值验证
            double[] baseValues = getBaseValuesFor(traitName);
            for (double base : baseValues) {
                double expected = (1 + plus) * base;
                double error = Math.abs(expected - val);
                if (error < bestError) {
                    bestError = error;
                    bestPlus = plus;
                    bestIsPercent = isPercent ? 1 : 0;
                }
            }
        }

        // 如果误差太大（>0.5），说明分割失败，返回1作为默认
        if (bestError > 0.5) {
            return new int[]{1, 0};
        }
        return new int[]{bestPlus, bestIsPercent};
    }

    /**
     * 获取词条的所有可能基础值（百分比和固定值都要尝试）
     *
     * @param traitName 原始词条名（如"攻击力"）
     * @return 可能的基础值数组
     */
    private static double[] getBaseValuesFor(String traitName) {
        switch (traitName) {
            case "攻击力":  return new double[]{3.0, 19.0};    // 攻击% 或 固定攻击
            case "生命值":  return new double[]{3.0, 112.0};   // 生命% 或 固定生命
            case "防御力":  return new double[]{4.8, 15.0};    // 防御% 或 固定防御
            case "暴击率":  return new double[]{2.4};
            case "暴击伤害": return new double[]{4.8};
            case "穿透值":  return new double[]{9.0};
            case "异常精通": return new double[]{9.0};
            default:        return new double[]{1.0};
        }
    }

    /**
     * 旧式副属性解析（ATTRIBUTE_PATTERN，作为两阶段方案的兜底）
     */
    private AttributeEntry parseSingleSubAttributeLegacy(String ocrText) {
        String text = AttributeVerifyUtil.normalizeOcrText(ocrText);
        if (text == null || text.isEmpty()) return null;

        // 用 ATTRIBUTE_PATTERN 尝试匹配
        String[] parts = parseAttributeValue(text);

        if (!parts[0].isEmpty() && !parts[1].isEmpty() &&
                !parts[0].equals(AppConfig.SUB_ATTRIBUTE_MARKER) &&
                !isInvalidLine(parts[0])) {
            boolean isPercentage = parts[1].contains("%");
            parts[0] = AttributeVerifyUtil.normalizeTraitName(parts[0], isPercentage);
            AttributeEntry entry = new AttributeEntry(parts[0], 0, parts[1], isPercentage);
            entry.setRawText(ocrText);
            entry.setStatus("LEGACY");
            logger.debug("[Legacy] 副属性解析成功: {} = {}", parts[0], parts[1]);
            return entry;
        }

        // 只有属性名没有值（OCR 裁剪不完整）
        if (!parts[0].isEmpty() && parts[1].isEmpty() &&
                !parts[0].equals(AppConfig.SUB_ATTRIBUTE_MARKER) &&
                !isInvalidLine(parts[0]) &&
                parts[0].matches(".*[\\u4e00-\\u9fa5].*")) {
            logger.warn("副属性仅有属性名无值(可能裁剪不完整), 原文: {}, 属性名: {}", ocrText, parts[0]);
            return AttributeEntry.failed(ocrText, "OCR_MISSING_VALUE");
        }

        logger.debug("单行副属性解析失败, 原文: {}", ocrText);
        return null;
    }

    /**
     * 从副属性区域 OCR 文本中提取所有副属性（兼容旧的多行文本格式）
     *
     * @param ocrText 副属性区域的 OCR 文本
     * @return 副属性列表
     */
    public List<AttributeEntry> parseSubAttributes(String ocrText) {
        List<AttributeEntry> attributes = new ArrayList<>();
        String[] lines = ocrText.split("\n");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || isInvalidLine(line)) {
                continue;
            }

            if (line.startsWith(AppConfig.SET_EFFECT_MARKER) || line.startsWith(AppConfig.VIEW_MARKER)) {
                break;
            }

            if (line.contains(AppConfig.SET_EFFECT_MARKER)) {
                line = line.substring(0, line.indexOf(AppConfig.SET_EFFECT_MARKER)).trim();
                if (line.isEmpty()) {
                    break;
                }
            }

            if (line.contains("[") || line.contains("等级")) {
                continue;
            }

            // 优先使用新的两阶段单行解析
            AttributeEntry entry = parseSingleSubAttribute(line);
            if (entry != null && !entry.isParseFailed()) {
                attributes.add(entry);
                logger.debug("提取副属性: {} +{} = {}", entry.getName(), entry.getPlusOcr(), entry.getValue());
                continue;
            }

            // 回退：多行格式（属性名和值分行）
            if (i + 1 < lines.length) {
                String valueLine = lines[i + 1].trim();
                String combined = line + " " + valueLine;
                AttributeEntry multiLineEntry = parseSingleSubAttribute(combined);
                if (multiLineEntry != null && !multiLineEntry.isParseFailed()) {
                    attributes.add(multiLineEntry);
                    logger.debug("提取副属性(多行): {} = {}", multiLineEntry.getName(), multiLineEntry.getValue());
                    i++;
                }
            }
        }

        return attributes;
    }

    // ==================== 通用解析工具方法 ====================

    /**
     * 解析属性行的名称和值
     *
     * @param line 包含属性信息的文本行
     * @return 长度为2的字符串数组，[0]为属性名，[1]为属性值；未匹配则返回[原文, ""]
     */
    public String[] parseAttributeValue(String line) {
        String[] result = {"", ""};
        Matcher matcher = ATTRIBUTE_PATTERN.matcher(line);

        if (matcher.find()) {
            result[0] = matcher.group(1).trim();
            result[1] = matcher.group(2).trim();
        } else {
            result[0] = line.trim();
        }

        return result;
    }

    /**
     * 判断文本行是否为已知的无效行
     */
    public boolean isInvalidLine(String line) {
        for (String invalid : AppConfig.INVALID_LINES) {
            if (line.equalsIgnoreCase(invalid)) {
                return true;
            }
        }
        return false;
    }

    private String safeTrim(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text.trim();
    }
}
