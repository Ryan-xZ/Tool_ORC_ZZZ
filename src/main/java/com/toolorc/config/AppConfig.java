package com.toolorc.config;

/**
 * 应用配置常量类
 * <p>
 * 集中管理应用程序的所有配置常量，避免硬编码，提高可维护性。
 * 包含图像处理参数、OCR配置、文件路径配置等。
 * </p>
 */
public class AppConfig {

    /** RapidOCR 模型文件存放目录（类似 BetterGI 的 Assets/Model/ 结构） */
    public static final String RAPIDOCR_MODELS_DIR = "models/rapidocr";

    /** OCR 模型版本标识 */
    public static final String OCR_MODEL_VERSION = "PP-OCRv4";

    // ==================== 区域裁剪坐标配置 ====================
    // 裁剪模型：左上角坐标(X,Y) + X偏移(宽度) + Y偏移(高度)

    /** 驱动名称区域 - 左上角X坐标 */
    public static final int REGION_NAME_X = 1410;
    /** 驱动名称区域 - 左上角Y坐标 */
    public static final int REGION_NAME_Y = 260;
    /** 驱动名称区域 - X偏移(宽度) */
    public static final int REGION_NAME_WIDTH = 215;
    /** 驱动名称区域 - Y偏移(高度) */
    public static final int REGION_NAME_HEIGHT = 50;

    /** 等级区域 - 左上角X坐标 */
    public static final int REGION_LEVEL_X = 1410;
    /** 等级区域 - 左上角Y坐标 */
    public static final int REGION_LEVEL_Y = 390;
    /** 等级区域 - X偏移(宽度) */
    public static final int REGION_LEVEL_WIDTH = 210;
    /** 等级区域 - Y偏移(高度) */
    public static final int REGION_LEVEL_HEIGHT = 60;

    /** 主属性区域 - 左上角X坐标 */
    public static final int REGION_MAIN_X = 1418;
    /** 主属性区域 - 左上角Y坐标 */
    public static final int REGION_MAIN_Y = 487;
    /** 主属性区域 - X偏移(宽度) */
    public static final int REGION_MAIN_WIDTH = 412;
    /** 主属性区域 - Y偏移(高度) */
    public static final int REGION_MAIN_HEIGHT = 41;

    /** 副属性1区域 - 左上角X坐标 */
    public static final int REGION_SUB1_X = 1418;
    /** 副属性1区域 - 左上角Y坐标 */
    public static final int REGION_SUB1_Y = 566;
    /** 副属性1区域 - X偏移(宽度) */
    public static final int REGION_SUB1_WIDTH = 412;
    /** 副属性1区域 - Y偏移(高度) */
    public static final int REGION_SUB1_HEIGHT = 41;

    /** 副属性2区域 - 左上角X坐标 */
    public static final int REGION_SUB2_X = 1418;
    /** 副属性2区域 - 左上角Y坐标 */
    public static final int REGION_SUB2_Y = 617;
    /** 副属性2区域 - X偏移(宽度) */
    public static final int REGION_SUB2_WIDTH = 412;
    /** 副属性2区域 - Y偏移(高度) */
    public static final int REGION_SUB2_HEIGHT = 41;

    /** 副属性3区域 - 左上角X坐标 */
    public static final int REGION_SUB3_X = 1418;
    /** 副属性3区域 - 左上角Y坐标 */
    public static final int REGION_SUB3_Y = 668;
    /** 副属性3区域 - X偏移(宽度) */
    public static final int REGION_SUB3_WIDTH = 412;
    /** 副属性3区域 - Y偏移(高度) */
    public static final int REGION_SUB3_HEIGHT = 41;

    /** 副属性4区域 - 左上角X坐标 */
    public static final int REGION_SUB4_X = 1418;
    /** 副属性4区域 - 左上角Y坐标 */
    public static final int REGION_SUB4_Y = 720;
    /** 副属性4区域 - X偏移(宽度) */
    public static final int REGION_SUB4_WIDTH = 412;
    /** 副属性4区域 - Y偏移(高度) */
    public static final int REGION_SUB4_HEIGHT = 41;

    /** 形态学膨胀核宽度（像素） */
    public static final int DILATION_KERNEL_WIDTH = 2;

    /** 形态学膨胀核高度（像素） */
    public static final int DILATION_KERNEL_HEIGHT = 2;

    /** 调试图片保存开关 */
    public static volatile boolean DEBUG_SAVE_IMAGES = true;

    /** 调试图片输出目录 */
    public static final String DEBUG_OUTPUT_DIR = "debug_images";

    /** 默认图片输入目录 */
    public static final String DEFAULT_INPUT_DIR = "src/main/resources/Pic";

    /** Excel输出目录 */
    public static final String OUTPUT_DIR = "output";

    /** Excel文件名前缀 */
    public static final String EXCEL_FILE_PREFIX = "绝区零驱动属性_";

    /** Excel文件扩展名 */
    public static final String EXCEL_FILE_EXTENSION = ".xlsx";

    /** 支持的图片格式：PNG */
    public static final String IMAGE_FORMAT_PNG = ".png";

    /** 支持的图片格式：JPG */
    public static final String IMAGE_FORMAT_JPG = ".jpg";

    /** 支持的图片格式：JPEG */
    public static final String IMAGE_FORMAT_JPEG = ".jpeg";

    /** 副属性区域最大数量 */
    public static final int MAX_SUB_ATTRIBUTES = 4;

    /** 装备分区最小值 */
    public static final int ZONE_MIN_VALUE = 1;

    /** 装备分区最大值 */
    public static final int ZONE_MAX_VALUE = 6;

    /** 装备名称正则表达式模式（支持中文装备名+可选的数字分区） */
    public static final String DRIVE_NAME_PATTERN = "^([\\u4e00-\\u9fa5]{2,}[\\u4e00-\\u9fa5\\s]*?)(?:\\[?(\\d+)[\\]】]?)?$";

    /** 装备等级正则表达式模式 */
    public static final String LEVEL_PATTERN = "等级\\s*(\\d+)\\s*/\\s*(\\d+)";

    /** 属性值正则表达式模式（中文/英文 + 数值，支持+号前缀） */
    public static final String ATTRIBUTE_PATTERN = "([\\u4e00-\\u9fa5a-zA-Z]+)\\s*([+-]?[\\d.]+%?)";

    /** 命中数正则表达式模式（末尾的+数字） */
    public static final String HIT_PATTERN = "\\+(\\d{1,2})$";

    /** 绝区零副属性全局匹配正则（支持：词条名 + 可选+N + 百分比/纯数字） */
    public static final String ZZZ_ATTR_PATTERN = "^(?<name>.+?)(?:\\s+(?<plus>\\+\\d{1,2}))?\\s+(?<val>[\\d.]+)(?<pct>%)?$";

    /** 绝区零副属性单行统一解析正则（一次提取词条名、命中数、数值、百分号） */
    public static final String ZZZ_SUB_ATTR_PATTERN =
            "^(?<name>.+?)(?:\\s+(?<plus>\\+\\d{1,2}))?\\s+(?<val>[\\d.]+)(?<pct>%)?$";

    /** 绝区零强化命中数正则 */
    public static final String ZZZ_PLUS_PATTERN = "\\+(\\d{1,2})";

    /** 已知副属性词条名列表（正则用，按长度降序排列以优先匹配最长词条名） */
    public static final String KNOWN_TRAITS =
            "暴击率|暴击伤害|攻击力|生命值|防御力|穿透值|异常精通";

    /** 百分数匹配正则表达式 */
    public static final String PERCENTAGE_PATTERN = "^\\d+\\.?\\d*%$";

    /** 纯数字匹配正则表达式 */
    public static final String NUMBER_PATTERN = "^\\d+\\.?\\d*$";

    // ==================== 绝区零游戏规则配置 ====================

    /** 满级驱动盘等级 */
    public static final int MAX_DRIVE_LEVEL = 15;

    /** 三词条胚子额外强化次数总和 */
    public static final int SUM_PLUS_3_TRAITS = 4;

    /** 四词条胚子额外强化次数总和 */
    public static final int SUM_PLUS_4_TRAITS = 5;

    /** 三词条胚子单条最大命中数 */
    public static final int MAX_HIT_3_TRAITS = 5;

    /** 四词条胚子单条最大命中数 */
    public static final int MAX_HIT_4_TRAITS = 6;

    /** 数值校验允许的浮点误差 */
    public static final double VALUE_TOLERANCE = 0.05;

    /**
     * 词条别名映射表（OCR 标准化用）
     * key = OCR 可能识别的别名, value = 标准词条名
     */
    public static final java.util.Map<String, String> TRAIT_ALIAS_MAP = new java.util.HashMap<String, String>() {{
        // 攻击力/生命值/防御力 的映射已移除 → 由 AttributeVerifyUtil.normalizeTraitName(name, isPercent) 上下文判断
        put("攻击", "攻击%");
        put("生命", "生命%");
        put("防御", "防御%");
    }};

    /**
     * 词条单档基础值表
     * key = 标准词条名, value = 单档基础值
     */
    public static final java.util.Map<String, Double> TRAIT_BASE_VALUE_MAP = new java.util.HashMap<String, Double>() {{
        put("暴击率", 2.4);
        put("暴击伤害", 4.8);
        put("攻击%", 3.0);
        put("生命%", 3.0);
        put("防御%", 4.8);
        put("穿透值", 9.0);
        put("异常精通", 9.0);
        put("固定攻击", 19.0);
        put("固定生命", 112.0);
        put("固定防御", 15.0);
    }};

    /**
     * 百分比词条集合（用于判断是否需要百分号）
     */
    public static final java.util.Set<String> PERCENTAGE_TRAITS = new java.util.HashSet<String>() {{
        add("暴击率");
        add("暴击伤害");
        add("攻击%");
        add("生命%");
        add("防御%");
    }};

    /** OCR文本中的主属性标记 */
    public static final String MAIN_ATTRIBUTE_MARKER = "主属性";

    /** OCR文本中的副属性标记 */
    public static final String SUB_ATTRIBUTE_MARKER = "副属性";

    /** OCR文本中的套装效果标记 */
    public static final String SET_EFFECT_MARKER = "套装效果";

    /** OCR文本中的查看标记 */
    public static final String VIEW_MARKER = "查看";

    /** 需要跳过的无效文本行 */
    public static final String[] INVALID_LINES = {"EMPTY", "BARDICNCCDIC", "RARITY", "RAR"};

    /**
     * 已知装备名称表文件路径（用于 OCR 结果纠错补全）
     * <p>
     * 文本文件格式：每行一个装备名称，空行和 # 开头的注释行将被忽略。
     * 维护说明：直接编辑该文件即可，按需增删装备名称。
     * </p>
     */
    public static final String KNOWN_DRIVE_NAMES_FILE = "KNOWN_DRIVE_NAMES.txt";

    /** 日志文件路径 */
    public static final String LOG_FILE_PATH = "logs/tool-orc.log";

    /**
     * 私有构造方法
     * <p>
     * 防止实例化，所有成员均为静态常量
     * </p>
     */
    private AppConfig() {
        throw new UnsupportedOperationException("常量类不允许实例化");
    }
}
