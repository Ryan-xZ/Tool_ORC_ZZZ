package com.toolorc.config;

/**
 * 应用配置常量类
 * <p>
 * 集中管理应用程序的所有配置常量，避免硬编码，提高可维护性。
 * 包含图像处理参数、OCR配置、文件路径配置等。
 * </p>
 */
public class AppConfig {

    /** 百度AI OAuth 2.0 Token获取接口地址 */
    public static final String BAIDU_TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token";

    /** 百度AI通用文字识别API接口地址（基础版） */
    public static final String BAIDU_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/general";

    /** HTTP客户端连接超时时间（秒） */
    public static final int HTTP_CONNECT_TIMEOUT = 30;

    /** HTTP客户端读取超时时间（秒） */
    public static final int HTTP_READ_TIMEOUT = 30;

    /** HTTP客户端写入超时时间（秒） */
    public static final int HTTP_WRITE_TIMEOUT = 30;

    /** 图像裁剪起始X坐标（像素） */
    public static final int IMAGE_CROP_X = 1395;

    /** 图像裁剪起始Y坐标（像素） */
    public static final int IMAGE_CROP_Y = 255;

    /** 图像裁剪宽度（像素） */
    public static final int IMAGE_CROP_WIDTH = 455;

    /** 图像裁剪高度（像素） */
    public static final int IMAGE_CROP_HEIGHT = 515;

    /** 形态学膨胀核宽度（像素） */
    public static final int DILATION_KERNEL_WIDTH = 2;

    /** 形态学膨胀核高度（像素） */
    public static final int DILATION_KERNEL_HEIGHT = 2;

    /** 调试图片保存开关 */
    public static volatile boolean DEBUG_SAVE_IMAGES = false;

    /** 调试图片输出目录 */
    public static final String DEBUG_OUTPUT_DIR = "debug_images";

    /** 默认图片输入目录 */
    public static final String DEFAULT_INPUT_DIR = "src/main/resources/Pic";

    /** Excel输出目录 */
    public static final String OUTPUT_DIR = "output";

    /** Excel文件名前缀 */
    public static final String EXCEL_FILE_PREFIX = "驱动属性_";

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
    public static final String DRIVE_NAME_PATTERN = "([\\u4e00-\\u9fa5]+(?:[\\u4e00-\\u9fa5]|\\s)*?)(?:\\[?(\\d+)[\\]】]?)?$";

    /** 装备等级正则表达式模式 */
    public static final String LEVEL_PATTERN = "等级\\s*(\\d+)\\s*/\\s*(\\d+)";

    /** 属性值正则表达式模式（中文/英文 + 数值） */
    public static final String ATTRIBUTE_PATTERN = "([\\u4e00-\\u9fa5a-zA-Z]+)\\s*([\\d.]+%?)";

    /** 命中数正则表达式模式（末尾的+数字） */
    public static final String HIT_PATTERN = "\\+(\\d)$";

    /** 百分数匹配正则表达式 */
    public static final String PERCENTAGE_PATTERN = "^\\d+\\.?\\d*%$";

    /** 纯数字匹配正则表达式 */
    public static final String NUMBER_PATTERN = "^\\d+\\.?\\d*$";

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
