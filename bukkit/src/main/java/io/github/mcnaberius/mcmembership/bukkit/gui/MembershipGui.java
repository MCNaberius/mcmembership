package io.github.mcnaberius.mcmembership.bukkit.gui;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;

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
 * the viewing player, with previous/next navigation when the memberships do
 * not fit a single page. One player can hold several membership types at
 * once (e.g. {@code vip} and {@code mvp}), so every type is its own row.
 *
 * <p>The inventory height grows with the memberships shown on the current page:
 * five memberships fill a single row, ten span two rows, and so on, with any
 * leftover slots (and the navigation row, when paging is needed) padded with
 * a tooltip-less black glass pane.
 */
public final class MembershipGui {

    /** Columns in one inventory row, fixed by the Bukkit chest layout. */
    private static final int COLUMNS = 9;

    /** Maximum rows a Bukkit chest inventory can display. */
    private static final int MAX_ROWS = 6;

    /**
     * Number of membership slots per page. Five rows of memberships, leaving the
     * sixth row for navigation when more than one page is required.
     */
    public static final int PAGE_SIZE = (MAX_ROWS - 1) * COLUMNS;

    private static final DateTimeFormatter EXPIRY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final PlatformScheduler scheduler;

    /**
     * @param scheduler reaches the thread that owns the viewing player
     */
    public MembershipGui(PlatformScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /**
     * Opens one page of the membership GUI, hopping onto the thread that owns
     * the player before touching the inventory API (main thread on
     * Spigot/Paper, region thread on Folia). Safe to call from asynchronous
     * callbacks.
     *
     * <p>The inventory is sized to the memberships on this page: one row per
     * nine memberships, plus a navigation row when the GUI spans several pages.
     *
     * @param player  the player viewing the GUI
     * @param entries every membership row, across all pages
     * @param page    the zero-based page to show, clamped into range
     */
    public void open(Player player, List<MembershipEntry> entries, int page) {
        int pageCount = pageCount(entries.size());
        int clamped = Math.min(Math.max(page, 0), pageCount - 1);
        boolean paginated = pageCount > 1;

        scheduler.runForEntity(player, () -> {
            int start = clamped * PAGE_SIZE;
            int end = Math.min(start + PAGE_SIZE, entries.size());
            int shown = end - start;

            int contentRows = Math.max(1, (shown + COLUMNS - 1) / COLUMNS);
            int rows = contentRows + (paginated ? 1 : 0);
            int size = rows * COLUMNS;
            int contentSlots = contentRows * COLUMNS;

            int previousSlot = paginated ? contentSlots : -1;
            int nextSlot = paginated ? contentSlots + COLUMNS - 1 : -1;

            MembershipGuiHolder holder = new MembershipGuiHolder(entries, clamped, previousSlot, nextSlot);
            Inventory gui = Bukkit.createInventory(holder, size,
                    "Memberships (" + (clamped + 1) + "/" + pageCount + ")");
            holder.setInventory(gui);

            for (int i = start; i < end; i++) {
                gui.setItem(i - start, membershipItem(entries.get(i)));
            }

            ItemStack filler = fillerItem();
            for (int slot = shown; slot < size; slot++) {
                gui.setItem(slot, filler);
            }
            if (paginated && clamped > 0) {
                gui.setItem(previousSlot, namedItem(new ItemStack(Material.ARROW),
                        ChatColor.YELLOW + "Previous Page", List.of()));
            }
            if (paginated && clamped < pageCount - 1) {
                gui.setItem(nextSlot, namedItem(new ItemStack(Material.ARROW),
                        ChatColor.YELLOW + "Next Page", List.of()));
            }

            player.openInventory(gui);
        });
    }

    /**
     * Computes how many pages are needed for the given number of memberships
     * (always at least one, so a player without memberships still opens an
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
     * Builds the black glass pane used to pad empty slots. The tooltip is
     * hidden so the pane shows no hover text at all.
     */
    private static ItemStack fillerItem() {
        ItemStack filler = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setHideTooltip(true);
            filler.setItemMeta(meta);
        }
        return filler;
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
