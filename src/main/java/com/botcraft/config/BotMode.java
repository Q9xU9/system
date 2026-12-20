package com.botcraft.config;

/**
 * Режим работы клиента: worker (бот-исполнитель) или controller (управляющий).
 * Значение берётся из config/botcraft/bot.json, поле "mode".
 */
public enum BotMode {
    WORKER,
    CONTROLLER;

    /**
     * Парсинг без учёта регистра. Неизвестное значение -> WORKER
     * (безопасный дефолт: worker хотя бы принимает команды,
     *  неисполняющий контроллер без UI бесполезен).
     */
    public static BotMode fromString(String raw) {
        if (raw == null) return WORKER;
        String v = raw.trim().toUpperCase();
        if (v.equals("CONTROLLER")) return CONTROLLER;
        return WORKER;
    }
}
