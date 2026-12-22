package com.tailf.jnc;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Collects the character data of elements while a SAX parser builds an
 * {@link Element} tree.
 * <p>
 * A SAX parser may deliver the text of one element in any number of
 * <code>characters</code> events. Appending each of them to the element's
 * value as a <code>String</code> copies all the text received so far every
 * time, which takes time quadratic in the number of events. The text is
 * therefore kept here until the element is complete, and is made the
 * element's value in one step by {@link #flush(Element)}.
 * <p>
 * An instance belongs to one parse and is not thread safe.
 */
final class ElementTextBuffer {

    /** Text received for elements that have not been flushed yet. */
    private final Map<Element, StringBuilder> pending =
            new IdentityHashMap<Element, StringBuilder>();

    /**
     * Adds character data to the text of an element.
     *
     * @param elem The element that the text belongs to
     * @param ch Array holding the characters
     * @param start Position of the first character in the array
     * @param length Number of characters to use from the array
     */
    void append(Element elem, char[] ch, int start, int length) {
        StringBuilder text = pending.get(elem);
        if (text == null) {
            text = new StringBuilder(Math.max(length, 16));
            pending.put(elem, text);
        }
        text.append(ch, start, length);
    }

    /**
     * Appends the text collected for an element to its value. The value is
     * left as it is if no text was collected, so an element without any
     * character data keeps the value <code>null</code>.
     *
     * @param elem The element to set the value of
     */
    void flush(Element elem) {
        final StringBuilder text = pending.remove(elem);
        if (text != null) {
            setValue(elem, text);
        }
    }

    /**
     * Flushes every element that still has text collected for it.
     */
    void flushAll() {
        for (final Map.Entry<Element, StringBuilder> e : pending.entrySet()) {
            setValue(e.getKey(), e.getValue());
        }
        pending.clear();
    }

    private static void setValue(Element elem, StringBuilder text) {
        elem.value = elem.value == null ? text.toString()
                : elem.value + text.toString();
    }
}
