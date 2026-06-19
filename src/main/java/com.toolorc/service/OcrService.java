package com.toolorc.service;

import com.toolorc.config.AppConfig;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OCR图像预处理和文本解析服务类
 * <p>
 * 提供两个核心功能：
 * <ol>
 *   <li>图像预处理：使用OpenCV进行裁剪、二值化、形态学处理等操作，提高OCR识别率</li>
 *   <li>文本解析：使用正则表达式从OCR结果中提取装备名称、等级、属性等信息</li>
 * </ol>
 * 依赖OpenCV库进行图像处理操作
 * </p>
 */
public class OcrService {
    /** 日志记录器，用于记录处理状态和调试信息 */
    private static final Logger logger = LoggerFactory.getLogger(OcrService.class);

    /**
     * 构造方法
     * <p>
     * 初始化OCR服务并加载OpenCV本地库
     * </p>
     */
    public OcrService() {
        loadOpenCV();
    }

    /**
     * 加载OpenCV本地库
     * <p>
     * 使用nu.pattern.OpenCV自动加载适合当前操作系统的OpenCV库文件。
     * 这是使用OpenCV功能的必要前置步骤。
     * </p>
     *
     * @throws UnsatisfiedLinkError 当OpenCV库加载失败时抛出
     */
    private void loadOpenCV() {
        try {
            nu.pattern.OpenCV.loadShared();
            logger.info("OpenCV本地库加载成功");
        } catch (Exception e) {
            logger.error("OpenCV本地库加载失败，请检查依赖配置", e);
            throw new RuntimeException("OpenCV库加载失败", e);
        }
    }

    /**
     * 图像预处理
     * <p>
     * 对原始图片执行以下处理流程以提升OCR识别效果：
     * <ol>
     *   <li>转换为灰度图：减少颜色干扰</li>
     *   <li>Otsu二值化：自动阈值分割，将图片转为黑白</li>
     *   <li>形态学膨胀：强化文字边缘，填补空洞</li>
     * </ol>
     * </p>
     *
     * @param originalImage 原始的彩色BufferedImage对象
     * @return 经过二值化和膨胀处理后的黑白图像
     */
    public BufferedImage preprocessImage(BufferedImage originalImage) {
        Mat mat = bufferedImageToMat(originalImage);

        Mat gray = new Mat();
        Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGB2GRAY);

        Mat binary = new Mat();
        Imgproc.threshold(gray, binary, 0, 255, Imgproc.THRESH_BINARY_INV + Imgproc.THRESH_OTSU);

        Mat kernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_RECT,
                new Size(AppConfig.DILATION_KERNEL_WIDTH, AppConfig.DILATION_KERNEL_HEIGHT)
        );
        Mat dilated = new Mat();
        Imgproc.dilate(binary, dilated, kernel);

        return matToBufferedImage(dilated);
    }

    /**
     * 提取图片右侧面板区域
     * <p>
     * 根据游戏UI布局，装备属性通常显示在屏幕右侧固定区域。
     * 此方法裁剪出指定坐标的区域，减少无关内容干扰。
     * </p>
     *
     * @param fullImage 完整的游戏截图
     * @return 裁剪后的右侧面板图像
     */
    public BufferedImage extractRightPanel(BufferedImage fullImage) {
        int width = fullImage.getWidth();
        int height = fullImage.getHeight();

        if (AppConfig.IMAGE_CROP_X >= width || AppConfig.IMAGE_CROP_Y >= height) {
            logger.warn("裁剪坐标超出图片尺寸，图片尺寸: {}x{}, 裁剪坐标: ({}, {})",
                    width, height, AppConfig.IMAGE_CROP_X, AppConfig.IMAGE_CROP_Y);
            return fullImage;
        }

        int actualWidth = Math.min(AppConfig.IMAGE_CROP_WIDTH, width - AppConfig.IMAGE_CROP_X);
        int actualHeight = Math.min(AppConfig.IMAGE_CROP_HEIGHT, height - AppConfig.IMAGE_CROP_Y);

        logger.debug("裁剪区域: x={}, y={}, width={}, height={}",
                AppConfig.IMAGE_CROP_X, AppConfig.IMAGE_CROP_Y, actualWidth, actualHeight);

        return fullImage.getSubimage(
                AppConfig.IMAGE_CROP_X,
                AppConfig.IMAGE_CROP_Y,
                actualWidth,
                actualHeight
        );
    }

    /**
     * 将BufferedImage转换为OpenCV的Mat对象
     * <p>
     * 从BufferedImage的DataBuffer中提取像素数据，创建3通道（RGB）的Mat矩阵。
     * 这是Java图像和OpenCV图像格式之间的桥接方法。
     * </p>
     *
     * @param bi 输入的Java BufferedImage对象
     * @return 等效的OpenCV Mat对象（CV_8UC3类型，3通道）
     */
    private Mat bufferedImageToMat(BufferedImage bi) {
        Mat mat = new Mat(bi.getHeight(), bi.getWidth(), CvType.CV_8UC3);
        byte[] data = ((java.awt.image.DataBufferByte) bi.getRaster().getDataBuffer()).getData();
        mat.put(0, 0, data);
        return mat;
    }

    /**
     * 将OpenCV的Mat对象转换为BufferedImage
     * <p>
     * 根据Mat的通道数选择正确的BufferedImage类型：
     * <ul>
     *   <li>单通道（灰度图）-> TYPE_BYTE_GRAY</li>
     *   <li>三通道（彩色图）-> TYPE_3BYTE_BGR</li>
     * </ul>
     * </p>
     *
     * @param mat 输入的OpenCV Mat对象
     * @return 等效的Java BufferedImage对象
     * @throws IllegalArgumentException 当Mat通道数不是1或3时抛出
     */
    private BufferedImage matToBufferedImage(Mat mat) {
        if (mat.channels() == 1) {
            BufferedImage img = new BufferedImage(mat.cols(), mat.rows(), BufferedImage.TYPE_BYTE_GRAY);
            mat.get(0, 0, ((java.awt.image.DataBufferByte) img.getRaster().getDataBuffer()).getData());
            return img;
        } else {
            BufferedImage img = new BufferedImage(mat.cols(), mat.rows(), BufferedImage.TYPE_3BYTE_BGR);
            mat.get(0, 0, ((java.awt.image.DataBufferByte) img.getRaster().getDataBuffer()).getData());
            return img;
        }
    }

    /**
     * 从OCR文本中提取装备名称
     * <p>
     * 使用正则表达式匹配纯中文装备名称，自动去除末尾的分区数字和括号。
     * 支持以下格式：
     * - "折枝剑歌[6]" -> "折枝剑歌"
     * - "自由蓝调1]" -> "自由蓝调"
     * - "混沌重金属[5]" -> "混沌重金属"
     * </p>
     *
     * @param ocrText OCR识别出的完整文本
     * @return 匹配到的纯中文装备名称，未匹配则返回空字符串
     */
    public String extractDriveName(String ocrText) {
        if (ocrText == null || ocrText.isEmpty()) {
            return "";
        }

        String normalizedText = normalizeBrackets(ocrText);
        Pattern pattern = Pattern.compile(AppConfig.DRIVE_NAME_PATTERN, Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(normalizedText);

        while (matcher.find()) {
            String driveName = matcher.group(1).trim();
            if (!driveName.isEmpty() && driveName.matches("^[\\u4e00-\\u9fa5\\s]+$")) {
                logger.debug("提取到装备名称: {}", driveName);
                return driveName;
            }
        }

        logger.warn("未能提取到有效的中文装备名称");
        return "";
    }

    /**
     * 从OCR文本中提取装备分区信息
     * <p>
     * 使用正则表达式匹配装备名称后的分区数字，并验证是否在有效范围内(1-6)。
     * 例如："沧浪行歌[1]" -> 提取出 1，"自由蓝调3]" -> 提取出 3
     * </p>
     *
     * @param ocrText OCR识别出的完整文本
     * @return 匹配到的装备分区编号，未匹配或超出范围则返回0
     */
    public int extractDriveZone(String ocrText) {
        if (ocrText == null || ocrText.isEmpty()) {
            return 0;
        }

        String normalizedText = normalizeBrackets(ocrText);
        Pattern pattern = Pattern.compile(AppConfig.DRIVE_NAME_PATTERN, Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(normalizedText);

        if (matcher.find()) {
            String zoneStr = matcher.group(2);
            if (zoneStr != null && !zoneStr.isEmpty()) {
                try {
                    int zone = Integer.parseInt(zoneStr);
                    if (zone >= AppConfig.ZONE_MIN_VALUE && zone <= AppConfig.ZONE_MAX_VALUE) {
                        logger.debug("分区号验证通过: {}", zone);
                        return zone;
                    } else {
                        logger.warn("分区号超出有效范围({}-{}): {}", AppConfig.ZONE_MIN_VALUE, AppConfig.ZONE_MAX_VALUE, zone);
                        return 0;
                    }
                } catch (NumberFormatException e) {
                    logger.warn("分区号解析失败: {}", zoneStr);
                }
            }
        }
        return 0;
    }

    /**
     * 从OCR文本中提取装备等级
     * <p>
     * 匹配"等级 数字/数字"格式的文本，提取当前等级值。
     * 例如："等级 5/100" 会提取出 5
     * </p>
     *
     * @param ocrText OCR识别出的完整文本
     * @return 装备当前等级，未匹配则返回0
     * @throws NumberFormatException 当等级字符串无法转换为整数时抛出
     */
    public int extractLevel(String ocrText) {
        Pattern pattern = Pattern.compile(AppConfig.LEVEL_PATTERN);
        Matcher matcher = pattern.matcher(ocrText);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    /**
     * 从OCR文本中提取主属性行
     * <p>
     * 查找包含"主属性"关键字的下一行非空文本。
     * 预期格式：
     * ...
     * 主属性
     * 攻击力 +15%    <- 这一行会被提取
     * 副属性
     * ...
     * </p>
     *
     * @param ocrText OCR识别出的完整文本
     * @return 主属性所在的文本行，未找到则返回空字符串
     */
    public String extractMainAttribute(String ocrText) {
        String[] lines = ocrText.split("\n");
        boolean foundMainAttr = false;

        String line;
        for (int i = 0; i < lines.length; i++) {
            line = lines[i].trim();
            if (line.contains(AppConfig.MAIN_ATTRIBUTE_MARKER)) {
                foundMainAttr = true;
                continue;
            }
            if (foundMainAttr && !line.isEmpty() && !line.contains(AppConfig.SUB_ATTRIBUTE_MARKER)) {
                if (i + 1 < lines.length) {
                    line = line + lines[i + 1];
                }
                logger.debug("提取到主属性行: {}", line);
                return line;
            }
        }

        logger.warn("未在OCR文本中找到主属性信息");
        return "";
    }

    /**
     * 标准化括号字符
     * <p>
     * 将OCR识别结果中的中文右括号】转换为英文右括号]，确保正则表达式能够正确匹配。
     * 解决OCR可能返回不同括号符号导致的识别失败问题。
     * </p>
     *
     * @param text 原始OCR文本
     * @return 标准化括号后的文本
     */
    private String normalizeBrackets(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text.replace('】', ']');
    }
}
