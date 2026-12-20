package com.mycompany.taskscheduler.main;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import javax.swing.JFrame;
import javax.swing.Timer;

/** Coordinates launches so the running app can restore its window. */
final class ApplicationActivation implements AutoCloseable {
    private final FileChannel channel;
    private final FileLock lock;
    private final Path request;
    private Timer watcher;

    private ApplicationActivation(FileChannel channel, FileLock lock, Path request) {
        this.channel = channel;
        this.lock = lock;
        this.request = request;
    }

    static Path defaultDirectory() {
        String appData = System.getenv("APPDATA");
        return appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".taskscheduler")
                : Path.of(appData, "TaskScheduler");
    }

    /** Returns null after notifying the running instance. */
    static ApplicationActivation acquire(Path directory) throws IOException {
        Files.createDirectories(directory);
        Path request = directory.resolve("show-window.request");
        FileChannel channel = FileChannel.open(directory.resolve("instance.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock lock;
        try {
            lock = channel.tryLock();
        } catch (OverlappingFileLockException ex) {
            lock = null;
        } catch (IOException | RuntimeException ex) {
            channel.close();
            throw ex;
        }
        if (lock != null) return new ApplicationActivation(channel, lock, request);
        channel.close();
        try {
            Files.createFile(request);
        } catch (FileAlreadyExistsException ignored) {
            // A request is already waiting for the running instance.
        }
        return null;
    }

    void watch(JFrame frame) {
        watcher = new Timer(500, event -> {
            try {
                if (Files.deleteIfExists(request)) {
                    frame.setExtendedState(frame.getExtendedState() & ~JFrame.ICONIFIED);
                    frame.setVisible(true);
                    frame.toFront();
                    frame.requestFocus();
                }
            } catch (IOException ignored) {
                // Retry on the next tick if the request could not be consumed.
            }
        });
        watcher.start();
    }

    @Override public void close() throws IOException {
        if (watcher != null) watcher.stop();
        try { lock.release(); } finally { channel.close(); }
    }
}
