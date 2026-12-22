package com.tailf.jnc;

/**
 * Text values and helpers shared by the parser tests.
 */
final class TextSamples {

    private TextSamples() {
    }

    /**
     * Makes a text of the given number of lines, in the style of a device
     * configuration. It holds characters that are escaped in XML, characters
     * outside ASCII and outside the basic multilingual plane, and blank
     * space at the start and end of lines.
     */
    static String configText(int lines) {
        final StringBuilder sb = new StringBuilder(lines * 48);
        for (int i = 0; i < lines; i++) {
            switch (i % 6) {
            case 0:
                sb.append("policy data-policy DP_").append(i);
                break;
            case 1:
                sb.append("  match source-ip 10.").append(i % 256).append(".0.0/16  ");
                break;
            case 2:
                sb.append("\tbanner \"A & B <primary> -> 'backup'\"");
                break;
            case 3:
                sb.append("  description Malm\u00f6 \u2013 n\u00e4t \u2116").append(i)
                        .append(" \ud83d\ude00");
                break;
            case 4:
                sb.append("");
                break;
            default:
                sb.append(" !");
                break;
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Escapes a text for use as XML character data. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
