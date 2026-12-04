package com.hitorro.app;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** HITORRO-18: config/ must not contain credential literals. Values are never printed. */
class ConfigSecretsTest {
    private static final Path CONFIG = Path.of("..", "config");
    private static final String[] FILES = {
        "database.json", "generalconfig.json", "hibernate.cfg.xml", "queues.json",
        "hibernate.properties", "dbscripts/create_and_grant.sql"
    };

    // key/property name mentions password or secret, followed by a literal value
    private static final Pattern KEYED = Pattern.compile(
        "(?i)(?:\"[\\w.]*(?:passw(?:or)?d|secret)\\w*\"\\s*:\\s*\"([^\"]*)\""
        + "|[\\w.]*(?:passw(?:or)?d|secret)[\\w.]*\\s*[=\">]\\s*([^<\"\\r\\n]*))");
    private static final Pattern SQL = Pattern.compile("(?i)IDENTIFIED BY\\s+'([^']*)'");

    private static boolean literal(String v) {
        if (v == null) return false;
        v = v.trim();
        return !(v.isEmpty() || v.startsWith("${") || v.matches("<\\w+>"));
    }

    @Test
    void noPasswordLiteralsInConfig() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (String f : FILES) {
            Path p = CONFIG.resolve(f);
            assertTrue(Files.exists(p), "missing " + p);
            int n = 0;
            for (String line : Files.readAllLines(p)) {
                n++;
                if (line.trim().startsWith("#")) continue;
                Matcher m = KEYED.matcher(line);
                boolean bad = false;
                while (m.find()) bad |= literal(m.group(1)) || literal(m.group(2));
                Matcher s = SQL.matcher(line);
                while (s.find()) bad |= literal(s.group(1));
                if (bad) offenders.add(f + ":" + n);
            }
        }
        assertTrue(offenders.isEmpty(), "credential literals found in: " + offenders);
    }

    @Test
    void sshHostKeyNotCommitted() {
        assertFalse(Files.exists(CONFIG.resolve("ssh/hostkey.ser")),
            "config/ssh/hostkey.ser must be untracked and generated on first start");
    }
}
