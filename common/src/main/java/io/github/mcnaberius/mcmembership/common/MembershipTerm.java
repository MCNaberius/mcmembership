package io.github.mcnaberius.mcmembership.common;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** How long a title is given for, as a person or the AI writes it. */
public final class MembershipTerm {

    private static final Pattern PART = Pattern.compile("(\\d{1,5})([wdhm])");

    private MembershipTerm() {
    }

    /**
     * @param term such as {@code 30d} or {@code 1d12h}; blank or {@code permanent} for no end
     * @param now  when it starts
     * @return when it ends, or {@code null} when it never does
     * @throws IllegalArgumentException for anything else, zero included
     */
    public static Instant end(String term, Instant now) {
        String text = term == null ? "" : term.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty() || text.equals("permanent")) {
            return null;
        }
        Matcher part = PART.matcher(text);
        Duration total = Duration.ZERO;
        int read = 0;
        while (part.find() && part.start() == read) {
            long amount = Long.parseLong(part.group(1));
            total = total.plus(switch (part.group(2)) {
                case "w" -> Duration.ofDays(7 * amount);
                case "d" -> Duration.ofDays(amount);
                case "h" -> Duration.ofHours(amount);
                default -> Duration.ofMinutes(amount);
            });
            read = part.end();
        }
        if (read != text.length() || total.isZero()) {
            throw new IllegalArgumentException("A duration is such as 30d, 12h, 1d12h or permanent, not '" + term + "'.");
        }
        return now.plus(total);
    }
}
