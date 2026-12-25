package island.util;

import java.util.concurrent.ThreadLocalRandom;

/** Многопоточный random (ThreadLocalRandom) в одном месте. */
public final class RandomUtil {

    private RandomUtil() {
    }

    /** Случайное число от min до max включительно. */
    public static int nextInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    /** true с вероятностью percent процентов. */
    public static boolean chance(int percent) {
        return ThreadLocalRandom.current().nextInt(100) < percent;
    }
}
