package com.botcraft;

import com.botcraft.config.BotConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Точка входа BotCraft (клиентский мод).
 *
 * Этап E0: загрузка config/botcraft/bot.json при старте клиента.
 * Дальнейшая инициализация модулей (Brain, Navigator, ChatCommandListener)
 * подключается на этапах E1+.
 */
public class BotCraftClient implements ClientModInitializer {

    public static final String MOD_ID = "botcraft";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static BotConfig config;

    public static BotConfig config() { return config; }
    public static Logger logger()    { return LOGGER; }

    @Override
    public void onInitializeClient() {
        Path configFile = FabricLoader.getInstance().getConfigDir()
                .resolve("botcraft")
                .resolve("bot.json");

        // BotConfig не должен падать: любая ошибка -> defaults()
        config = BotConfig.load(configFile, new BotConfig.LogSink() {
            @Override public void info(String msg)  { LOGGER.info(msg); }
            @Override public void warn(String msg)  { LOGGER.warn(msg); }
            @Override public void error(String msg) { LOGGER.error(msg); }
        });

        LOGGER.info("[BotCraft] started as {} '{}' (group={})",
                config.mode(), config.name(), config.group());

        // E1+: инициализация ядра бота (только для WORKER):
        // if (config.mode() == BotMode.WORKER) { BotRuntime.init(this); }
    }
}
