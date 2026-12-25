package com.botcraft.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Конфиг бота: config/botcraft/bot.json.
 * Читается ОДИН раз при старте клиента (см. BotCraftClient.onInitialize).
 *
 * Формат:
 * {
 *   "name": "bot_07",
 *   "mode": "worker",
 *   "group": "miners",
 *   "server": "play.example.com:25565",
 *   "authToken": "s3cr3t-token",
 *   "controllerUUID": "00000000-0000-0000-0000-000000000000"
 * }
 *
 * Класс не использует Minecraft API — тестируется вне игры.
 */
public final class BotConfig {

    private final String name;
    private final BotMode mode;
    private final String group;
    private final String server;
    private final String authToken;
    private final UUID controllerUUID;

    private BotConfig(String name, BotMode mode, String group, String server,
                      String authToken, UUID controllerUUID) {
        this.name = name;
        this.mode = mode;
        this.group = group;
        this.server = server;
        this.authToken = authToken;
        this.controllerUUID = controllerUUID;
    }

    public String name()          { return name; }
    public BotMode mode()         { return mode; }
    public String group()         { return group; }
    public String server()        { return server; }
    public String authToken()     { return authToken; }
    public UUID controllerUUID()  { return controllerUUID; }

    /** Дефолтный конфиг, если файл отсутствует/повреждён (бот не падает). */
    public static BotConfig defaults() {
        return new BotConfig("bot", BotMode.WORKER, "default", "", "", null);
    }

    /**
     * Загрузка из файла. Любая ошибка -> defaults() + сообщение в лог.
     * Вызывается с FabricLoader.getInstance().getConfigDir().resolve("botcraft/bot.json").
     */
    public static BotConfig load(Path file, LogSink log) {
        if (!Files.exists(file)) {
            log.warn("config not found: " + file + " -> using defaults");
            return defaults();
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, String> kv = parseFlatJson(raw);

            String name       = kv.getOrDefault("name", "bot");
            BotMode mode      = BotMode.fromString(kv.get("mode"));
            String group      = kv.getOrDefault("group", "default");
            String server     = kv.getOrDefault("server", "");
            String token      = kv.getOrDefault("authToken", "");
            UUID controller   = parseUuidOrThrowAbsent(kv.get("controllerUUID"), log);

            if (token.isEmpty()) {
                log.warn("authToken is empty -> all chat commands will be REJECTED");
            }
            log.info("config loaded: name=" + name + " mode=" + mode
                    + " group=" + group + " server=" + server);
            return new BotConfig(name, mode, group, server, token, controller);
        } catch (IOException | RuntimeException e) {
            log.error("failed to parse " + file + ": " + e.getMessage()
                    + " -> using defaults");
            return defaults();
        }
    }

    private static UUID parseUuidOrThrowAbsent(String raw, LogSink log) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("invalid controllerUUID '" + raw + "' -> trust by token only");
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Минимальный парсер плоского JSON {"key":"value", ...}.
    // Поддерживает только строковые значения — этого хватает для bot.json.
    // (Gson есть на classpath Minecraft, но здесь сознательно не используется,
    //  чтобы класс можно было юнит-тестировать без игровых зависимостей.)
    // ------------------------------------------------------------------
    static Map<String, String> parseFlatJson(String json) {
        Map<String, String> out = new HashMap<>();
        int i = 0, n = json.length();
        while (i < n) {
            char c = json.charAt(i);
            if (c != '"') { i++; continue; }
            // читаем ключ
            int keyStart = i + 1;
            int keyEnd = json.indexOf('"', keyStart);
            if (keyEnd < 0) break;
            String key = json.substring(keyStart, keyEnd);
            i = keyEnd + 1;
            // ждём ':'
            while (i < n && (json.charAt(i) == ' ' || json.charAt(i) == '\t'
                    || json.charAt(i) == '\n' || json.charAt(i) == '\r')) i++;
            if (i >= n || json.charAt(i) != ':') continue; // число/вложенный объект — пропускаем
            i++;
            while (i < n && (json.charAt(i) == ' ' || json.charAt(i) == '\t'
                    || json.charAt(i) == '\n' || json.charAt(i) == '\r')) i++;
            if (i >= n || json.charAt(i) != '"') { i++; continue; }
            // читаем строковое значение с простыми экранированиями
            StringBuilder val = new StringBuilder();
            i++;
            while (i < n) {
                char v = json.charAt(i);
                if (v == '\\' && i + 1 < n) {
                    char esc = json.charAt(i + 1);
                    switch (esc) {
                        case '"'  -> val.append('"');
                        case '\\' -> val.append('\\');
                        case 'n'  -> val.append('\n');
                        case 't'  -> val.append('\t');
                        default   -> val.append(esc);
                    }
                    i += 2;
                } else if (v == '"') {
                    i++;
                    break;
                } else {
                    val.append(v);
                    i++;
                }
            }
            out.put(key, val.toString());
        }
        return out;
    }

    /** Абстракция лога, чтобы config не зависел от SLF4J/Minecraft. */
    public interface LogSink {
        void info(String msg);
        void warn(String msg);
        void error(String msg);
    }
}
