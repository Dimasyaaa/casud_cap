package ru.kolagmk.casud_cap.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import ru.kolagmk.casud_cap.service.ReaderService;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * REST контроллер для работы с READER (считывателем пропусков)
 * Предоставляет API для фронтенда для опроса считывателя
 */

@RestController
@RequestMapping("/api/reader")
public class ReaderController {

    @Autowired
    private ReaderService readerService;

    /**
     * Опрос READER для получения номера последнего считанного пропуска
     * @return JSON с nomkard или статусом "no_card"
     */
    @GetMapping("/read")
    public ResponseEntity<Map<String, String>> readCard(HttpServletRequest request) {
        Map<String, String> response = new HashMap<>();

        // ipадрес клиента
        String clientIp = getClientIpAddress(request);
        System.out.println("IP клиента для READER: " + clientIp);

        // опрос ридера с апи клиента
        Optional<String> nomkardOpt = readerService.readCard(clientIp);

        if (nomkardOpt.isPresent()) {
            response.put("status", "ok");
            response.put("nomkard", nomkardOpt.get());
        } else {
            response.put("status", "no_card");
        }

        return ResponseEntity.ok(response);
    }

    // Получение ipадреса клиента из запроса
    private String getClientIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // Если несколько IP через запятую (прокси), берём первый
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}