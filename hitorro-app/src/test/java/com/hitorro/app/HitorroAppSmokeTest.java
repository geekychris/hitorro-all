package com.hitorro.app;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class HitorroAppSmokeTest {
    private static final String MAIN_CLASS = "com.hitorro.util.cmdline.CommandLine";

    @Test
    void mainClassIsLoadableWithMain() throws Exception {
        Class<?> c = Class.forName(MAIN_CLASS);
        Method m = c.getMethod("main", String[].class);
        assertTrue(Modifier.isStatic(m.getModifiers()));
        assertTrue(Modifier.isPublic(m.getModifiers()));
        assertEquals(void.class, m.getReturnType());
    }

    @Test
    void pomDeclaresSameMainClass() throws Exception {
        Path pom = Path.of("pom.xml");
        assertTrue(Files.exists(pom), "tests must run from the hitorro-app module directory");
        Matcher m = Pattern.compile("<mainClass>([^<]+)</mainClass>").matcher(Files.readString(pom));
        assertTrue(m.find(), "pom.xml declares a mainClass");
        assertEquals(MAIN_CLASS, m.group(1).trim());
    }
}
