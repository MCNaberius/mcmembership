package io.github.mcnaberius.bukkit.gui;

import io.github.mcnaberius.bukkit.scheduler.Schedulers;
import io.github.mcnaberius.bukkit.util.SkullTextures;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The paged {@code /membership} GUI: one custom head per active membership of
 * the viewing identity, with previous/next navigation when the memberships do
 * not fit a single page. One identity can hold several membership types at
 * once (e.g. {@code vip} and {@code mvp}), so every type is its own row.
 */
public final class MembershipGui {

    /** Number of membership slots per page; the last row is reserved for navigation. */
    public static final int PAGE_SIZE = 45;

    /** Slot of the previous-page button inside the navigation row. */
    public static final int PREVIOUS_SLOT = 45;

    /** Slot of the next-page button inside the navigation row. */
    public static final int NEXT_SLOT = 53;

    private static final DateTimeFormatter EXPIRY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private MembershipGui() {
    }

    /**
     * Opens one page of the membership GUI, hopping onto the thread that owns
     * the player before touching the inventory API (main thread on
     * Spigot/Paper, region thread on Folia). Safe to call from asynchronous
     * callbacks.
     *
     * @param player  the player viewing the GUI
     * @param entries every membership row, across all pages
     * @param page    the zero-based page to show, clamped into range
     */
    public static void open(Player player, List<MembershipEntry> entries, int page) {
        int pageCount = pageCount(entries.size());
        int clamped = Math.min(Math.max(page, 0), pageCount - 1);

        Schedulers.runForEntity(player, () -> {
            MembershipGuiHolder holder = new MembershipGuiHolder(entries, clamped);
            Inventory gui = Bukkit.createInventory(holder, 54,
                    "Memberships (" + (clamped + 1) + "/" + pageCount + ")");
            holder.setInventory(gui);

            int start = clamped * PAGE_SIZE;
            int end = Math.min(start + PAGE_SIZE, entries.size());
            for (int i = start; i < end; i++) {
                gui.setItem(i - start, membershipItem(entries.get(i)));
            }

            ItemStack filler = namedItem(new ItemStack(Material.BLACK_STAINED_GLASS_PANE), " ", List.of());
            for (int slot = PAGE_SIZE; slot < 54; slot++) {
                gui.setItem(slot, filler);
            }
            if (clamped > 0) {
                gui.setItem(PREVIOUS_SLOT, namedItem(new ItemStack(Material.ARROW),
                        ChatColor.YELLOW + "Previous Page", List.of()));
            }
            if (clamped < pageCount - 1) {
                gui.setItem(NEXT_SLOT, namedItem(new ItemStack(Material.ARROW),
                        ChatColor.YELLOW + "Next Page", List.of()));
            }

            player.openInventory(gui);
        });
    }

    /**
     * Computes how many pages are needed for the given number of memberships
     * (always at least one, so an identity without memberships still opens an
     * empty GUI).
     *
     * @param entryCount the total number of membership rows
     * @return the number of pages
     */
    public static int pageCount(int entryCount) {
        return Math.max(1, (entryCount + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /**
     * Builds the head item for one membership row.
     */
    private static ItemStack membershipItem(MembershipEntry entry) {
        List<String> lore = new ArrayList<>();
        lore.add(entry.endedTime() == null
                ? ChatColor.GRAY + "Never expires"
                : ChatColor.GRAY + "Expires: " + ChatColor.WHITE + EXPIRY_FORMAT.format(entry.endedTime()));
        return namedItem(SkullTextures.createHead(entry.texture()),
                ChatColor.GOLD + entry.type(), lore);
    }

    /**
     * Applies a display name and lore to an item.
     */
    private static ItemStack namedItem(ItemStack item, String name, List<String> lore) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
