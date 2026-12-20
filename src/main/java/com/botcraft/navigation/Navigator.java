package com.botcraft.navigation;

import com.botcraft.core.BlockPos;

/**
 * Абстракция навигации (п.7 архитектуры).
 *
 * MVP-реализация: SimpleWalkNavigator (собственная, без Baritone).
 * Этап E2-E3: BaritoneNavigator поверх Baritone API // VERIFY
 * (официального релиза Baritone под 1.21.11 нет — только self-build dev-ветки).
 *
 * ВАЖНО: интерфейс не знает ничего про Minecraft API. Реализации вызывают
 * игру ТОЛЬКО через GameAccess.java.
 */
public interface Navigator {

    /**
     * Поставить задачу: дойти до точки. Вытесняет предыдущую цель.
     * Метод неблокирующий — исполнение идёт через {@link #tick()}.
     *
     * @param target         конечная точка
     * @param arriveRadiusXZ горизонтальный радиус "пришёл" (в блоках)
     */
    void gotoPos(BlockPos target, double arriveRadiusXZ);

    /** Прервать текущую задачу (команда stop, смена цели и т.п.). */
    void cancel();

    /** Есть ли активная задача прямо сейчас. */
    boolean isActive();

    /** Текущая цель или null. */
    BlockPos currentTarget();

    /**
     * Шаг исполнения. Вызывается из tick-слушателя клиента (client tick),
     * ОДИН раз за тик. Внутри реализация сама решает, когда дёргать
     * GameAccess (движение, прыжок, ломание блока).
     */
    void tick();

    /**
     * Состояние задачи для Brain/StatusReporter.
     * RUNNING -> статус moving, DONE -> задача выполнена,
     * STUCK -> требуется реакция планировщика (обход/ломание/abort),
     * CANCELLED -> снята извне.
     */
    enum State { IDLE, RUNNING, DONE, STUCK, CANCELLED }

    State state();
}
