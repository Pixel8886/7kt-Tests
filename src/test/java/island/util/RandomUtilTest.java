package island.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RandomUtil: потокобезопасный random")
class RandomUtilTest {

    @Test
    @DisplayName("nextInt возвращает число в границах включительно")
    void nextIntInRange() {
        boolean sawMin = false;
        boolean sawMax = false;
        for (int i = 0; i < 2000; i++) {
            int value = RandomUtil.nextInt(3, 6);
            assertTrue(value >= 3 && value <= 6);
            sawMin |= value == 3;
            sawMax |= value == 6;
        }
        assertTrue(sawMin && sawMax, "обе границы достижимы");
    }

    @Test
    @DisplayName("nextInt(5, 5) всегда 5")
    void singleValueRange() {
        for (int i = 0; i < 100; i++) {
            assertEquals(5, RandomUtil.nextInt(5, 5));
        }
    }

    @Test
    @DisplayName("chance(0) никогда не срабатывает, chance(100) всегда")
    void chanceBounds() {
        for (int i = 0; i < 1000; i++) {
            assertFalse(RandomUtil.chance(0));
            assertTrue(RandomUtil.chance(100));
        }
    }

    @Test
    @DisplayName("chance(50) срабатывает примерно в половине случаев")
    void chanceIsRoughlyFair() {
        int hits = 0;
        for (int i = 0; i < 10_000; i++) {
            if (RandomUtil.chance(50)) {
                hits++;
            }
        }
        assertTrue(hits > 4500 && hits < 5500, "hits = " + hits);
    }

    @Test
    @DisplayName("Работает из нескольких потоков одновременно")
    void worksInManyThreads() throws InterruptedException {
        Thread[] threads = new Thread[8];
        boolean[] ok = new boolean[threads.length];
        for (int t = 0; t < threads.length; t++) {
            final int index = t;
            threads[t] = new Thread(() -> {
                boolean good = true;
                for (int i = 0; i < 5000; i++) {
                    int v = RandomUtil.nextInt(0, 9);
                    good &= v >= 0 && v <= 9;
                }
                ok[index] = good;
            });
            threads[t].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        for (boolean b : ok) {
            assertTrue(b);
        }
    }
}
