package com.skyblockplus.auth;

import com.skyblockplus.config.ConfigManager;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OneBotWebhookServer {
    private static final Pattern GROUP_ID_PATTERN = Pattern.compile("\"group_id\"\\s*:\\s*(\\d+)");
    private static final Pattern USER_ID_PATTERN = Pattern.compile("\"user_id\"\\s*:\\s*(\\d+)");
    private static final Pattern MSG_TYPE_PATTERN = Pattern.compile("\"message_type\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern RAW_MSG_PATTERN = Pattern.compile("\"raw_message\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern TEXT_MSG_PATTERN = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern BIND_CMD_PATTERN = Pattern.compile("(?:绑定|bind)\\s*(\\d{6})", Pattern.CASE_INSENSITIVE);

    private final ConfigManager config;
    private final QQBindManager qqBindManager;
    private final Logger logger;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private HttpServer server;

    public OneBotWebhookServer(ConfigManager config, QQBindManager qqBindManager, Logger logger) {
        this.config = config;
        this.qqBindManager = qqBindManager;
        this.logger = logger;
    }

    public void start() {
        stop();
        if (!config.isQqBindEnabled()) return;
        try {
            String path = config.getQqHttpPath().startsWith("/") ? config.getQqHttpPath() : "/" + config.getQqHttpPath();
            server = HttpServer.create(new InetSocketAddress(config.getQqHttpHost(), config.getQqHttpPort()), 0);
            server.createContext(path, this::handleEvent);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            logger.info("OneBot v11 QQ-Bind Webhook listening on http://" + config.getQqHttpHost() + ":" + config.getQqHttpPort() + path);
        } catch (IOException e) {
            logger.warning("Failed to start OneBot HTTP Webhook server: " + e.getMessage());
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private void handleEvent(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            respond(exchange, 200, "{\"status\":\"ok\"}");
            return;
        }
        String secret = config.getQqHttpSecret();
        if (secret != null && !secret.isEmpty()) {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            String sig = exchange.getRequestHeaders().getFirst("X-Signature");
            if ((header == null || !header.contains(secret)) && sig == null) {
                respond(exchange, 403, "{\"error\":\"forbidden\"}");
                return;
            }
        }
        String body;
        try (InputStream in = exchange.getRequestBody()) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        Matcher msgTypeM = MSG_TYPE_PATTERN.matcher(body);
        if (msgTypeM.find() && "group".equalsIgnoreCase(msgTypeM.group(1))) {
            Matcher grpM = GROUP_ID_PATTERN.matcher(body);
            Matcher usrM = USER_ID_PATTERN.matcher(body);
            if (grpM.find() && usrM.find()) {
                long groupId = Long.parseLong(grpM.group(1));
                String userId = usrM.group(1);
                if (config.getQqGroupId() <= 0 || groupId == config.getQqGroupId()) {
                    String msg = extractMessage(body);
                    Matcher bindM = BIND_CMD_PATTERN.matcher(msg);
                    if (bindM.find()) {
                        String code = bindM.group(1);
                        QQBindManager.BindResult result = qqBindManager.completeBindingByCode(code, userId);
                        sendGroupReply(groupId, "[CQ:at,qq=" + userId + "] " + result.message());
                    }
                }
            }
        }
        respond(exchange, 200, "{\"status\":\"ok\"}");
    }

    private String extractMessage(String json) {
        Matcher m1 = RAW_MSG_PATTERN.matcher(json);
        if (m1.find()) return m1.group(1);
        Matcher m2 = TEXT_MSG_PATTERN.matcher(json);
        return m2.find() ? m2.group(1) : "";
    }

    private void sendGroupReply(long groupId, String text) {
        String apiUrl = config.getOneBotApiUrl();
        if (apiUrl == null || apiUrl.isBlank()) return;
        String base = apiUrl.endsWith("/") ? apiUrl.substring(0, apiUrl.length() - 1) : apiUrl;
        String escaped = text.replace("\\", "\\\\").replace("\"", "\\\"");
        String payload = "{\"group_id\":" + groupId + ",\"message\":\"" + escaped + "\"}";

        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/send_group_msg"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8));
        String token = config.getOneBotApiToken();
        if (token != null && !token.isEmpty()) {
            req.header("Authorization", "Bearer " + token);
        }
        httpClient.sendAsync(req.build(), HttpResponse.BodyHandlers.discarding());
    }

    private void respond(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
