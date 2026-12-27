package org.redcastlemedia.multitallented.civs.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.bukkit.configuration.file.YamlConfiguration;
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

    @Test
    public void contentStillWaitingCanBeRead() throws Exception {
        Files.writeString(file.toPath(), "points: 1\n");
        AsyncFileWriter.queue(file, "points: 2\n");
        YamlConfiguration config = new YamlConfiguration();
        AsyncFileWriter.load(config, file);
        assertEquals(2, config.getInt("points"));
    }

    @Test
    public void flushWritesWhatTheCancelledTasksWouldHave() throws IOException {
        AsyncFileWriter.queue(file, "points: 3\n");
        AsyncFileWriter.flush();
        assertEquals("points: 3\n", Files.readString(file.toPath()));
    }

    @Test
    public void aDeletedFileDoesNotComeBack() throws IOException {
        Files.writeString(file.toPath(), "points: 4\n");
        AsyncFileWriter.queue(file, "points: 5\n");
        assertTrue(AsyncFileWriter.delete(file));
        AsyncFileWriter.writeQueued(file, "a.yml");
        assertFalse(file.exists());
    }

    @Test
    public void writeSyncPreservesUtf8AndLeavesNoTempFile() throws IOException {
        String content = "name: Kingdomshow\ndesc: \"Vila das Árvores e Terraços\"\n";
        AsyncFileWriter.writeSync(file, content, "a.yml");
        assertEquals(content, Files.readString(file.toPath()));
        File temp = new File(new File(data.getRoot(), "tmp"), "a.yml");
        assertFalse(temp.exists());
    }
}
