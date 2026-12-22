package com.tailf.jnc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Collections;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.tailf.jnc.textmodel.Box;
import com.tailf.jnc.textmodel.Inner;

public class YangXMLParserTest {

    private static final String NC = "urn:ietf:params:xml:ns:netconf:base:1.0";

    @Before
    public void setUp() {
        YangElement.setPackage(Box.NAMESPACE, Box.PACKAGE);
    }

    @After
    public void tearDown() {
        YangElement.removePackage(Box.NAMESPACE);
        RevisionInfo.enableNewerRevisionSupport();
    }

    /** Wraps the content of a box in a NETCONF reply. */
    private static String reply(String boxContent) {
        return "<rpc-reply xmlns=\"" + NC + "\" message-id=\"1\"><data>"
                + "<box xmlns=\"" + Box.NAMESPACE + "\">" + boxContent
                + "</box></data></rpc-reply>";
    }

    private static Box box(Element reply) {
        assertEquals("rpc-reply", reply.name);
        assertFalse("the reply is not data model aware",
                reply instanceof YangElement);
        return (Box) reply.getChild("data").getChild("box");
    }

    @Test
    public void testKnownLeafIsSetOnceWithTheWholeText() throws Exception {
        final String text = TextSamples.configText(20000);
        final Box box = box(new YangXMLParser().parse(reply("<label>L</label>"
                + "<config-text>" + TextSamples.escape(text)
                + "</config-text>")));
        assertEquals(Collections.singletonList(text), box.configTextCalls);
        final Element leaf = box.getChild("config-text");
        assertTrue(leaf instanceof Leaf);
        assertTrue(leaf.value instanceof YangString);
        assertEquals(text, leaf.value.toString());
        assertEquals("L", box.getChild("label").value.toString());
    }

    @Test
    public void testKnownLeafSplitIntoPiecesOfAnySize() throws Exception {
        final String text = TextSamples.configText(60);
        for (final int size : new int[] { 1, 2, 3, 7, 64, 1000, 100000 }) {
            final Box box = box(ChunkingFilter.chunked(new YangXMLParser(),
                    size).parse(reply("\n <config-text>"
                            + TextSamples.escape(text)
                            + "</config-text>\n <label>after</label>\n")));
            assertEquals(Collections.singletonList(text),
                    box.configTextCalls);
            assertEquals("after", box.getChild("label").value.toString());
            assertNull("blank space between leaves is not kept", box.value);
        }
    }

    @Test
    public void testKnownLeafWithoutTextIsSetToEmptyString() throws Exception {
        final Box box = box(new YangXMLParser().parse(reply(
                "<config-text/><label></label>")));
        assertEquals(Collections.singletonList(""), box.configTextCalls);
        assertEquals("", box.getChild("label").value.toString());
    }

    @Test
    public void testKnownContainersAndTheirLeaves() throws Exception {
        final Box box = box(ChunkingFilter.chunked(new YangXMLParser(), 1)
                .parse(reply("\n <label> one </label>\n <inner>\n"
                        + "  <note>two\nlines</note>\n </inner>\n")));
        assertEquals(" one ", box.getChild("label").value.toString());
        final Element inner = box.getChild("inner");
        assertTrue(inner instanceof Inner);
        assertNull(inner.value);
        assertEquals("two\nlines", inner.getChild("note").value.toString());
        assertNull(box.value);
        assertEquals(2, box.getChildren().size());
    }

    @Test
    public void testTextOfKnownElementWithoutChildrenIsKept()
            throws Exception {
        final Box box = box(ChunkingFilter.chunked(new YangXMLParser(), 1)
                .parse(reply("  \n ")));
        assertEquals("  \n ", box.value);
    }

    @Test
    public void testLeafValueIsStillValidated() throws Exception {
        final Box good = box(new YangXMLParser().parse(reply(
                "<limited>200</limited>")));
        assertEquals(new YangUInt8(200), good.getChild("limited").value);

        // With support for newer revisions, a value that the type does not
        // accept is kept as the text of a plain element.
        final Box lenient = box(ChunkingFilter.chunked(new YangXMLParser(),
                1).parse(reply("<limited>300</limited>")));
        final Element limited = lenient.getChild("limited");
        assertFalse(limited instanceof Leaf);
        assertEquals("300", limited.value);

        RevisionInfo.disableNewerRevisionSupport();
        try {
            ChunkingFilter.chunked(new YangXMLParser(), 1).parse(reply(
                    "<limited>300</limited>"));
            fail("expected the value to be rejected");
        } catch (final JNCException e) {
            assertEquals(JNCException.PARSER_ERROR, e.errorCode);
        }
    }

    @Test
    public void testUnknownSubtreeInsideKnownElement() throws Exception {
        final String text = TextSamples.configText(60);
        final Box box = box(ChunkingFilter.chunked(new YangXMLParser(), 5)
                .parse(reply("<label>first</label>"
                        + "<future kind=\"new\">\n <x>" + TextSamples.escape(text)
                        + "</x>\n <y>a<z/>b</y>\n <w/>\n</future>"
                        + "<config-text>last</config-text>")));
        final Element future = box.getChild("future");
        assertFalse(future instanceof YangElement);
        assertEquals("new", future.getAttrValue("kind"));
        assertNull(future.value);
        assertEquals(text, future.getChild("x").value);
        assertNull("mixed content is not kept", future.getChild("y").value);
        assertNull(future.getChild("y").getChild("z").value);
        assertNull(future.getChild("w").value);
        // the parser is data model aware again after the unknown subtree
        assertEquals("first", box.getChild("label").value.toString());
        assertEquals(Collections.singletonList("last"), box.configTextCalls);
    }

    @Test
    public void testElementsOfUnknownNamespace() throws Exception {
        final String text = TextSamples.configText(20000);
        final Element top = new YangXMLParser().parse(
                "<archive xmlns=\"urn:test:unaware\" id=\"1\">\n"
                + " <empty/>\n <blank> </blank>\n"
                + " <config-text>" + TextSamples.escape(text) + "</config-text>\n"
                + " <mixed>a<b>c</b>d</mixed>\n</archive>");
        assertFalse(top instanceof YangElement);
        assertEquals("urn:test:unaware", top.namespace);
        assertEquals("1", top.getAttrValue("id"));
        assertNull(top.value);
        assertNull(top.getChild("empty").value);
        assertEquals(" ", top.getChild("blank").value);
        assertEquals(text, top.getChild("config-text").value);
        assertNull(top.getChild("mixed").value);
        assertEquals("c", top.getChild("mixed").getChild("b").value);
    }

    @Test
    public void testParserCanBeUsedAgain() throws Exception {
        final YangXMLParser parser = ChunkingFilter.chunked(
                new YangXMLParser(), 4);
        final Box first = box(parser.parse(reply(
                "<config-text>first text</config-text>")));
        assertEquals(Collections.singletonList("first text"),
                first.configTextCalls);
        try {
            parser.parse(reply("<config-text>cut off"));
            fail("expected a parse error");
        } catch (final JNCException e) {
            assertEquals(JNCException.PARSER_ERROR, e.errorCode);
        }
        final Box second = box(parser.parse(reply(
                "<config-text/><label>second</label>")));
        assertEquals(Collections.singletonList(""), second.configTextCalls);
        assertEquals("second", second.getChild("label").value.toString());
    }
}
