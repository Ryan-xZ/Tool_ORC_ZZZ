package com.toolorc.service;

import com.toolorc.config.AppConfig;
import com.toolorc.model.AttributeEntry;
import com.toolorc.model.DriveData;
import com.toolorc.util.AttributeVerifyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 图像处理服务类
 * <p>
 * 核心业务逻辑类，整合图像预处理、本地 OCR 识别和文本解析功能。
 * 处理流程：
 * <ol>
 *   <li>读取图片文件</li>
 *   <li>按区域裁剪并分别进行本地 OCR 识别（4个区域）</li>
 *   <li>解析各区域 OCR 结果</li>
 *   <li>执行三层属性校验</li>
 *   <li>保存调试图片（可选）</li>
 * </ol>
 * </p>
 */
public class ImageProcessingService {
    private static final Logger logger = LoggerFactory.getLogger(ImageProcessingService.class);

    private final RapidOcrService rapidOcrService;
    private final OcrTextParser ocrTextParser;

    public ImageProcessingService(RapidOcrService rapidOcrService, OcrTextParser ocrTextParser) {
        this.rapidOcrService = rapidOcrService;
        this.ocrTextParser = ocrTextParser;
        logger.info("图像处理服务初始化完成，使用 RapidOCR 本地推理引擎（PP-OCRv4 ONNX）");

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
     *
     * @param imageFile 要处理的图片文件
     * @return 包含装备完整属性的 DriveData 对象
     * @throws IOException 当图片读取失败或 OCR 服务异常时抛出
     */
    public DriveData processImage(File imageFile) throws IOException {
        logger.debug("========== 开始处理图片: {} ==========", imageFile.getName());

        BufferedImage originalImage = null;

        try {
            originalImage = ImageIO.read(imageFile);
            if (originalImage == null) {
                logger.error("无法读取图片文件: {}", imageFile.getAbsolutePath());
                throw new IOException("无法读取图片文件: " + imageFile.getAbsolutePath());
            }

            logger.debug("原始图片尺寸: {}x{}", originalImage.getWidth(), originalImage.getHeight());

            DriveData driveData = new DriveData();
            driveData.setSourceImage(imageFile.getName());

            // ---- 1. 驱动名称区域 ----
            String nameText = ocrRegionWithRetry(originalImage,
                    AppConfig.REGION_NAME_X, AppConfig.REGION_NAME_Y,
                    AppConfig.REGION_NAME_WIDTH, AppConfig.REGION_NAME_HEIGHT,
                    "名称", imageFile.getName());
            if (AppConfig.DEBUG_SAVE_IMAGES) {
                saveRegionDebug(originalImage,
                        AppConfig.REGION_NAME_X, AppConfig.REGION_NAME_Y,
                        AppConfig.REGION_NAME_WIDTH, AppConfig.REGION_NAME_HEIGHT,
                        imageFile.getName(), "_name");
            }

            String driveName = ocrTextParser.parseDriveName(nameText);
            driveData.setDriveName(driveName);
            logger.debug("驱动名称: {} (原文: {})", driveName, nameText.trim());

            int zone = ocrTextParser.parseDriveZone(nameText);
            driveData.setZone(zone);
            logger.debug("装备分区: {} (原文: {})", zone, nameText.trim());

            // ---- 2. 等级区域 ----
            String levelText = ocrRegionWithRetry(originalImage,
                    AppConfig.REGION_LEVEL_X, AppConfig.REGION_LEVEL_Y,
                    AppConfig.REGION_LEVEL_WIDTH, AppConfig.REGION_LEVEL_HEIGHT,
                    "等级", imageFile.getName());
            if (AppConfig.DEBUG_SAVE_IMAGES) {
                saveRegionDebug(originalImage,
                        AppConfig.REGION_LEVEL_X, AppConfig.REGION_LEVEL_Y,
                        AppConfig.REGION_LEVEL_WIDTH, AppConfig.REGION_LEVEL_HEIGHT,
                        imageFile.getName(), "_level");
            }

            int level = ocrTextParser.parseLevel(levelText);
            driveData.setLevel(level);
            logger.debug("装备等级: {} (原文: {})", level, levelText.trim());

            // ---- 3. 主属性区域 ----
            String mainText = ocrRegionWithRetry(originalImage,
                    AppConfig.REGION_MAIN_X, AppConfig.REGION_MAIN_Y,
                    AppConfig.REGION_MAIN_WIDTH, AppConfig.REGION_MAIN_HEIGHT,
                    "主属性", imageFile.getName());
            if (AppConfig.DEBUG_SAVE_IMAGES) {
                saveRegionDebug(originalImage,
                        AppConfig.REGION_MAIN_X, AppConfig.REGION_MAIN_Y,
                        AppConfig.REGION_MAIN_WIDTH, AppConfig.REGION_MAIN_HEIGHT,
                        imageFile.getName(), "_main");
            }

            if (!mainText.trim().isEmpty()) {
                String[] mainParts = ocrTextParser.parseMainAttribute(mainText);
                driveData.setMainAttribute(mainParts[0]);
                driveData.setMainValue(mainParts[1]);
                logger.debug("主属性: {} = {}", mainParts[0], mainParts[1]);
            } else {
                logger.debug("主属性区域 OCR 为空");
            }

            // ---- 4. 副属性区域（4个独立区域）----
            List<AttributeEntry> subAttrs = new ArrayList<>();

            processSubRegion(originalImage, imageFile.getName(), "副1",
                    AppConfig.REGION_SUB1_X, AppConfig.REGION_SUB1_Y,
                    AppConfig.REGION_SUB1_WIDTH, AppConfig.REGION_SUB1_HEIGHT,
                    subAttrs);

            processSubRegion(originalImage, imageFile.getName(), "副2",
                    AppConfig.REGION_SUB2_X, AppConfig.REGION_SUB2_Y,
                    AppConfig.REGION_SUB2_WIDTH, AppConfig.REGION_SUB2_HEIGHT,
                    subAttrs);

            processSubRegion(originalImage, imageFile.getName(), "副3",
                    AppConfig.REGION_SUB3_X, AppConfig.REGION_SUB3_Y,
                    AppConfig.REGION_SUB3_WIDTH, AppConfig.REGION_SUB3_HEIGHT,
                    subAttrs);

            processSubRegion(originalImage, imageFile.getName(), "副4",
                    AppConfig.REGION_SUB4_X, AppConfig.REGION_SUB4_Y,
                    AppConfig.REGION_SUB4_WIDTH, AppConfig.REGION_SUB4_HEIGHT,
                    subAttrs);

            driveData.setSubAttributes(subAttrs);
            logger.debug("副属性数量: {}", subAttrs.size());

            // ---- 5. OCR 漏识别数值检查 ----
            int missingValueCount = 0;
            for (AttributeEntry entry : subAttrs) {
                if ("OCR_MISSING_VALUE".equals(entry.getStatus())) {
                    missingValueCount++;
                    logger.warn("OCR漏识别数值: 图片={}, 词条={}", imageFile.getName(), entry.getName());
                }
            }

            // ---- 6. 三层属性校验 ----
            if (!subAttrs.isEmpty()) {
                try {
                    AttributeVerifyUtil.GlobalVerifyResult verifyResult =
                            AttributeVerifyUtil.verify(subAttrs, level);

                    driveData.setReliability(verifyResult.reliability);
                    driveData.setWarnings(verifyResult.warningList);

                    // 将校验结果回写到 AttributeEntry
                    for (int i = 0; i < subAttrs.size() && i < verifyResult.subStats.size(); i++) {
                        AttributeVerifyUtil.VerifyResult vr = verifyResult.subStats.get(i);
                        AttributeEntry entry = subAttrs.get(i);
                        entry.setPlusOcr(vr.plusOcr);
                        entry.setPlusInfer(vr.plusInfer);
                        entry.setVerifyOk(vr.verifyOk);
                        entry.setAutoFixed(vr.autoFixed);
                    }

                    // OCR 漏识别数值时降级可靠性
                    if (missingValueCount > 0) {
                        String missingWarning = String.format(
                                "OCR漏识别数值: %d 条副属性缺少数值，建议检查副属性裁剪区域",
                                missingValueCount);
                        driveData.getWarnings().add(missingWarning);
                        if ("high".equals(driveData.getReliability())) {
                            driveData.setReliability("warning");
                        }
                        logger.warn(missingWarning);
                    }

                    if (!verifyResult.warningList.isEmpty()) {
                        logger.debug("属性校验发现 {} 个问题, 可靠性: {}",
                                verifyResult.warningList.size(), verifyResult.reliability);
                        for (String w : verifyResult.warningList) {
                            logger.debug("  - {}", w);
                        }
                    } else {
                        logger.debug("属性校验通过, 可靠性: {}", verifyResult.reliability);
                    }
                } catch (Exception e) {
                    logger.error("属性校验过程异常: {}", e.getMessage(), e);
                }
            }

            // ---- 分区值异常时重试名称区域 ----
            if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                logger.warn("分区值异常: {}，不在有效范围({}-{})内，200ms 后重新识别名称区域...",
                        zone, AppConfig.ZONE_MIN_VALUE, AppConfig.ZONE_MAX_VALUE);
                sleep(200);

                nameText = ocrRegionWithRetry(originalImage,
                        AppConfig.REGION_NAME_X, AppConfig.REGION_NAME_Y,
                        AppConfig.REGION_NAME_WIDTH, AppConfig.REGION_NAME_HEIGHT,
                        "名称(重试)", imageFile.getName());
                zone = ocrTextParser.parseDriveZone(nameText);
                driveData.setZone(zone);

                if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                    logger.warn("分区值仍然异常: {}，200ms 后第二次重试...", zone);
                    sleep(200);

                    nameText = ocrRegionWithRetry(originalImage,
                            AppConfig.REGION_NAME_X, AppConfig.REGION_NAME_Y,
                            AppConfig.REGION_NAME_WIDTH, AppConfig.REGION_NAME_HEIGHT,
                            "名称(重试2)", imageFile.getName());
                    zone = ocrTextParser.parseDriveZone(nameText);
                    driveData.setZone(zone);

                    if (zone < AppConfig.ZONE_MIN_VALUE || zone > AppConfig.ZONE_MAX_VALUE) {
                        logger.error("两次重试后分区值仍然异常: {}，跳过此图片: {}", zone, imageFile.getName());
                        throw new IOException("分区值异常(" + zone + ")，已重试 2 次");
                    }
                }
            }

            logger.debug("图片处理完成: {} - 装备名称: {}, 分区: {}, 可靠性: {}",
                    imageFile.getName(), driveData.getDriveName(), driveData.getZone(),
                    driveData.getReliability());

            return driveData;
        } finally {
            if (originalImage != null) {
                originalImage.flush();
            }
        }
    }

    private String ocrRegionWithRetry(BufferedImage image,
                                       int x, int y, int w, int h,
                                       String regionId, String fileName) throws IOException {
        BufferedImage regionImg = ocrTextParser.cropRegion(image, x, y, w, h);
        String text = rapidOcrService.recognizeText(regionImg);
        logger.debug("[{}] 区域 OCR 结果长度: {} 字符", regionId, text.length());

        if (text.trim().isEmpty()) {
            logger.warn("[{}] 区域 OCR 为空，200ms 后重试...", regionId);
            sleep(200);
            regionImg = ocrTextParser.cropRegion(image, x, y, w, h);
            text = rapidOcrService.recognizeText(regionImg);
            logger.debug("[{}] 第一次重试 OCR 结果长度: {} 字符", regionId, text.length());

            if (text.trim().isEmpty()) {
                logger.warn("[{}] 第一次重试仍为空，200ms 后第二次重试...", regionId);
                sleep(200);
                regionImg = ocrTextParser.cropRegion(image, x, y, w, h);
                text = rapidOcrService.recognizeText(regionImg);
                logger.debug("[{}] 第二次重试 OCR 结果长度: {} 字符", regionId, text.length());

                if (text.trim().isEmpty()) {
                    logger.error("[{}] 两次重试后 OCR 仍为空 ({}: {})", regionId, regionId, fileName);
                    throw new IOException(regionId + "区域 OCR 识别为空，已重试 2 次");
                }
            }
        }

        return text;
    }

    private void saveRegionDebug(BufferedImage image,
                                  int x, int y, int w, int h,
                                  String fileName, String suffix) {
        try {
            BufferedImage region = ocrTextParser.cropRegion(image, x, y, w, h);
            String debugName = fileName.replace(".", suffix + ".");
            File outputFile = new File(AppConfig.DEBUG_OUTPUT_DIR, debugName);
            ImageIO.write(region, "png", outputFile);
            logger.debug("调试图片已保存: {}", outputFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("保存调试图片失败: {}{}", fileName, suffix, e);
        }
    }

    private void processSubRegion(BufferedImage image, String fileName, String regionId,
                                   int x, int y, int w, int h,
                                   List<AttributeEntry> subAttrs) throws IOException {
        BufferedImage regionImg = ocrTextParser.cropRegion(image, x, y, w, h);
        String text = rapidOcrService.recognizeText(regionImg);

        if (AppConfig.DEBUG_SAVE_IMAGES) {
            saveRegionDebug(image, x, y, w, h, fileName, "_" + regionId);
        }

        if (!text.trim().isEmpty()) {
            AttributeEntry entry = ocrTextParser.parseSingleSubAttribute(text);
            if (entry != null) {
                subAttrs.add(entry);
                logger.debug("{}: {} (命中:{}) = {}{}", regionId, entry.getName(), entry.getHit(),
                        entry.getValue(),
                        entry.isParseFailed() ? " [解析不完整]" : "");
            } else {
                logger.debug("{}: 非属性行或解析失败 (原文: {})", regionId, text.trim());
            }
        } else {
            logger.debug("{}: OCR 为空（无副属性）", regionId);
        }
    }

    private void sleep(long millis) throws IOException {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("处理被中断", e);
        }
    }

    /**
     * 批量处理目录中的所有图片
     *
     * @param inputDirectory 包含图片的目录路径
     * @return 成功处理的所有装备数据列表
     * @throws IOException 当目录不存在或无效时抛出 IllegalArgumentException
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
        logger.info("发现 {} 个图片文件，开始批量处理（本地 OCR 模式）", imageFiles.length);
        logger.info("========================================");

        List<DriveData> results = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;
        int retryCount = 0;
        int consecutiveFailures = 0;

        // 统计校验结果
        int highCount = 0;
        int warningCount = 0;
        int lowCount = 0;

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

                    // 统计可靠性
                    String rel = driveData.getReliability();
                    if ("high".equals(rel)) highCount++;
                    else if ("warning".equals(rel)) warningCount++;
                    else if ("low".equals(rel)) lowCount++;

                    if (attempt > 1) {
                        retryCount++;
                        logger.info("[{}/{}] 重试成功: {} - {} (第{}次尝试)",
                                i + 1, imageFiles.length,
                                imageFile.getName(), driveData.getDriveName(), attempt);
                    } else {
                        logger.info("[{}/{}] 成功处理: {} - {} (可靠性:{})",
                                i + 1, imageFiles.length,
                                imageFile.getName(), driveData.getDriveName(), rel);
                    }
                    break;
                } catch (Exception e) {
                    consecutiveFailures++;

                    if (!AppConfig.DEBUG_SAVE_IMAGES && consecutiveFailures > 5) {
                        AppConfig.DEBUG_SAVE_IMAGES = true;
                        logger.error("连续失败次数超过5次（当前：{}），自动开启调试模式！", consecutiveFailures);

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
                        sleep(500L * attempt);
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
                System.err.println("连续10次处理失败，请检查模型文件或图片质量");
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
        logger.info("校验统计 | 高可靠: {} | 警告: {} | 低可靠: {}", highCount, warningCount, lowCount);
        logger.info("========================================");

        return results;
    }
}
