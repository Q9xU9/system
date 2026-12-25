package com.botcraft.core;

/**
 * Абстрактная точка в мире. Чистый Java-класс (без Minecraft API),
 * чтобы навигация/планировщик были тестируемыми вне игры.
 * Преобразование в Vec3d и обратно — только в GameAccess.java // VERIFY.
 */
public record BlockPos(int x, int y, int z) {

    public static BlockPos of(double x, double y, double z) {
        return new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    /** Горизонтальное расстояние (без Y). */
    public double distXZ(BlockPos other) {
        double dx = this.x - other.x;
        double dz = this.z - other.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Евклидово расстояние. */
    public double dist(BlockPos other) {
        double dy = this.y - other.y;
        return Math.sqrt(distXZ(other) * distXZ(other) + dy * dy);
    }

    public boolean sameBlock(BlockPos other) {
        return x == other.x && y == other.y && z == other.z;
    }

    /** Смещение по осям (для шагов навигации). */
    public BlockPos offset(int dx, int dy, int dz) {
        return new BlockPos(x + dx, y + dy, z + dz);
    }

    /** Компас-направление к цели (для поворота камеры/тела). */
    public double yawTo(BlockPos from) {
        double dx = this.x - from.x;
        double dz = this.z - from.z;
        return Math.toDegrees(Math.atan2(-dx, dz));
    }
}
