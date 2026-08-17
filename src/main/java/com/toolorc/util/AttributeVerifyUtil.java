package com.toolorc.util;

import com.toolorc.config.AppConfig;
import com.toolorc.model.AttributeEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 绝区零驱动盘属性校验工具类
 * <p>
 * 实现三层强制校验体系：
 * <ol>
 *   <li>单词条数值校验：理论值 = 命中数 × 单档基础值</li>
 *   <li>全局掷点总和校验：sum=4(3词条) 或 sum=5(4词条)</li>
 *   <li>业务规则校验：数量上限、重复词条、命中上限</li>
 * </ol>
 * </p>
 */
public class AttributeVerifyUtil {
    private static final Logger logger = LoggerFactory.getLogger(AttributeVerifyUtil.class);

    /**
     * 词条校验结果
     */
    public static class VerifyResult {
        /** 是否通过校验 */
        public boolean verifyOk;
        /** OCR识别的强化次数 */
        public int plusOcr;
        /** 推断的强化次数 */
        public int plusInfer;
        /** 总命中数 */
        public int totalHit;
        /** 显示数值 */
        public double displayValue;
        /** 是否为百分比词条 */
        public boolean isPercent;
        /** 校验失败原因 */
        public String failReason;
        /** 是否已自动修复 */
        public boolean autoFixed;

        public VerifyResult(boolean verifyOk, int plusOcr, int plusInfer, int totalHit, 
                          double displayValue, boolean isPercent) {
            this.verifyOk = verifyOk;
            this.plusOcr = plusOcr;
            this.plusInfer = plusInfer;
            this.totalHit = totalHit;
            this.displayValue = displayValue;
            this.isPercent = isPercent;
        }
    }

    /**
     * 全局校验结果
     */
    public static class GlobalVerifyResult {
        /** 是否为满级驱动盘 */
        public boolean isMaxLevel;
        /** 可靠性等级：high/warning/low */
        public String reliability;
        /** 警告列表 */
        public List<String> warningList = new ArrayList<>();
        /** OCR识别的强化次数总和 */
        public int sumPlusOcr;
        /** 推断的强化次数总和 */
        public int sumPlusInfer;
        /** 词条列表 */
        public List<VerifyResult> subStats = new ArrayList<>();

        public GlobalVerifyResult(boolean isMaxLevel) {
            this.isMaxLevel = isMaxLevel;
            this.reliability = "high";
        }

        public void addWarning(String warning) {
            warningList.add(warning);
            if (reliability.equals("high")) {
                reliability = "warning";
            }
        }

        public void setLowReliability(String reason) {
            reliability = "low";
            warningList.add("可靠性降级: " + reason);
        }
    }

    /**
     * OCR 文本预处理和归一化
     * <p>
     * 处理常见的 OCR 字符混淆：
     * - 数字形近字母修正
     * - 全角符号归一
     * - 空格规整
     * </p>
     *
     * @param text 原始 OCR 文本
     * @return 归一化后的文本
     */
    public static String normalizeOcrText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String corrected = text.trim();

        // 1. 全角符号归一
        corrected = corrected.replace("＋", "+").replace("十", "+");
        corrected = corrected.replace("％", "%").replace("﹪", "%");
        corrected = corrected.replace("．", ".").replace("。", ".");

        // 2. 数字形近字母修复
        corrected = corrected.replace("O", "0").replace("o", "0");
        corrected = corrected.replace("l", "1").replace("I", "1");
        corrected = corrected.replace("S", "5").replace("s", "5");
        corrected = corrected.replace("B", "8").replace("b", "8");
        corrected = corrected.replace("Z", "2").replace("z", "2");

        // 3. 去除"副属性"前缀
        corrected = corrected.replaceFirst("^副属性\\s*", "");

        // 4. 去除所有空格（关键！OCR输出无空格，统一去掉避免干扰）
        corrected = corrected.replaceAll("\\s+", "");

        return corrected;
    }

    /**
     * 词条名称标准化（上下文感知版本）
     * <p>
     * 攻击力/生命值/防御力 根据数值格式区分百分比词条和固定值词条：
     * <ul>
     *   <li>带% → 攻击%/生命%/防御%</li>
     *   <li>纯数字 → 固定攻击/固定生命/固定防御</li>
     * </ul>
     * </p>
     *
     * @param traitName OCR 识别的词条名
     * @param isPercent 数值是否带百分号
     * @return 标准化后的词条名
     */
    public static String normalizeTraitName(String traitName, boolean isPercent) {
        if (traitName == null || traitName.isEmpty()) {
            return traitName;
        }

        String name = traitName.trim();

        // 攻击力/攻击 → 根据数值格式判断
        if ("攻击力".equals(name) || "攻击".equals(name)) {
            String result = isPercent ? "攻击%" : "固定攻击";
            logger.debug("词条名称标准化(上下文): {} [isPercent={}] -> {}", name, isPercent, result);
            return result;
        }
        // 生命值/生命 → 根据数值格式判断
        if ("生命值".equals(name) || "生命".equals(name)) {
            String result = isPercent ? "生命%" : "固定生命";
            logger.debug("词条名称标准化(上下文): {} [isPercent={}] -> {}", name, isPercent, result);
            return result;
        }
        // 防御力/防御 → 根据数值格式判断
        if ("防御力".equals(name) || "防御".equals(name)) {
            String result = isPercent ? "防御%" : "固定防御";
            logger.debug("词条名称标准化(上下文): {} [isPercent={}] -> {}", name, isPercent, result);
            return result;
        }

        // 其他词条查找别名映射
        String normalized = AppConfig.TRAIT_ALIAS_MAP.get(name);
        if (normalized != null) {
            logger.debug("词条名称标准化: {} -> {}", name, normalized);
            return normalized;
        }

        return name;
    }

    /**
     * 词条名称标准化（无上下文版本，兼容旧调用）
     *
     * @param traitName OCR 识别的词条名
     * @return 标准化后的词条名
     */
    public static String normalizeTraitName(String traitName) {
        if (traitName == null || traitName.isEmpty()) {
            return traitName;
        }
        String normalized = AppConfig.TRAIT_ALIAS_MAP.get(traitName.trim());
        if (normalized != null) {
            return normalized;
        }
        return traitName;
    }

    /**
     * 数值校验反推（兜底逻辑）
     * <p>
     * 当正则解析的命中数与数值不符时，通过实际数值反推正确的命中数。
     * </p>
     *
     * @param entry 待校验的词条条目
     */
    public static void verifyAndInfer(AttributeEntry entry) {
        // 优先用原始词条名查找基础值（如"攻击力"可同时覆盖攻击%和固定攻击）
        Double baseValue = null;
        if (entry.getRawName() != null) {
            baseValue = AppConfig.TRAIT_BASE_VALUE_MAP.get(entry.getRawName());
        }
        // 回退：用标准化后的词条名
        if (baseValue == null) {
            baseValue = AppConfig.TRAIT_BASE_VALUE_MAP.get(entry.getName());
        }
        if (baseValue == null || baseValue <= 0) return;

        double actual = parseValue(entry.getValue());
        if (actual <= 0) return;

        int totalHit = entry.getPlusOcr() + 1;
        double expected = totalHit * baseValue;

        if (Math.abs(expected - actual) > AppConfig.VALUE_TOLERANCE) {
            // 数值不匹配，用实际数值反推命中数
            int inferHit = (int) Math.round(actual / baseValue);
            int inferPlus = inferHit - 1;

            if (inferHit >= 1 && inferHit <= AppConfig.MAX_HIT_4_TRAITS) {
                double inferExpected = inferHit * baseValue;
                if (Math.abs(inferExpected - actual) <= AppConfig.VALUE_TOLERANCE) {
                    entry.setPlusInfer(inferPlus);
                    entry.setHit(inferPlus);
                    entry.setAutoFixed(true);
                    entry.setVerifyOk(false);
                    logger.debug("词条[{}]数值校验反推: OCR命中={}, 理论值={}, 实际值={}, 反推命中={}",
                            entry.getName(), entry.getPlusOcr(), expected, actual, inferHit);
                }
            }
        } else {
            entry.setVerifyOk(true);
        }
    }

    /**
     * 第一层校验：单词条数值校验
     * <p>
     * 计算公式：理论数值 = 总命中数 × 单档基础值
     * 允许浮点误差 ±0.05
     * </p>
     *
     * @param traitName   标准词条名
     * @param plusOcr     OCR识别的强化次数
     * @param displayValue 显示数值
     * @param isPercent   是否为百分比词条
     * @return 校验结果
     */
    public static VerifyResult verifySingleTrait(String traitName, int plusOcr, 
                                                 double displayValue, boolean isPercent) {
        // 获取单档基础值
        Double baseValue = AppConfig.TRAIT_BASE_VALUE_MAP.get(traitName);
        if (baseValue == null) {
            logger.warn("未知词条类型: {}, 跳过数值校验", traitName);
            VerifyResult result = new VerifyResult(true, plusOcr, plusOcr, plusOcr + 1, displayValue, isPercent);
            return result;
        }

        // 计算总命中数
        int totalHit = plusOcr + 1;

        // 计算理论数值
        double expectedValue = totalHit * baseValue;

        // 比较实际值和理论值（允许误差）
        double diff = Math.abs(displayValue - expectedValue);
        boolean verifyOk = diff <= AppConfig.VALUE_TOLERANCE;

        VerifyResult result = new VerifyResult(verifyOk, plusOcr, plusOcr, totalHit, displayValue, isPercent);

        if (!verifyOk) {
            result.failReason = String.format("数值不匹配: 期望%.2f, 实际%.2f, 误差%.2f", 
                                            expectedValue, displayValue, diff);
            
            // 尝试反推正确的强化次数
            int inferPlus = inferPlusFromValue(traitName, displayValue, baseValue);
            if (inferPlus >= 0) {
                result.plusInfer = inferPlus;
                result.totalHit = inferPlus + 1;
                result.autoFixed = true;
                logger.warn("词条{}数值校验失败, 自动推断强化次数: {} -> {}", 
                          traitName, plusOcr, inferPlus);
            }
        }

        return result;
    }

    /**
     * 根据数值反推强化次数
     *
     * @param traitName    词条名
     * @param displayValue 显示数值
     * @param baseValue    单档基础值
     * @return 推断的强化次数，-1 表示无法推断
     */
    private static int inferPlusFromValue(String traitName, double displayValue, double baseValue) {
        // 计算理论命中数
        int expectedHit = (int) Math.round(displayValue / baseValue);
        
        // 命中数应该在合理范围内 (1-6)
        if (expectedHit >= 1 && expectedHit <= AppConfig.MAX_HIT_4_TRAITS) {
            int inferPlus = expectedHit - 1;
            // 验证推断是否合理
            double expectedValue = expectedHit * baseValue;
            if (Math.abs(displayValue - expectedValue) <= AppConfig.VALUE_TOLERANCE) {
                return inferPlus;
            }
        }
        
        return -1;
    }

    /**
     * 第二层校验：全局掷点总和校验
     * <p>
     * 满级+15驱动盘：
     * - 3词条胚子：sum = 4
     * - 4词条胚子：sum = 5
     * </p>
     *
     * @param results 所有词条的校验结果列表
     * @param level   驱动盘等级
     * @return 全局校验结果
     */
    public static GlobalVerifyResult verifyGlobal(List<VerifyResult> results, int level) {
        GlobalVerifyResult global = new GlobalVerifyResult(level == AppConfig.MAX_DRIVE_LEVEL);

        // 计算 OCR 总和
        int sumPlusOcr = 0;
        for (VerifyResult r : results) {
            sumPlusOcr += r.plusOcr;
        }
        global.sumPlusOcr = sumPlusOcr;

        // 如果不是满级盘，跳过总和校验
        if (!global.isMaxLevel) {
            logger.info("非满级驱动盘(等级{}), 跳过全局掷点总和校验", level);
            global.subStats.addAll(results);
            return global;
        }

        // 计算推断总和
        int sumPlusInfer = 0;
        for (VerifyResult r : results) {
            sumPlusInfer += r.plusInfer;
        }
        global.sumPlusInfer = sumPlusInfer;

        // 检查总和是否为合法值 (4 或 5)
        boolean sumOcrValid = (sumPlusOcr == AppConfig.SUM_PLUS_3_TRAITS || 
                              sumPlusOcr == AppConfig.SUM_PLUS_4_TRAITS);
        boolean sumInferValid = (sumPlusInfer == AppConfig.SUM_PLUS_3_TRAITS || 
                                sumPlusInfer == AppConfig.SUM_PLUS_4_TRAITS);

        if (sumOcrValid) {
            // OCR 总和合法
            logger.info("全局掷点总和校验通过: sum={}", sumPlusOcr);
            global.subStats.addAll(results);
        } else if (sumInferValid) {
            // OCR 总和不合法，但推断总和合法
            String warning = String.format("OCR强化次数总和异常(%d), 推断总和合法(%d), 使用推断值", 
                                         sumPlusOcr, sumPlusInfer);
            global.addWarning(warning);
            logger.warn(warning);
            
            // 使用推断值更新结果
            for (VerifyResult r : results) {
                if (r.plusOcr != r.plusInfer) {
                    r.autoFixed = true;
                }
            }
            global.subStats.addAll(results);
        } else {
            // 两个总和都不合法，尝试批量修复
            String warning = String.format("OCR强化次数总和异常(%d), 推断总和也异常(%d), 尝试批量修复", 
                                         sumPlusOcr, sumPlusInfer);
            global.addWarning(warning);
            logger.error(warning);
            
            // 尝试批量反推
            List<VerifyResult> fixedResults = batchInferPlus(results);
            if (fixedResults != null) {
                int fixedSum = 0;
                for (VerifyResult r : fixedResults) {
                    fixedSum += r.plusInfer;
                }
                if (fixedSum == AppConfig.SUM_PLUS_3_TRAITS || 
                    fixedSum == AppConfig.SUM_PLUS_4_TRAITS) {
                    global.sumPlusInfer = fixedSum;
                    global.addWarning("批量修复成功, 修复后总和=" + fixedSum);
                    global.subStats.addAll(fixedResults);
                } else {
                    global.setLowReliability("批量修复失败, 总和=" + fixedSum);
                    global.subStats.addAll(results);
                }
            } else {
                global.setLowReliability("无法进行批量修复");
                global.subStats.addAll(results);
            }
        }

        return global;
    }

    /**
     * 批量反推所有词条的强化次数
     *
     * @param results 原始结果列表
     * @return 修复后的结果列表，null 表示无法修复
     */
    private static List<VerifyResult> batchInferPlus(List<VerifyResult> results) {
        List<VerifyResult> fixedResults = new ArrayList<>();
        
        for (VerifyResult r : results) {
            // 对于每个词条，尝试反推
            if (!r.verifyOk && r.autoFixed) {
                // 已经自动修复过的，直接使用
                fixedResults.add(r);
            } else {
                // 未修复的，保持原样
                fixedResults.add(r);
            }
        }
        
        return fixedResults;
    }

    /**
     * 第三层校验：业务规则校验
     * <p>
     * - 副属性数量 ≤4
     * - 标准化词条无重复
     * - 单条命中数不超上限
     * </p>
     *
     * @param global  全局校验结果
     * @param entries 词条列表
     */
    public static void verifyBusinessRules(GlobalVerifyResult global, List<AttributeEntry> entries) {
        // 1. 数量校验
        if (entries.size() > AppConfig.MAX_SUB_ATTRIBUTES) {
            String warning = String.format("副属性数量(%d)超过上限(%d)", 
                                         entries.size(), AppConfig.MAX_SUB_ATTRIBUTES);
            global.addWarning(warning);
            logger.warn(warning);
        }

        // 2. 重复词条校验
        Map<String, Integer> traitCount = new HashMap<>();
        for (AttributeEntry entry : entries) {
            String normalizedName = normalizeTraitName(entry.getName());
            traitCount.put(normalizedName, traitCount.getOrDefault(normalizedName, 0) + 1);
        }
        
        for (Map.Entry<String, Integer> e : traitCount.entrySet()) {
            if (e.getValue() > 1) {
                String warning = String.format("重复词条检测: %s 出现 %d 次, 可能是OCR分行错误", 
                                             e.getKey(), e.getValue());
                global.addWarning(warning);
                logger.warn(warning);
            }
        }

        // 3. 单条命中数上限校验
        int maxHit = (global.sumPlusOcr == AppConfig.SUM_PLUS_3_TRAITS || 
                      global.sumPlusInfer == AppConfig.SUM_PLUS_3_TRAITS) 
                   ? AppConfig.MAX_HIT_3_TRAITS : AppConfig.MAX_HIT_4_TRAITS;
        
        for (VerifyResult r : global.subStats) {
            if (r.totalHit > maxHit) {
                String warning = String.format("单条命中数(%d)超过上限(%d)", r.totalHit, maxHit);
                global.addWarning(warning);
                logger.warn(warning);
            }
        }
    }

    /**
     * 完整的校验流程
     *
     * @param entries 词条列表
     * @param level   驱动盘等级
     * @return 全局校验结果
     */
    public static GlobalVerifyResult verify(List<AttributeEntry> entries, int level) {
        logger.info("开始属性校验, 词条数={}, 等级={}", entries.size(), level);
        
        // 第一层：单词条校验
        List<VerifyResult> results = new ArrayList<>();
        for (AttributeEntry entry : entries) {
            String normalizedName = normalizeTraitName(entry.getName());
            double value = parseValue(entry.getValue());
            boolean isPercent = entry.isPercentage();
            
            VerifyResult result = verifySingleTrait(normalizedName, entry.getHit(), value, isPercent);
            results.add(result);
            
            if (!result.verifyOk) {
                logger.warn("词条{}校验失败: {}", normalizedName, result.failReason);
            }
        }
        
        // 第二层：全局校验
        GlobalVerifyResult global = verifyGlobal(results, level);
        
        // 第三层：业务规则校验
        verifyBusinessRules(global, entries);
        
        logger.info("属性校验完成, 可靠性={}, 警告数={}", global.reliability, global.warningList.size());
        
        return global;
    }

    /**
     * 解析数值字符串为 double
     *
     * @param valueStr 数值字符串（如 "15%"、"9.6"）
     * @return double 值
     */
    private static double parseValue(String valueStr) {
        if (valueStr == null || valueStr.isEmpty()) {
            return 0.0;
        }
        
        try {
            String cleaned = valueStr.replace("%", "").trim();
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            logger.warn("数值解析失败: {}", valueStr);
            return 0.0;
        }
    }
}
