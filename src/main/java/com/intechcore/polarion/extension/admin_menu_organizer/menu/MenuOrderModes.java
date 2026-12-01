package com.intechcore.polarion.extension.admin_menu_organizer.menu;

/**
 * The ordering mode of the administration menu. Off means Polarion's own order, which is what a server
 * that never configured this extension gets.
 *
 * @param foldersAlphabetically sort the folders by name instead of leaving them where Polarion put them
 */
public record MenuOrderModes(boolean foldersAlphabetically) {

    /** Whether the modes ask for Polarion's own order, which means there is nothing to reorder. */
    public boolean polarionsOwnOrder() {
        return !foldersAlphabetically;
    }
}
