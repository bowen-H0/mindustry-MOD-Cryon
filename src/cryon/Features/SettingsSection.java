package cryon.Features;

import arc.func.Cons;
import mindustry.ui.dialogs.SettingsMenuDialog.SettingsTable;
import mindustry.ui.dialogs.SettingsMenuDialog.SettingsTable.Setting;

/** Keep action panels inside native categories, including after a resize or settings rebuild. */
public final class SettingsSection extends Setting{
    private final String heading;
    private final Cons<SettingsTable> contents;

    public SettingsSection(String heading, Cons<SettingsTable> contents){
        super("cryon-section");
        this.heading = heading;
        this.contents = contents;
        // Action panels are not preference keys for the native reset button to delete.
        name = title = null;
    }

    @Override
    public void add(SettingsTable table){
        table.add("@" + heading).left().padTop(20f).padBottom(6f).row();
        contents.get(table);
    }
}
