package com.meridiatrack.parcel;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Générateur aléatoire : « MT » suivi de 10 chiffres.
 */
@Component
public class RandomTrackingNumberGenerator implements TrackingNumberGenerator {

    private static final long UPPER_BOUND = 10_000_000_000L;

    private final Random random;

    /** Constructeur utilisé par Spring (et en production) : source d'aléa {@link SecureRandom}. */
    @Autowired
    public RandomTrackingNumberGenerator() {
        this(new SecureRandom());
    }

    /** Constructeur réservé aux tests : permet d'injecter un {@link Random} à graine fixe. */
    RandomTrackingNumberGenerator(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public String generate() {
        return String.format("MT%010d", random.nextLong(UPPER_BOUND));
    }
}
