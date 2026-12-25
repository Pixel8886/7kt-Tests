package island.model;

/**
 * Растения. Отдельные объекты не создаём (их до 200 на клетку),
 * в каждой клетке хранится просто их количество.
 */
public final class Plant {

    public static final String EMOJI = "🌱";
    public static final double WEIGHT = 1;        // кг, таблица №2
    public static final int MAX_PER_CELL = 200;   // таблица №2

    private Plant() {
    }
}
