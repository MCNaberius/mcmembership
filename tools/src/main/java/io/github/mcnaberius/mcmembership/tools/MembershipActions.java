package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.concurrent.CompletableFuture;

/**
 * What the title commands and tools do, each answering the text for the person who asked. A refusal
 * fails the future with an {@link IllegalArgumentException} that says why. A player is a name or a
 * UUID.
 */
public interface MembershipActions {

    /** @return every title */
    CompletableFuture<String> titles();

    CompletableFuture<String> createTitle(String name, String displayName, String texture);

    CompletableFuture<String> renameTitle(String name, String newName);

    CompletableFuture<String> setDisplayName(String name, String displayName);

    /** A blank texture is the default one. */
    CompletableFuture<String> setTexture(String name, String texture);

    CompletableFuture<String> deleteTitle(String name);

    CompletableFuture<String> holders(String name);

    CompletableFuture<String> memberships(String player);

    /** How often and when the player who asks got each title. */
    CompletableFuture<String> myHistory(ToolCaller caller);

    /** How often and when a player got titles. A blank title is every title. */
    CompletableFuture<String> history(String player, String title);

    /** Who got a title, how often and when. */
    CompletableFuture<String> titleHistory(String title);

    /** A blank duration never ends. */
    CompletableFuture<String> give(String player, String title, String duration);

    /** Makes the title first when there is none of that name. A blank duration never ends. */
    CompletableFuture<String> giveNew(String player, String title, String displayName, String duration);

    CompletableFuture<String> revoke(String player, String title);
}
