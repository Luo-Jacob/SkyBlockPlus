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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OneBotWebhookServer {
    private static final Pattern GROUP_ID_PATTERN = Pattern.compile("\"group_id\"\\s*:\\s*\"?(\\d+)\"?");
    private static final Pattern USER_ID_PATTERN = Pattern.compile("\"user_id\"\\s*:\\s*\"?(\\d+)\"?");
    private static final Pattern MSG_TYPE_PATTERN = Pattern.compile("\"message_type\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern RAW_MSG_PATTERN = Pattern.compile("\"raw_message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern TEXT_MSG_PATTERN = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern SEGMENT_TEXT_PATTERN = Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern BIND_CMD_PATTERN = Pattern.compile("(?:[/#!]?(?:绑定|bind)[\\s\\u3000:：]*)(\\d{6})", Pattern.CASE_INSENSITIVE);
    private static final Pattern BARE_CODE_PATTERN = Pattern.compile("^(\\d{6})$");

    private final ConfigManager config;
    private final QQBindManager qqBindManager;
    private final Logger logger;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private HttpServer server;

    private volatile boolean running;
    private volatile String endpointUrl = "";
    private volatile long lastEventTime;
    private volatile String lastEventSummary = "none";
    private final AtomicInteger eventsReceived = new AtomicInteger(0);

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
            server.createContext("/", this::handleEvent);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            this.running = true;
            this.endpointUrl = "http://" + config.getQqHttpHost() + ":" + config.getQqHttpPort() + path;
            logger.info("OneBot v11 QQ-Bind Webhook listening on " + endpointUrl + " (group=" + config.getQqGroupId() + ")");
        } catch (IOException e) {
            this.running = false;
            logger.warning("Failed to start OneBot HTTP Webhook server: " + e.getMessage());
        }
    }

    public void stop() {
        this.running = false;
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public boolean isRunning() {
        return running;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public long getLastEventTime() {
        return lastEventTime;
    }

    public String getLastEventSummary() {
        return lastEventSummary;
    }

    public int getEventsReceived() {
        return eventsReceived.get();
    }

    private void handleEvent(HttpExchange exchange) throws IOException {
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String escapedSummary = lastEventSummary.replace("\\", "\\\\").replace("\"", "\\\"");
            String statusJson = "{\"status\":\"ok\",\"running\":" + running
                    + ",\"group_id\":" + config.getQqGroupId()
                    + ",\"pending_codes\":" + qqBindManager.listPendingCodes().size()
                    + ",\"events_received\":" + eventsReceived.get()
                    + ",\"last_event\":\"" + escapedSummary + "\"}";
            respond(exchange, 200, statusJson);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            respond(exchange, 200, "{\"status\":\"ok\"}");
            return;
        }
        String secret = config.getQqHttpSecret();
        if (secret != null && !secret.isEmpty()) {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            String sig = exchange.getRequestHeaders().getFirst("X-Signature");
            if ((header == null || !header.contains(secret)) && sig == null) {
                if (config.isQqDebugLog()) {
                    logger.warning("[QQ-Bind] Rejected Webhook request: missing/invalid Authorization or X-Signature");
                }
                respond(exchange, 403, "{\"error\":\"forbidden\"}");
                return;
            }
        }
        String body;
        try (InputStream in = exchange.getRequestBody()) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        eventsReceived.incrementAndGet();
        lastEventTime = System.currentTimeMillis();

        Matcher msgTypeM = MSG_TYPE_PATTERN.matcher(body);
        if (msgTypeM.find() && "group".equalsIgnoreCase(msgTypeM.group(1))) {
            Matcher grpM = GROUP_ID_PATTERN.matcher(body);
            Matcher usrM = USER_ID_PATTERN.matcher(body);
            if (grpM.find() && usrM.find()) {
                long groupId = Long.parseLong(grpM.group(1));
                String userId = usrM.group(1);
                String msg = extractTextFromPayload(body);
                String code = extractBindCode(msg, qqBindManager::hasPendingCode);
                if (config.getQqGroupId() > 0 && groupId != config.getQqGroupId()) {
                    lastEventSummary = "ignored_group=" + groupId + " expected=" + config.getQqGroupId();
                    if (config.isQqDebugLog()) {
                        logger.info("[QQ-Bind] Ignored group " + groupId + " (configured group-id=" + config.getQqGroupId() + ")");
                    }
                } else if (code != null) {
                    QQBindManager.BindResult result = qqBindManager.completeBindingByCode(code, userId);
                    lastEventSummary = "group=" + groupId + " qq=" + userId + " code=" + code + " ok=" + result.success();
                    if (config.isQqDebugLog()) {
                        logger.info("[QQ-Bind] " + lastEventSummary + " -> " + result.message());
                    }
                    sendGroupReply(groupId, "[CQ:at,qq=" + userId + "] " + result.message());
                } else {
                    lastEventSummary = "group=" + groupId + " qq=" + userId + " text=" + msg + " no_code";
                    if (config.isQqDebugLog()) {
                        logger.info("[QQ-Bind] Group message had no valid 6-digit code: " + lastEventSummary);
                    }
                }
            } else if (config.isQqDebugLog()) {
                logger.info("[QQ-Bind] Group event missing group_id or user_id: " + body.substring(0, Math.min(200, body.length())));
            }
        } else if (config.isQqDebugLog() && !body.contains("\"meta_event\"")) {
            logger.info("[QQ-Bind] Received non-group OneBot event: " + body.substring(0, Math.min(200, body.length())));
        }
        respond(exchange, 200, "{\"status\":\"ok\"}");
    }

    public static String extractTextFromPayload(String json) {
        if (json == null || json.isEmpty()) return "";
        Matcher m1 = RAW_MSG_PATTERN.matcher(json);
        if (m1.find()) {
            String raw = unescapeJson(m1.group(1));
            if (!raw.isEmpty()) return raw;
        }
        Matcher m2 = TEXT_MSG_PATTERN.matcher(json);
        if (m2.find()) {
            String txt = unescapeJson(m2.group(1));
            if (!txt.isEmpty()) return txt;
        }
        StringBuilder sb = new StringBuilder();
        Matcher segM = SEGMENT_TEXT_PATTERN.matcher(json);
        while (segM.find()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(unescapeJson(segM.group(1)));
        }
        return sb.toString().trim();
    }

    public static String extractBindCode(String text, Predicate<String> hasPendingCode) {
        if (text == null || text.isBlank()) return null;
        String cleaned = text.replaceAll("\\[CQ:[^\\]]+\\]", " ").trim();
        Matcher cmdM = BIND_CMD_PATTERN.matcher(cleaned);
        if (cmdM.find()) {
            return cmdM.group(1);
        }
        Matcher bareM = BARE_CODE_PATTERN.matcher(cleaned);
        if (bareM.matches()) {
            String candidate = bareM.group(1);
            if (hasPendingCode == null || hasPendingCode.test(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    public static String unescapeJson(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case '"', '\\', '/' -> { out.append(next); i++; }
                    case 'n' -> { out.append('\n'); i++; }
                    case 'r' -> { out.append('\r'); i++; }
                    case 't' -> { out.append('\t'); i++; }
                    case 'u' -> {
                        if (i + 5 < s.length()) {
                            try {
                                out.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                                i += 5;
                                continue;
                            } catch (NumberFormatException ignored) {
                            }
                        }
                        out.append(c);
                    }
                    default -> out.append(c);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private void sendGroupReply(long groupId, String text) {
        String apiUrl = config.getOneBotApiUrl();
        if (apiUrl == null || apiUrl.isBlank()) return;
        String base = apiUrl.endsWith("/") ? apiUrl.substring(0, apiUrl.length() - 1) : apiUrl;
        String escaped = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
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
        httpClient.sendAsync(req.build(), HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> {
                    if (config.isQqDebugLog() && resp.statusCode() >= 400) {
                        logger.warning("[QQ-Bind] OneBot send_group_msg returned HTTP " + resp.statusCode() + ": " + resp.body());
                    }
                })
                .exceptionally(ex -> {
                    if (config.isQqDebugLog()) {
                        logger.warning("[QQ-Bind] OneBot send_group_msg failed (" + base + "): " + ex.getMessage());
                    }
                    return null;
                });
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
