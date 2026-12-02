package edu.car;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Iterator;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class TelemetryClient {
    private static final URI URI_ADDRESS = URI.create("http://127.0.0.1:8080/telemetry");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private volatile boolean running = true;
    private Thread readerThread;

    public void start(Consumer<TelemetryData> onDataReceived, Runnable onDisconnected) {
        running = true;
        readerThread = new Thread(() -> {
            while (running) {
                try {
                    HttpRequest request = HttpRequest.newBuilder(URI_ADDRESS)
                            .header("Accept", "text/event-stream").GET().build();
                    HttpResponse<Stream<String>> response = http.send(request, HttpResponse.BodyHandlers.ofLines());

                    if (response.statusCode() != 200) throw new RuntimeException("HTTP " + response.statusCode());

                    String data = null;
                    try (Stream<String> lines = response.body()) {
                        Iterator<String> iterator = lines.iterator();
                        while (running && iterator.hasNext()) {
                            String line = iterator.next();
                            if (line.startsWith("data:")) {
                                data = line.substring(5).trim();
                            } else if (line.isEmpty() && data != null) {
                                try {
                                    TelemetryData parsed = TelemetryData.parse(data);
                                    onDataReceived.accept(parsed);
                                } catch (Exception e) {
                                    System.err.println("Ошибка парсинга JSON");
                                }
                                data = null;
                            }
                        }
                    }
                } catch (Exception e) {
                    if (running) onDisconnected.run();
                }

                if (running) {
                    try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
            }
        });
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public void stop() {
        running = false;
        if (readerThread != null) readerThread.interrupt();
    }
}