package edu.hse.mydrive.server;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ServerContext {
    private final Path storageRoot;

    public ServerContext(Path storageRoot) {
        this.storageRoot = storageRoot;
    }

    public Path userDir(String userId) throws Exception {
        String safe = userId.replaceAll("[^a-zA-Z0-9_.-]", "_");
        Path dir = storageRoot.resolve(safe);
        Files.createDirectories(dir);
        return dir;
    }
}
