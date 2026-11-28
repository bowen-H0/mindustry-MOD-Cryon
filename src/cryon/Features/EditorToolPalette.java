package cryon.Features;

import arc.Core;
import arc.Events;
import arc.input.KeyCode;
import arc.scene.Element;
import arc.scene.Group;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import mindustry.Vars;
import mindustry.editor.EditorTool;
import mindustry.game.EventType.*;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;

/** Reuses native tool widgets (including their alternate modes) in a persistent recent-tools palette. */
public final class EditorToolPalette{
    private static final String key="cryon-editor-recent-tools",name="cryon-editor-tool-palette";
    private static final String clipboard="clipboard";
    private static final int limit=5;
    private static final ObjectMap<EditorTool,Element> widgets=new ObjectMap<>();
    private static final ObjectMap<EditorTool,ImageButton> buttons=new ObjectMap<>();
    private static Table palette;
    private static ImageButton menuButton,gridButton;
    private static EditorTool lastTool;
    private EditorToolPalette(){}
    public static void install(){Events.on(ClientLoadEvent.class,e->Events.run(Trigger.update,EditorToolPalette::update));}
    static void update(){
        if(Vars.ui==null||!Vars.ui.editor.isShown()||Vars.state.isGame())return;
        Table current=Vars.ui.editor.find(name);
        if(current==null){
            ImageButton first=Vars.ui.editor.find(e->e instanceof ImageButton b&&b.getStyle().imageUp==Vars.ui.getIcon(EditorTool.zoom.name()));
            if(first==null||first.parent==null||!(first.parent.parent instanceof Table))return;
            Table nativeTools=(Table)first.parent.parent;
            menuButton=nativeTools.find(e->e instanceof ImageButton b&&b.getStyle().imageUp==Icon.menu);
            gridButton=nativeTools.find(e->e instanceof ImageButton b&&b.getStyle().imageUp==Icon.grid);
            if(menuButton==null||gridButton==null)return;
            menuButton.name="cryon-editor-fixed-menu";gridButton.name="cryon-editor-fixed-grid";
            widgets.clear();buttons.clear();
            for(EditorTool tool:EditorTool.all){
                ImageButton button=nativeTools.find(e->e instanceof ImageButton b&&b.getStyle().imageUp==Vars.ui.getIcon(tool.name()));
                if(button==null)return;
                widgets.put(tool,button.parent);buttons.put(tool,button);
                button.name="cryon-editor-native-tool-"+tool.name();
                button.clicked(()->remember(tool.name()));
            }
            Seq<Element> elements=new Seq<>();Seq<Cell<?>> constraints=new Seq<>();Seq<Boolean> rows=new Seq<>();
            for(Cell<?> cell:nativeTools.getCells()){
                elements.add(cell.get());constraints.add(new Cell<>().set(cell));rows.add(cell.isEndRow());
            }
            nativeTools.clearChildren();palette=new Table();palette.name=name;boolean inserted=false;
            float size=Vars.mobile?50f:58f;
            for(int i=0;i<elements.size;i++){
                Element element=elements.get(i);
                if(element==menuButton||element==gridButton||widgets.containsValue(element,true)){
                    if(!inserted){nativeTools.add(palette).colspan(3).size(size*3f,size*3f);nativeTools.row();inserted=true;}
                }else{nativeTools.add(element).set(constraints.get(i));if(rows.get(i))nativeTools.row();}
            }
            rebuild();lastTool=Vars.ui.editor.getView().getTool();
        }else palette=current;
        EditorTool active=Vars.ui.editor.getView().getTool();
        if(!EditorSelectionTool.isActive()&&!Core.input.shift()&&!Core.input.alt()&&!Core.input.keyDown(KeyCode.mouseMiddle)){
            if(lastTool!=active)remember(active.name());lastTool=active;
        }
    }
    private static Seq<String> recent(){
        Seq<String> values=new Seq<>();
        for(String value:Core.settings.getString(key,"").split(","))if(valid(value)&&values.size<limit)values.addUnique(value);
        for(String value:new String[]{clipboard,"pencil","line","eraser","fill"})if(values.size<limit)values.addUnique(value);
        return values;
    }
    private static boolean valid(String value){if(clipboard.equals(value))return true;for(EditorTool t:EditorTool.all)if(t.name().equals(value))return true;return false;}
    public static void remember(String id){
        Seq<String> values=recent();values.remove(id);values.insert(0,id);values.truncate(limit);
        Core.settings.put(key,values.toString(","));rebuild();
    }
    private static void rebuild(){
        if(palette==null)return;
        // Detach reused native stacks before re-adding them; no native listeners are replaced.
        palette.clearChildren();float size=Vars.mobile?50f:58f;palette.defaults().size(size);
        palette.add(menuButton);palette.add(gridButton);
        int count=2;
        for(String id:recent()){
            if(clipboard.equals(id))palette.button(Icon.copy,Styles.squareTogglei,()->{remember(clipboard);EditorSelectionTool.beginSelect();})
                .name("cryon-editor-clipboard-tool").tooltip("@cryon.editor.clipboard.title");
            else{
                EditorTool tool=EditorTool.valueOf(id);Element widget=widgets.get(tool);
                if(widget!=null)palette.add(widget).tooltip(Core.bundle.get("cryon.editor.tools."+tool.name())+" ["+tool.key+"]");
            }
            if(++count%3==0)palette.row();
        }
        TextButton all=palette.button("@cryon.editor.tools.more",Styles.flatt,EditorToolPalette::showTools)
            .name("cryon-editor-all-tools").tooltip("@cryon.editor.tools.more").get();
        all.getLabel().setFontScale(0.65f);all.getLabelCell().minWidth(0f);
    }
    public static void showTools(){
        BaseDialog dialog=new BaseDialog("@cryon.editor.tools.all");dialog.name="cryon-editor-tool-dialog";
        Table list=new Table();list.defaults().height(56f).growX().pad(3f);
        list.button("@cryon.editor.clipboard.title",Icon.copy,Styles.flatt,()->{dialog.hide();remember(clipboard);EditorSelectionTool.beginSelect();})
            .name("cryon-editor-tool-choice-clipboard").row();
        for(EditorTool tool:EditorTool.all){
            list.button(Core.bundle.get("cryon.editor.tools."+tool.name()),Vars.ui.getIcon(tool.name()),Styles.flatt,()->{
                dialog.hide();buttons.get(tool).fireClick();remember(tool.name());lastTool=tool;
            }).name("cryon-editor-tool-choice-"+tool.name()).row();
        }
        dialog.cont.pane(list).width(Math.min(430f,Core.scene.getWidth()-60f)).maxHeight(Math.max(160f,Core.scene.getHeight()-180f));
        dialog.addCloseButton();dialog.show();
    }
}
