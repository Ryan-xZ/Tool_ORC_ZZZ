package com.toolorc.service;

import com.toolorc.config.AppConfig;
import com.toolorc.model.AttributeEntry;
import com.toolorc.model.DriveData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 图像处理服务类
 * <p>
 * 核心业务逻辑类，整合图像预处理、OCR识别和文本解析功能。
 * 提供单张图片处理和批量处理两种模式。
 * <p>
 * 处理流程：
 * <ol>
 *   <li>读取图片文件</li>
 *   <li>裁剪右侧面板区域</li>
 *   <li>图像预处理（二值化、膨胀）</li>
 *   <li>OCR文字识别（失败时重试2次，每次间隔2秒）</li>
 *   <li>解析装备属性数据</li>
 *   <li>保存调试图片（可选）</li>
 * </ol>
 * </p>
 */
public class ImageProcessingService {
    /**
     * 日志记录器，用于记录处理进度和错误信息
     */
    private static final Logger logger = LoggerFactory.getLogger(ImageProcessingService.class);

    /**
     * OCR文本解析服务，负责从文本中提取结构化数据
     */
    private final OcrService ocrService;

    /**
     * 百度AI OCR服务，负责图片文字识别
     */
    private final BaiduOcrService baiduOcrService;

    /**
     * 构造方法
     * <p>
     * 初始化图像处理服务，创建OCR服务和百度AI服务实例，
     * 并在启用调试模式时创建调试输出目录。
     * </p>
     *
     * @param apiKey    百度AI API Key
     * @param secretKey 百度AI Secret Key
     */
    public ImageProcessingService(String apiKey, String secretKey) {
        this.ocrService = new OcrService();
        this.baiduOcrService = new BaiduOcrService(apiKey, secretKey);
        logger.info("图像处理服务初始化完成，使用百度AI OCR引擎");

        if (AppConfig.DEBUG_SAVE_IMAGES) {
            File debugDir = new File(AppConfig.DEBUG_OUTPUT_DIR);
            if (!debugDir.exists()) {
                debugDir.mkdirs();
                logger.info("创建调试图片输出目录: {}", debugDir.getAbsolutePath());
            }
        }
    }

    /**
     * 处理单张图片
     * <p>
     * 完整的图片处理流程：读取 -> 裁剪 -> OCR -> 解析
     * 如果OCR识别返回空结果，会自动重试最多2次，每次间隔2秒。
     * 如果分区值异常(不在1-6范围内)，也会触发重试机制。
     * </p>
     *
     * @param imageFile 要处理的图片文件
     * @return 包含装备完整属性的DriveData对象
     * @throws IOException 当图片读取失败或OCR服务异常时抛出
     */
    public DriveData processImage(File imageFile) throws IOException {
        logger.info("========== 开始处理图片: {} ==========", imageFile.getName());

        BufferedImage originalImage = null;
        BufferedImage rightPanel = null;
        BufferedImage processedImage = null;

        try {
            originalImage = ImageIO.read(imageFile);
            if (originalImage == null) {
                logger.error("无法读取图片文件: {}", imageFile.getAbsolutePath());
                throw new IOException("无法读取图片文件: " + imageFile.getAbsolutePath());
            }

            logger.debug("原始图片尺寸: {}x{}", originalImage.getWidth(), originalImage.getHeight());

            rightPanel = ocrService.extractRightPanel(originalImage);
            logger.debug("裁剪后右侧面板尺寸: {}x{}", rightPanel.getWidth(), rightPanel.getHeight());

            if (AppConfig.DEBUG_SAVE_IMAGES) {
                saveDebugImage(rightPanel, imageFile.getName().replace(".", "_cropped."));
            }

            String ocrText = baiduOcrService.recognizeText(rightPanel);
            logger.info("裁剪图片OCR识别完成，结果长度: {} 字符", ocrText.length());
            logger.debug("OCR识别结果:\n{}", ocrText);

            if (ocrText.trim().isEmpty()) {
                logger.warn("裁剪图片OCR结果为空，等待2秒后重试...");

                if (AppConfig.DEBUG_SAVE_IMAGES) {
                    saveDebugImage(rightPanel, imageFile.getName().replace(".", "_ocr_empty_1st."));
                    logger.warn("已保存失败的裁剪图片: {}", imageFile.getName());
                }

                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("处理被中断", e);
                }

                ocrText = baiduOcrService.recognizeText(rightPanel);
                logger.info("第一次重试OCR识别完成，结果长度: {} 字符", ocrText.length());

                if (ocrText.trim().isEmpty()) {
                    logger.warn("第一次重试OCR结果仍为空，等待2秒后进行第二次重试...");

                    if (AppConfig.DEBUG_SAVE_IMAGES) {
                        saveDebugImage(rightPanel, imageFile.getName().replace(".", "_ocr_empty_2nd."));
                    }

                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException("处理被中断", e);
                    }

                    ocrText = baiduOcrService.recognizeText(rightPanel);
                    logger.info("第二次重试OCR识别完成，结果长度: {} 字符", ocrText.length());

                    if (ocrText.trim().isEmpty()) {
                        logger.error("两次重试后OCR结果仍为空，跳过此图片: {}", imageFile.getName());
                        throw new IOException("OCR识别结果为空，已重试2次");
                    }
                }
            }



            DriveData driveData = parseOcrResult(ocrText, imageFile.getName());

            int zone = driveData.getZone();
            if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                logger.warn("分区值异常: {}，不在有效范围({}-{})内，等待2秒后重新识别...",
                        zone, AppConfig.ZONE_MIN_VALUE, AppConfig.ZONE_MAX_VALUE);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("处理被中断", e);
                }

                ocrText = baiduOcrService.recognizeText(rightPanel);
                logger.info("分区异常重试OCR识别完成，结果长度: {} 字符", ocrText.length());

                driveData = parseOcrResult(ocrText, imageFile.getName());
                zone = driveData.getZone();

                if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                    logger.warn("分区值仍然异常: {}，等待2秒后进行第二次重试...", zone);
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException("处理被中断", e);
                    }

                    ocrText = baiduOcrService.recognizeText(rightPanel);
                    logger.info("第二次分区异常重试OCR识别完成，结果长度: {} 字符", ocrText.length());

                    driveData = parseOcrResult(ocrText, imageFile.getName());
                    zone = driveData.getZone();

                    if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                        logger.error("两次重试后分区值仍然异常: {}，跳过此图片: {}", zone, imageFile.getName());
                        throw new IOException("分区值异常(" + zone + ")，已重试2次");
                    }
                }
            }

            logger.info("图片处理完成: {} - 装备名称: {}, 分区: {}",
                    imageFile.getName(), driveData.getDriveName(), driveData.getZone());

            return driveData;
        } finally {
            if (processedImage != null) {
                processedImage.flush();
            }
            if (rightPanel != null) {
                rightPanel.flush();
            }
            if (originalImage != null) {
                originalImage.flush();
            }
        }
    }

    /**
     * 保存调试图片到文件系统
     * <p>
     * 将中间处理过程的图片保存到debug_images目录，用于调试和问题排查。
     * 文件名会在原文件名基础上添加标识后缀。
     * </p>
     *
     * @param image    要保存的BufferedImage对象
     * @param filename 输出文件名（会自动添加到debug_images目录下）
     */
    private void saveDebugImage(BufferedImage image, String filename) {
        try {
            File outputFile = new File(AppConfig.DEBUG_OUTPUT_DIR, filename);
            ImageIO.write(image, "png", outputFile);
            logger.debug("调试图片已保存: {}", outputFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("保存调试图片失败: {}", filename, e);
        }
    }

    /**
     * 解析OCR结果为装备数据对象
     * <p>
     * 调用OcrService的各种提取方法，将OCR文本转换为结构化的DriveData对象。
     * 提取顺序：装备名称 -> 等级 -> 分区 -> 主属性 -> 副属性
     * </p>
     *
     * @param ocrText     OCR识别出的完整文本
     * @param sourceImage 来源图片文件名
     * @return 填充好所有字段的DriveData对象
     */
    private DriveData parseOcrResult(String ocrText, String sourceImage) {
        DriveData driveData = new DriveData();
        driveData.setSourceImage(sourceImage);

        String driveName = ocrService.extractDriveName(ocrText);
        driveData.setDriveName(driveName);
        logger.debug("提取装备名称: {}", driveName);

        int level = ocrService.extractLevel(ocrText);
        driveData.setLevel(level);
        logger.debug("提取装备等级: {}", level);

        int zone = ocrService.extractDriveZone(ocrText);
        driveData.setZone(zone);
        logger.debug("提取装备分区: {}", zone);

        String mainAttrLine = ocrService.extractMainAttribute(ocrText);
        if (!mainAttrLine.isEmpty()) {
            String[] parts = parseAttributeValue(mainAttrLine);
            driveData.setMainAttribute(parts[0]);
            driveData.setMainValue(parts[1]);
            logger.debug("提取主属性: {} = {}", parts[0], parts[1]);
        } else {
            logger.warn("未提取到主属性信息");
        }

        List<AttributeEntry> subAttributes = extractSubAttributes(ocrText);
        driveData.setSubAttributes(subAttributes);
        logger.debug("提取副属性数量: {}", subAttributes.size());

        return driveData;
    }

    /**
     * 解析属性行的名称和值
     * <p>
     * 使用正则表达式匹配属性格式："中文/英文名称 + 数值（可选%）"
     * 例如："攻击力 +15%" -> ["攻击力", "15%"]
     * "生命值 +500" -> ["生命值", "500"]
     * </p>
     *
     * @param line 包含属性信息的单行文本
     * @return 长度为2的字符串数组，[0]为属性名，[1]为属性值；未匹配则返回["", ""]
     */
    private String[] parseAttributeValue(String line) {
        String[] result = new String[]{"", ""};

        Pattern pattern = Pattern.compile(AppConfig.ATTRIBUTE_PATTERN);
        Matcher matcher = pattern.matcher(line);

        if (matcher.find()) {
            result[0] = matcher.group(1).trim();
            result[1] = matcher.group(2).trim();
        } else {
            result[0] = line.trim();
        }

        return result;
    }

    /**
     * 提取副属性列表
     * <p>
     * 从OCR文本中定位"副属性"标记，然后逐行解析后续的属性条目，
     * 直到遇到空行、"套装效果"或"查看"等终止标记。
     * 最多提取4个副属性。
     * </p>
     *
     * @param ocrText OCR识别出的完整文本
     * @return 包含所有副属性条目的列表，可能为空但不会为null
     */
    private List<AttributeEntry> extractSubAttributes(String ocrText) {
        List<AttributeEntry> attributes = new ArrayList<>();

        String[] lines = ocrText.split("\n");
        boolean inSubAttrSection = false;

        String line;
        for (int i = 0; i < lines.length; i++) {
            line = lines[i].trim();

            if (line.contains(AppConfig.SUB_ATTRIBUTE_MARKER)) {
                inSubAttrSection = true;
                logger.debug("检测到副属性区域");
                continue;
            }

            if (inSubAttrSection) {
                if (line.isEmpty() ||
                        line.contains(AppConfig.SET_EFFECT_MARKER) ||
                        line.contains(AppConfig.VIEW_MARKER)) {
                    logger.debug("副属性区域结束");
                    break;
                }

                if (line.contains("[") || line.contains("等级") || isInvalidLine(line)) {
                    continue;
                }

                if (i + 1 >= lines.length) {
                    break;
                }

                int hit = 0;
                String lineWithoutHit = line;
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(AppConfig.HIT_PATTERN).matcher(line);
                if (matcher.find()) {
                    hit = Integer.parseInt(matcher.group(1));
                    lineWithoutHit = line.replaceAll(AppConfig.HIT_PATTERN, "").trim();
                }

                String valueLine = lines[i + 1].trim();
                String[] parts = parseAttributeValue(lineWithoutHit + " " + valueLine);

                if (!parts[0].isEmpty() &&
                        !parts[0].equals(AppConfig.SUB_ATTRIBUTE_MARKER) &&
                        !parts[1].isEmpty()) {
                    boolean isPercentage = parts[1].contains("%");
                    attributes.add(new AttributeEntry(parts[0], hit, parts[1], isPercentage));
                    logger.debug("提取副属性: {} (命中:{}) = {}", parts[0], hit, parts[1]);
                    i++;
                }
            }
        }

        return attributes;
    }

    /**
     * 判断是否为无效的属性行
     * <p>
     * 检查给定文本行是否在预定义的无效文本列表中
     * </p>
     *
     * @param line 要检查的文本行
     * @return true表示是无效行，应跳过；false表示有效行
     */
    private boolean isInvalidLine(String line) {
        for (String invalid : AppConfig.INVALID_LINES) {
            if (line.equals(invalid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 批量处理目录中的所有图片
     * <p>
     * 扫描指定目录，找出所有.png/.jpg/.jpeg格式的图片文件，
     * 逐个调用processImage方法进行处理。
     * 即使某个图片处理失败，也会继续处理其余图片。
     * </p>
     *
     * @param inputDirectory 包含图片的目录路径
     * @return 成功处理的所有装备数据列表
     * @throws IOException 当目录不存在或无效时抛出IllegalArgumentException
     */
    public List<DriveData> processBatchImages(String inputDirectory) throws IOException {
        File dir = new File(inputDirectory);
        if (!dir.exists() || !dir.isDirectory()) {
            logger.error("无效的输入目录: {}", inputDirectory);
            throw new IllegalArgumentException("无效的输入目录: " + inputDirectory);
        }

        File[] imageFiles = dir.listFiles((file) -> {
            String name = file.getName().toLowerCase();
            return name.endsWith(AppConfig.IMAGE_FORMAT_PNG) ||
                    name.endsWith(AppConfig.IMAGE_FORMAT_JPG) ||
                    name.endsWith(AppConfig.IMAGE_FORMAT_JPEG);
        });

        if (imageFiles == null || imageFiles.length == 0) {
            logger.warn("目录中未找到任何图片文件: {}", inputDirectory);
            return new ArrayList<>();
        }

        logger.info("========================================");
        logger.info("发现 {} 个图片文件，开始批量处理", imageFiles.length);
        logger.info("预计处理时间: {}-{} 分钟",
                (int) (imageFiles.length * 1.5 / 60),
                (int) (imageFiles.length * 3.5 / 60));
        logger.info("========================================");

        List<DriveData> results = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;
        int retryCount = 0;
        int consecutiveFailures = 0;

        for (int i = 0; i < imageFiles.length; i++) {
            File imageFile = imageFiles[i];
            boolean success = false;
            int maxRetries = 3;

            for (int attempt = 1; attempt <= maxRetries; attempt++) {
                try {
                    DriveData driveData = processImage(imageFile);
                    results.add(driveData);
                    successCount++;
                    success = true;
                    consecutiveFailures = 0;

                    if (attempt > 1) {
                        retryCount++;
                        logger.info("[{}/{}] 重试成功: {} - {} (第{}次尝试)",
                                i + 1, imageFiles.length,
                                imageFile.getName(), driveData.getDriveName(), attempt);
                    } else {
                        logger.info("[{}/{}] 成功处理: {} - {}",
                                i + 1, imageFiles.length,
                                imageFile.getName(), driveData.getDriveName());
                    }
                    break;
                } catch (Exception e) {
                    consecutiveFailures++;

                    if (!AppConfig.DEBUG_SAVE_IMAGES && consecutiveFailures > 5) {
                        AppConfig.DEBUG_SAVE_IMAGES = true;
                        logger.error("⚠️ 连续失败次数超过5次（当前：{}），自动开启调试模式！", consecutiveFailures);
                        logger.error("后续失败的裁剪图片将保存到 {} 目录用于问题排查", AppConfig.DEBUG_OUTPUT_DIR);

                        File debugDir = new File(AppConfig.DEBUG_OUTPUT_DIR);
                        if (!debugDir.exists()) {
                            debugDir.mkdirs();
                            logger.info("创建调试图片输出目录: {}", debugDir.getAbsolutePath());
                        }
                    }

                    if (attempt < maxRetries) {
                        logger.warn("[{}/{}] 处理失败，准备重试: {} - 错误: {} (第{}次尝试)",
                                i + 1, imageFiles.length,
                                imageFile.getName(), e.getMessage(), attempt);
                        try {
                            Thread.sleep(2000 * attempt);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    } else {
                        failCount++;
                        logger.error("[{}/{}] 处理失败（已重试{}次）: {} - 错误: {}",
                                i + 1, imageFiles.length, maxRetries,
                                imageFile.getName(), e.getMessage());
                    }
                }
            }

            if (!success && failCount >= 10) {
                logger.error("连续失败次数过多，终止处理");
                System.err.println("❌ 连续10次处理失败，请检查配置或网络连接");
                break;
            }

            if ((i + 1) % 100 == 0) {
                logger.info("进度报告: 已处理 {}/{} 张，成功: {}，失败: {}，重试: {}",
                        i + 1, imageFiles.length, successCount, failCount, retryCount);
                System.gc();
            }
        }

        logger.info("========================================");
        logger.info("批量处理完成 | 总计: {} | 成功: {} | 失败: {} | 重试: {}",
                imageFiles.length, successCount, failCount, retryCount);
        logger.info("========================================");

        return results;
    }

}
