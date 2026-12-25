package island.config;

import island.ExcelTables;
import island.model.SpeciesType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static island.model.SpeciesType.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Config: настройки и таблица 1 (кто кого ест)")
class ConfigTest {

    @Test
    @DisplayName("Вся таблица 1 в Config совпадает с таблицей из Excel")
    void eatMatrixMatchesExcelTable() {
        for (SpeciesType eater : SpeciesType.VALUES) {
            for (SpeciesType prey : SpeciesType.VALUES) {
                assertEquals(ExcelTables.EAT_CHANCE[eater.ordinal()][prey.ordinal()],
                        Config.eatChance(eater, prey), eater + " -> " + prey);
            }
            assertEquals(ExcelTables.EAT_CHANCE[eater.ordinal()][SpeciesType.VALUES.length],
                    Config.plantEatChance(eater), eater + " -> растения");
        }
    }

    @Test
    @DisplayName("Примеры из ТЗ: волк съедает кролика с вероятностью 60%")
    void wolfEatsRabbit() {
        assertEquals(60, Config.eatChance(WOLF, RABBIT));
        assertEquals(0, Config.eatChance(WOLF, BOA));
        assertEquals(90, Config.eatChance(DUCK, CATERPILLAR));
    }

    @Test
    @DisplayName("Вероятности лежат в пределах 0..100, животное не ест само себя")
    void chancesAreValid() {
        for (SpeciesType a : SpeciesType.VALUES) {
            assertEquals(0, Config.eatChance(a, a), a + " не должен есть свой вид");
            assertTrue(Config.plantEatChance(a) >= 0 && Config.plantEatChance(a) <= 100);
            for (SpeciesType b : SpeciesType.VALUES) {
                int chance = Config.eatChance(a, b);
                assertTrue(chance >= 0 && chance <= 100, a + " -> " + b + " = " + chance);
            }
        }
    }

    @Test
    @DisplayName("Хищники не едят растения, травоядные едят")
    void plantsAreEatenOnlyByHerbivores() {
        assertEquals(0, Config.plantEatChance(WOLF));
        assertEquals(0, Config.plantEatChance(EAGLE));
        assertEquals(100, Config.plantEatChance(HORSE));
        assertEquals(100, Config.plantEatChance(CATERPILLAR));
    }

    @Test
    @DisplayName("Для каждого вида заданы приплод (>0) и стартовая численность (>=0)")
    void litterAndStartCountAreSet() {
        for (SpeciesType type : SpeciesType.VALUES) {
            assertTrue(Config.litter(type) > 0, "приплод " + type);
            assertTrue(Config.startCount(type) >= 0, "старт " + type);
        }
    }

    @Test
    @DisplayName("Основные параметры симуляции корректны")
    void basicParametersAreSane() {
        assertTrue(Config.WIDTH > 0 && Config.HEIGHT > 0);
        assertTrue(Config.TICK_MILLIS > 0);
        assertTrue(Config.HUNGER_RATE > 0 && Config.HUNGER_RATE <= 1);
        assertTrue(Config.START_SATIETY > 0 && Config.START_SATIETY <= 1);
        assertTrue(Config.REPRODUCE_CHANCE >= 0 && Config.REPRODUCE_CHANCE <= 100);
        assertTrue(Config.EAT_ATTEMPTS > 0);
    }
}
