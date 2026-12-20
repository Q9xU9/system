# BotCraft — клиентский мод-бот (Fabric, MC 1.21.11)

## Этап E0: каркас сборки

### Структура проекта
```
botcraft/
├── gradle.properties          # версии (MC, Yarn, loader, Fabric API)
├── settings.gradle.kts        # репозиторий FabricMC / Loom
├── build.gradle.kts           # зависимости и сборка
├── .github/workflows/build.yml
└── src/main/
    ├── resources/fabric.mod.json
    └── java/com/botcraft/     # код мода (следующие файлы)
```

### Требования
- Java **21** (MC 1.21.x)
- Gradle **8.10+** (или Gradle wrapper, см. ниже)

### Команда сборки
```bash
./gradlew build
```
Если wrapper ещё не добавлен:
```bash
gradle wrapper --gradle-version 8.10   # затем ./gradlew build
```
Результат: `build/libs/botcraft-0.1.0.jar` (+ sources jar).

### Проверка, что сборка корректна
1. `./gradlew build` завершается без ошибок → JAR в `build/libs/`.
2. Положить JAR в `.minecraft/mods` вместе с Fabric API для 1.21.11.
3. Запустить профиль Fabric 1.21.11 — мод виден в списке Mods.

### Конфиг бота (`config/botcraft/bot.json`, читается при старте клиента)
```json
{
  "name": "bot_07",
  "mode": "worker",
  "group": "miners",
  "server": "play.example.com:25565",
  "authToken": "s3cr3t-token",
  "controllerUUID": "00000000-0000-0000-0000-000000000000"
}
```

### Формат чат-команд (MVP-транспорт)
```
[authToken] !bot <команда>
```
Без правильного токена сообщение игнорируется. Примеры:
```
[s3cr3t-token] !bot bot_07 task mine diamond
[s3cr3t-token] !bot group:miners task craft iron_tools
[s3cr3t-token] !bot stop all
[s3cr33t-token] !bot status
```

### Примечания по версиям
- `yarn_mappings=1.21.11+build.6` — проверено через https://meta.fabricmc.net/v2/versions/yarn/1.21.11
- Baritone под 1.21.11 официально недоступен → MVP использует собственный
  `SimpleWalkNavigator`; подключение Baritone — этап E2-E3 за флагом
  `baritone_enabled` (по умолчанию `false`).
