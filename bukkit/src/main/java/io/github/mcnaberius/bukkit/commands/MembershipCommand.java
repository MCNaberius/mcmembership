package io.github.mcnaberius.bukkit.commands;

import io.github.mcnaberius.api.identity.IdentitySource;
import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.api.model.Membership;
import io.github.mcnaberius.bukkit.config.MembershipTypeTextures;
import io.github.mcnaberius.bukkit.gui.MembershipEntry;
import io.github.mcnaberius.bukkit.gui.MembershipGui;
import io.github.mcnaberius.common.MCMembershipProvider;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code /membership} — opens the paged membership GUI for the sender's
 * <em>active identity</em>. No permission is required.
 * <p>
 * Memberships belong to identities, never to the raw player, so the command
 * first resolves the active MCIdentity identity and then loads that identity's
 * active memberships asynchronously before opening the GUI on the player's
 * thread. Every membership type renders as a custom head, textured through the
 * {@code types} config section (with the {@code default} texture as fallback).
 */
public class MembershipCommand implements CommandExecutor {

    private final MCMembershipProvider provider;

    /**
     * The active identity lookup, bound to the identity plugin at runtime.
     */
    private final IdentitySource identities;

    /**
     * Per-membership-type head textures from {@code config.yml}.
     */
    private final MembershipTypeTextures textures;

    /**
     * Logger used to report failures while assembling the GUI data.
     */
    private final Logger logger;

    /**
     * Constructs the command.
     * @param provider The membership provider.
     * @param identities The active identity lookup.
     * @param textures The per-type head textures.
     * @param logger The plugin logger for error reporting.
     */
    public MembershipCommand(MCMembershipProvider provider, IdentitySource identities,
                             MembershipTypeTextures textures, Logger logger) {
        this.provider = provider;
        this.identities = identities;
        this.textures = textures;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the membership GUI.");
            return true;
        }
        if (!identities.isReady()) {
            player.sendMessage(ChatColor.RED + "The identity system is not ready yet. Try again in a moment.");
            return true;
        }

        identities.activeIdentity(player.getUniqueId())
                .thenAccept(optIdentity -> optIdentity.ifPresentOrElse(
                        identityUuid -> openFor(player, identityUuid),
                        () -> player.sendMessage(ChatColor.RED
                                + "You have no active identity. Memberships belong to your active identity, so equip one first.")))
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE, "Failed to resolve the active identity for /membership", throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your memberships. Try again later.");
                    return null;
                });
        return true;
    }

    /**
     * Loads the identity's active memberships and opens the GUI.
     */
    private void openFor(Player player, UUID identityUuid) {
        provider.getAccountMemberships(AccountTypes.IDENTITY, identityUuid.toString())
                .thenAccept(memberships -> {
                    List<MembershipEntry> entries = new ArrayList<>(memberships.size());
                    for (Membership membership : memberships) {
                        entries.add(new MembershipEntry(
                                membership.type(),
                                membership.endedTime(),
                                textures.textureFor(membership.type())));
                    }
                    MembershipGui.open(player, entries, 0);
                })
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE, "Failed to load memberships for identity " + identityUuid, throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your memberships. Try again later.");
                    return null;
                });
    }
}
