package com.tailf.jnc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class XMLParserTest {

    private static final String NS = "urn:test:bigtext";

    private static String snapshot(String text) {
        return "<config-archive xmlns=\"" + NS + "\"><snapshot>"
                + "<name>s1</name>"
                + "<config-text>" + TextSamples.escape(text) + "</config-text>"
                + "<lines>3</lines>"
                + "</snapshot></config-archive>";
    }

    private static void assertSnapshot(String text, Element top) {
        assertEquals("config-archive", top.name);
        assertNull("element with children has no value", top.value);
        final Element snapshot = top.getChild("snapshot");
        assertNull("element with children has no value", snapshot.value);
        assertEquals("s1", snapshot.getChild("name").value);
        assertEquals(text, snapshot.getChild("config-text").value);
        assertEquals("3", snapshot.getChild("lines").value);
    }

    @Test
    public void testLargeLeafIsReceivedWhole() throws Exception {
        // About 0.8 MB in 20,000 lines; a SAX parser delivers a text like
        // this in tens of thousands of characters events.
        final String text = TextSamples.configText(20000);
        assertSnapshot(text, new XMLParser().parse(snapshot(text)));
    }

    @Test
    public void testTextSplitIntoPiecesOfAnySize() throws Exception {
        final String text = TextSamples.configText(60);
        for (final int size : new int[] { 1, 2, 3, 7, 64, 1000, 100000 }) {
            final XMLParser parser = ChunkingFilter.chunked(new XMLParser(),
                    size);
            assertSnapshot(text, parser.parse(snapshot(text)));
            final int events = ((ChunkingFilter) parser.parser).events;
            if (size == 1) {
                assertTrue("one event per character",
                        events >= text.length());
            }
        }
    }

    @Test
    public void testElementWithoutTextHasNullValue() throws Exception {
        final Element top = new XMLParser()
                .parse("<a><b/><c></c><d> </d><e>x</e></a>");
        assertNull(top.getChild("b").value);
        assertNull(top.getChild("c").value);
        assertEquals(" ", top.getChild("d").value);
        assertEquals("x", top.getChild("e").value);
    }

    @Test
    public void testWhitespaceAndEscapesArePreserved() throws Exception {
        final Element top = ChunkingFilter.chunked(new XMLParser(), 2).parse(
                "<a><b>  two\n\tlines  \n</b>"
                + "<c>&lt;&amp;&gt;&quot;&apos;&#229;&#x1F600;</c>"
                + "<d><![CDATA[<raw> & ]]]]><![CDATA[>]]></d></a>");
        assertEquals("  two\n\tlines  \n", top.getChild("b").value);
        assertEquals("<&>\"'\u00e5\ud83d\ude00", top.getChild("c").value);
        assertEquals("<raw> & ]]>", top.getChild("d").value);
    }

    @Test
    public void testTextAroundChildElementsIsDropped() throws Exception {
        for (final int size : new int[] { 1, 1000 }) {
            final Element top = ChunkingFilter.chunked(new XMLParser(), size)
                    .parse("<a>before<b>inside</b>between<c/>after</a>");
            assertNull("mixed content is not kept", top.value);
            assertEquals("inside", top.getChild("b").value);
            assertNull(top.getChild("c").value);
        }
    }

    @Test
    public void testSiblingsAndNestedElementsKeepTheirOwnText()
            throws Exception {
        final Element top = ChunkingFilter.chunked(new XMLParser(), 1).parse(
                "<a>\n <b>1</b>\n <c>\n  <d>2</d>\n  <e>3</e>\n </c>\n"
                + " <b>4</b>\n <f>\n </f>\n</a>");
        final NodeSet children = top.getChildren();
        assertEquals(4, children.size());
        assertEquals("b", children.get(0).name);
        assertEquals("1", children.get(0).value);
        assertEquals("c", children.get(1).name);
        assertNull(children.get(1).value);
        assertEquals("2", children.get(1).getChild("d").value);
        assertEquals("3", children.get(1).getChild("e").value);
        assertEquals("b", children.get(2).name);
        assertEquals("4", children.get(2).value);
        assertEquals("\n ", children.get(3).value);
        assertNull(top.value);
    }

    @Test
    public void testNamespacesAttributesAndPrefixesAreKept()
            throws Exception {
        final Element top = ChunkingFilter.chunked(new XMLParser(), 3).parse(
                "<a xmlns=\"urn:a\" xmlns:p=\"urn:p\" id=\"7\" p:kind=\"k\">"
                + "<p:b p:note=\"n\">text</p:b><c>more</c></a>");
        assertEquals("urn:a", top.namespace);
        assertEquals("7", top.getAttrValue("id"));
        assertEquals("k", top.getAttrValue("kind"));
        assertEquals("urn:p", top.getAttr("kind").ns);
        assertNotNull(top.prefixes);
        assertEquals("p", top.prefixes.nsToPrefix("urn:p"));
        assertEquals("", top.prefixes.nsToPrefix("urn:a"));

        final Element b = top.getChildren().get(0);
        assertEquals("urn:p", b.namespace);
        assertEquals("b", b.name);
        assertEquals("text", b.value);
        assertEquals("n", b.getAttrValue("note"));
        final Element c = top.getChildren().get(1);
        assertEquals("urn:a", c.namespace);
        assertEquals("more", c.value);
    }

    @Test
    public void testParserCanBeUsedAgain() throws Exception {
        final XMLParser parser = ChunkingFilter.chunked(new XMLParser(), 4);
        assertEquals("first text", parser.parse("<a><b>first text</b></a>")
                .getChild("b").value);
        try {
            parser.parse("<a><b>cut off");
            fail("expected a parse error");
        } catch (final JNCException e) {
            assertEquals(JNCException.PARSER_ERROR, e.errorCode);
        }
        final Element top = parser.parse("<a><b/><c>second</c></a>");
        assertNull(top.getChild("b").value);
        assertEquals("second", top.getChild("c").value);
        assertFalse(top.getChild("c").hasChildren());
    }
}
