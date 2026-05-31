package com.example.todoapp.presentation;

import com.example.todoapp.dto.*;
import com.example.todoapp.service.TaskService;
import com.example.todoapp.util.JsonUtils;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.nonNull;

public class Application {

    private static final Logger log = LoggerFactory.getLogger(Application.class);
    private static final Pattern ID_PATH = Pattern.compile("^/tasks/([0-9]+)$");
    private static final TaskService service = new TaskService();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/tasks", Application::handleTasksSecure);
        server.setExecutor(null);
        server.start();
        log.info("HTTP server started on http://localhost:8080");
    }

    private static void handleTasksSecure(HttpExchange exchange) throws IOException {
        try {
            handleTasks(exchange);
        } catch (Exception e) {
            log.error("Erreur critique inattendue : ", e);
            // Étape 4 : Retourner un code 500 en cas d'erreur inattendue
            sendResponse(exchange, 500, null);
        }
    }

    private static void handleTasks(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getQuery();

        // POST /tasks
        if ("POST".equals(method) && "/tasks".equals(path)) {
            String body = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
            TaskCreateDto input = JsonUtils.deserialize(body, TaskCreateDto.class);

            // Validation de la couche Présentation (Étape 3)
            Optional<ErrorDto> validationError = validateCreate(input);
            if (validationError.isPresent()) {
                sendResponse(exchange, 400, JsonUtils.serialize(validationError.get()));
                return;
            }

            TaskResponseDto createdTask = service.createTask(input);
            exchange.getResponseHeaders().add("Location", "/tasks/" + createdTask.id());
            sendResponse(exchange, 201, JsonUtils.serialize(createdTask));
            return;
        }

        // GET /tasks
        if ("GET".equals(method) && "/tasks".equals(path)) {
            boolean todoOnly = nonNull(query) && query.contains("todo-only=true");
            Collection<TaskResponseDto> tasks = service.getAllTasks(todoOnly);

            if (tasks.isEmpty()) {
                sendResponse(exchange, 204, null);
            } else {
                sendResponse(exchange, 200, JsonUtils.serialize(tasks));
            }
            return;
        }

        Matcher m = ID_PATH.matcher(path);
        if (m.matches()) {
            int id = Integer.parseInt(m.group(1));

            // GET /tasks/{id}
            if ("GET".equals(method)) {
                Optional<TaskResponseDto> task = service.getTaskById(id);
                if (task.isPresent()) {
                    sendResponse(exchange, 200, JsonUtils.serialize(task.get()));
                } else {
                    sendResponse(exchange, 404, null);
                }
                return;
            }

            // DELETE /tasks/{id}
            if ("DELETE".equals(method)) {
                boolean removed = service.deleteById(id);
                if (removed) {
                    sendResponse(exchange, 204, null);
                } else {
                    sendResponse(exchange, 404, null);
                }
                return;
            }

            // PUT /tasks/{id}
            if ("PUT".equals(method)) {
                String body = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
                TaskUpdateDto input = JsonUtils.deserialize(body, TaskUpdateDto.class);

                // Validation de la couche Présentation (Étape 3)
                Optional<ErrorDto> validationError = validateUpdate(input);
                if (validationError.isPresent()) {
                    sendResponse(exchange, 400, JsonUtils.serialize(validationError.get()));
                    return;
                }

                boolean updated = service.updateTask(id, input);
                if (updated) {
                    sendResponse(exchange, 204, null);
                } else {
                    sendResponse(exchange, 404, null);
                }
                return;
            }
        }

        sendResponse(exchange, 404, null);
    }

    private static Optional<ErrorDto> validateCreate(TaskCreateDto dto) {
        if (dto.title() == null || dto.title().isBlank()) {
            return Optional.of(new ErrorDto("title", "Le titre est obligatoire."));
        }
        if (dto.title().length() > 50) {
            return Optional.of(new ErrorDto("title", "La taille maximale du titre est de 50 caractères."));
        }
        if (dto.description() != null && dto.description().length() > 255) {
            return Optional.of(new ErrorDto("description", "La taille maximale de la description est de 255 caractères."));
        }
        return Optional.empty();
    }

    private static Optional<ErrorDto> validateUpdate(TaskUpdateDto dto) {
        if (dto.title() == null || dto.title().isBlank()) {
            return Optional.of(new ErrorDto("title", "Le titre est obligatoire."));
        }
        if (dto.title().length() > 50) {
            return Optional.of(new ErrorDto("title", "La taille maximale du titre est de 50 caractères."));
        }
        if (dto.description() != null && dto.description().length() > 255) {
            return Optional.of(new ErrorDto("description", "La taille maximale de la description est de 255 caractères."));
        }
        return Optional.empty();
    }

    private static void sendResponse(HttpExchange exchange, int status, String json) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");

        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (nonNull(json)) {
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = json.getBytes(UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } else {
            exchange.sendResponseHeaders(status, 0);
            exchange.close();
        }
    }
}