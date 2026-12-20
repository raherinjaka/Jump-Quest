package io.github.raherinjaka.platformer.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MessagesTest {

    @AfterEach
    void backToDefaultLanguage() {
        Messages.setLanguage(Language.DEFAULT);
    }

    @Test
    void frenchAndEnglishHaveExactlyTheSameKeys() {
        Set<String> french = Messages.keys(Language.FR);
        Set<String> english = Messages.keys(Language.EN);

        Set<String> missingInEnglish = new HashSet<>(french);
        missingInEnglish.removeAll(english);
        Set<String> missingInFrench = new HashSet<>(english);
        missingInFrench.removeAll(french);

        assertTrue(missingInEnglish.isEmpty(), "clés absentes en anglais : " + missingInEnglish);
        assertTrue(missingInFrench.isEmpty(), "clés absentes en français : " + missingInFrench);
    }

    @Test
    void noTextIsBlankInAnyLanguage() {
        for (Language language : Language.values()) {
            Messages.setLanguage(language);
            for (String key : Messages.keys(language)) {
                assertFalse(Messages.get(key).isBlank(), language + " : texte vide pour " + key);
            }
        }
    }

    @Test
    void textFollowsTheChosenLanguage() {
        Messages.setLanguage(Language.FR);
        assertEquals("Jouer", Messages.get("home.tip.play"));
        Messages.setLanguage(Language.EN);
        assertEquals("Play", Messages.get("home.tip.play"));
    }

    @Test
    void accentsAreReadCorrectly() {
        Messages.setLanguage(Language.FR);
        assertEquals("CRÉDITS", Messages.get("options.credits"));
    }

    @Test
    void listenersAreCalledOnlyWhenTheLanguageReallyChanges() {
        List<Language> received = new ArrayList<>();
        Consumer<Language> listener = received::add;
        Messages.addListener(listener);
        try {
            Messages.setLanguage(Language.FR); // déjà française : rien
            Messages.setLanguage(Language.EN);
            Messages.setLanguage(Language.EN); // inchangée : rien
            Messages.setLanguage(Language.FR);
        } finally {
            Messages.removeListener(listener);
        }
        assertEquals(List.of(Language.EN, Language.FR), received);
    }

    @Test
    void aFailingListenerDoesNotStopTheOthers() {
        List<Language> received = new ArrayList<>();
        Consumer<Language> broken = language -> {
            throw new IllegalStateException("écran cassé");
        };
        Consumer<Language> healthy = received::add;
        Messages.addListener(broken);
        Messages.addListener(healthy);
        try {
            Messages.setLanguage(Language.EN);
        } finally {
            Messages.removeListener(broken);
            Messages.removeListener(healthy);
        }
        assertEquals(List.of(Language.EN), received);
    }

    @Test
    void formatInsertsTheArguments() {
        for (Language language : Language.values()) {
            Messages.setLanguage(language);
            String text = Messages.format("name.error.too_long", 16);
            assertTrue(text.contains("16"), language + " : " + text);
            assertNotEquals("{0}", text);
        }
    }

    @Test
    void unknownKeyGivesAVisibleMarkerInsteadOfCrashing() {
        assertEquals("!no.such.key!", Messages.get("no.such.key"));
        assertEquals("!no.such.key!", Messages.format("no.such.key", 1));
    }

    @Test
    void creditsExistInEveryLanguage() throws IOException {
        for (Language language : Language.values()) {
            String resource = "/i18n/credits_" + language.code() + ".txt";
            try (InputStream in = MessagesTest.class.getResourceAsStream(resource)) {
                assertNotNull(in, "crédits absents : " + resource);
                assertFalse(new String(in.readAllBytes(), StandardCharsets.UTF_8).isBlank(),
                        "crédits vides : " + resource);
            }
        }
    }

    /** Un texte écrit dans le code mais oublié dans les fichiers s'afficherait sous la forme !clé!. */
    @Test
    void everyKeyUsedInTheCodeExistsInBothLanguages() throws IOException {
        Path sources = Path.of("src", "main", "java");
        assumeTrue(Files.isDirectory(sources), "sources introuvables depuis ce dossier");

        Pattern keyLiteral = Pattern.compile("\"((?:home|name|options|pause|end|level|app)\\.[a-z_.]+)\"");
        Set<String> used = new HashSet<>();
        try (Stream<Path> files = Files.walk(sources)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher matcher = keyLiteral.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertFalse(used.isEmpty(), "aucune clé trouvée : le test ne vérifie rien");
        for (Language language : Language.values()) {
            Set<String> known = Messages.keys(language);
            for (String key : used) {
                assertTrue(known.contains(key), language + " : clé manquante : " + key);
            }
        }
    }
}
