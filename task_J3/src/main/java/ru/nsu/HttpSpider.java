package ru.nsu;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Обходит ресурсы сервера с помощью виртуальных потоков. */
public class HttpSpider {
    private final URI serverUri;
    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    /** Создаёт паука для указанного сервера. */
    public HttpSpider(URI serverUri) {
        this.serverUri = serverUri;
    }

    /** Собирает и сортирует сообщения, начиная с корневого пути. */
    public List<String> crawl() throws IOException, InterruptedException {
        Set<String> visited = new HashSet<>();
        List<String> messages = new ArrayList<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletionService<Page> responses = new ExecutorCompletionService<>(executor);
            visited.add("/");
            responses.submit(() -> fetch("/"));
            int pending = 1;

            while (pending > 0) {
                Page page;
                try {
                    page = responses.take().get();
                } catch (ExecutionException exception) {
                    throw new IOException("Не удалось получить ресурс сервера", exception.getCause());
                }
                pending--;
                messages.add(page.message());

                for (String path : page.successors()) {
                    if (visited.add(path)) {
                        responses.submit(() -> fetch(path));
                        pending++;
                    }
                }
            }
        }

        messages.sort(String::compareTo);
        return messages;
    }

    /** Запрашивает сообщение и пути следующих ресурсов. */
    private Page fetch(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(serverUri.resolve(path)).GET().build();
        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (response.statusCode() != 200) {
            throw new IOException("Ошибка HTTP " + response.statusCode() + ": " + request.uri());
        }

        return gson.fromJson(response.body(), Page.class);
    }

    /** Содержит сообщение ресурса и пути его продолжения. */
    private record Page(String message, List<String> successors) {
    }
}
