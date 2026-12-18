package com.kittytalents.util;

import net.minecraft.network.chat.Component;

import java.util.AbstractList;
import java.util.function.Consumer;

/**
 * A write-only List over 26.x's tooltip Consumer, so tooltip code written as {@code tooltip.add(...)} keeps working.
 * Reading it back is not supported (nothing in Kitty Talents does).
 */
public final class TooltipList extends AbstractList<Component> {
    private final Consumer<Component> out;
    private int size;

    public TooltipList(Consumer<Component> out) {
        this.out = out;
    }

    @Override
    public boolean add(Component line) {
        out.accept(line);
        size++;
        return true;
    }

    @Override
    public Component get(int index) {
        throw new UnsupportedOperationException("tooltip lines are write-only");
    }

    @Override
    public int size() {
        return size;
    }
}
