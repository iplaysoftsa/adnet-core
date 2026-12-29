package com.iplayads.adnet.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

final class AdRotation<T> {
    private final Function<T, String> keySelector;
    private final Random random;
    private final List<T> items = new ArrayList<>();
    private int nextIndex;
    private String lastKey;

    AdRotation(Function<T, String> keySelector) {
        this(keySelector, new Random());
    }

    AdRotation(Function<T, String> keySelector, Random random) {
        this.keySelector = keySelector;
        this.random = random;
    }

    void setItems(List<T> newItems) {
        items.clear();
        items.addAll(newItems);
        shuffle();
    }

    boolean hasMultipleItems() {
        return items.size() > 1;
    }

    T next() {
        if (items.isEmpty()) return null;
        if (nextIndex >= items.size()) shuffle();
        T item = items.get(nextIndex++);
        lastKey = keySelector.apply(item);
        return item;
    }

    private void shuffle() {
        Collections.shuffle(items, random);
        if (items.size() > 1 && lastKey != null
                && lastKey.equals(keySelector.apply(items.get(0)))) {
            Collections.swap(items, 0, 1);
        }
        nextIndex = 0;
    }
}
