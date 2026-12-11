package ru.nsu;

import java.io.IOException;
import java.net.URI;

/** Запускает сбор сообщений HTTP-сервера. */
public class Main {
    /** Выводит сообщения в лексикографическом порядке. */
    public static void main(String[] args) throws IOException, InterruptedException {
        URI serverUri = URI.create(args.length == 0 ? "http://localhost:8080" : args[0]);
        HttpSpider spider = new HttpSpider(serverUri);
        for (String message : spider.crawl()) {
            System.out.println(message);
        }
    }
}
