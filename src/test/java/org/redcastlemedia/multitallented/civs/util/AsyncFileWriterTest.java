package org.redcastlemedia.multitallented.civs.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.redcastlemedia.multitallented.civs.TestUtil;

public class AsyncFileWriterTest {

    @Rule
    public TemporaryFolder data = new TemporaryFolder();
    private File file;

    @BeforeClass
    public static void onBeforeEverything() {
        TestUtil.serverSetup();
    }

    @Before
    public void setup() throws IOException {
        file = new File(data.newFolder("players"), "a.yml");
    }

    @Test
    public void theNewestContentWinsInAnyOrder() throws IOException {
        AsyncFileWriter.queue(file, "a much longer old content");
        AsyncFileWriter.queue(file, "new");
        AsyncFileWriter.writeQueued(file, "a.yml");
        AsyncFileWriter.writeQueued(file, "a.yml");
        assertEquals("new", Files.readString(file.toPath()));
        assertArrayEquals(new String[] {"a.yml"}, file.getParentFile().list());
    }

    @Test
    public void aSyncWriteIsNotUndoneByAnOlderQueuedOne() throws IOException {
        AsyncFileWriter.queue(file, "old");
        AsyncFileWriter.writeSync(file, "new", "a.yml");
        AsyncFileWriter.writeQueued(file, "a.yml");
        assertEquals("new", Files.readString(file.toPath()));
    }

    @Test
    public void anUnreadableFileIsKept() throws IOException {
        Files.writeString(file.toPath(), "{broken");
        AsyncFileWriter.setAside(file);
        assertFalse(file.exists());
        File[] kept = new File(data.getRoot(), "broken").listFiles();
        assertEquals(1, kept.length);
        assertEquals("{broken", Files.readString(kept[0].toPath()));
    }
}
