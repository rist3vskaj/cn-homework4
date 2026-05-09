package edu.hse.mydrive.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class FileScanner {
    private FileScanner() {
    }

    public static List<ProtocolMessage.FileMeta> scanFlat(Path dir) throws IOException {
        List<ProtocolMessage.FileMeta> out = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .forEach(path -> {
                        try {
                            out.add(new ProtocolMessage.FileMeta(
                                    path.getFileName().toString(),
                                    Files.size(path),
                                    HashUtils.sha256(path)));
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof IOException io) {
                throw io;
            }
            throw ex;
        }
        return out;
    }
}
