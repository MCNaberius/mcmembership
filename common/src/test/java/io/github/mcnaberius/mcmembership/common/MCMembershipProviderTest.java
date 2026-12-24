package io.github.mcnaberius.mcmembership.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Keeps {@link MCMembershipProvider} an API file: it declares and delegates, nothing else.
 */
class MCMembershipProviderTest {

    private static final Path SOURCE = Path.of(
            "src/main/java/io/github/mcnaberius/mcmembership/common/MCMembershipProvider.java");

    @Test
    @DisplayName("The provider holds no work of its own")
    void providerOnlyDelegates() throws IOException {
        String code = Files.readString(SOURCE).replaceAll("(?s)/\\*.*?\\*/|//[^\n]*", "");
        Pattern work = Pattern.compile(
                "for \\(|while \\(|\\.stream\\(\\)|synchronized|new Thread|static [^(;=]*\\binstance\\b");

        assertFalse(work.matcher(code).find(), "move the work to its own class and call it from the provider");
    }
}
