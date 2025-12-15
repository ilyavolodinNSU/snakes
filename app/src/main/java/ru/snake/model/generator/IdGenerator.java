package ru.snake.model.generator;

import java.security.SecureRandom;
import java.util.concurrent.atomic.AtomicInteger;

import static java.lang.Math.abs;

public class IdGenerator {
    //генератор ID
    private static final SecureRandom random = new SecureRandom();

    private static final AtomicInteger counter2 = new AtomicInteger(1);
    private static final AtomicInteger counter3 = new AtomicInteger(1);

    public static long newId() {
        int id;
        do {
            id = abs(random.nextInt());
        } while (id == 0);
        return id;
    }

    public static synchronized long newSec() {
        return counter2.getAndIncrement();
    }

    public static synchronized long newState() {
        return counter3.getAndIncrement();
    }

    public static synchronized void setState(long state) {
        counter3.set((int) state);
    }
}
