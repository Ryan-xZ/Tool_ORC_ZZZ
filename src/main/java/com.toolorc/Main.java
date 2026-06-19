package com.toolorc;

import com.toolorc.config.AppConfig;
import com.toolorc.model.DriveData;
import com.toolorc.service.ExcelExportService;
import com.toolorc.service.ImageProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 驱动属性提取工具主程序
 * <p>
 * 程序的入口点，通过代码配置完成以下流程：
 * <ol>
 *   <li>配置百度AI OCR API密钥</li>
 *   <li>指定图片输入目录</li>
 *   <li>指定Excel输出路径</li>
 *   <li>批量处理图片并提取装备属性</li>
 *   <li>导出结果到Excel文件</li>
 *   <li>预览部分处理结果</li>
 * </ol>
 * <p>
 * 版本：v2.0
 * </p>
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private static final String API_KEY = System.getenv("BAIDU_OCR_API_KEY");

    private static final String SECRET_KEY = System.getenv("BAIDU_OCR_SECRET_KEY");

    private static final String INPUT_DIRECTORY = System.getenv("OCR_INPUT_DIRECTORY");

    private static final String OUTPUT_PATH = System.getenv("OCR_OUTPUT_PATH");

    /**
     * 程序主入口
     * <p>
     * 执行完整的装备属性提取工作流，包括服务初始化、
     * 批量处理、Excel导出和结果展示。
     * </p>
     *
     * @param args 命令行参数（当前版本不使用）
     */
    public static void main(String[] args) {
        logger.info("========================================");
        logger.info("  驱动属性提取工具 v2.0 启动");
        logger.info("========================================");
        logger.info("JVM内存配置: 最大堆内存={}MB",
                Runtime.getRuntime().maxMemory() / 1024 / 1024);

        try {
            validateConfiguration();

            String outputPath = buildOutputPath(OUTPUT_PATH);

            ensureDirectoryExists(outputPath);
            logger.info("图片输入目录: {}", new File(INPUT_DIRECTORY).getAbsolutePath());
            logger.info("Excel输出路径: {}", new File(outputPath).getAbsolutePath());

            ImageProcessingService imageService = new ImageProcessingService(API_KEY, SECRET_KEY);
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

    /**
     * 验证配置参数
     * <p>
     * 检查API密钥、输入目录等配置是否有效
     * </p>
     *
     * @throws IllegalArgumentException 当配置无效时抛出异常
     */
    private static void validateConfiguration() {
        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            throw new IllegalArgumentException("API Key 未配置，请设置环境变量 BAIDU_OCR_API_KEY");
        }

        if (SECRET_KEY == null || SECRET_KEY.trim().isEmpty()) {
            throw new IllegalArgumentException("Secret Key 未配置，请设置环境变量 BAIDU_OCR_SECRET_KEY");
        }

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

    /**
     * 构建输出文件路径
     * <p>
     * 根据用户配置的输出路径，自动生成带时间戳的Excel文件名
     * </p>
     *
     * @param configuredPath 用户配置的输出路径（可以是文件或目录）
     * @return 完整的Excel文件输出路径
     */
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

    /**
     * 确保文件所在的目录存在
     * <p>
     * 检查输出文件的父目录，如果不存在则递归创建所有必需的目录。
     * 避免因目录不存在导致的文件写入失败。
     * </p>
     *
     * @param filePath 完整的文件路径
     */
    private static void ensureDirectoryExists(String filePath) {
        File file = new File(filePath);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
            logger.info("创建输出目录: {}", parentDir.getAbsolutePath());
        }
    }

    /**
     * 打印装备数据样本预览
     * <p>
     * 在控制台显示前3件装备的详细信息，包括：
     * <ul>
     *   <li>装备名称</li>
     *   <li>等级</li>
     *   <li>主属性及值</li>
     *   <li>所有副属性及值（标注百分比类型）</li>
     * </ul>
     * </p>
     *
     * @param driveDataList 装备数据列表
     */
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
                            (attr.isPercentage() ? "%" : ""))
            );
        }
    }
}
