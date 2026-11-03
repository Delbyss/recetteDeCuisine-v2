package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.devtools.filewatch.FileSystemWatcher;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie la coordination avec le vrai surveillant de DevTools, sans serveur ni base de données. */
class CompilationReloadTest extends CompilationFixture {
    @Test
    void devtoolsWaitsForProcessedClassesAndIgnoresIdenticalBuilds() throws Exception {
        source("Source", "class Source { @Size(max = 150) private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        compile(); process();
        Path trigger = classes().resolve(LanceurCopieContraintes.RESTART_TRIGGER);
        var events = new LinkedBlockingQueue<Object>();
        var watcher = new FileSystemWatcher(true, Duration.ofMillis(100), Duration.ofMillis(50));
        watcher.addSourceDirectory(classes().toFile());
        watcher.setTriggerFilter(file -> file.getName().equals(LanceurCopieContraintes.RESTART_TRIGGER));
        watcher.addListener(events::add);
        watcher.start();
        try {
            source("Source", "class Source { @Size(max = 50) private String titre; }");
            compile(); // Classes brutes : le signal de fin doit rester inchangé.
            assertNull(events.poll(350, TimeUnit.MILLISECONDS));
            process();
            assertNotNull(events.poll(3, TimeUnit.SECONDS));
            try (var loader = loader()) {
                Class<?> dto = loader.loadClass("exemple.Dto");
                VerificationCopieDemarrage.verifier(dto);
                assertEquals(50, dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.Size.class).max());
            }
            String fingerprint = Files.readString(trigger);
            FileTime modified = Files.getLastModifiedTime(trigger);
            compile(); process();
            assertEquals(fingerprint, Files.readString(trigger));
            assertEquals(modified, Files.getLastModifiedTime(trigger));
            assertNull(events.poll(350, TimeUnit.MILLISECONDS));
        } finally { watcher.stop(); }
    }

    @Test
    void unchangedReportsDoNotTouchSourcesAndFailedProcessingDoesNotSignalRestart() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        compile(); process();
        Path dto = sources().resolve("exemple/Dto.java");
        String oldReport = Files.readString(dto).replaceFirst("Compilation : [^\\r\\n]*", "Compilation : 01/01/2020 12:00:00");
        Files.writeString(dto, oldReport);
        FileTime previous = FileTime.fromMillis(1_600_000_000_000L);
        Files.setLastModifiedTime(dto, previous);
        process();
        assertEquals(oldReport, Files.readString(dto));
        assertEquals(previous, Files.getLastModifiedTime(dto));

        Path trigger = classes().resolve(LanceurCopieContraintes.RESTART_TRIGGER);
        String fingerprint = Files.readString(trigger);
        FileTime modified = Files.getLastModifiedTime(trigger);
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private Long titre; }");
        compile();
        assertThrows(IllegalArgumentException.class, this::process);
        assertEquals(fingerprint, Files.readString(trigger));
        assertEquals(modified, Files.getLastModifiedTime(trigger));
    }
}
