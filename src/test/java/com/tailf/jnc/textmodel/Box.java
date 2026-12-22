package com.tailf.jnc.textmodel;

import java.util.ArrayList;
import java.util.List;

import com.tailf.jnc.Element;
import com.tailf.jnc.JNCException;
import com.tailf.jnc.YangElement;
import com.tailf.jnc.YangString;
import com.tailf.jnc.YangUInt8;

/**
 * A container written the way the JNC pyang plugin generates classes, for
 * testing how the data model aware parser sets leaf values.
 *
 * <pre>
 * container box {
 *   leaf label { type string; }
 *   leaf config-text { type string; }
 *   leaf limited { type uint8; }
 *   container inner { leaf note { type string; } }
 * }
 * </pre>
 */
public class Box extends YangElement {

    private static final long serialVersionUID = 1L;

    public static final String NAMESPACE = "urn:test:textmodel";
    public static final String PACKAGE = "com.tailf.jnc.textmodel";

    /** The values given to setConfigTextValue, in order. */
    public final transient List<String> configTextCalls = new ArrayList<String>();

    public Box() {
        super(NAMESPACE, "box");
    }

    @Override
    public String[] childrenNames() {
        return new String[] { "label", "config-text", "limited", "inner" };
    }

    @Override
    public String[] keyNames() {
        return new String[0];
    }

    public void setLabelValue(String value) throws JNCException {
        setLeafValue(NAMESPACE, "label", new YangString(value),
                childrenNames());
    }

    public void setConfigTextValue(String value) throws JNCException {
        configTextCalls.add(value);
        setLeafValue(NAMESPACE, "config-text", new YangString(value),
                childrenNames());
    }

    public void setLimitedValue(String value) throws JNCException {
        setLeafValue(NAMESPACE, "limited", new YangUInt8(value),
                childrenNames());
    }

    public Inner addInner() throws JNCException {
        final Inner inner = new Inner();
        insertChild(inner, childrenNames());
        return inner;
    }

    @Override
    public Box clone() {
        return (Box) cloneContent(new Box());
    }

    @Override
    public Element cloneShallow() {
        return cloneShallowContent(new Box());
    }
}
