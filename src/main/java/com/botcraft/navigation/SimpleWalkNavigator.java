package com.botcraft.navigation;

import com.botcraft.core.BlockPos;
import com.botcraft.game.GameAccess;

/**
 * MVP-навигация без Baritone (уточнение пользователя №1):
 *  - идёт по прямой к целевым координатам;
 *  - перепрыгивает препятствия высотой 1 блок;
 *  - ломает блоки перед собой, если застрял (с таймаутом);
 *  - не идёт в пропасти: проверяет блок под ногами на 2 шага вперёд;
 *  - НЕ делает паркур/плавание/лестницы — вместо этого уходит в STUCK.
 *
 * Все вызовы игры идут через GameAccess. tick() — строго с client tick.
 */
public final class SimpleWalkNavigator implements Navigator {

    /** Тик, когда состояние последний раз менялось (для детекции застревания). */
    private static final int STUCK_TICKS = 40;          // ~2 секунды без прогресса
    private static final int BREAK_TIMEOUT_TICKS = 160; // ~8 секунд на блок рукой
    private static final double FALL_CHECK_DIST = 2.0;  // "2 шага вперёд"

    private final GameAccess game;

    private State state = State.IDLE;
    private BlockPos target;
    private double arriveRadiusXZ = 1.5;

    private int stuckCounter = 0;
    private int breakTimeoutCounter = 0;
    private BlockPos breakingBlock = null;
    private boolean cancelledFlag = false;

    public SimpleWalkNavigator(GameAccess game) {
        this.game = game;
    }

    @Override
    public void gotoPos(BlockPos target, double arriveRadiusXZ) {
        this.target = target;
        this.arriveRadiusXZ = Math.max(0.5, arriveRadiusXZ);
        this.state = State.RUNNING;
        this.stuckCounter = 0;
        this.breakTimeoutCounter = 0;
        this.cancelledFlag = false;
        cancelBreaking();
    }

    @Override
    public void cancel() {
        this.cancelledFlag = true;
        this.state = State.CANCELLED;
        this.target = null;
        game.stopMovement();
        cancelBreaking();
    }

    @Override public boolean isActive()   { return state == State.RUNNING || state == State.STUCK; }
    @Override public BlockPos currentTarget() { return target; }
    @Override public State state()        { return state; }

    @Override
    public void tick() {
        if (state != State.RUNNING && state != State.STUCK) return;
        if (target == null || !game.isAlive()) { fail(); return; }

        BlockPos here = game.playerBlockPos();

        // 1) Пришли?
        if (here.distXZ(target) <= arriveRadiusXZ) {
            game.stopMovement();
            cancelBreaking();
            state = State.DONE;
            target = null;
            return;
        }

        // 2) Если ломаем блок — следим за прогрессом/таймаутом
        if (breakingBlock != null) {
            handleBreakingTick(here);
            return; // пока ломаем — не ходим
        }

        // 3) Наводимся на цель (плавный поворот ограничивает HumanExecutor
        //    внутри GameAccess.setYawPitch; здесь только задаём желаемый yaw)
        double desiredYaw = target.yawTo(here);
        turnTowards(desiredYaw);

        // 4) Проверка пропасти: блок под ногами на 2 шага вперёд
        BlockPos ahead = forwardCell(here, 1);
        BlockPos ahead2 = forwardCell(here, 2);
        boolean floorAhead = isStandable(ahead);
        boolean floorAhead2 = isStandable(ahead2);

        if (!floorAhead) {
            // Прямой обрыв впереди — стоп, пробуем смещение вбок (один шаг strafe),
            // если и там нет пола и глубина >1 — STUCK (паркур/плавание запрещены MVP).
            if (depthBelow(ahead) > 1 && depthBelow(strafeCell(here, 1)) > 1) {
                game.stopMovement();
                state = State.STUCK;
                return;
            }
            game.setMoveForward(false);
            game.setMoveStrafe(0.6);
            trackProgress(here);
            return;
        }
        if (!floorAhead2 && depthBelow(ahead2) > 1 && depthBelow(strafeCell(here, 1)) > 1) {
            game.stopMovement();
            state = State.STUCK;
            return;
        }

        // 5) Идём вперёд
        game.setMoveForward(true);
        game.setMoveStrafe(0.0);

        // 6) Препятствие высотой 1 блок -> прыжок; стена выше 1 -> ломать
        BlockPos feet = here.offset(0, 1, 0);       // уровень ног/груди
        BlockPos head = here.offset(0, 2, 0);
        BlockPos obstacle = forwardCell(here, 1);
        if (game.isOnGround() && game.isSolid(obstacle) && !game.isSolid(feet)) {
            game.pressJump();                       // ступенька 1 блок
        } else if (game.isSolid(obstacle) && game.isSolid(feet)) {
            // Застряли в стену выше головы — начинаем ломать с таймаутом
            beginBreaking(obstacle);
        }

        // 7) Детекция застревания по скорости
        trackProgress(here);
        if (stuckCounter >= STUCK_TICKS) {
            // долго стоим у стены — ломаем блок перед собой
            BlockPos wall = forwardCell(here, 1);
            if (game.isSolid(wall)) {
                beginBreaking(wall);
            } else {
                game.stopMovement();
                state = State.STUCK;
            }
        }
    }

    // ----------------------------------------------------------------------

    private void turnTowards(double desiredYaw) {
        float cur = game.playerYaw();
        double delta = normalizeYaw(desiredYaw - cur);
        double step = Math.copySign(Math.min(Math.abs(delta), 12.0), delta); // <=12 deg/tick
        game.setYawPitch(cur + (float) step, game.playerPitch());
    }

    private static double normalizeYaw(double yaw) {
        double y = yaw % 360.0;
        if (y > 180.0) y -= 360.0;
        if (y < -180.0) y += 360.0;
        return y;
    }

    /** Клетка на N блоков вперёд по текущему yaw (горизонталь). */
    private BlockPos forwardCell(BlockPos from, int n) {
        double rad = Math.toRadians(game.playerYaw());
        int dx = (int) Math.round(-Math.sin(rad) * n);
        int dz = (int) Math.round(Math.cos(rad) * n);
        return from.offset(dx, 0, dz);
    }

    private BlockPos strafeCell(BlockPos from, int n) {
        double rad = Math.toRadians(game.playerYaw() + 90.0);
        int dx = (int) Math.round(-Math.sin(rad) * n);
        int dz = (int) Math.round(Math.cos(rad) * n);
        return from.offset(dx, 0, dz);
    }

    /** Можно ли безопасно стоять на клетке (пол есть и не лава/магма). */
    private boolean isStandable(BlockPos cell) {
        BlockPos floor = cell.offset(0, -1, 0);
        return game.isSolid(floor) && !game.isDangerousFloor(floor)
                && game.hasHeadroom(cell);
    }

    /** Сколько пустоты вниз от клетки (проверка глубины обрыва). */
    private int depthBelow(BlockPos cell) {
        int d = 0;
        BlockPos p = cell;
        while (d < 6 && !game.isSolid(p.offset(0, -1, 0))) {
            p = p.offset(0, -1, 0);
            d++;
        }
        return d;
    }

    private void beginBreaking(BlockPos block) {
        float hardness = game.blockHardnessHand(block);
        if (hardness < 0) {           // рука не сломает (камень без кирки и т.п.)
            game.stopMovement();
            state = State.STUCK;      // планировщик решит: добыть инструмент или abort
            return;
        }
        if (game.startBreaking(block)) {
            breakingBlock = block;
            breakTimeoutCounter = 0;
            game.stopMovement();
        } else {
            game.stopMovement();
            state = State.STUCK;
        }
    }

    private void handleBreakingTick(BlockPos here) {
        breakTimeoutCounter++;
        if (breakingBlock == null || !game.isSolid(breakingBlock)) {
            cancelBreaking();                 // блок сломан
            stuckCounter = 0;
            state = State.RUNNING;
            return;
        }
        if (breakTimeoutCounter > BREAK_TIMEOUT_TICKS || game.breakingProgress() >= 1.0f) {
            cancelBreaking();
            game.stopMovement();
            state = State.STUCK;              // таймаут: не можем сломать этот блок
        }
    }

    private void cancelBreaking() {
        if (breakingBlock != null) {
            game.stopBreaking();
            breakingBlock = null;
        }
        breakTimeoutCounter = 0;
    }

    /** Считаем "не двигаемся": низкая скорость -> растёт счётчик. */
    private void trackProgress(BlockPos here) {
        if (game.playerGroundSpeed() < 0.05) {
            stuckCounter++;
        } else {
            stuckCounter = Math.max(0, stuckCounter - 4);
        }
    }

    private void fail() {
        game.stopMovement();
        cancelBreaking();
        state = State.STUCK;
    }
}
