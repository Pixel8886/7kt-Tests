package island.model;

import island.ExcelTables;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SpeciesType и Plant: виды животных и таблица 2")
class SpeciesTypeTest {

    @Test
    @DisplayName("Параметры всех видов совпадают с таблицей 2 из Excel")
    void parametersMatchExcelTable() {
        for (SpeciesType t : SpeciesType.VALUES) {
            double[] row = ExcelTables.PARAMS[t.ordinal()];
            assertEquals(row[0], t.getWeight(), 1e-9, "вес " + t);
            assertEquals((int) row[1], t.getMaxPerCell(), "максимум на клетке " + t);
            assertEquals((int) row[2], t.getSpeed(), "скорость " + t);
            assertEquals(row[3], t.getFoodNeeded(), 1e-9, "еда " + t);
        }
    }

    @Test
    @DisplayName("Растения: вес 1 кг, максимум 200 на клетке (таблица 2)")
    void plantConstants() {
        assertEquals(1, Plant.WEIGHT, 1e-9);
        assertEquals(200, Plant.MAX_PER_CELL);
        assertFalse(Plant.EMOJI.isBlank());
    }

    @Test
    @DisplayName("Видов ровно 15: 5 хищников и 10 травоядных")
    void fifteenSpecies() {
        assertEquals(15, SpeciesType.VALUES.length);
        int predators = 0;
        int herbivores = 0;
        for (SpeciesType t : SpeciesType.VALUES) {
            Animal animal = t.create();
            if (animal instanceof Predator) {
                predators++;
            } else if (animal instanceof Herbivore) {
                herbivores++;
            }
        }
        assertEquals(5, predators);
        assertEquals(10, herbivores);
    }

    @Test
    @DisplayName("create() создаёт новое животное нужного вида")
    void createReturnsNewAnimalOfSameType() {
        for (SpeciesType t : SpeciesType.VALUES) {
            Animal a = t.create();
            Animal b = t.create();
            assertEquals(t, a.getType());
            assertNotSame(a, b, "каждый вызов создаёт новый объект");
            assertTrue(a.isAlive());
        }
    }

    @Test
    @DisplayName("Первые пять видов хищники, остальные травоядные")
    void predatorsComeFirst() {
        assertInstanceOf(Predator.class, SpeciesType.WOLF.create());
        assertInstanceOf(Predator.class, SpeciesType.EAGLE.create());
        assertInstanceOf(Herbivore.class, SpeciesType.HORSE.create());
        assertInstanceOf(Herbivore.class, SpeciesType.DUCK.create());
        assertInstanceOf(Herbivore.class, SpeciesType.CATERPILLAR.create());
    }

    @Test
    @DisplayName("У каждого вида есть уникальное эмодзи и название")
    void emojiAndTitleAreUnique() {
        Set<String> emojis = new HashSet<>();
        Set<String> titles = new HashSet<>();
        for (SpeciesType t : SpeciesType.VALUES) {
            assertFalse(t.getEmoji().isBlank());
            assertFalse(t.getTitle().isBlank());
            emojis.add(t.getEmoji());
            titles.add(t.getTitle());
        }
        assertEquals(15, emojis.size());
        assertEquals(15, titles.size());
    }
}
