package com.toolorc.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 装备数据模型类
 * <p>
 * 用于封装从游戏装备截图中提取的完整信息，包括装备名称、等级、分区、主属性、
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

    /** 校验可靠性等级：high/warning/low */
    private String reliability;

    /** 校验警告列表 */
    private List<String> warnings;

    public DriveData() {
        this.subAttributes = new ArrayList<>();
        this.warnings = new ArrayList<>();
        this.reliability = "high";
    }

    public String getDriveName() {
        return driveName;
    }

    public void setDriveName(String driveName) {
        this.driveName = driveName;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getZone() {
        return zone;
    }

    public void setZone(int zone) {
        this.zone = zone;
    }

    public String getMainAttribute() {
        return mainAttribute;
    }

    public void setMainAttribute(String mainAttribute) {
        this.mainAttribute = mainAttribute;
    }

    public String getMainValue() {
        return mainValue;
    }

    public void setMainValue(String mainValue) {
        this.mainValue = mainValue;
    }

    public List<AttributeEntry> getSubAttributes() {
        return subAttributes;
    }

    public void setSubAttributes(List<AttributeEntry> subAttributes) {
        this.subAttributes = subAttributes;
    }

    public void addSubAttribute(AttributeEntry entry) {
        this.subAttributes.add(entry);
    }

    public String getSourceImage() {
        return sourceImage;
    }

    public void setSourceImage(String sourceImage) {
        this.sourceImage = sourceImage;
    }

    public String getReliability() {
        return reliability;
    }

    public void setReliability(String reliability) {
        this.reliability = reliability;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    @Override
    public String toString() {
        return "DriveData{" +
                "driveName='" + driveName + '\'' +
                ", level=" + level +
                ", zone=" + zone +
                ", mainAttribute='" + mainAttribute + '\'' +
                ", mainValue='" + mainValue + '\'' +
                ", subAttributes=" + subAttributes +
                ", reliability='" + reliability + '\'' +
                ", sourceImage='" + sourceImage + '\'' +
                '}';
    }
}
