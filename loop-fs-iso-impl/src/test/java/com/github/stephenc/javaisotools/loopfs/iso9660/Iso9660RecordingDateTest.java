package com.github.stephenc.javaisotools.loopfs.iso9660;

import java.io.File;
import java.net.URL;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

public class Iso9660RecordingDateTest {

    @Test
    public void readsLastSecondOf2027() throws Exception {
        assertRecordingDate("BEFORE.TXT", 2027, Calendar.DECEMBER, 31, 23, 59, 59);
    }

    @Test
    public void readsFirstSecondOf2028() throws Exception {
        assertRecordingDate("AFTER.TXT", 2028, Calendar.JANUARY, 1, 0, 0, 0);
    }

    private void assertRecordingDate(String name, int year, int month, int day,
                                     int hour, int minute, int second) throws Exception {
        URL fixture = getClass().getResource("/iso9660-2028-boundary.iso");
        assertNotNull("ISO fixture", fixture);

        TimeZone utc = TimeZone.getTimeZone("UTC");
        Calendar expected = new GregorianCalendar(utc);
        expected.clear();
        expected.set(year, month, day, hour, minute, second);

        TimeZone previous = TimeZone.getDefault();
        TimeZone.setDefault(utc);
        try {
            Iso9660FileSystem image = new Iso9660FileSystem(new File(fixture.toURI()), true);
            try {
                for (Iso9660FileEntry entry : image) {
                    if (!entry.isDirectory() && name.equals(entry.getName())) {
                        Calendar actual = new GregorianCalendar(utc);
                        actual.setTimeInMillis(entry.getLastModifiedTime());
                        assertEquals(name + " recording year", year, actual.get(Calendar.YEAR));
                        assertEquals(name + " recording timestamp", expected.getTimeInMillis(),
                                entry.getLastModifiedTime());
                        return;
                    }
                }
                fail("File missing from the ISO image: " + name);
            } finally {
                image.close();
            }
        } finally {
            TimeZone.setDefault(previous);
        }
    }
}
