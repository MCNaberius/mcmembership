package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The titles, and what may be done with them. A refusal fails the future with an
 * {@link IllegalArgumentException} whose text is for the person who asked.
 */
public final class Titles {

    private static final String NAME = "[a-z0-9_]{1,50}";

    private static final int MAX_DISPLAY_NAME = 64;

    private static final int MAX_TEXTURE = 4000;

    private final IMembershipDatabase database;

    private final MembershipCache cache;

    /** The names of the last list read, for tab completion. */
    private volatile List<String> names = List.of();

    /**
     * @param database where titles are kept
     * @param cache    the memberships, which carry title names
     */
    public Titles(IMembershipDatabase database, MembershipCache cache) {
        this.database = Objects.requireNonNull(database, "database");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /** @return every title */
    public CompletableFuture<List<Title>> list() {
        return this.database.getTitles().thenApply(titles -> {
            this.names = titles.stream().map(Title::name).toList();
            return titles;
        });
    }

    /** @return the names as they were last read, without asking the database */
    public List<String> knownNames() {
        return this.names;
    }

    /**
     * Finds a title as people and the AI write it: {@code zombie_slayer} is also found as {@code Zombie Slayer}.
     *
     * @param name a title name in any case, with anything but a-z and 0-9 read as {@code _}, or the display name
     *             when one title alone has it
     * @return the title, or empty when there is none of that name
     */
    public CompletableFuture<Optional<Title>> find(String name) {
        String exact = normalized(name);
        String written = written(name);
        return list().thenApply(titles -> only(titles, title -> title.name().equals(exact))
                .or(() -> only(titles, title -> title.name().equals(written)))
                .or(() -> only(titles, title -> normalized(title.displayName()).equals(exact))));
    }

    private static Optional<Title> only(List<Title> titles, Predicate<Title> wanted) {
        List<Title> found = titles.stream().filter(wanted).toList();
        return found.size() == 1 ? Optional.of(found.getFirst()) : Optional.empty();
    }

    /**
     * @param name a title name, in any case
     * @return the title; the future fails when there is none of that name
     */
    public CompletableFuture<Title> require(String name) {
        return find(name).thenApply(title -> title.orElseThrow(() -> new IllegalArgumentException(
                "No title is named '" + normalized(name) + "'. Make it first with /membership title create.")));
    }

    /**
     * Makes a title.
     *
     * @param name        the new name
     * @param displayName what players read; blank for the name
     * @param texture     the head texture; blank for the default one
     * @return the title
     */
    public CompletableFuture<Title> create(String name, String displayName, String texture) {
        return CompletableFuture.completedFuture(null).thenCompose(ignored -> {
            String checked = checkedName(name);
            Title title = new Title(UUID.randomUUID().toString(), checked,
                    displayName == null || displayName.isBlank() ? checked : checkedDisplayName(displayName),
                    checkedTexture(texture), Instant.now().truncatedTo(ChronoUnit.SECONDS));
            return this.database.createTitle(title).thenCompose(created -> {
                require(created, "A title named '" + checked + "' already exists.");
                return list().thenApply(titles -> title);
            });
        });
    }

    /**
     * @param name        a title name; anything but a-z and 0-9 becomes {@code _}, so {@code Zombie Slayer} is
     *                    {@code zombie_slayer}
     * @param displayName what players read when it is made; blank for the name as given
     * @return the title of that name, made when there was none
     */
    public CompletableFuture<Title> findOrCreate(String name, String displayName) {
        String wanted = written(name);
        return find(name).thenCompose(title -> title.isPresent()
                ? CompletableFuture.completedFuture(title.get())
                : create(wanted, displayName == null || displayName.isBlank() ? name : displayName, null)
                        // Another player or server may have made it just now.
                        .exceptionallyCompose(failure -> find(wanted).thenApply(made -> made.orElseThrow(() ->
                                new CompletionException(failure instanceof CompletionException
                                        ? failure.getCause() : failure)))));
    }

    /**
     * @param name    the title
     * @param newName the name it gets
     * @return the changed title
     */
    public CompletableFuture<Title> rename(String name, String newName) {
        return change(name, title -> new Title(title.id(), checkedName(newName), title.displayName(),
                title.texture(), title.createdAt()));
    }

    /**
     * @param name        the title
     * @param displayName what players read from now on
     * @return the changed title
     */
    public CompletableFuture<Title> setDisplayName(String name, String displayName) {
        return change(name, title -> new Title(title.id(), title.name(), checkedDisplayName(displayName),
                title.texture(), title.createdAt()));
    }

    /**
     * @param name    the title
     * @param texture the base64 head texture; blank for the default one
     * @return the changed title
     */
    public CompletableFuture<Title> setTexture(String name, String texture) {
        return change(name, title -> new Title(title.id(), title.name(), title.displayName(),
                checkedTexture(texture), title.createdAt()));
    }

    /**
     * @param name the title, which nobody may hold
     * @return what was deleted
     */
    public CompletableFuture<Title> delete(String name) {
        return require(name).thenCompose(title -> this.database.deleteTitle(title).thenCompose(deleted -> {
            require(deleted, "'" + title.name() + "' is still held. Revoke it from its holders first.");
            this.cache.clear();
            return list().thenApply(titles -> title);
        }));
    }

    /**
     * @param name  the title
     * @param limit the most memberships to answer
     * @return the memberships of it that have not ended
     */
    public CompletableFuture<List<Membership>> holders(String name, int limit) {
        return require(name).thenCompose(title -> this.database.getHolders(title, limit));
    }

    private CompletableFuture<Title> change(String name, UnaryOperator<Title> edit) {
        return require(name).thenCompose(before -> {
            Title after = edit.apply(before);
            return this.database.updateTitle(before, after).thenCompose(updated -> {
                require(updated, "Could not change '" + before.name() + "': the name '" + after.name()
                        + "' is taken, or the title was deleted.");
                this.cache.clear();
                return list().thenApply(titles -> after);
            });
        });
    }

    private static void require(boolean done, String refusal) {
        if (!done) {
            throw new IllegalArgumentException(refusal);
        }
    }

    private static String normalized(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    /** {@code Zombie Slayer} as a title name: {@code zombie_slayer}. */
    private static String written(String name) {
        return normalized(name).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    private static String checkedName(String name) {
        String checked = normalized(name);
        require(checked.matches(NAME), "A title name has 1 to 50 of a-z, 0-9 and _.");
        return checked;
    }

    private static String checkedDisplayName(String displayName) {
        String checked = displayName == null ? "" : displayName.trim();
        require(!checked.isEmpty() && checked.length() <= MAX_DISPLAY_NAME
                        && checked.chars().noneMatch(Character::isISOControl),
                "A display name has 1 to " + MAX_DISPLAY_NAME + " characters.");
        return checked;
    }

    private static String checkedTexture(String texture) {
        if (texture == null || texture.isBlank() || texture.trim().equalsIgnoreCase("default")) {
            return null;
        }
        String checked = texture.trim();
        require(checked.length() <= MAX_TEXTURE && isBase64(checked), "A texture is the base64 value of a head.");
        return checked;
    }

    private static boolean isBase64(String text) {
        try {
            Base64.getDecoder().decode(text);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
