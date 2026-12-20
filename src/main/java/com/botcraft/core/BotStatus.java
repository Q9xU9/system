package com.botcraft.core;

/**
 * Статус worker-бота. Используется StatusReporter (чат) и будущим
 * внешним координатором (HTTP/WebSocket). Строки совпадают с ТЗ:
 * idle / working / moving / mining / crafting / smelting / fighting /
 * blocked / dead / error.
 */
public enum BotStatus {
    IDLE("idle"),
    WORKING("working"),
    MOVING("moving"),
    MINING("mining"),
    CRAFTING("crafting"),
    SMELTING("smelting"),
    FIGHTING("fighting"),
    BLOCKED("blocked"),
    DEAD("dead"),
    ERROR("error");

    private final String wireName;

    BotStatus(String wireName) { this.wireName = wireName; }

    public String wireName() { return wireName; }

    public static BotStatus fromWire(String raw) {
        for (BotStatus s : values()) {
            if (s.wireName.equalsIgnoreCase(raw)) return s;
        }
        return IDLE;
    }
}
