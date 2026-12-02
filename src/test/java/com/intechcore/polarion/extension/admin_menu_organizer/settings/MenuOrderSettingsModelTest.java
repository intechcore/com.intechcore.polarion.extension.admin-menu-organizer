package com.intechcore.polarion.extension.admin_menu_organizer.settings;

import com.intechcore.polarion.extension.admin_menu_organizer.menu.MenuOrderModes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuOrderSettingsModelTest {

    private static final String REMOVED_ENTRY = "ENTRIES IN DECLARATION ORDER";

    private static MenuOrderSettingsModel model(boolean foldersAlphabetically) {
        MenuOrderSettingsModel model = new MenuOrderSettingsModel();
        model.setFoldersAlphabetically(foldersAlphabetically);
        return model;
    }

    @Test
    void theModeIsOffByDefault() {
        MenuOrderSettingsModel model = new MenuOrderSettingsModel();

        assertFalse(model.isFoldersAlphabetically());
        assertTrue(model.modes().polarionsOwnOrder());
    }

    @Test
    void modes_carriesTheFlag() {
        assertEquals(new MenuOrderModes(true), model(true).modes());
        assertEquals(new MenuOrderModes(false), model(false).modes());
    }

    /** The stored text is what a revision holds, so the mode has to survive the round trip. */
    @Test
    void survivesSerialization() {
        MenuOrderSettingsModel stored = new MenuOrderSettingsModel();
        stored.setName("Default");
        stored.setFoldersAlphabetically(true);

        MenuOrderSettingsModel read = new MenuOrderSettingsModel();
        read.deserialize(stored.serialize());

        assertTrue(read.isFoldersAlphabetically());
    }

    @Test
    void readsAMissingEntryAsOff() {
        MenuOrderSettingsModel read = new MenuOrderSettingsModel();

        read.deserialize(new MenuOrderSettingsModel().serialize());

        assertFalse(read.isFoldersAlphabetically());
    }

    /** A setting stored by an earlier version holds an entry for the removed mode. It is ignored. */
    @Test
    void ignoresTheEntryOfTheRemovedMode() {
        for (boolean foldersAlphabetically : new boolean[]{false, true}) {
            MenuOrderSettingsModel stored = new StoredByAnEarlierVersion();
            stored.setName("Default");
            stored.setFoldersAlphabetically(foldersAlphabetically);
            String serialized = stored.serialize();
            assertTrue(serialized.contains(REMOVED_ENTRY));

            MenuOrderSettingsModel read = new MenuOrderSettingsModel();
            read.deserialize(serialized);

            assertEquals(foldersAlphabetically, read.isFoldersAlphabetically());
            assertEquals(new MenuOrderModes(foldersAlphabetically), read.modes());
            assertFalse(read.serialize().contains(REMOVED_ENTRY));
        }
    }

    @Test
    void equalsAndHashCodeFollowTheMode() {
        assertEquals(model(true), model(true));
        assertEquals(model(true).hashCode(), model(true).hashCode());
        assertNotEquals(model(true).hashCode(), model(false).hashCode());
        assertNotEquals(model(true), model(false));
        assertNotEquals(model(true), null);
        assertNotEquals(model(true), "not a model");
    }

    @Test
    void equalsCoversTheInheritedFieldsAndSubclasses() {
        MenuOrderSettingsModel model = model(true);
        assertEquals(model, model);

        MenuOrderSettingsModel named = model(true);
        named.setName("Default");
        assertNotEquals(model, named);

        // A type that refuses to be compared is not equal, whatever its fields hold.
        MenuOrderSettingsModel refusing = new RefusesComparison();
        refusing.setFoldersAlphabetically(true);
        assertNotEquals(model, refusing);
    }

    /** Stands in for a future subclass that does not want to equal its parent type. */
    private static final class RefusesComparison extends MenuOrderSettingsModel {
        @Override
        protected boolean canEqual(Object other) {
            return false;
        }
    }

    /** Writes the setting as an earlier version did, with the entry of the removed mode switched on. */
    private static final class StoredByAnEarlierVersion extends MenuOrderSettingsModel {
        @Override
        protected String serializeModelData() {
            return super.serializeModelData() + serializeEntry(REMOVED_ENTRY, "true");
        }
    }
}
