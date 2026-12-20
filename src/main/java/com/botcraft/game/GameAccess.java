package com.botcraft.game;

import com.botcraft.core.BlockPos;

/**
 * Единственная точка касания Minecraft API (уточнение пользователя №4).
 *
 * Реальная реализация — GameAccessImpl.java (следующий файл): там все // VERIFY.
 * Остальные модули (Navigator, HumanExecutor, InventoryManager...) зависят
 * ТОЛЬКО от этого интерфейса и могут тестироваться с MockGameAccess.
 *
 * ВСЕ методы вызываются только с клиентального потока (client tick).
 */
public interface GameAccess {

    // --- Состояние игрока / мира -----------------------------------------

    /** Текущая позиция игрока (блок под ногами). */
    BlockPos playerBlockPos();

    /** Горизонтальная скорость движения, м/с (для детекции "застрял"). */
    double playerGroundSpeed();

    /** Смотрит ли игрок вниз (по питчу) — для проверки блока под ногами. */
    void lookTowards(BlockPos from, BlockPos toward, double maxStepDeg);

    /** Установить yaw/pitch напрямую (использует HumanExecutor со сглаживанием). */
    void setYawPitch(float yaw, float pitch);

    float playerYaw();
    float playerPitch();

    boolean isOnGround();
    boolean isAlive();
    float health();

    // --- Движение -----------------------------------------------------------

    /** Зажать/отпустить клавишу движения (forward/back/left/right). */
    void setMoveForward(boolean pressed);
    void setMoveStrafe(double amount);   // -1..1 (left..right)

    /** Прыжок (однократное нажатие jump). */
    void pressJump();

    /** Отпустить все клавиши движения (стоп). */
    void stopMovement();

    /** Включить/выключить спринт. */
    void setSprint(boolean enabled);

    // --- Мир ----------------------------------------------------------------

    /** true если блок твёрдый (в него нельзя войти). */
    boolean isSolid(BlockPos pos);

    /** true если блок — лава/магма/void-опасность для проверки "не в пропасть". */
    boolean isDangerousFloor(BlockPos pos);

    /** true если над pos есть 2 воздуха (можно встать). */
    boolean hasHeadroom(BlockPos pos);

    /** Прочность блока (<0 если не ломается рукой за разумное время). */
    float blockHardnessHand(BlockPos pos);

    // --- Взаимодействие -------------------------------------------------------

    /** Начать ломание блока (удержание ЛКМ по блоку). Возвращает false, если нельзя. */
    boolean startBreaking(BlockPos pos);

    /** Прекратить ломание. */
    void stopBreaking();

    /** Прогресс текущего ломания 0..1. */
    float breakingProgress();

    /** Блок, который сейчас ломаем, или null. */
    BlockPos breakingTarget();

    /** Правый клик по позиции (установка/использование). */
    boolean useAt(BlockPos pos);

    /** Атака ближайшей сущности в радиусе reach (для CombatController позже). */
    boolean attackNearestEntity(double reachBlocks);

    // --- Чат / сеть -------------------------------------------------------------

    /** Отправить сообщение в чат сервера. */
    void sendChat(String message);

    /** Ник локального игрока. */
    String playerName();
}
