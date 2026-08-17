package com.toolorc;

import com.toolorc.config.AppConfig;
import com.toolorc.model.DriveData;
import com.toolorc.service.ExcelExportService;
import com.toolorc.service.ImageProcessingService;
import com.toolorc.service.OcrTextParser;
import com.toolorc.service.RapidOcrService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 驱动属性提取工具主程序
 * <p>
 * 程序的入口点，通过本地化 OCR（RapidOCR PP-OCRv4 ONNX）完成以下流程：
 * <ol>
 *   <li>初始化 RapidOCR 本地推理引擎</li>
 *   <li>指定图片输入目录</li>
 *   <li>指定 Excel 输出路径</li>
 *   <li>批量处理图片并提取装备属性</li>
 *   <li>导出结果到 Excel 文件</li>
 *   <li>预览部分处理结果</li>
 * </ol>
 * <p>
 * 技术路线对齐 BetterGI：PaddleOCR ONNX + OpenCV，完全离线运行。
 * </p>
 * <p>
 * 版本：v3.1（两阶段副属性解析 + 智能命中数分割）
 * </p>
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private static final String INPUT_DIRECTORY = "C:\\Users\\Aero\\Desktop\\Zpic";

    private static final String OUTPUT_PATH = INPUT_DIRECTORY;

    /**
     * 程序主入口
     *
     * @param args 命令行参数（当前版本不使用）
     */
    public static void main(String[] args) {
        logger.info("========================================");
        logger.info("  驱动属性提取工具 v3.1 启动（两阶段解析 + 本地 OCR）");
        logger.info("========================================");
        logger.info("JVM内存配置: 最大堆内存={}MB",
                Runtime.getRuntime().maxMemory() / 1024 / 1024);

        try {
            validateConfiguration();

            String outputPath = buildOutputPath(OUTPUT_PATH);

            ensureDirectoryExists(outputPath);
            logger.info("图片输入目录: {}", new File(INPUT_DIRECTORY).getAbsolutePath());
            logger.info("Excel输出路径: {}", new File(outputPath).getAbsolutePath());

            RapidOcrService rapidOcrService = new RapidOcrService();
            OcrTextParser ocrTextParser = new OcrTextParser();
            ImageProcessingService imageService = new ImageProcessingService(rapidOcrService, ocrTextParser);
            ExcelExportService excelService = new ExcelExportService();

            System.out.println("\n========================================");
            System.out.println("开始处理图片...");
            System.out.println("========================================");

            List<DriveData> driveDataList = imageService.processBatchImages(INPUT_DIRECTORY);

            if (driveDataList.isEmpty()) {
                logger.warn("未处理任何有效图片");
                System.out.println("\n⚠️ 未处理任何有效图片！");
                return;
            }

            System.out.println("\n正在生成Excel文件...");
            excelService.exportToExcel(driveDataList, outputPath);

            System.out.println("\n✅ 处理完成！");
            System.out.println("共处理 " + driveDataList.size() + " 张图片");
            System.out.println("Excel文件已保存到: " + outputPath);

            printSampleData(driveDataList);

        } catch (Exception e) {
            logger.error("程序执行过程中发生错误", e);
            System.err.println("\n❌ 错误: " + e.getMessage());
        } finally {
            logger.info("========================================");
            logger.info("  程序退出");
            logger.info("========================================");
        }
    }

    private static void validateConfiguration() {
        if (INPUT_DIRECTORY == null || INPUT_DIRECTORY.trim().isEmpty()) {
            throw new IllegalArgumentException("图片输入目录未配置，请设置环境变量 OCR_INPUT_DIRECTORY");
        }

        File inputDir = new File(INPUT_DIRECTORY);
        if (!inputDir.exists()) {
            throw new IllegalArgumentException("图片输入目录不存在: " + INPUT_DIRECTORY);
        }

        if (!inputDir.isDirectory()) {
            throw new IllegalArgumentException("输入路径不是目录: " + INPUT_DIRECTORY);
        }

        logger.info("配置验证通过");
    }

    private static String buildOutputPath(String configuredPath) {
        if (configuredPath == null || configuredPath.trim().isEmpty()) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            return AppConfig.OUTPUT_DIR + File.separator +
                    AppConfig.EXCEL_FILE_PREFIX + timestamp + AppConfig.EXCEL_FILE_EXTENSION;
        }

        File outputFile = new File(configuredPath);

        if (outputFile.isDirectory()) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fullPath = configuredPath + File.separator +
                    AppConfig.EXCEL_FILE_PREFIX + timestamp + AppConfig.EXCEL_FILE_EXTENSION;
            logger.info("检测到目录路径，自动生成文件名: {}", fullPath);
            return fullPath;
        }

        if (!configuredPath.toLowerCase().endsWith(AppConfig.EXCEL_FILE_EXTENSION)) {
            configuredPath = configuredPath + AppConfig.EXCEL_FILE_EXTENSION;
        }

        return configuredPath;
    }

    private static void ensureDirectoryExists(String filePath) {
        File file = new File(filePath);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
            logger.info("创建输出目录: {}", parentDir.getAbsolutePath());
        }
    }

    private static void printSampleData(List<DriveData> driveDataList) {
        System.out.println("\n========== 示例数据预览 ==========");
        int count = Math.min(3, driveDataList.size());
        for (int i = 0; i < count; i++) {
            DriveData data = driveDataList.get(i);
            System.out.println("\n[" + (i + 1) + "] " + data.getDriveName());
            System.out.println("    等级: " + data.getLevel());
            System.out.println("    主属性: " + data.getMainAttribute() + " = " + data.getMainValue());
            System.out.println("    副属性:");
            data.getSubAttributes().forEach(attr ->
                    System.out.println("        - " + attr.getName() + ": " + attr.getValue() +
                            (attr.isPercentage() ? "%" : "") +
                            (attr.isAutoFixed() ? " [已修复]" : "") +
                            (!attr.isVerifyOk() ? " [校验失败]" : ""))
            );
        }
    }
}
