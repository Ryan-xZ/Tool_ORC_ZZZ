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
 * 使用Apache POI库创建和格式化Excel工作表。
 * </p>
 */
public class ExcelExportService {
    private static final Logger logger = LoggerFactory.getLogger(ExcelExportService.class);

    /** 百分数匹配正则表达式 */
    private static final Pattern PERCENTAGE_PATTERN = Pattern.compile(AppConfig.PERCENTAGE_PATTERN);

    /** 纯数字匹配正则表达式 */
    private static final Pattern NUMBER_PATTERN = Pattern.compile(AppConfig.NUMBER_PATTERN);

    /**
     * 将装备数据列表导出为Excel文件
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
        CellStyle warningStyle = createWarningStyle(workbook);

        Row headerRow = sheet.createRow(0);
        String[] headers = {
                "来源图片", "驱动名称", "分区", "等级", "主属性", "主属性值",
                "副属性1", "副属性1命中数", "副属性值1",
                "副属性2", "副属性2命中数", "副属性值2",
                "副属性3", "副属性3命中数", "副属性值3",
                "副属性4", "副属性4命中数", "副属性值4",
                "可靠性"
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

            // 可靠性列
            String reliability = driveData.getReliability() != null ? driveData.getReliability() : "high";
            CellStyle relStyle = "low".equals(reliability) ? warningStyle : dataStyle;
            createCell(row, colNum++, reliability, relStyle);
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

    private CellStyle createWarningStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        Font font = workbook.createFont();
        font.setColor(IndexedColors.RED.getIndex());
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void createCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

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
     *   <li>百分数（如"10%"、"+10%"）→ 转换为小数并以百分比格式显示</li>
     *   <li>纯数字（如"500"、"12.5"、"+500"）→ 以数字类型存储</li>
     *   <li>其他文本 → 保持文本格式</li>
     * </ul>
     */
    private void setSmartCellValue(Row row, int column, String value,
                                    CellStyle numberStyle, CellStyle percentageStyle, CellStyle textStyle) {
        Cell cell = row.createCell(column);

        if (value == null || value.trim().isEmpty()) {
            cell.setCellValue("");
            cell.setCellStyle(textStyle);
            return;
        }

        // 清理值：去掉 + 前缀，方便数值解析
        String trimmedValue = value.trim();
        if (trimmedValue.startsWith("+")) {
            trimmedValue = trimmedValue.substring(1);
        }

        if (PERCENTAGE_PATTERN.matcher(trimmedValue).matches()) {
            try {
                String numPart = trimmedValue.replace("%", "");
                double percentageValue = Double.parseDouble(numPart) / 100.0;
                cell.setCellValue(percentageValue);
                cell.setCellStyle(percentageStyle);
                return;
            } catch (NumberFormatException e) {
                // fall through to text
            }
        }

        if (NUMBER_PATTERN.matcher(trimmedValue).matches()) {
            try {
                if (trimmedValue.contains(".")) {
                    cell.setCellValue(Double.parseDouble(trimmedValue));
                } else {
                    cell.setCellValue(Integer.parseInt(trimmedValue));
                }
                cell.setCellStyle(numberStyle);
                return;
            } catch (NumberFormatException e) {
                // fall through to text
            }
        }

        cell.setCellValue(value.trim());
        cell.setCellStyle(textStyle);
    }
}
