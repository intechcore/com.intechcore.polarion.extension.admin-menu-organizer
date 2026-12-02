package com.intechcore.polarion.extension.admin_menu_organizer.menu;

import com.polarion.alm.administration.web.server.AdministrationPageExtender;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Polarion keeps the declared order, so the planner starts from it. */
class MenuOrderPlannerTest {

    private static AdministrationPageExtender entry(String folderId, String folderName, String name) {
        AdministrationPageExtender extender = new AdministrationPageExtender();
        extender.setId(name.toLowerCase());
        extender.setName(name);
        extender.setParentNodeId(folderId);
        extender.setParentNodeName(folderName);
        return extender;
    }

    /** Two extensions and an entry outside any folder, in declaration order. */
    private static List<AdministrationPageExtender> declared() {
        return List.of(
                entry("pdf", "PDF Export", "About"),
                entry("pdf", "PDF Export", "User Guide"),
                entry("pdf", "PDF Export", "CSS"),
                entry("diff", "diff tool", "About"),
                entry("diff", "diff tool", "Settings"),
                entry(null, null, "Audit Log"));
    }

    private static String folderOf(Object entry) {
        AdministrationPageExtender extender = (AdministrationPageExtender) entry;
        return extender.getParentNodeName() != null ? extender.getParentNodeName() : extender.getName();
    }

    private static List<String> folders(List<?> entries) {
        return new ArrayList<>(new LinkedHashSet<>(entries.stream().map(MenuOrderPlannerTest::folderOf).toList()));
    }

    private static List<Object> entriesOf(List<?> entries, String folder) {
        return entries.stream().filter(entry -> folderOf(entry).equals(folder)).map(Object.class::cast).toList();
    }

    private static void assertContiguousFolders(List<?> entries) {
        assertEquals(Set.copyOf(folders(entries)).size(), folders(entries).size());
        List<String> runs = new ArrayList<>();
        for (Object entry : entries) {
            if (runs.isEmpty() || !runs.getLast().equals(folderOf(entry))) {
                runs.add(folderOf(entry));
            }
        }
        assertEquals(folders(entries), runs, "every folder must be one contiguous block");
    }

    @Test
    void keepsTheDeclaredOrderWithTheModeOff() {
        List<AdministrationPageExtender> declared = declared();

        assertEquals(declared, MenuOrderPlanner.plan(declared, new MenuOrderModes(false)));
    }

    @Test
    void ordersFoldersAlphabeticallyAndKeepsTheEntriesInDeclaredOrder() {
        List<AdministrationPageExtender> declared = declared();

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertContiguousFolders(planned);
        assertEquals(List.of("Audit Log", "diff tool", "PDF Export"), folders(planned));
        for (String folder : folders(planned)) {
            assertEquals(entriesOf(declared, folder), entriesOf(planned, folder));
        }
        assertEquals(List.of(declared.get(5), declared.get(3), declared.get(4), declared.get(0), declared.get(1), declared.get(2)), planned);
    }

    /** A plain case-insensitive comparison puts every accented name after Z. */
    @Test
    void ordersAnAccentedFolderNameNextToItsBaseLetter() {
        AdministrationPageExtender zed = entry("zed", "Zed", "About");
        AdministrationPageExtender overview = entry("overview", "Übersicht", "About");
        AdministrationPageExtender tools = entry("tools", "tools", "About");
        AdministrationPageExtender apples = entry("apples", "Äpfel", "About");
        AdministrationPageExtender audit = entry("audit", "Audit Log", "About");
        List<AdministrationPageExtender> declared = List.of(zed, overview, tools, apples, audit);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(apples, audit, tools, overview, zed), planned);
    }

    /** Polarion's menu puts an entry that names only the folder id into the folder another entry names. */
    @Test
    void placesAnEntryGivingOnlyTheFolderIdInThatFolder() {
        AdministrationPageExtender about = entry("pdf", "PDF Export", "About");
        AdministrationPageExtender restApi = entry("pdf", null, "REST API");
        AdministrationPageExtender aaa = entry("aaa", "AAA", "About");
        List<AdministrationPageExtender> declared = List.of(about, restApi, aaa);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(aaa, about, restApi), planned);
    }

    /**
     * Polarion places a folder where the first entry naming it is. Two folders whose names compare equal
     * keep that place, and an entry that gives only the folder id must not move its folder ahead.
     */
    @Test
    void keepsAFolderWhereItsFirstNamingEntryIsWhenAnEntryGivesOnlyItsId() {
        AdministrationPageExtender restApi = entry("lower", null, "REST API");
        AdministrationPageExtender upperAbout = entry("upper", "PDF Export", "About");
        AdministrationPageExtender lowerAbout = entry("lower", "pdf export", "About");
        List<AdministrationPageExtender> declared = List.of(restApi, upperAbout, lowerAbout);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(upperAbout, restApi, lowerAbout), planned);
    }

    @Test
    void placesAnEntryGivingOnlyTheFolderNameInThatFolder() {
        AdministrationPageExtender about = entry("pdf", "PDF Export", "About");
        AdministrationPageExtender guide = entry(null, "PDF Export", "User Guide");
        AdministrationPageExtender zed = entry("zed", "Zed", "About");
        List<AdministrationPageExtender> declared = List.of(about, zed, guide);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(about, guide, zed), planned);
    }

    @Test
    void keepsAFolderNamedOnlyByNameTogether() {
        AdministrationPageExtender first = entry(null, "Tools", "First");
        AdministrationPageExtender second = entry(null, "Tools", "Second");
        AdministrationPageExtender other = entry("abc", "Abc", "About");
        List<AdministrationPageExtender> declared = List.of(first, other, second);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(other, first, second), planned);
    }

    @Test
    void neverChangesTheEntries() {
        List<AdministrationPageExtender> declared = declared();

        for (boolean folders : new boolean[]{false, true}) {
            List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(folders));
            assertEquals(declared.size(), planned.size());
            assertEquals(Set.copyOf(declared), Set.copyOf(planned));
        }
    }

    /**
     * An entry that gives a parent id but no parent name, and no other entry names that id either.
     * Polarion shows the id as the folder label, so the planner sorts by it.
     */
    @Test
    void sortsAFolderThatOnlyHasAnId() {
        AdministrationPageExtender zzz = new AdministrationPageExtender();
        zzz.setId("zzz-entry");
        zzz.setParentNodeId("zzz-folder");
        AdministrationPageExtender aaa = new AdministrationPageExtender();
        aaa.setId("aaa-entry");
        aaa.setParentNodeId("aaa-folder");
        List<AdministrationPageExtender> declared = List.of(zzz, aaa);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(aaa, zzz), planned);
    }

    /** An entry with an empty parent id belongs to no folder, so it is placed by its own name. */
    @Test
    void placesAnEntryWithAnEmptyParentIdOnItsOwn() {
        AdministrationPageExtender loose = new AdministrationPageExtender();
        loose.setId("loose");
        loose.setParentNodeId("");
        loose.setName("Loose entry");
        AdministrationPageExtender inFolder = new AdministrationPageExtender();
        inFolder.setId("about");
        inFolder.setParentNodeId("ext");
        inFolder.setParentNodeName("Alpha");
        List<AdministrationPageExtender> declared = List.of(loose, inFolder);

        List<AdministrationPageExtender> planned = MenuOrderPlanner.plan(declared, new MenuOrderModes(true));

        assertEquals(List.of(inFolder, loose), planned);
    }
}
