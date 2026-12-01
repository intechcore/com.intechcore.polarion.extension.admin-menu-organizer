package com.intechcore.polarion.extension.admin_menu_organizer.settings;

import ch.sbb.polarion.extension.generic.settings.SettingsModel;
import com.intechcore.polarion.extension.admin_menu_organizer.menu.MenuOrderModes;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The ordering mode of the administration menu. It is off by default, which changes nothing. A stored
 * {@code ENTRIES IN DECLARATION ORDER} entry from an earlier version is ignored.
 */
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@NoArgsConstructor
public class MenuOrderSettingsModel extends SettingsModel {

    private static final String FOLDERS_ALPHABETICALLY = "FOLDERS ALPHABETICALLY";

    private boolean foldersAlphabetically;

    /** The stored flag as the menu package takes it. Not a bean getter, so it is not serialized. */
    public MenuOrderModes modes() {
        return new MenuOrderModes(foldersAlphabetically);
    }

    @Override
    protected String serializeModelData() {
        return serializeEntry(FOLDERS_ALPHABETICALLY, String.valueOf(foldersAlphabetically));
    }

    @Override
    protected void deserializeModelData(String serializedString) {
        foldersAlphabetically = Boolean.parseBoolean(deserializeEntry(FOLDERS_ALPHABETICALLY, serializedString));
    }
}
