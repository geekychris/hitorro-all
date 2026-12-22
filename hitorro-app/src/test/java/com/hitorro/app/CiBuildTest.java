package com.hitorro.app;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.NodeList;

/** HITORRO-112: the Jenkins build file and the nightly family build stay in step with the root pom. */
class CiBuildTest {
    private static final Path ROOT = Path.of("..");
    private static final Path BUILD_FILE = ROOT.resolve("cloudstack.build.yaml");
    private static final Path SCRIPT = ROOT.resolve("scripts/family-build.sh");

    private static List<String> rootPomModules() throws Exception {
        NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ROOT.resolve("pom.xml").toFile()).getElementsByTagName("module");
        List<String> modules = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) modules.add(nodes.item(i).getTextContent().trim());
        return modules;
    }

    /** The lines under a top-level key of the build file, trimmed, without comments. */
    private static List<String> block(String key) throws IOException {
        List<String> block = new ArrayList<>();
        boolean inside = false;
        for (String line : Files.readAllLines(BUILD_FILE)) {
            if (line.isBlank() || line.strip().startsWith("#")) continue;
            if (!Character.isWhitespace(line.charAt(0))) inside = line.startsWith(key + ":");
            else if (inside) block.add(line.strip());
        }
        return block;
    }

    @Test
    void familyBuildCoversEveryRootPomModule() throws Exception {
        Process p = new ProcessBuilder("bash", SCRIPT.toString(), "--list-modules")
            .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, p.exitValue(), out);

        List<String> expected = rootPomModules();
        assertTrue(expected.remove("hitorro-app"));
        List<String> listed = out.lines().toList();
        assertEquals(expected, listed);
        assertTrue(listed.containsAll(List.of("hitorro-mesh-pipelines", "hitorro-retrieval", "hitorro-streams")));
    }

    @Test
    void nightlyRunsTheFamilyBuild() throws IOException {
        assertTrue(block("nightly").contains("- ./scripts/family-build.sh"));
        assertTrue(Files.isExecutable(SCRIPT));
    }

    @Test
    void privateModulesAreDeclaredAsSiblings() throws IOException {
        String siblings = String.join("\n", block("siblings"));
        for (String name : List.of("jsonsql", "streams-parquet")) {
            assertTrue(siblings.contains(
                "- repo: https://github.com/geekychris/hitorro-" + name + "\ndir: hitorro-all-" + name), name);
        }
    }

    @Test
    void ciMavenCommandsNeverUseTheSharedRepository() throws IOException {
        for (Path file : List.of(BUILD_FILE, SCRIPT)) {
            List<String> commands = Files.readAllLines(file).stream()
                .filter(l -> !l.strip().startsWith("#") && l.contains("mvn -B")).toList();
            assertFalse(commands.isEmpty(), file.toString());
            for (String command : commands) {
                assertTrue(command.contains("-Dmaven.repo.local="), file + ": " + command.strip());
            }
        }
    }
}
