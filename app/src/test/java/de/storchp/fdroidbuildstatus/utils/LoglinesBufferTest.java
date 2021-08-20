package de.storchp.fdroidbuildstatus.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

public class LoglinesBufferTest {

    @Test
    public void testBufferEmpty() {
        final LoglinesBuffer buffer = new LoglinesBuffer(5);

        for (final String line : buffer) {
            fail();
        }
        assertEquals("", buffer.toString());
    }

    @Test
    public void testBufferLessLines() {
        final LoglinesBuffer buffer = new LoglinesBuffer(5);
        buffer.add("line1");
        buffer.add("line2");
        buffer.add("line3");

        int lineNr = 1;
        for (final String line : buffer) {
            assertEquals("line" + lineNr, line);
            lineNr++;
        }
        assertEquals(4, lineNr);
        assertEquals("line1\nline2\nline3", buffer.toString());
    }

    @Test
    public void testBufferExactLines() {
        final LoglinesBuffer buffer = new LoglinesBuffer(5);
        buffer.add("line1");
        buffer.add("line2");
        buffer.add("line3");
        buffer.add("line4");
        buffer.add("line5");

        int lineNr = 1;
        for (final String line : buffer) {
            assertEquals("line" + lineNr, line);
            lineNr++;
        }
        assertEquals(6, lineNr);
        assertEquals("line1\nline2\nline3\nline4\nline5", buffer.toString());
    }

    @Test
    public void testBufferMoreLines() {
        final LoglinesBuffer buffer = new LoglinesBuffer(5);
        buffer.add("line1");
        buffer.add("line2");
        buffer.add("line3");
        buffer.add("line4");
        buffer.add("line5");
        buffer.add("line6");
        buffer.add("line7");

        int lineNr = 1;
        for (final String line : buffer) {
            assertEquals("line" + (lineNr+2), line);
            lineNr++;
        }
        assertEquals("line3\nline4\nline5\nline6\nline7", buffer.toString());
    }

}