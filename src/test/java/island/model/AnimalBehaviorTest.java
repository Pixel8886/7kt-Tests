package island.model;

import island.config.Config;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static island.model.SpeciesType.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Animal, Predator, Herbivore: еда, голод, размножение, движение")
class AnimalBehaviorTest {

    private static final int TRIALS = 300;

    private static Location emptyLocation() {
        return new Location(0, 0);
    }

    @Nested
    @DisplayName("Питание травоядных (растения)")
    class HerbivoreEating {

        @Test
        @DisplayName("Лошадь съедает растения до насыщения (вероятность 100%)")
        void horseEatsPlants() {
            Location loc = emptyLocation();
            loc.growPlants(200);
            Animal horse = HORSE.create();
            loc.add(horse);
            horse.eat(loc);
            // стартовое насыщение 50% от 60 кг, значит, не хватает 30 кг = 30 растений
            assertEquals(170, loc.getPlants());
        }

        @Test
        @DisplayName("Сытое животное больше не ест")
        void fullAnimalStopsEating() {
            Location loc = emptyLocation();
            loc.growPlants(200);
            Animal horse = HORSE.create();
            loc.add(horse);
            horse.eat(loc);
            horse.eat(loc);
            assertEquals(170, loc.getPlants(), "второй раз есть не нужно");
        }

        @Test
        @DisplayName("Если растений нет, ничего не происходит")
        void noPlantsNoEating() {
            Location loc = emptyLocation();
            Animal horse = HORSE.create();
            loc.add(horse);
            assertDoesNotThrow(() -> horse.eat(loc));
            assertEquals(0, loc.getPlants());
        }

        @Test
        @DisplayName("Мышь съедает одно растение, хотя ей нужно 0,01 кг")
        void mouseEatsOnePlant() {
            Location loc = emptyLocation();
            loc.growPlants(100);
            Animal mouse = MOUSE.create();
            loc.add(mouse);
            mouse.eat(loc);
            assertEquals(99, loc.getPlants());
        }

        @Test
        @DisplayName("Гусеница не нуждается в еде и растения не трогает")
        void caterpillarNeedsNoFood() {
            Location loc = emptyLocation();
            loc.growPlants(100);
            Animal caterpillar = CATERPILLAR.create();
            loc.add(caterpillar);
            caterpillar.eat(loc);
            assertEquals(100, loc.getPlants());
        }

        @Test
        @DisplayName("Хищник растения не ест")
        void predatorIgnoresPlants() {
            Location loc = emptyLocation();
            loc.growPlants(100);
            Animal eagle = EAGLE.create();
            loc.add(eagle);
            eagle.eat(loc);
            assertEquals(100, loc.getPlants());
        }
    }

    @Nested
    @DisplayName("Питание хищников (таблица 1)")
    class PredatorEating {

        private int countEaten(SpeciesType predator, SpeciesType prey) {
            int eaten = 0;
            for (int i = 0; i < TRIALS; i++) {
                Location loc = emptyLocation();
                Animal hunter = predator.create();
                Animal victim = prey.create();
                loc.add(hunter);
                loc.add(victim);
                hunter.eat(loc);
                if (!victim.isAlive()) {
                    eaten++;
                    assertEquals(0, loc.count(prey), "съеденное животное удаляется из клетки");
                }
            }
            return eaten;
        }

        @Test
        @DisplayName("Волк ест кролика (60% за попытку, попыток несколько)")
        void wolfEatsRabbit() {
            assertTrue(countEaten(WOLF, RABBIT) > TRIALS * 0.8);
        }

        @Test
        @DisplayName("Волк не ест удава и медведя (вероятность 0%)")
        void wolfNeverEatsBoa() {
            assertEquals(0, countEaten(WOLF, BOA));
            assertEquals(0, countEaten(WOLF, BEAR));
        }

        @Test
        @DisplayName("Утка ест гусеницу, а мышь утку не ест")
        void duckEatsCaterpillar() {
            assertTrue(countEaten(DUCK, CATERPILLAR) > TRIALS * 0.8);
            assertEquals(0, countEaten(MOUSE, DUCK));
        }

        @Test
        @DisplayName("Кабан ест мышей, а лошадь животных не ест")
        void boarEatsMouse() {
            assertTrue(countEaten(BOAR, MOUSE) > 0);
            assertEquals(0, countEaten(HORSE, RABBIT));
        }

        @Test
        @DisplayName("Животное не съедает само себя")
        void doesNotEatItself() {
            Location loc = emptyLocation();
            Animal wolf = WOLF.create();
            loc.add(wolf);
            for (int i = 0; i < 50; i++) {
                wolf.eat(loc);
            }
            assertTrue(wolf.isAlive());
            assertEquals(1, loc.count(WOLF));
        }
    }

    @Nested
    @DisplayName("Голод и смерть")
    class HungerAndDeath {

        @Test
        @DisplayName("Без еды волк умирает и удаляется из клетки")
        void wolfStarvesToDeath() {
            Location loc = emptyLocation();
            Animal wolf = WOLF.create();
            loc.add(wolf);
            for (int i = 0; i < 20 && wolf.isAlive(); i++) {
                wolf.starve(loc);
            }
            assertFalse(wolf.isAlive());
            assertEquals(0, loc.count(WOLF));
        }

        @Test
        @DisplayName("Гусеница не голодает (ей не нужна еда)")
        void caterpillarNeverStarves() {
            Location loc = emptyLocation();
            Animal caterpillar = CATERPILLAR.create();
            loc.add(caterpillar);
            for (int i = 0; i < 100; i++) {
                caterpillar.starve(loc);
            }
            assertTrue(caterpillar.isAlive());
            assertEquals(1, loc.count(CATERPILLAR));
        }

        @Test
        @DisplayName("die() помечает животное мёртвым и убирает из клетки")
        void dieRemovesAnimal() {
            Location loc = emptyLocation();
            Animal bear = BEAR.create();
            loc.add(bear);
            bear.die(loc);
            assertFalse(bear.isAlive());
            assertEquals(0, loc.count(BEAR));
        }

        @Test
        @DisplayName("Номер такта хранится в животном")
        void lastTick() {
            Animal fox = FOX.create();
            assertEquals(-1, fox.getLastTick());
            fox.setLastTick(7);
            assertEquals(7, fox.getLastTick());
        }
    }

    @Nested
    @DisplayName("Размножение")
    class Reproduction {

        @Test
        @DisplayName("Пара кроликов даёт потомство; детёныши не ходят в тот же такт")
        void pairReproduces() {
            Location loc = emptyLocation();
            Animal a = RABBIT.create();
            Animal b = RABBIT.create();
            loc.add(a);
            loc.add(b);
            for (int i = 0; i < 3000; i++) {
                a.reproduce(loc, 5);
            }
            assertTrue(loc.count(RABBIT) > 2, "должны появиться детёныши");
            for (Animal animal : loc.snapshot()) {
                if (animal != a && animal != b) {
                    assertEquals(5, animal.getLastTick(), "детёныш помечен текущим тактом");
                }
            }
        }

        @Test
        @DisplayName("Одинокое животное не размножается")
        void singleAnimalDoesNotReproduce() {
            Location loc = emptyLocation();
            Animal wolf = WOLF.create();
            loc.add(wolf);
            for (int i = 0; i < 2000; i++) {
                wolf.reproduce(loc, 1);
            }
            assertEquals(1, loc.count(WOLF));
        }

        @Test
        @DisplayName("Число животных вида в клетке не превышает максимум")
        void respectsCellLimit() {
            Location loc = emptyLocation();
            for (int i = 0; i < BUFFALO.getMaxPerCell(); i++) {
                loc.add(BUFFALO.create());
            }
            Animal buffalo = loc.randomOf(BUFFALO);
            for (int i = 0; i < 2000; i++) {
                buffalo.reproduce(loc, 1);
            }
            assertEquals(BUFFALO.getMaxPerCell(), loc.count(BUFFALO));
        }

        @Test
        @DisplayName("Голодные животные не размножаются")
        void hungryAnimalsDoNotReproduce() {
            Location loc = emptyLocation();
            Animal a = WOLF.create();
            Animal b = WOLF.create();
            loc.add(a);
            loc.add(b);
            a.starve(loc);
            b.starve(loc);
            for (int i = 0; i < 2000; i++) {
                a.reproduce(loc, 1);
                b.reproduce(loc, 1);
            }
            assertEquals(2, loc.count(WOLF));
        }

        @Test
        @DisplayName("Размер потомства соответствует Config.litter")
        void litterSize() {
            Location loc = emptyLocation();
            Animal a = MOUSE.create();
            loc.add(a);
            loc.add(MOUSE.create());
            int before = 2;
            int guard = 0;
            while (loc.count(MOUSE) == before && guard++ < 10_000) {
                a.reproduce(loc, 1);
            }
            assertEquals(before + Config.litter(MOUSE), loc.count(MOUSE));
        }
    }

    @Nested
    @DisplayName("Движение")
    class Movement {

        @Test
        @DisplayName("Смещение не больше скорости вида (таблица 2)")
        void directionWithinSpeed() {
            for (SpeciesType t : SpeciesType.VALUES) {
                Animal animal = t.create();
                for (int i = 0; i < 500; i++) {
                    int[] d = animal.chooseDirection();
                    assertEquals(2, d.length);
                    assertTrue(Math.abs(d[0]) + Math.abs(d[1]) <= t.getSpeed(), t + " ушёл дальше скорости");
                }
            }
        }

        @Test
        @DisplayName("Гусеница (скорость 0) стоит на месте")
        void caterpillarDoesNotMove() {
            Animal caterpillar = CATERPILLAR.create();
            for (int i = 0; i < 200; i++) {
                int[] d = caterpillar.chooseDirection();
                assertEquals(0, d[0]);
                assertEquals(0, d[1]);
            }
        }

        @Test
        @DisplayName("Быстрая лошадь действительно двигается")
        void horseMoves() {
            Animal horse = HORSE.create();
            boolean moved = false;
            for (int i = 0; i < 500 && !moved; i++) {
                int[] d = horse.chooseDirection();
                moved = d[0] != 0 || d[1] != 0;
            }
            assertTrue(moved);
        }
    }
}
