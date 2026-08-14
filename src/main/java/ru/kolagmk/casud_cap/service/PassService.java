package ru.kolagmk.casud_cap.service;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Сервис для работы с пропусками
 * интеграция к сервису READER
 */
@Service
public class PassService {

    @Autowired
    private UserRepository userRepository;

    // url api
    private static final String ORDS_URL = "https://akskgmkords01.npr.nornick.ru/ords/devtest/documents/user";

    //Аутентификация по номеру пропуска. nomkard / ORDS API / kdtn / поиск в БД / Use
    public Optional<User> authenticateByPass(String nomkard) {
        System.out.println("Проверка пропуска: " + nomkard);

        if (nomkard == null || nomkard.trim().isEmpty()) {
            System.out.println("Ошибка: пустой номер пропуска");
            return Optional.empty();
        }

        try {
            // запрос к новому API с параметром num
            String url = ORDS_URL + "?num=" + nomkard.trim();
            System.out.println("Запрос к ORDS: " + url);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String jsonResponse = response.body();

            System.out.println("Ответ от ORDS: " + jsonResponse);

            // проверка что есть результаты (count > 0)
            String count = extractValue(jsonResponse, "count");
            if (count == null || "0".equals(count)) {
                System.out.println("Ошибка: пользователь с пропуском " + nomkard + " не найден в ORDS");
                return Optional.empty();
            }

            // извлечение kdtn из массива items[0]
            String kdtn = extractKdtnFromItems(jsonResponse);
            System.out.println("Извлеченный kdtn: " + kdtn);

            if (kdtn == null || kdtn.isEmpty()) {
                System.out.println("Ошибка: kdtn пустой");
                return Optional.empty();
            }

            // предупреждение если найдено несколько пользователей
            if (!"1".equals(count)) {
                System.out.println("Внимание: найдено " + count + " пользователей с пропуском " + nomkard + ", используется первый");
            }

            // поиск в бд по kdtn
            Optional<User> userOpt = userRepository.findByKdtn(kdtn);

            if (userOpt.isPresent()) {
                System.out.println("Пользователь найден: " + userOpt.get().getFullName());
                return userOpt;
            } else {
                System.out.println("Пользователь с kdtn=" + kdtn + " не найден в БД");
                return Optional.empty();
            }

        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
            return Optional.empty();
        }
    }

    // Извлечение kdtn из массива items в JSON ответе
    private String extractKdtnFromItems(String json) {
        if (json == null) return null;

        // ищем блок items
        Pattern itemsPattern = Pattern.compile("\"items\"\\s*:\\s*\\[([^\\]]*)\\]");
        Matcher itemsMatcher = itemsPattern.matcher(json);

        if (!itemsMatcher.find()) {
            System.out.println("Ошибка: блок items не найден в ответе");
            return null;
        }

        String itemsContent = itemsMatcher.group(1);

        // проверяем что items не пустой
        if (itemsContent.trim().isEmpty()) {
            System.out.println("Ошибка: массив items пустой");
            return null;
        }

        // извлекаем kdtn из первого элемента массива
        Pattern kdtnPattern = Pattern.compile("\"kdtn\"\\s*:\\s*\"([^\"]+)\"");
        Matcher kdtnMatcher = kdtnPattern.matcher(itemsContent);

        if (kdtnMatcher.find()) {
            return kdtnMatcher.group(1);
        }

        System.out.println("Ошибка: kdtn не найден в items");
        return null;
    }

    /**
     * Извлечение значения из JSON по ключу
     */
    private String extractValue(String json, String key) {
        if (json == null) return null;
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*\"?([^\",}\\s]+)\"?");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}