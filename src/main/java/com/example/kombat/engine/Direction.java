package com.example.kombat.engine;

/**
 * 6 ทิศบนกระดานหกเหลี่ยมตามสเปค (เลขทิศใช้ในค่า opponent / ally / nearby)
 * 1 = up, 2 = upright, 3 = downright, 4 = down, 5 = downleft, 6 = upleft
 *
 * พิกัดในโค้ดเป็น 0-based (row, col) ส่วนสเปคเป็น 1-based
 * ตามรูปในสเปค คอลัมน์เลขคู่ (2,4,6,8 แบบ 1-based) จะอยู่สูงกว่าคอลัมน์เลขคี่
 * => ใน 0-based คอลัมน์ที่ col % 2 == 1 คือคอลัมน์ที่ "ยกขึ้น"
 */
public enum Direction {
    UP(1),
    UPRIGHT(2),
    DOWNRIGHT(3),
    DOWN(4),
    DOWNLEFT(5),
    UPLEFT(6);

    /** เลขทิศ 1..6 ตามสเปค */
    public final int number;

    Direction(int number) {
        this.number = number;
    }

    /** คืนพิกัดช่องถัดไปในทิศนี้ {row, col} (อาจอยู่นอกกระดาน ให้ผู้เรียกเช็กเอง) */
    public int[] step(int row, int col) {
        boolean raised = (col % 2 != 0); // คอลัมน์ที่ยกขึ้น (0-based คี่)
        return switch (this) {
            case UP -> new int[]{row - 1, col};
            case DOWN -> new int[]{row + 1, col};
            case UPLEFT -> raised ? new int[]{row - 1, col - 1} : new int[]{row, col - 1};
            case DOWNLEFT -> raised ? new int[]{row, col - 1} : new int[]{row + 1, col - 1};
            case UPRIGHT -> raised ? new int[]{row - 1, col + 1} : new int[]{row, col + 1};
            case DOWNRIGHT -> raised ? new int[]{row, col + 1} : new int[]{row + 1, col + 1};
        };
    }
}
