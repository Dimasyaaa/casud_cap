package ru.kolagmk.casud_cap.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.service.ExcelExportService;
import ru.kolagmk.casud_cap.service.ReportService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/reports")
public class AdminReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private ExcelExportService excelExportService;

    // Экспорт отчёта по документам
    @GetMapping("/export/documents")
    public ResponseEntity<byte[]> exportDocumentReport(
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "documentIds", required = false) List<Integer> documentIds) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            documentIds = safeList(documentIds);

            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    documentIds, Collections.emptyList(), Collections.emptyList(), null);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("documentReport");

            byte[] excel = excelExportService.exportDocumentReport(data);
            return buildExcelResponse(excel, generateFilename("Отчет_ПоДокументам"));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Экспорт отчёта по пользователям
    @GetMapping("/export/users")
    public ResponseEntity<byte[]> exportUserReport(
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "userIds", required = false) List<Integer> userIds,
            @RequestParam(value = "departments", required = false) List<String> departments) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            userIds = safeList(userIds);
            departments = safeStringList(departments);

            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    Collections.emptyList(), userIds, departments, null);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("userReport");

            byte[] excel = excelExportService.exportUserReport(data);
            return buildExcelResponse(excel, generateFilename("Отчет_ПоПользователям"));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Экспорт отчёта по отделам (СП)
    @GetMapping("/export/departments")
    public ResponseEntity<byte[]> exportDepartmentReport(
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "departments", required = false) List<String> departments) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            departments = safeStringList(departments);

            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    Collections.emptyList(), Collections.emptyList(), departments, null);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("departmentReport");

            byte[] excel = excelExportService.exportDepartmentReport(data);
            return buildExcelResponse(excel, generateFilename("Отчет_ПоОтделам"));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Экспорт отчёта по ВСП
    @GetMapping("/export/subDepartments")
    public ResponseEntity<byte[]> exportSubDepartmentReport(
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "departments", required = false) List<String> departments) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            departments = safeStringList(departments);

            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    Collections.emptyList(), Collections.emptyList(), departments, null);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("subDepartmentReport");

            byte[] excel = excelExportService.exportSubDepartmentReport(data);
            return buildExcelResponse(excel, generateFilename("Отчет_ПоВСП"));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Экспорт отчёта по поручениям
    @GetMapping("/export/tasks")
    public ResponseEntity<byte[]> exportTaskReport(
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "taskStatus", required = false) String taskStatus,
            @RequestParam(value = "departments", required = false) List<String> departments) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            departments = safeStringList(departments);

            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    Collections.emptyList(), Collections.emptyList(), departments, taskStatus);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("taskReport");

            byte[] excel = excelExportService.exportTaskReport(data);
            return buildExcelResponse(excel, generateFilename("Отчет_ПоПоручениям"));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== ЭКСПОРТ ДЕТАЛЬНЫХ ОТЧЕТОВ ====================

    @GetMapping("/export/document/{id}")
    public ResponseEntity<byte[]> exportDocumentDetailReport(@PathVariable Integer id) {
        try {
            Map<String, Object> reportData = reportService.getDocumentReportDetails(id);
            if (reportData == null) {
                return ResponseEntity.notFound().build();
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("assignments");
            String documentTitle = (String) reportData.get("documentTitle");

            byte[] excel = excelExportService.exportDocumentDetailReport(documentTitle, data);
            return buildExcelResponse(excel, generateFilename("Детальный_отчет_по_документу_" + id));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export/user/{userId}")
    public ResponseEntity<byte[]> exportUserDetailReport(@PathVariable Integer userId) {
        try {
            Map<String, Object> reportData = reportService.getUserReportDetails(userId);
            if (reportData == null) {
                return ResponseEntity.notFound().build();
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("assignments");
            String userName = (String) reportData.get("userName");

            byte[] excel = excelExportService.exportUserDetailReport(userName, data);
            return buildExcelResponse(excel, generateFilename("Детальный_отчет_по_пользователю_" + userId));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export/department")
    public ResponseEntity<byte[]> exportDepartmentDetailReport(@RequestParam String deptName) {
        try {
            Map<String, Object> reportData = reportService.getDepartmentReportDetails(deptName);
            if (reportData == null) {
                return ResponseEntity.notFound().build();
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("userStats");

            byte[] excel = excelExportService.exportDepartmentDetailReport(deptName, data);
            return buildExcelResponse(excel, generateFilename("Детальный_отчет_по_отделу_" + deptName));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export/subDepartment")
    public ResponseEntity<byte[]> exportSubDepartmentDetailReport(@RequestParam String subDeptName) {
        try {
            Map<String, Object> reportData = reportService.getSubDepartmentReportDetails(subDeptName);
            if (reportData == null) {
                return ResponseEntity.notFound().build();
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) reportData.get("userStats");

            byte[] excel = excelExportService.exportSubDepartmentDetailReport(subDeptName, data);
            return buildExcelResponse(excel, generateFilename("Детальный_отчет_по_ВСП_" + subDeptName));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ====================

    private List<Integer> safeList(List<Integer> list) {
        return list != null ? list : Collections.emptyList();
    }

    private List<String> safeStringList(List<String> list) {
        return list != null ? list : Collections.emptyList();
    }

    private ResponseEntity<byte[]> buildExcelResponse(byte[] excelData, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));

        // Кодируем имя файла для корректной обработки кириллицы
        String encodedFilename;
        try {
            encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.name())
                    .replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            encodedFilename = filename.replace(" ", "_");
        }

        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename);

        return ResponseEntity.ok().headers(headers).body(excelData);
    }

    private String generateFilename(String baseName) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        return baseName + "_" + timestamp + ".xlsx";
    }
}