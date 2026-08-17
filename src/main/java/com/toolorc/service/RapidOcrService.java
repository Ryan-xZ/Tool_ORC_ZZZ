package com.toolorc.service;

import com.benjaminwan.ocrlibrary.OcrResult;
import com.benjaminwan.ocrlibrary.Point;
import com.benjaminwan.ocrlibrary.TextBlock;
import com.toolorc.config.AppConfig;
import io.github.mymonstercat.Model;
import io.github.mymonstercat.ocr.InferenceEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * RapidOCR 本地 OCR 服务类
 * <p>
 * 基于 PaddleOCR PP-OCRv4 模型，通过 ONNX Runtime 在本地完成文字识别，
 * 完全离线运行，无需网络连接。
 * </p>
 */
public class RapidOcrService {
    private static final Logger logger = LoggerFactory.getLogger(RapidOcrService.class);

    /** OCR 推理引擎单例实例 */
    private static volatile InferenceEngine engineInstance;

    /** 当前服务使用的引擎引用 */
    private final InferenceEngine engine;

    /** 同行文本块 Y 坐标容差（像素），小于此值视为同一行 */
    private static final int ROW_Y_TOLERANCE = 20;

    public RapidOcrService() {
        try {
            File modelsDir = new File(AppConfig.RAPIDOCR_MODELS_DIR);
            if (!modelsDir.exists()) {
                modelsDir.mkdirs();
                logger.info("创建模型目录: {}", modelsDir.getAbsolutePath());
            }

            if (engineInstance == null) {
                synchronized (RapidOcrService.class) {
                    if (engineInstance == null) {
                        logger.info("初始化 RapidOCR 引擎，模型版本: {}（首次运行将自动下载模型）",
                                AppConfig.OCR_MODEL_VERSION);
                        engineInstance = InferenceEngine.getInstance(Model.ONNX_PPOCR_V4);
                        logger.info("RapidOCR 引擎初始化成功，模型已就绪");
                    }
                }
            } else {
                logger.debug("复用已加载的 RapidOCR 引擎实例");
            }

            this.engine = engineInstance;
        } catch (Exception e) {
            logger.error("RapidOCR 引擎初始化失败", e);
            throw new RuntimeException("OCR 服务初始化失败，请检查模型文件是否完整", e);
        }
    }

    /**
     * 识别 BufferedImage 中的文字内容
     *
     * @param image 要进行 OCR 识别的 BufferedImage 对象
     * @return 识别出的文字内容，每行文字以换行符分隔；识别为空时返回空字符串
     * @throws IOException 当图片编码失败或 OCR 推理异常时抛出
     */
    public String recognizeText(BufferedImage image) throws IOException {
        File tempFile = null;
        try {
            tempFile = File.createTempFile("rapidocr_", ".png");
            ImageIO.write(image, "png", tempFile);

            OcrResult result = engine.runOcr(tempFile.getAbsolutePath());

            if (result == null || result.getStrRes() == null || result.getStrRes().isEmpty()) {
                logger.debug("OCR 识别结果为空");
                return "";
            }

            ArrayList<TextBlock> blocks = result.getTextBlocks();
            if (blocks != null && !blocks.isEmpty()) {
                String text = reconstructTextFromBlocks(blocks);
                logger.debug("OCR 识别完成（位置重建），结果长度: {} 字符", text.length());
                return text;
            }

            String text = result.getStrRes();
            logger.debug("OCR 识别完成（无TextBlock），结果长度: {} 字符", text.length());
            return text;

        } catch (IOException e) {
            logger.error("图片编码或文件写入失败", e);
            throw e;
        } catch (Exception e) {
            logger.error("OCR 推理过程中发生异常", e);
            throw new IOException("OCR 推理失败: " + e.getMessage(), e);
        } finally {
            if (tempFile != null && tempFile.exists()) {
                if (!tempFile.delete()) {
                    logger.error("临时文件删除失败: {}", tempFile.getAbsolutePath());
                }
            }
        }
    }

    private String reconstructTextFromBlocks(ArrayList<TextBlock> blocks) {
        List<Object[]> items = new ArrayList<>();
        for (TextBlock block : blocks) {
            ArrayList<Point> boxPoint = block.getBoxPoint();
            if (boxPoint == null || boxPoint.isEmpty()) {
                continue;
            }
            int x = boxPoint.get(0).getX();
            int y = boxPoint.get(0).getY();
            items.add(new Object[]{block.getText(), x, y});
        }

        if (items.isEmpty()) {
            return "";
        }

        items.sort(Comparator.comparingInt(a -> (int) a[2]));
        List<List<Object[]>> rows = new ArrayList<>();
        List<Object[]> currentRow = new ArrayList<>();
        currentRow.add(items.get(0));
        int currentY = (int) items.get(0)[2];

        for (int i = 1; i < items.size(); i++) {
            int y = (int) items.get(i)[2];
            if (Math.abs(y - currentY) <= ROW_Y_TOLERANCE) {
                currentRow.add(items.get(i));
            } else {
                currentRow.sort(Comparator.comparingInt(a -> (int) a[1]));
                rows.add(currentRow);
                currentRow = new ArrayList<>();
                currentRow.add(items.get(i));
                currentY = y;
            }
        }
        currentRow.sort(Comparator.comparingInt(a -> (int) a[1]));
        rows.add(currentRow);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            List<Object[]> row = rows.get(i);
            for (int j = 0; j < row.size(); j++) {
                if (j > 0) {
                    sb.append(" ");
                }
                sb.append(row.get(j)[0]);
            }
        }

        return sb.toString();
    }

    /**
     * 获取原始 OcrResult 对象
     *
     * @param image 要进行 OCR 识别的 BufferedImage 对象
     * @return OcrResult 原始结果对象；识别失败时返回 null
     * @throws IOException 当图片编码失败或 OCR 推理异常时抛出
     */
    public OcrResult recognizeWithDetails(BufferedImage image) throws IOException {
        File tempFile = null;
        try {
            tempFile = File.createTempFile("rapidocr_detail_", ".png");
            ImageIO.write(image, "png", tempFile);

            OcrResult result = engine.runOcr(tempFile.getAbsolutePath());

            if (result == null) {
                logger.warn("OCR 详细识别结果为 null");
            }
            return result;

        } catch (IOException e) {
            logger.error("图片编码或文件写入失败", e);
            throw e;
        } catch (Exception e) {
            logger.error("OCR 推理过程中发生异常", e);
            throw new IOException("OCR 推理失败: " + e.getMessage(), e);
        } finally {
            if (tempFile != null && tempFile.exists()) {
                if (!tempFile.delete()) {
                    logger.error("临时文件删除失败: {}", tempFile.getAbsolutePath());
                }
            }
        }
    }
}
