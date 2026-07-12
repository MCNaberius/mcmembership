package io.github.mcnaberius.bukkit.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

/**
 * {@link InventoryHolder} marking an inventory as a membership GUI page and
 * carrying the state the click listener needs to paginate.
 */
public final class MembershipGuiHolder implements InventoryHolder {

    private final List<MembershipEntry> entries;
    private final int page;
    private Inventory inventory;

    /**
     * @param entries every membership row shown by the GUI, across all pages
     * @param page    the zero-based page this inventory displays
     */
    public MembershipGuiHolder(List<MembershipEntry> entries, int page) {
        this.entries = entries;
        this.page = page;
    }

    /**
     * @return every membership row shown by the GUI, across all pages
     */
    public List<MembershipEntry> getEntries() {
        return entries;
    }

    /**
     * @return the zero-based page this inventory displays
     */
    public int getPage() {
        return page;
    }

    /**
     * Binds the created inventory to this holder. Called once by the GUI builder.
     * @param inventory the inventory displaying this page
     */
    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
