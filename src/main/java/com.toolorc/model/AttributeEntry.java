package com.toolorc.model;

/**
 * 属性条目数据模型类
 * <p>
 * 用于封装游戏中的单个属性信息，包括属性名称、属性值以及是否为百分比类型。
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

    /**
     * 无参构造方法
     * <p>
     * 创建一个空的属性条目对象，所有字段为默认值
     * </p>
     */
    public AttributeEntry() {
    }

    /**
     * 带参构造方法
     * <p>
     * 创建并初始化一个完整的属性条目对象
     * </p>
     *
     * @param name         属性名称，不能为null
     * @param value        属性值字符串，不能为null
     * @param isPercentage 是否为百分比类型
     */
    public AttributeEntry(String name, int hit, String value, boolean isPercentage) {
        this.name = name;
        this.hit = hit;
        this.value = value;
        this.isPercentage = isPercentage;
    }

    /**
     * 获取属性名称
     *
     * @return 属性名称字符串
     */
    public String getName() {
        return name;
    }

    /**
     * 设置属性名称
     *
     * @param name 要设置的属性名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取属性命中数
     *
     * @return 属性命中数
     */
    public int getHit() {
        return hit;
    }

    /**
     * 设置属性命中数
     *
     * @param hit 要设置的属性命中数
     */

    public void setHit(int hit) {
        this.hit = hit;
    }

    /**
     * 获取属性值
     *
     * @return 属性值字符串
     */
    public String getValue() {
        return value;
    }

    /**
     * 设置属性值
     *
     * @param value 要设置的属性值字符串
     */
    public void setValue(String value) {
        this.value = value;
    }

    /**
     * 判断是否为百分比类型属性
     *
     * @return true表示该属性是百分比类型（如"10%"），false表示固定数值类型（如"500"）
     */
    public boolean isPercentage() {
        return isPercentage;
    }

    /**
     * 设置百分比标识
     *
     * @param percentage true设置为百分比类型，false设置为固定数值类型
     */
    public void setPercentage(boolean percentage) {
        isPercentage = percentage;
    }

    /**
     * 返回属性条目的字符串表示
     * <p>
     * 用于调试和日志输出，格式为：AttributeEntry{name='xxx', value='xxx', isPercentage=true/false}
     * </p>
     *
     * @return 包含所有字段信息的字符串
     */
    @Override
    public String toString() {
        return "AttributeEntry{" +
                "name='" + name + '\'' +
                ", value='" + value + '\'' +
                ", isPercentage=" + isPercentage +
                '}';
    }
}
