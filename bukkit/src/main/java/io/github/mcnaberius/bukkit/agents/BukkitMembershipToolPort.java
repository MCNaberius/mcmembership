package io.github.mcnaberius.bukkit.agents;

import io.github.mcnaberius.api.account.MembershipAccountSource;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcnaberius.tools.MembershipToolPort;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serves the membership tools from the running plugin.
 * <p>
 * The lookup goes through the same {@link MembershipAccountSource} and
 * {@link MCMembershipProvider} as {@code /membership}, so a tool answers about
 * exactly the account the GUI shows: the active identity where MCIdentity is
 * installed, the player account where it is not. Both are asynchronous, and
 * nothing here touches a player entity — the online check only reads the
 * server's player list — so it is safe from any thread, Folia included.
 * </p>
 */
public final class BukkitMembershipToolPort implements MembershipToolPort {

    private final Plugin plugin;

    private final MCMembershipProvider provider;

    private final MembershipAccountSource accounts;

    private final Logger logger;

    /**
     * @param plugin   this plugin, used for the online check and the enabled state
     * @param provider the membership provider
     * @param accounts the account binding chosen at enable time
     */
    public BukkitMembershipToolPort(Plugin plugin, MCMembershipProvider provider, MembershipAccountSource accounts) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.logger = plugin.getLogger();
    }

    @Override
    public boolean isOnlinePlayer(UUID playerUuid) {
        return playerUuid != null && plugin.getServer().getPlayer(playerUuid) != null;
    }

    @Override
    public CompletableFuture<Snapshot> memberships(UUID playerUuid) {
        String accountType = accounts.accountType();
        // A tool registered before a reload can outlive this plugin's enable.
        if (!plugin.isEnabled() || !accounts.isReady()) {
            return CompletableFuture.completedFuture(Snapshot.notReady(accountType));
        }
        return accounts.accountUuid(playerUuid)
                .thenCompose(account -> account.isEmpty()
                        ? CompletableFuture.completedFuture(Snapshot.noAccount(accountType))
                        : provider.getAccountMemberships(accountType, account.get().toString())
                                .thenApply(memberships -> Snapshot.ok(accountType, memberships)))
                .whenComplete((snapshot, failure) -> {
                    if (failure != null) {
                        logger.log(Level.SEVERE, "Failed to load memberships for an AI tool call", failure);
                    }
                });
    }
}
