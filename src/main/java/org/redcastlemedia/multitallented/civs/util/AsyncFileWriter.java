package org.redcastlemedia.multitallented.civs.util;

import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.redcastlemedia.multitallented.civs.Civs;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Writes already-serialized file contents (e.g. from {@link org.bukkit.configuration.file.FileConfiguration#saveToString()})
 * to disk. Since the content is a plain String with no references to live/mutable
 * game state, it is safe to hand off to another thread once it has been produced
 * on the main thread.
 */
public final class AsyncFileWriter {

    /** Newest content not on disk yet. Also the lock for every write, so only one happens at a time. */
    private static final Map<File, String> PENDING = new HashMap<>();

    private AsyncFileWriter() {

    }

    /**
     * Writes {@code content} to {@code file} on a Bukkit async task, falling back to a
     * synchronous write if the plugin isn't currently enabled (e.g. during tests or shutdown).
     * Tasks may run in any order: whichever comes first writes the newest content, the others find nothing to do.
     */
    public static void writeAsync(File file, String content, String fileLabel) {
        if (Civs.getInstance() == null || !Civs.getInstance().isEnabled()) {
            writeSync(file, content, fileLabel);
            return;
        }
        queue(file, content);
        Bukkit.getScheduler().runTaskAsynchronously(Civs.getInstance(), () -> writeQueued(file, fileLabel));
    }

    static void queue(File file, String content) {
        synchronized (PENDING) {
            PENDING.put(file, content);
        }
    }

    static void writeQueued(File file, String fileLabel) {
        synchronized (PENDING) {
            String content = PENDING.get(file);
            if (content != null) {
                writeSync(file, content, fileLabel);
            }
        }
    }

    /**
     * Writes {@code content} to {@code file} on whichever thread calls this method.
     * Used for the async save path's actual disk write, and for flushes (e.g. on
     * plugin disable) that must complete before the JVM continues shutting down.
     */
    public static void writeSync(File file, String content, String fileLabel) {
        synchronized (PENDING) {
            PENDING.remove(file);
            try {
                // Outside the folder of the file, whose loaders read everything they find there
                Path temp = sibling(file, "tmp").resolve(file.getName());
                Files.writeString(temp, content);
                Files.move(temp, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                Civs.logger.log(Level.SEVERE, "Unable to write to " + fileLabel, e);
            }
        }
    }

    /** Writes everything that is still waiting. Call when the plugin stops, since its tasks are cancelled. */
    public static void flush() {
        synchronized (PENDING) {
            for (File file : new ArrayList<>(PENDING.keySet())) {
                writeQueued(file, file.getName());
            }
        }
    }

    /** Loads the newest content of {@code file}, even if it is still waiting to be written. */
    public static void load(FileConfiguration config, File file) throws IOException, InvalidConfigurationException {
        String waiting;
        synchronized (PENDING) {
            waiting = PENDING.get(file);
        }
        if (waiting != null) {
            config.loadFromString(waiting);
        } else {
            config.load(file);
        }
    }

    /** Deletes {@code file} together with any content still waiting for it, which would bring it back. */
    public static boolean delete(File file) {
        synchronized (PENDING) {
            PENDING.remove(file);
            return file.delete();
        }
    }

    /** Moves an unreadable file to the "broken" folder, so that somebody can still recover it. */
    public static void setAside(File file) {
        synchronized (PENDING) {
            try {
                Path kept = sibling(file, "broken").resolve(System.currentTimeMillis() + "-" + file.getName());
                Files.move(file.toPath(), kept);
                Civs.logger.log(Level.SEVERE, "Unreadable file kept in {0}", kept);
            } catch (IOException e) {
                Civs.logger.log(Level.SEVERE, "Unable to set aside " + file.getName(), e);
            }
        }
    }

    private static Path sibling(File file, String folder) throws IOException {
        return Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath().resolveSibling(folder));
    }
}
