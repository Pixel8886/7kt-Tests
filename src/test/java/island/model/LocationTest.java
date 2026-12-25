package island.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static island.model.SpeciesType.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Location: клетка острова")
class LocationTest {

    private Location loc;

    @BeforeEach
    void setUp() {
        loc = new Location(3, 7);
    }

    @Test
    @DisplayName("Координаты и пустая клетка")
    void newLocationIsEmpty() {
        assertEquals(3, loc.getX());
        assertEquals(7, loc.getY());
        assertEquals(0, loc.getPlants());
        assertTrue(loc.snapshot().isEmpty());
        for (SpeciesType t : SpeciesType.VALUES) {
            assertEquals(0, loc.count(t));
        }
    }

    @Test
    @DisplayName("add и count считают животных по видам")
    void addAndCount() {
        loc.add(WOLF.create());
        loc.add(WOLF.create());
        loc.add(RABBIT.create());
        assertEquals(2, loc.count(WOLF));
        assertEquals(1, loc.count(RABBIT));
        assertEquals(0, loc.count(FOX));
    }

    @Test
    @DisplayName("remove удаляет животное; повторное удаление возвращает false")
    void remove() {
        Animal fox = FOX.create();
        loc.add(fox);
        assertTrue(loc.remove(fox));
        assertEquals(0, loc.count(FOX));
        assertFalse(loc.remove(fox), "второй раз удалить нельзя");
        assertFalse(loc.remove(WOLF.create()), "животного другого вида в клетке нет");
    }

    @Test
    @DisplayName("randomOf возвращает животное нужного вида или null")
    void randomOf() {
        assertNull(loc.randomOf(DEER));
        Animal deer = DEER.create();
        loc.add(deer);
        assertSame(deer, loc.randomOf(DEER));
        for (int i = 0; i < 20; i++) {
            loc.add(DEER.create());
        }
        for (int i = 0; i < 50; i++) {
            assertEquals(DEER, loc.randomOf(DEER).getType());
        }
    }

    @Test
    @DisplayName("snapshot возвращает копию: её изменение не влияет на клетку")
    void snapshotIsCopy() {
        loc.add(BEAR.create());
        loc.add(GOAT.create());
        List<Animal> copy = loc.snapshot();
        assertEquals(2, copy.size());
        copy.clear();
        assertEquals(1, loc.count(BEAR));
        assertEquals(1, loc.count(GOAT));
    }

    @Test
    @DisplayName("dominant: null для пустой клетки, иначе самый многочисленный вид")
    void dominant() {
        assertNull(loc.dominant());
        loc.add(WOLF.create());
        loc.add(MOUSE.create());
        loc.add(MOUSE.create());
        loc.add(MOUSE.create());
        assertEquals(MOUSE, loc.dominant());
    }

    @Test
    @DisplayName("Растения: рост ограничен максимумом клетки")
    void plantsAreCapped() {
        loc.growPlants(50);
        assertEquals(50, loc.getPlants());
        loc.growPlants(10_000);
        assertEquals(Plant.MAX_PER_CELL, loc.getPlants());
    }

    @Test
    @DisplayName("takePlants отдаёт не больше, чем есть")
    void takePlants() {
        loc.growPlants(30);
        assertEquals(10, loc.takePlants(10));
        assertEquals(20, loc.getPlants());
        assertEquals(20, loc.takePlants(100), "забрать можно только то, что есть");
        assertEquals(0, loc.getPlants());
        assertEquals(0, loc.takePlants(5));
    }

    @Test
    @DisplayName("lock и unlock можно вызывать повторно (замок реентерабельный)")
    void lockIsReentrant() {
        loc.lock();
        loc.lock();
        loc.unlock();
        loc.unlock();
        assertDoesNotThrow(() -> loc.add(FOX.create()));
    }
}
