package com.iplayads.adnet.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

public class AdRotationTest {
    @Test
    public void shufflesEveryRoundWithoutRepeatingAdjacentAds() {
        Set<String> expected = new HashSet<>(Arrays.asList("a", "b", "c"));
        Set<String> round = new HashSet<>();
        AdRotation<String> rotation = new AdRotation<>(value -> value, new Random(7));
        rotation.setItems(Arrays.asList("a", "b", "c"));
        String previous = null;

        for (int i = 0; i < 30; i++) {
            String current = rotation.next();
            assertFalse(current.equals(previous));
            round.add(current);
            if (round.size() == expected.size()) {
                assertEquals(expected, round);
                round.clear();
            }
            previous = current;
        }
    }

    @Test
    public void singleAdRemainsAvailableWithoutReordering() {
        AdRotation<String> rotation = new AdRotation<>(value -> value, new Random(7));
        rotation.setItems(Arrays.asList("only"));

        assertFalse(rotation.hasMultipleItems());
        assertEquals("only", rotation.next());
        assertEquals("only", rotation.next());
    }

    @Test
    public void twoAdsAlternateAcrossContinuousLoops() {
        AdRotation<String> rotation = new AdRotation<>(value -> value, new Random(7));
        rotation.setItems(Arrays.asList("a", "b"));
        String previous = null;

        for (int i = 0; i < 30; i++) {
            String current = rotation.next();
            assertFalse(current.equals(previous));
            previous = current;
        }
    }

    @Test
    public void fiveAdsVisitEveryAdBeforeRepeatingAcrossLoops() {
        Set<String> expected = new HashSet<>(Arrays.asList("a", "b", "c", "d", "e"));
        Set<String> round = new HashSet<>();
        AdRotation<String> rotation = new AdRotation<>(value -> value, new Random(7));
        rotation.setItems(Arrays.asList("a", "b", "c", "d", "e"));
        String previous = null;

        for (int i = 0; i < 50; i++) {
            String current = rotation.next();
            assertFalse(current.equals(previous));
            round.add(current);
            if (round.size() == expected.size()) {
                assertEquals(expected, round);
                round.clear();
            }
            previous = current;
        }
    }

    @Test
    public void emptyInventoryReturnsNoAd() {
        AdRotation<String> rotation = new AdRotation<>(value -> value, new Random(7));
        rotation.setItems(Arrays.asList());

        assertFalse(rotation.hasMultipleItems());
        assertNull(rotation.next());
    }
}
