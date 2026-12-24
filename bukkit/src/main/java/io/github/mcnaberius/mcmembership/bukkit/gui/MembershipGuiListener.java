package io.github.mcnaberius.mcmembership.bukkit.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Handles clicks inside the membership GUI: every interaction is display-only,
 * so clicks are cancelled, and the navigation arrows re-open the adjacent page.
 */
public class MembershipGuiListener implements Listener {

    private final MembershipGui gui;

    /**
     * @param gui opens the adjacent page
     */
    public MembershipGuiListener(MembershipGui gui) {
        this.gui = gui;
    }

    /**
     * Cancels interactions with the membership GUI and paginates on arrow clicks.
     * @param event the click event
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MembershipGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getInventory()) {
            return;
        }
        if (event.getSlot() == holder.getPreviousSlot() && holder.getPage() > 0) {
            gui.open(player, holder.getEntries(), holder.getPage() - 1);
        } else if (event.getSlot() == holder.getNextSlot()
                && holder.getPage() < MembershipGui.pageCount(holder.getEntries().size()) - 1) {
            gui.open(player, holder.getEntries(), holder.getPage() + 1);
        }
    }

    /**
     * Cancels drags inside the membership GUI, which is display-only.
     * @param event the drag event
     */
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MembershipGuiHolder) {
            event.setCancelled(true);
        }
    }
}
