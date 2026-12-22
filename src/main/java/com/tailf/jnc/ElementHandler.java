package com.tailf.jnc;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * A SAX parser, for parsing for example NETCONF messages,
 * into a simple {@link Element Element} tree.
 * <p>
 * This parser is data model aware and will try to construct
 * classes that are generated from the JNC pyang plugin.
 * <p>
 */

/**
 * The handler with hooks for startElement etc. The SAX parser will build up
 * the parse tree, by calling these hooks.
 */
class ElementHandler extends DefaultHandler {

    // pointer to current element (node)
    public Element current;
    public Element top;
    public PrefixMap prefixes;
    public int unknownLevel;

    private boolean leaf;
    private String leafNs;
    private String leafName;
    private StringBuilder leafValue;

    // character data of the elements that are not complete yet
    private final ElementTextBuffer text = new ElementTextBuffer();

    @Override
    public void startElement(String uri, String localName, String qName,
            Attributes attributes) throws SAXException {

        if (unknownLevel > 0) {
            unkownStartElement(uri, localName, attributes);
            unknownLevel++;
            return;
        }
        final Element parent = current;
        Element child;

        try {
            child = YangElement.createInstance(this, parent, uri, localName);
        } catch (final JNCException e) {
            e.printStackTrace();
            throw (SAXException) new SAXException().initCause(e);
        }

        if (top == null) {
            top = child;
        }

        if (child == null && unknownLevel == 1) {
            // we're entering XML data that's not in the schema
            unkownStartElement(uri, localName, attributes);
            return;
        }

        if (child == null) {
            // it's a known leaf
            // it'll be handled in the endElement method
            leaf = true;
            leafNs = uri;
            leafName = localName;
            leafValue = new StringBuilder();
            return;
        }
        child.prefixes = prefixes;
        prefixes = null;
        addOtherAttributes(attributes, child);
        current = child; // step down
    }

    private void unkownStartElement(String uri, String localName, Attributes attributes) throws SAXException {
        final Element child = new Element(uri, localName);
        child.prefixes = prefixes;
        prefixes = null;
        addOtherAttributes(attributes, child);
        if (current == null) {
            top = child;
        } else {
            current.addChild(child);
        }
        current = child; // step down
    }

    private void addOtherAttributes(Attributes attributes, Element child) {
        // add other attributes
        for (int i = 0; i < attributes.getLength(); i++) {
            final String attrName = attributes.getLocalName(i);
            final String attrUri = attributes.getURI(i);
            final String attrValue = attributes.getValue(i);
            final Attribute attr = new Attribute(attrUri, attrName, attrValue);
            child.addAttr(attr);
        }
    }

    private void unknownEndElement() {
        text.flush(current);
        // check that we don't have mixed content
        if (current.hasChildren() && current.value != null) {
            // MIXED content not allowed
            current.value = null;
        }
        // step up
        current = current.getParent();
    }

    @Override
    public void endElement(String uri, String localName, String qName)
            throws SAXException {
        if (unknownLevel > 0) {
            unknownEndElement();
            unknownLevel--;
            return;
        }

        if (leaf) {
            // If it's a Leaf - we need to set value properly using
            // the setLeafValue method which will check restrictions
            try {
                ((YangElement) current).setLeafValue(leafNs, leafName,
                        leafValue.toString());
            } catch (final JNCException e) {
                e.printStackTrace();
                throw (SAXException) new SAXException().initCause(e);
            }
        } else {
            text.flush(current);
            // check that we don't have mixed content
            if (current.hasChildren() && current.value != null) {
                // MIXED content not allowed
                current.value = null;
            }
        }

        // step up
        if (!leaf) {
            current = current.getParent();
        } else {
            leaf = false;
        }
    }

    @Override
    public void endDocument() {
        // every element has normally been flushed when it ended
        text.flushAll();
    }

    @Override
    public void characters(char[] ch, int start, int length) {
        // The text is collected in buffers, since it may arrive in very many
        // pieces. The value is set when the element ends.
        if (leaf && unknownLevel == 0) {
            leafValue.append(ch, start, length);
        } else {
            text.append(current, ch, start, length);
        }
    }

    @Override
    public void startPrefixMapping(String prefix, String uri) {
        if (prefixes == null) {
            prefixes = new PrefixMap();
        }
        prefixes.add(new Prefix(prefix, uri));
    }
}
