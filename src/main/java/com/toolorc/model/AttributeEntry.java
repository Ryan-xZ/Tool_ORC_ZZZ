package com.toolorc.model;

/**
 * 属性条目数据模型类
 * <p>
 * 用于封装游戏中的单个属性信息，包括属性名称、属性值、命中数以及校验状态。
 * 例如："攻击力 +10%" 或 "生命值 +500"
 * </p>
 */
public class AttributeEntry {
    /** 属性名称，如"攻击力"、"防御力"、"生命值"等 */
    private String name;

    /** 属性命中数，如"10%"中的10 */
    private int hit;

    /** 属性值，如"10%"、"500"等字符串形式 */
    private String value;

    /** 标识该属性值是否为百分比类型，true表示百分比，false表示固定数值 */
    private boolean isPercentage;

    /** OCR识别的强化次数（黄色+N） */
    private int plusOcr;

    /** 推断的强化次数（通过数值反推） */
    private int plusInfer;

    /** 是否通过数值校验 */
    private boolean verifyOk = true;

    /** 是否已自动修复 */
    private boolean autoFixed;

    /** 解析是否失败 */
    private boolean parseFailed;

    /** 解析状态: OK / OCR_MISSING_VALUE / PARSE_FAILED / VERIFY_WARN */
    private String status;

    /** OCR 原始文本（调试用） */
    private String rawText;

    /** OCR 原始词条名（标准化前） */
    private String rawName;

    /**
     * 无参构造方法
     */
    public AttributeEntry() {
    }

    /**
     * 带参构造方法
     *
     * @param name         属性名称，不能为null
     * @param hit          属性命中数
     * @param value        属性值字符串，不能为null
     * @param isPercentage 是否为百分比类型
     */
    public AttributeEntry(String name, int hit, String value, boolean isPercentage) {
        this.name = name;
        this.hit = hit;
        this.value = value;
        this.isPercentage = isPercentage;
        this.plusOcr = hit;
        this.plusInfer = hit;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getHit() {
        return hit;
    }

    public void setHit(int hit) {
        this.hit = hit;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public boolean isPercentage() {
        return isPercentage;
    }

    public void setPercentage(boolean percentage) {
        isPercentage = percentage;
    }

    public int getPlusOcr() {
        return plusOcr;
    }

    public void setPlusOcr(int plusOcr) {
        this.plusOcr = plusOcr;
    }

    public int getPlusInfer() {
        return plusInfer;
    }

    public void setPlusInfer(int plusInfer) {
        this.plusInfer = plusInfer;
    }

    public boolean isVerifyOk() {
        return verifyOk;
    }

    public void setVerifyOk(boolean verifyOk) {
        this.verifyOk = verifyOk;
    }

    public boolean isAutoFixed() {
        return autoFixed;
    }

    public void setAutoFixed(boolean autoFixed) {
        this.autoFixed = autoFixed;
    }

    public boolean isParseFailed() {
        return parseFailed;
    }

    public void setParseFailed(boolean parseFailed) {
        this.parseFailed = parseFailed;
    }

    /**
     * 创建解析失败的属性条目
     *
     * @param rawText 原始 OCR 文本
     * @return 标记为解析失败的 AttributeEntry
     */
    public static AttributeEntry failed(String rawText) {
        AttributeEntry entry = new AttributeEntry();
        entry.setName(rawText != null ? rawText.trim() : "");
        entry.setRawText(rawText);
        entry.setParseFailed(true);
        entry.setVerifyOk(false);
        entry.setStatus("PARSE_FAILED");
        return entry;
    }

    /**
     * 创建解析失败的属性条目（带原因）
     *
     * @param rawText 原始 OCR 文本
     * @param reason  失败原因
     * @return 标记为解析失败的 AttributeEntry
     */
    public static AttributeEntry failed(String rawText, String reason) {
        AttributeEntry entry = new AttributeEntry();
        entry.setName(rawText != null ? rawText.trim() : "");
        entry.setRawText(rawText);
        entry.setParseFailed(true);
        entry.setVerifyOk(false);
        entry.setStatus(reason != null ? reason : "PARSE_FAILED");
        return entry;
    }

    /**
     * 创建 OCR 漏识别数值的属性条目
     *
     * @param traitName 标准词条名
     * @param rawText   原始 OCR 文本
     * @return 标记为 OCR_MISSING_VALUE 的 AttributeEntry
     */
    public static AttributeEntry missingValue(String traitName, String rawText) {
        AttributeEntry entry = new AttributeEntry();
        entry.setName(traitName);
        entry.setRawName(traitName);
        entry.setRawText(rawText);
        entry.setValue("0");
        entry.setStatus("OCR_MISSING_VALUE");
        entry.setVerifyOk(false);
        return entry;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    public String getRawName() {
        return rawName;
    }

    public void setRawName(String rawName) {
        this.rawName = rawName;
    }

    public double getDisplayValue() {
        if (value == null || value.isEmpty()) return 0.0;
        try {
            String cleaned = value.replace("%", "").trim();
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public void setDisplayValue(double displayValue) {
        // 同步更新 value 字段
        if (isPercentage) {
            this.value = String.valueOf(displayValue) + "%";
        } else {
            // 整数不保留小数点
            if (displayValue == (long) displayValue) {
                this.value = String.valueOf((long) displayValue);
            } else {
                this.value = String.valueOf(displayValue);
            }
        }
    }

    public int getTotalHit() {
        return 1 + plusOcr;
    }

    public void setTotalHit(int totalHit) {
        this.hit = totalHit - 1;
        this.plusOcr = totalHit - 1;
    }

    @Override
    public String toString() {
        return "AttributeEntry{" +
                "stdName='" + name + '\'' +
                ", rawName='" + rawName + '\'' +
                ", hit=" + hit +
                ", value='" + value + '\'' +
                ", isPercentage=" + isPercentage +
                ", plusOcr=" + plusOcr +
                ", plusInfer=" + plusInfer +
                ", status='" + status + '\'' +
                ", verifyOk=" + verifyOk +
                ", autoFixed=" + autoFixed +
                '}';
    }
}
