package ru.kolagmk.casud_cap.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Сервис для работы с READER (считывателем пропусков)
 * сервер 172.27.3.82:8181,
 * POST на /reader
 * возвращает номер пропуска в джсон
 */
@Service
public class ReaderService {

    // URL READER API
    @Value("${reader.url:http://172.31.137.91:8181/reader}")
    private String readerUrl;

    // индекс 7
    @Value("${reader.port-index:7}")
    private int portIndex;

    // таймаут ожидания считывания пропуска
    @Value("${reader.timeout:10000}")
    private int timeout;

    // timeout ридера + запас
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(15);

    // Опрос READER для получения номера пропуска
    public Optional<String> readCard(String clientIp) {
        return readCardReal(clientIp);
    }

    /**
     * Реальный опрос READER
     * Отправляет POST-запрос с конфигом порта и IP клиента на READER.
     * READER ждёт физическое считывание пропуска в течение timeout
     */
    private Optional<String> readCardReal(String clientIp) {
        try {
            System.out.println("Опрос READER: " + readerUrl + " (порт #" + portIndex + ", timeout=" + timeout + "мс, client_ip=" + clientIp + ")");

            // Создаём HTTP клиент с таймаутом
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(HTTP_TIMEOUT)
                    .build();

            // Формируем JSON с конфигом COM-порта и IP клиента
            String jsonBody = buildReaderConfig(clientIp);
            System.out.println("Запрос к ридеру: " + jsonBody);

            // Создаём POST-запрос
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(readerUrl))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .timeout(HTTP_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .build();

            // Отправляем запрос и получаем ответ
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String jsonResponse = response.body();

            System.out.println("Ответ от ридера(status=" + response.statusCode() + "): " + jsonResponse);

            // Проверяем HTTP статус
            if (response.statusCode() != 200) {
                System.err.println("Ошибка: HTTP " + response.statusCode());
                return Optional.empty();
            }

            // Проверяем json_name - должен быть "request_reader_scan"
            String jsonName = extractValue(jsonResponse, "json_name");
            if (!"request_reader_scan".equals(jsonName)) {
                System.err.println("Неожиданный json_name: " + jsonName);
                return Optional.empty();
            }

            // Проверяем status в ответе
            String status = extractValue(jsonResponse, "status");
            if (!"OK".equalsIgnoreCase(status)) {
                // Пропуск не считан (timeout истёк)
                System.out.println("Пропуск не считан (status=" + status + ")");
                return Optional.empty();
            }

            // Извлекаем номер пропуска из поля value
            String value = extractValue(jsonResponse, "value");

            // Проверяем что value не "null" и не пустой
            if (value == null || "null".equalsIgnoreCase(value) || value.trim().isEmpty()) {
                System.out.println("Пропуск не считан (value=" + value + ")");
                return Optional.empty();
            }

            System.out.println(" пропуск: " + value);
            return Optional.of(value.trim());

        } catch (java.net.http.HttpTimeoutException e) {
            // Таймаут 15 секунд
            System.err.println("таймаут опроса(15 сек)");
            return Optional.empty();
        } catch (Exception e) {
            System.err.println("Ошибка опроса : " + e.getMessage());
            e.printStackTrace();
            return Optional.empty();
        }
    }

    // json с конфигом для ридера (в одну строку, с динамическим IP)
    private String buildReaderConfig(String clientIp) {
        return String.format(
                "{\"json_name\":\"port\",\"type\":\"access card reader\",\"description\":\"Считыватель пропусков\"," +
                        "\"server_ip\":\"%s\"," +
                        "\"id\":{\"type\":\"sport\",\"ip\":\"%s\",\"index\":%d}," +
                        "\"timeout\":%d," +
                        "\"baud\":9600,\"bit\":8,\"stop\":1,\"parity\":\"N\",\"handshaking\":\"N\"," +
                        "\"write_string\":\"\",\"skripts\":[{}]}",
                clientIp, clientIp, portIndex, timeout);
    }

    /**
     * Извлечение значения из JSON по ключу
     * Используется простой парсинг без внешних библиотек
     */
    private String extractValue(String json, String key) {
        if (json == null) return null;
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}