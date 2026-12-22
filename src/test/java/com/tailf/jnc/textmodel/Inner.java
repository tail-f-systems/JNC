package com.tailf.jnc.textmodel;

import com.tailf.jnc.Element;
import com.tailf.jnc.JNCException;
import com.tailf.jnc.YangElement;
import com.tailf.jnc.YangString;

/**
 * The container <code>inner</code> of {@link Box}.
 */
public class Inner extends YangElement {

    private static final long serialVersionUID = 1L;

    public Inner() {
        super(Box.NAMESPACE, "inner");
    }

    @Override
    public String[] childrenNames() {
        return new String[] { "note" };
    }

    @Override
    public String[] keyNames() {
        return new String[0];
    }

    public void setNoteValue(String value) throws JNCException {
        setLeafValue(Box.NAMESPACE, "note", new YangString(value),
                childrenNames());
    }

    @Override
    public Inner clone() {
        return (Inner) cloneContent(new Inner());
    }

    @Override
    public Element cloneShallow() {
        return cloneShallowContent(new Inner());
    }
}
