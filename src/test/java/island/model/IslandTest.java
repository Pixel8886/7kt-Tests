package island.model;

import island.config.Config;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Island: остров и стартовое заселение")
class IslandTest {

    private static Island island;

    @BeforeAll
    static void createIsland() {
        island = new Island();
    }

    @Test
    @DisplayName("Размер острова берётся из Config, у каждой клетки верные координаты")
    void sizeAndCoordinates() {
        assertEquals(Config.WIDTH, island.getWidth());
        assertEquals(Config.HEIGHT, island.getHeight());
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                Location loc = island.getLocation(x, y);
                assertNotNull(loc);
                assertEquals(x, loc.getX());
                assertEquals(y, loc.getY());
            }
        }
    }

    @Test
    @DisplayName("Стартовое число животных не больше заданного в Config")
    void startCountsAreRespected() {
        Map<SpeciesType, Integer> counts = island.countAnimals();
        assertEquals(SpeciesType.VALUES.length, counts.size(), "в статистике есть все виды");
        int total = 0;
        for (SpeciesType t : SpeciesType.VALUES) {
            assertTrue(counts.get(t) <= Config.startCount(t), "лишние животные вида " + t);
            if (Config.startCount(t) > 0) {
                assertTrue(counts.get(t) > 0, "вид " + t + " должен быть на острове");
            }
            total += counts.get(t);
        }
        assertTrue(total > 0);
    }

    @Test
    @DisplayName("Ни в одной клетке животных вида больше максимума (таблица 2)")
    void cellLimitsAreRespected() {
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                Location loc = island.getLocation(x, y);
                for (SpeciesType t : SpeciesType.VALUES) {
                    assertTrue(loc.count(t) <= t.getMaxPerCell());
                }
            }
        }
    }

    @Test
    @DisplayName("Растения есть, и в клетке их не больше максимума")
    void plantsAreWithinLimits() {
        assertTrue(island.countPlants() > 0);
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                int plants = island.getLocation(x, y).getPlants();
                assertTrue(plants >= 0 && plants <= Plant.MAX_PER_CELL);
            }
        }
    }

    @Test
    @DisplayName("countPlants равен сумме растений по всем клеткам")
    void countPlantsEqualsSum() {
        long sum = 0;
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                sum += island.getLocation(x, y).getPlants();
            }
        }
        assertEquals(sum, island.countPlants());
    }

    @Test
    @DisplayName("countAnimals равен сумме животных по всем клеткам")
    void countAnimalsEqualsSum() {
        int sum = 0;
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                sum += island.getLocation(x, y).snapshot().size();
            }
        }
        int counted = island.countAnimals().values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(sum, counted);
    }
}
