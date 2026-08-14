package ru.kolagmk.casud_cap.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ExcelExportService {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // Экспорт отчёта по документам
    public byte[] exportDocumentReport(List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Документы");
            createHeader(sheet, 0, "Отчёт по документам");

            String[] columns = {"Документ", "Всего назначений", "Ознакомлен", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "documentTitle"));
                excelRow.createCell(1).setCellValue(getLong(row, "total"));
                excelRow.createCell(2).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(3).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(4).setCellValue(getLong(row, "pending"));
                excelRow.createCell(5).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт отчёта по пользователям
    public byte[] exportUserReport(List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Пользователи");
            createHeader(sheet, 0, "Отчёт по пользователям");

            String[] columns = {"ФИО", "Email", "СП", "ВСП", "Всего назначений", "Ознакомлен", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "userName"));
                excelRow.createCell(1).setCellValue(getString(row, "userEmail"));
                excelRow.createCell(2).setCellValue(getString(row, "department"));
                excelRow.createCell(3).setCellValue(getString(row, "subDepartment"));
                excelRow.createCell(4).setCellValue(getLong(row, "total"));
                excelRow.createCell(5).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(6).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(7).setCellValue(getLong(row, "pending"));
                excelRow.createCell(8).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт отчёта по отделам (СП)
    public byte[] exportDepartmentReport(List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Структурные подразделения (СП)");
            createHeader(sheet, 0, "Отчёт по структурным подразделениям (СП)");

            String[] columns = {"Структурное подразделение (СП)", "Пользователей", "Всего назначений", "Ознакомлен", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "department"));
                excelRow.createCell(1).setCellValue(getLong(row, "userCount"));
                excelRow.createCell(2).setCellValue(getLong(row, "total"));
                excelRow.createCell(3).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(4).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(5).setCellValue(getLong(row, "pending"));
                excelRow.createCell(6).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт отчёта по ВСП
    public byte[] exportSubDepartmentReport(List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Внутренние СП (ВСП)");
            createHeader(sheet, 0, "Отчёт по внутренним структурным подразделениям (ВСП)");

            String[] columns = {"Внутреннее СП (ВСП)", "СП", "Пользователей", "Всего назначений",
                    "Ознакомлен", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "subDepartment"));
                excelRow.createCell(1).setCellValue(getString(row, "department"));
                excelRow.createCell(2).setCellValue(getLong(row, "userCount"));
                excelRow.createCell(3).setCellValue(getLong(row, "total"));
                excelRow.createCell(4).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(5).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(6).setCellValue(getLong(row, "pending"));
                excelRow.createCell(7).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт отчёта по поручениям
    public byte[] exportTaskReport(List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Поручения");
            createHeader(sheet, 0, "Отчёт по поручениям");

            String[] columns = {"Поручение", "Создатель", "Исполнитель", "Отдел", "Статус", "Создано", "Срок", "Выполнено"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "title"));
                excelRow.createCell(1).setCellValue(getString(row, "creatorName"));
                excelRow.createCell(2).setCellValue(getString(row, "assigneeName"));
                excelRow.createCell(3).setCellValue(getString(row, "department"));
                excelRow.createCell(4).setCellValue(getStatusName(row.get("status")));
                excelRow.createCell(5).setCellValue(getDateTimeString(row.get("createdAt")));
                excelRow.createCell(6).setCellValue(getDateTimeString(row.get("dueDate")));
                excelRow.createCell(7).setCellValue(getDateTimeString(row.get("completedAt")));
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт детального отчета по документу
    public byte[] exportDocumentDetailReport(String documentTitle, List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Детали документа");
            createHeader(sheet, 0, "Отчёт по документу: " + documentTitle);

            String[] columns = {"Пользователь", "Email", "СП", "ВСП", "Дата назначения", "Срок", "Статус", "Дата ознакомления", "Комментарий"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "userName"));
                excelRow.createCell(1).setCellValue(getString(row, "userEmail"));
                excelRow.createCell(2).setCellValue(getString(row, "department"));
                excelRow.createCell(3).setCellValue(getString(row, "subDepartment"));
                excelRow.createCell(4).setCellValue(getDateTimeString(row.get("assignedAt")));
                excelRow.createCell(5).setCellValue(getDateTimeString(row.get("dueDate")));
                excelRow.createCell(6).setCellValue(getString(row, "status"));
                excelRow.createCell(7).setCellValue(getDateTimeString(row.get("acknowledgedAt")));
                excelRow.createCell(8).setCellValue(getString(row, "notes"));
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт детального отчета по пользователю
    public byte[] exportUserDetailReport(String userName, List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Детали пользователя");
            createHeader(sheet, 0, "Отчёт по пользователю: " + userName);

            String[] columns = {"Документ", "Дата назначения", "Срок", "Статус", "Дата ознакомления", "Комментарий"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "documentTitle"));
                excelRow.createCell(1).setCellValue(getDateTimeString(row.get("assignedAt")));
                excelRow.createCell(2).setCellValue(getDateTimeString(row.get("dueDate")));
                excelRow.createCell(3).setCellValue(getString(row, "status"));
                excelRow.createCell(4).setCellValue(getDateTimeString(row.get("acknowledgedAt")));
                excelRow.createCell(5).setCellValue(getString(row, "notes"));
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт детального отчета по отделу
    public byte[] exportDepartmentDetailReport(String deptName, List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Детали отдела");
            createHeader(sheet, 0, "Отчёт по отделу: " + deptName);

            String[] columns = {"Сотрудник", "Email", "ВСП", "Всего", "Ознакомлено", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "userName"));
                excelRow.createCell(1).setCellValue(getString(row, "userEmail"));
                excelRow.createCell(2).setCellValue(getString(row, "subDepartment"));
                excelRow.createCell(3).setCellValue(getLong(row, "total"));
                excelRow.createCell(4).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(5).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(6).setCellValue(getLong(row, "pending"));
                excelRow.createCell(7).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Экспорт детального отчета по ВСП
    public byte[] exportSubDepartmentDetailReport(String subDeptName, List<Map<String, Object>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Детали ВСП");
            createHeader(sheet, 0, "Отчёт по ВСП: " + subDeptName);

            String[] columns = {"Сотрудник", "Email", "СП", "Всего", "Ознакомлено", "Просрочено", "Ожидает", "% выполнения"};
            createColumnHeaders(sheet, 2, columns);

            int rowNum = 3;
            for (Map<String, Object> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                excelRow.createCell(0).setCellValue(getString(row, "userName"));
                excelRow.createCell(1).setCellValue(getString(row, "userEmail"));
                excelRow.createCell(2).setCellValue(getString(row, "department"));
                excelRow.createCell(3).setCellValue(getLong(row, "total"));
                excelRow.createCell(4).setCellValue(getLong(row, "acknowledged"));
                excelRow.createCell(5).setCellValue(getLong(row, "overdue"));
                excelRow.createCell(6).setCellValue(getLong(row, "pending"));
                excelRow.createCell(7).setCellValue(getLong(row, "percent") + "%");
            }
            autoSizeColumns(sheet, columns.length);
            return toByteArray(workbook);
        }
    }

    // Вспомогательные методы
    private void createHeader(Sheet sheet, int rowNum, String title) {
        Row headerRow = sheet.createRow(rowNum);
        Cell cell = headerRow.createCell(0);
        cell.setCellValue(title);
        CellStyle style = sheet.getWorkbook().createCellStyle();
        Font font = sheet.getWorkbook().createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);
        cell.setCellStyle(style);
    }

    private void createColumnHeaders(Sheet sheet, int rowNum, String[] columns) {
        Row columnRow = sheet.createRow(rowNum);
        CellStyle style = sheet.getWorkbook().createCellStyle();
        Font font = sheet.getWorkbook().createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        for (int i = 0; i < columns.length; i++) {
            Cell cell = columnRow.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(style);
        }
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private String getString(Map<String, Object> row, String key) {
        Object val = row.get(key);
        return val != null ? val.toString() : "";
    }

    private long getLong(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        return 0;
    }

    private String getStatusName(Object statusObj) {
        if (statusObj == null) return "Не указан";
        String status = statusObj.toString();
        switch (status) {
            case "NEW": return "Новое";
            case "IN_PROGRESS": return "В работе";
            case "COMPLETED": return "Выполнено";
            case "CANCELED": return "Отменено";
            case "REASSIGNED": return "Переадресовано";
            default: return status;
        }
    }

    private String getDateTimeString(Object dateObj) {
        if (dateObj instanceof LocalDateTime) {
            return ((LocalDateTime) dateObj).format(DATETIME_FORMATTER);
        }
        return "";
    }

    private byte[] toByteArray(Workbook workbook) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        return out.toByteArray();
    }
}