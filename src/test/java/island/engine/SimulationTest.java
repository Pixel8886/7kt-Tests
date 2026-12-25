package island.engine;

import island.config.Config;
import island.model.Animal;
import island.model.Island;
import island.model.Location;
import island.model.SpeciesType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты Simulation. Основные шаги (рост растений, жизненный цикл, перемещение)
 * в классе private, поэтому вызываем их через reflection, а запуск по расписанию проверяем отдельно.
 */
@DisplayName("Simulation: такты, потоки, перемещение, остановка")
class SimulationTest {

    private static Object call(Simulation sim, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = Simulation.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        try {
            return method.invoke(sim, args);
        } catch (InvocationTargetException e) {
            throw (Exception) e.getCause();
        }
    }

    private static void forEachLocation(Island island, java.util.function.Consumer<Location> action) {
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                action.accept(island.getLocation(x, y));
            }
        }
    }

    /** Сколько раз животное найдено на острове (должно быть ровно 1, пока оно живо). */
    private static int occurrences(Island island, Animal animal) {
        int[] found = {0};
        forEachLocation(island, loc -> {
            if (loc.snapshot().contains(animal)) {
                found[0]++;
            }
        });
        return found[0];
    }

    @Test
    @DisplayName("Новая симуляция: остров создан, такт 0, не запущена")
    void newSimulation() {
        Simulation sim = new Simulation();
        assertNotNull(sim.getIsland());
        assertEquals(0, sim.getTick());
        assertFalse(sim.isRunning());
    }

    @Test
    @DisplayName("start() запускает такты по расписанию, stop() останавливает")
    void startAndStop() throws Exception {
        Simulation sim = new Simulation();
        sim.start();
        assertTrue(sim.isRunning());

        long deadline = System.currentTimeMillis() + 10 * Config.TICK_MILLIS + 5000;
        while (sim.getTick() < 1 && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        assertTrue(sim.getTick() >= 1, "хотя бы один такт должен пройти");
        Thread.sleep(Config.TICK_MILLIS * 6 / 10);   // дождаться задания со статистикой

        sim.stop();
        assertFalse(sim.isRunning());
        assertTimeoutPreemptively(Duration.ofSeconds(3), sim::awaitFinish);
    }

    @Test
    @DisplayName("growPlants: растений на острове становится больше")
    void growPlantsIncreasesPlants() throws Exception {
        Simulation sim = new Simulation();
        long before = sim.getIsland().countPlants();
        call(sim, "growPlants", new Class<?>[0]);
        assertTrue(sim.getIsland().countPlants() > before);
        forEachLocation(sim.getIsland(),
                loc -> assertTrue(loc.getPlants() <= island.model.Plant.MAX_PER_CELL));
    }

    @Test
    @DisplayName("Жизненный цикл: такт растёт, все животные походили ровно один раз")
    void lifeCycleProcessesEveryAnimal() throws Exception {
        Simulation sim = new Simulation();
        try {
            call(sim, "animalsLifeCycle", new Class<?>[0]);
            assertEquals(1, sim.getTick());
            checkInvariants(sim.getIsland(), 1);

            call(sim, "animalsLifeCycle", new Class<?>[0]);
            assertEquals(2, sim.getTick());
            checkInvariants(sim.getIsland(), 2);
        } finally {
            sim.stop();
        }
    }

    private void checkInvariants(Island island, int tick) {
        forEachLocation(island, loc -> {
            for (SpeciesType t : SpeciesType.VALUES) {
                assertTrue(loc.count(t) <= t.getMaxPerCell(), "превышен лимит " + t);
            }
            for (Animal a : loc.snapshot()) {
                assertTrue(a.isAlive(), "мёртвое животное осталось в клетке");
                assertEquals(tick, a.getLastTick(), "животное не обработано в этом такте");
            }
        });
    }

    @Test
    @DisplayName("move: животное остаётся на острове ровно в одном экземпляре")
    void moveKeepsAnimalOnIsland() throws Exception {
        Simulation sim = new Simulation();
        Island island = sim.getIsland();
        Location start = island.getLocation(island.getWidth() / 2, island.getHeight() / 2);
        Animal horse = SpeciesType.HORSE.create();
        start.add(horse);

        Location current = start;
        for (int i = 0; i < 60; i++) {
            call(sim, "move", new Class<?>[]{Animal.class, Location.class}, horse, current);
            // находим, где лошадь сейчас, чтобы следующий шаг делать уже оттуда
            for (int x = 0; x < island.getWidth(); x++) {
                for (int y = 0; y < island.getHeight(); y++) {
                    if (island.getLocation(x, y).snapshot().contains(horse)) {
                        current = island.getLocation(x, y);
                    }
                }
            }
        }
        assertEquals(1, occurrences(island, horse));
        assertTrue(horse.isAlive());
    }

    @Test
    @DisplayName("move: мёртвое животное обратно на остров не возвращается")
    void moveIgnoresDeadAnimal() throws Exception {
        Simulation sim = new Simulation();
        Island island = sim.getIsland();
        Location loc = island.getLocation(2, 2);
        Animal deer = SpeciesType.DEER.create();
        loc.add(deer);
        deer.die(loc);
        call(sim, "move", new Class<?>[]{Animal.class, Location.class}, deer, loc);
        assertEquals(0, occurrences(island, deer));
    }

    @Test
    @DisplayName("move: если в целевой клетке нет места, животное возвращается назад")
    void moveReturnsWhenTargetIsFull() throws Exception {
        Simulation sim = new Simulation();
        Island island = sim.getIsland();
        // забиваем буйволами весь остров до максимума, так что идти некуда
        forEachLocation(island, loc -> {
            while (loc.count(SpeciesType.BUFFALO) < SpeciesType.BUFFALO.getMaxPerCell()) {
                loc.add(SpeciesType.BUFFALO.create());
            }
        });
        Location from = island.getLocation(3, 3);
        Animal buffalo = from.randomOf(SpeciesType.BUFFALO);
        for (int i = 0; i < 60; i++) {
            call(sim, "move", new Class<?>[]{Animal.class, Location.class}, buffalo, from);
        }
        assertTrue(from.snapshot().contains(buffalo), "буйвол должен остаться в своей клетке");
        assertEquals(SpeciesType.BUFFALO.getMaxPerCell(), from.count(SpeciesType.BUFFALO));
    }

    @Test
    @DisplayName("Когда все животные вымерли, симуляция останавливается сама")
    void stopsWhenAllAnimalsAreDead() throws Exception {
        Simulation sim = new Simulation();
        forEachLocation(sim.getIsland(), loc -> {
            for (Animal a : loc.snapshot()) {
                loc.remove(a);
            }
        });
        call(sim, "printStatistics", new Class<?>[0]);
        assertFalse(sim.isRunning());
        assertTimeoutPreemptively(Duration.ofSeconds(3), sim::awaitFinish);
    }

    @Test
    @DisplayName("Статистика печатается без ошибок, пока животные живы")
    void printStatisticsWhileAlive() throws Exception {
        Simulation sim = new Simulation();
        assertDoesNotThrow(() -> call(sim, "printStatistics", new Class<?>[0]));
        sim.stop();
    }

    @Test
    @DisplayName("awaitFinish корректно реагирует на прерывание потока")
    void awaitFinishIsInterruptible() {
        Simulation sim = new Simulation();
        Thread.currentThread().interrupt();
        sim.awaitFinish();
        assertTrue(Thread.interrupted(), "флаг прерывания должен сохраниться");
        sim.stop();
    }

    @Test
    @DisplayName("Жизненный цикл корректно реагирует на прерывание потока")
    void lifeCycleIsInterruptible() throws Exception {
        Simulation sim = new Simulation();
        try {
            Thread.currentThread().interrupt();
            call(sim, "animalsLifeCycle", new Class<?>[0]);
            assertTrue(Thread.interrupted(), "флаг прерывания должен сохраниться");
        } finally {
            sim.stop();
        }
    }
}
