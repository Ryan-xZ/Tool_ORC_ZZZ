package com.toolorc.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 装备数据模型类
 * <p>
 * 用于封装从游戏装备截图中提取的完整信息，包括装备名称、等级、主属性、
 * 多个副属性以及来源图片信息。一个DriveData对象代表一件装备的全部属性数据。
 * </p>
 */
public class DriveData {
    /** 装备名称，如"沧浪行歌[1]" */
    private String driveName;

    /** 装备当前等级，通常为整数 */
    private int level;

    /** 装备分区，通常为整数 */
    private int zone;

    /** 主属性名称，如"攻击力"、"暴击率"等 */
    private String mainAttribute;

    /** 主属性对应的值，如"15%"、"200"等 */
    private String mainValue;

    /** 副属性列表，最多可包含4个副属性条目 */
    private List<AttributeEntry> subAttributes;

    /** 来源图片文件名，用于追踪数据来源 */
    private String sourceImage;

    /**
     * 无参构造方法
     * <p>
     * 创建一个新的装备数据对象，并初始化副属性列表为空列表
     * </p>
     */
    public DriveData() {
        this.subAttributes = new ArrayList<>();
    }

    /**
     * 获取装备名称
     *
     * @return 装备名称字符串
     */
    public String getDriveName() {
        return driveName;
    }

    /**
     * 设置装备名称
     *
     * @param driveName 要设置的装备名称
     */
    public void setDriveName(String driveName) {
        this.driveName = driveName;
    }

    /**
     * 获取装备等级
     *
     * @return 装备当前等级整数值
     */
    public int getLevel() {
        return level;
    }

    /**
     * 设置装备等级
     *
     * @param level 要设置的装备等级
     */
    public void setLevel(int level) {
        this.level = level;
    }

    /**
     * 获取装备分区
     *
     * @return 装备分区整数值
     */
    public int getZone() {
        return zone;
    }

    /**
     * 设置装备分区
     *
     * @param zone 要设置的装备分区
     */
    public void setZone(int zone) {
        this.zone = zone;
    }


    /**
     * 获取主属性名称
     *
     * @return 主属性名称字符串
     */
    public String getMainAttribute() {
        return mainAttribute;
    }

    /**
     * 设置主属性名称
     *
     * @param mainAttribute 要设置的主属性名称
     */
    public void setMainAttribute(String mainAttribute) {
        this.mainAttribute = mainAttribute;
    }

    /**
     * 获取主属性值
     *
     * @return 主属性值字符串
     */
    public String getMainValue() {
        return mainValue;
    }

    /**
     * 设置主属性值
     *
     * @param mainValue 要设置的主属性值
     */
    public void setMainValue(String mainValue) {
        this.mainValue = mainValue;
    }

    /**
     * 获取副属性列表
     *
     * @return 包含所有副属性条目的列表，可能为空但不会为null
     */
    public List<AttributeEntry> getSubAttributes() {
        return subAttributes;
    }

    /**
     * 设置副属性列表
     *
     * @param subAttributes 要设置的副属性列表，会替换现有列表
     */
    public void setSubAttributes(List<AttributeEntry> subAttributes) {
        this.subAttributes = subAttributes;
    }

    /**
     * 添加单个副属性条目
     * <p>
     * 向副属性列表中添加一个新的属性条目，用于逐步构建副属性集合
     * </p>
     *
     * @param entry 要添加的副属性条目对象
     */
    public void addSubAttribute(AttributeEntry entry) {
        this.subAttributes.add(entry);
    }

    /**
     * 获取来源图片文件名
     *
     * @return 来源图片的文件名或路径
     */
    public String getSourceImage() {
        return sourceImage;
    }

    /**
     * 设置来源图片文件名
     *
     * @param sourceImage 要设置的来源图片文件名
     */
    public void setSourceImage(String sourceImage) {
        this.sourceImage = sourceImage;
    }

    /**
     * 返回装备数据的字符串表示
     * <p>
     * 用于调试和日志输出，包含装备的所有关键信息
     * </p>
     *
     * @return 包含所有字段信息的格式化字符串
     */
    @Override
    public String toString() {
        return "DriveData{" +
                "driveName='" + driveName + '\'' +
                ", level=" + level +
                ", mainAttribute='" + mainAttribute + '\'' +
                ", mainValue='" + mainValue + '\'' +
                ", subAttributes=" + subAttributes +
                ", sourceImage='" + sourceImage + '\'' +
                '}';
    }
}
