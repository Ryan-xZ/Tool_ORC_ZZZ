package com.toolorc.service;

import com.toolorc.config.AppConfig;
import com.toolorc.model.AttributeEntry;
import com.toolorc.model.DriveData;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Excel导出服务类
 * <p>
 * 负责将装备数据列表导出为Excel文件格式（.xlsx）。
 * 使用Apache POI库创建和格式化Excel工作表，包含：
 * <ul>
 *   <li>表头样式设计（灰色背景、加粗、边框）</li>
 *   <li>数据单元格样式（边框、对齐方式）</li>
 *   <li>数字和百分比格式自动识别</li>
 *   <li>自动调整列宽</li>
 *   <li>支持最多4个副属性的导出</li>
 * </ul>
 * </p>
 */
public class ExcelExportService {
    /** 日志记录器，用于记录导出状态和信息 */
    private static final Logger logger = LoggerFactory.getLogger(ExcelExportService.class);

    /** 百分数匹配正则表达式，用于识别"10%"、"12.5%"等格式 */
    private static final Pattern PERCENTAGE_PATTERN = Pattern.compile(AppConfig.PERCENTAGE_PATTERN);

    /** 纯数字匹配正则表达式，用于识别"500"、"12.5"等格式 */
    private static final Pattern NUMBER_PATTERN = Pattern.compile(AppConfig.NUMBER_PATTERN);

    /**
     * 将装备数据列表导出为Excel文件
     * <p>
     * 创建一个包含"驱动属性"工作表的Excel文件，表头包含18列：
     * 来源图片、驱动名称、分区、等级、主属性、主属性值，以及4对副属性、命中数和属性值。
     * 智能识别数字和百分比类型，以正确的格式存储到Excel中。
     * </p>
     *
     * @param driveDataList 要导出的装备数据列表
     * @param outputPath    输出文件的完整路径（包括文件名）
     * @throws IOException 当文件写入失败时抛出异常
     */
    public void exportToExcel(List<DriveData> driveDataList, String outputPath) throws IOException {
        logger.info("开始导出Excel文件，共 {} 条数据", driveDataList.size());

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("驱动属性");

        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle dataStyle = createDataStyle(workbook);
        CellStyle numberStyle = createNumberStyle(workbook);
        CellStyle percentageStyle = createPercentageStyle(workbook);

        Row headerRow = sheet.createRow(0);
        String[] headers = {
                "来源图片", "驱动名称", "分区", "等级", "主属性", "主属性值",
                "副属性1", "副属性1命中数", "副属性值1",
                "副属性2", "副属性2命中数", "副属性值2",
                "副属性3", "副属性3命中数", "副属性值3",
                "副属性4", "副属性4命中数", "副属性值4"
        };

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        for (DriveData driveData : driveDataList) {
            Row row = sheet.createRow(rowNum++);

            int colNum = 0;
            createCell(row, colNum++, driveData.getSourceImage(), dataStyle);
            createCell(row, colNum++, driveData.getDriveName(), dataStyle);
            setCellValue(row, colNum++, driveData.getZone(), numberStyle);
            setCellValue(row, colNum++, driveData.getLevel(), numberStyle);
            createCell(row, colNum++, driveData.getMainAttribute(), dataStyle);
            setSmartCellValue(row, colNum++, driveData.getMainValue(), numberStyle, percentageStyle, dataStyle);

            List<AttributeEntry> subAttrs = driveData.getSubAttributes();
            for (int i = 0; i < AppConfig.MAX_SUB_ATTRIBUTES; i++) {
                if (i < subAttrs.size()) {
                    AttributeEntry attr = subAttrs.get(i);
                    createCell(row, colNum++, attr.getName(), dataStyle);
                    setCellValue(row, colNum++, attr.getHit(), numberStyle);
                    setSmartCellValue(row, colNum++, attr.getValue(), numberStyle, percentageStyle, dataStyle);
                } else {
                    createCell(row, colNum++, "", dataStyle);
                    createCell(row, colNum++, "", dataStyle);
                    createCell(row, colNum++, "", dataStyle);
                }
            }
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        try (FileOutputStream outputStream = new FileOutputStream(outputPath)) {
            workbook.write(outputStream);
            logger.info("Excel文件导出成功: {}", outputPath);
        } finally {
            workbook.close();
        }
    }

    /**
     * 创建表头单元格样式
     * <p>
     * 样式特征：
     * <ul>
     *   <li>字体：加粗，12号</li>
     *   <li>背景：灰色填充（25%灰度）</li>
     *   <li>边框：四边细线边框</li>
     *   <li>对齐：水平居中</li>
     * </ul>
     * </p>
     *
     * @param workbook Excel工作簿对象
     * @return 配置好的表头单元格样式对象
     */
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    /**
     * 创建数据单元格样式（文本类型）
     * <p>
     * 样式特征：
     * <ul>
     *   <li>边框：四边细线边框</li>
     *   <li>对齐：水平左对齐，垂直居中</li>
     * </ul>
     * </p>
     *
     * @param workbook Excel工作簿对象
     * @return 配置好的文本数据单元格样式对象
     */
    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    /**
     * 创建数字单元格样式
     * <p>
     * 样式特征：
     * <ul>
     *   <li>边框：四边细线边框</li>
     *   <li>对齐：水平右对齐，垂直居中</li>
     *   <li>格式：千位分隔符整数格式（如 1,234）</li>
     * </ul>
     * </p>
     *
     * @param workbook Excel工作簿对象
     * @return 配置好的数字单元格样式对象
     */
    private CellStyle createNumberStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0"));
        return style;
    }

    /**
     * 创建百分比单元格样式
     * <p>
     * 样式特征：
     * <ul>
     *   <li>边框：四边细线边框</li>
     *   <li>对齐：水平右对齐，垂直居中</li>
     *   <li>格式：百分比格式，保留两位小数（如 10.00%）</li>
     * </ul>
     * </p>
     *
     * @param workbook Excel工作簿对象
     * @return 配置好的百分比单元格样式对象
     */
    private CellStyle createPercentageStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("0.00%"));
        return style;
    }

    /**
     * 创建并填充文本单元格
     * <p>
     * 辅助方法，用于快速创建文本单元格、设置值和样式
     * </p>
     *
     * @param row    要创建单元格的行对象
     * @param column 列索引（从0开始）
     * @param value  单元格要设置的文本值
     * @param style  要应用的单元格样式
     */
    private void createCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /**
     * 创建并填充整数单元格
     * <p>
     * 辅助方法，用于快速创建整数单元格、设置值和样式
     * </p>
     *
     * @param row    要创建单元格的行对象
     * @param column 列索引（从0开始）
     * @param value  单元格要设置的整数值
     * @param style  要应用的单元格样式
     */
    private void setCellValue(Row row, int column, int value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /**
     * 智能设置单元格值
     * <p>
     * 根据值的格式自动判断类型并应用相应的样式：
     * <ul>
     *   <li>百分数（如"10%"）→ 转换为小数并以百分比格式显示</li>
     *   <li>纯数字（如"500"、"12.5"）→ 以数字类型存储</li>
     *   <li>其他文本 → 保持文本格式</li>
     * </ul>
     * </p>
     *
     * @param row             要创建单元格的行对象
     * @param column          列索引（从0开始）
     * @param value           单元格要设置的值（字符串形式）
     * @param numberStyle     数字样式
     * @param percentageStyle 百分比样式
     * @param textStyle       文本样式
     */
    private void setSmartCellValue(Row row, int column, String value, CellStyle numberStyle, CellStyle percentageStyle, CellStyle textStyle) {
        Cell cell = row.createCell(column);

        if (value == null || value.trim().isEmpty()) {
            cell.setCellValue("");
            cell.setCellStyle(textStyle);
            return;
        }

        String trimmedValue = value.trim();

        if (PERCENTAGE_PATTERN.matcher(trimmedValue).matches()) {
            try {
                String numPart = trimmedValue.replace("%", "");
                double percentageValue = Double.parseDouble(numPart) / 100.0;
                cell.setCellValue(percentageValue);
                cell.setCellStyle(percentageStyle);
            } catch (NumberFormatException e) {
                cell.setCellValue(trimmedValue);
                cell.setCellStyle(textStyle);
            }
        } else if (NUMBER_PATTERN.matcher(trimmedValue).matches()) {
            try {
                if (trimmedValue.contains(".")) {
                    cell.setCellValue(Double.parseDouble(trimmedValue));
                } else {
                    cell.setCellValue(Integer.parseInt(trimmedValue));
                }
                cell.setCellStyle(numberStyle);
            } catch (NumberFormatException e) {
                cell.setCellValue(trimmedValue);
                cell.setCellStyle(textStyle);
            }
        } else {
            cell.setCellValue(trimmedValue);
            cell.setCellStyle(textStyle);
        }
    }
}
