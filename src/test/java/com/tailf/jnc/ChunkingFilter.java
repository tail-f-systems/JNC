package com.tailf.jnc;

import java.util.Arrays;

import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLFilterImpl;

/**
 * Delivers character data in pieces of a chosen size, so that tests do not
 * depend on how a particular SAX parser happens to split text.
 * <p>
 * Every piece is handed over in the middle of a larger array, which is
 * overwritten afterwards as a SAX parser is free to do.
 */
class ChunkingFilter extends XMLFilterImpl {

    private static final int PADDING = 3;

    private final int size;

    /** Number of characters events passed on. */
    int events;

    ChunkingFilter(XMLReader parent, int size) {
        super(parent);
        this.size = size;
    }

    /**
     * Makes a parser receive its character data in pieces of the given size.
     */
    static <P extends XMLParser> P chunked(P parser, int size) {
        parser.parser = new ChunkingFilter(parser.parser, size);
        return parser;
    }

    @Override
    public void characters(char[] ch, int start, int length)
            throws SAXException {
        for (int done = 0; done < length; done += size) {
            final int n = Math.min(size, length - done);
            final char[] buf = new char[n + 2 * PADDING];
            Arrays.fill(buf, '#');
            System.arraycopy(ch, start + done, buf, PADDING, n);
            events++;
            super.characters(buf, PADDING, n);
            Arrays.fill(buf, '!');
        }
    }
}
