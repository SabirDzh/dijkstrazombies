package dev.dijkstrazombies.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {
    private static final Pattern FORBIDDEN = Pattern.compile(
            "net\\.minecraft\\.|net\\.neoforged\\.|net\\.minecraftforge\\.|\\bBlockPos\\b|\\bInt2ObjectMap\\b|\\bBinaryHeap\\b");

    @Test
    void coreHasNoMinecraftOrNeoForgeImports() throws Exception {
        Path mainJava = Path.of("src/main/java");
        assertThat(mainJava).exists();
        try (var paths = Files.walk(mainJava)) {
            List<Path> offenders = paths
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> FORBIDDEN.matcher(readText(p)).find())
                    .toList();
            assertThat(offenders).isEmpty();
        }
    }

    private static String readText(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
