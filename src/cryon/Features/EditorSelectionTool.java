package cryon.Features;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.graphics.Pixmap;
import arc.graphics.g2d.*;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.Slider;
import arc.scene.ui.Button;
import arc.scene.ui.CheckBox;
import arc.scene.ui.TextButton;
import arc.scene.ui.Dialog;
import arc.scene.ui.layout.Table;
import arc.struct.*;
import arc.util.Reflect;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.editor.*;
import mindustry.game.EventType.*;
import mindustry.gen.Icon;
import mindustry.graphics.Pal;
import mindustry.ui.Styles;
import mindustry.core.Platform;
import mindustry.world.Tiles;

/** Modal select -> copy -> drag/transform -> commit workflow. Map navigation is frozen until exit. */
public final class EditorSelectionTool{
    private enum Mode{ idle,select,paste }
    private static final EditorClipboard.Options options=new EditorClipboard.Options();
    private static final ObjectMap<Element,Boolean> hidden=new ObjectMap<>();
    private static MapView view;
    private static EditorTool previousTool;
    private static Element previousKeyboard,previousScroll;
    private static Tiles document;
    private static Element shield;
    private static Table panel;
    private static Slider angleSlider;
    private static EditorClipboard clipboard;
    private static EditorClipboard.Plan preview;
    private static Mode mode=Mode.idle;
    private static boolean installed,selected,dragging,syncing,excluding;
    private static int x1,y1,x2,y2,anchorX,anchorY,dragX,dragY;
    private static int activePointer=-1;
    private static float lockedZoom,lockedX,lockedY,pivotX,pivotY;
    private static String status="";
    private static final Vec2 position=new Vec2();

    private EditorSelectionTool(){}
    public static void install(){
        if(Vars.headless||installed)return;
        installed=true;EditorToolPalette.install();
        Events.on(ClientLoadEvent.class,e->Events.run(Trigger.update,EditorSelectionTool::update));
    }
    private static boolean editing(){return Vars.ui!=null&&Vars.ui.editor.isShown()&&!Vars.state.isGame()&&Vars.editor.width()>0;}
    public static boolean isActive(){return mode!=Mode.idle;}
    private static boolean editorOnTop(){
        // Scene.getDialog only checks focus; our input shield owns that focus.
        var children=Core.scene.root.getChildren();
        for(int i=children.size-1;i>=0;i--){
            Element child=children.get(i);
            if(child instanceof Dialog dialog&&dialog.visible&&dialog.isShown())return dialog==Vars.ui.editor;
        }
        return false;
    }
    private static void update(){
        if(!editing()){if(isActive())finish();return;}
        MapView current=Vars.ui.editor.getView();
        if(isActive()&&(view!=current||document!=Vars.world.tiles||shield.parent!=Vars.ui.editor)){finish();return;}
        view=current;document=Vars.world.tiles;
        if(!isActive())return;
        freezeCamera();layout();
        if(!editorOnTop())return;
        if(Core.input.keyTap(KeyCode.escape)||Core.input.keyTap(KeyCode.back)){finish();return;}
        if(Core.input.ctrl()&&Core.input.keyTap(KeyCode.c))copySelection();
        if(Core.input.ctrl()&&Core.input.keyTap(KeyCode.v))commit();
    }
    public static void beginSelect(){
        if(!editing())return;
        if(isActive())finish();
        view=Vars.ui.editor.getView();document=Vars.world.tiles;previousTool=view.getTool();
        previousKeyboard=Core.scene.getKeyboardFocus();previousScroll=Core.scene.getScrollFocus();
        lockedZoom=Reflect.get(MapView.class,view,"zoom");lockedX=Reflect.get(MapView.class,view,"offsetx");lockedY=Reflect.get(MapView.class,view,"offsety");
        options.floors=Vars.editor.showFloor;options.terrain=Vars.editor.showTerrain;options.blocks=Vars.editor.showBuildings;
        options.angle=0f;options.flipX=options.flipY=false;options.excluded.clear();excluding=false;
        selected=false;stopDragging();clipboard=null;preview=null;mode=Mode.select;
        shield=new Element(){
            @Override public void act(float delta){super.act(delta);if(isActive())freezeCamera();}
            @Override public void draw(){drawOverlay();}
        };
        shield.name="cryon-editor-clipboard-shield";shield.touchable=Touchable.enabled;shield.addListener(input);
        panel=new Table(Styles.black8);panel.name="cryon-editor-clipboard-panel";
        hideControls();Vars.ui.editor.addChild(shield);Vars.ui.editor.addChild(panel);
        Core.scene.setKeyboardFocus(shield);Core.scene.setScrollFocus(shield);
        status=Core.bundle.get("cryon.editor.clipboard.drag");rebuildPanel();layout();
    }
    private static void hideControls(){
        hidden.clear();
        // Keep the native layout cells in place: hiding controls must not shift or zoom the map.
        Element branch=view;
        while(branch.parent!=null&&branch!=Vars.ui.editor){
            for(Element sibling:branch.parent.getChildren())if(sibling!=branch){hidden.put(sibling,sibling.visible);sibling.visible=false;}
            branch=branch.parent;
        }
    }
    private static void freezeCamera(){
        if(view==null)return;
        Reflect.set(MapView.class,view,"zoom",lockedZoom);Reflect.set(MapView.class,view,"offsetx",lockedX);Reflect.set(MapView.class,view,"offsety",lockedY);
        view.setTool(EditorTool.pick);
        // The shield owns focus, so the native editor's polled tool/menu shortcuts do not run.
        if(editorOnTop()){
            if(Core.scene.getKeyboardFocus()==Vars.ui.editor||Core.scene.getKeyboardFocus()==null)Core.scene.setKeyboardFocus(shield);
            if(Core.scene.getScrollFocus()==view)Core.scene.setScrollFocus(shield);
        }
    }
    private static void layout(){
        shield.setBounds(0,0,Vars.ui.editor.getWidth(),Vars.ui.editor.getHeight());
        panel.setWidth(Math.max(146f,Math.min(238f,viewPosition().x-16f)));
        panel.setHeight(Vars.ui.editor.getHeight()-16f);panel.setPosition(8f,Vars.ui.editor.getHeight()-panel.getHeight()-8f);
        panel.toFront();
    }
    public static void finish(){
        if(!isActive())return;
        mode=Mode.idle;stopDragging();excluding=false;preview=null;
        for(var entry:hidden)entry.key.visible=entry.value;hidden.clear();
        if(view!=null&&previousTool!=null)view.setTool(previousTool);
        previousTool=null;
        if(shield!=null)shield.remove();if(panel!=null)panel.remove();
        Core.scene.setKeyboardFocus(previousKeyboard!=null&&previousKeyboard.getScene()!=null?previousKeyboard:Vars.ui.editor);
        Core.scene.setScrollFocus(previousScroll!=null&&previousScroll.getScene()!=null?previousScroll:view);
        previousKeyboard=previousScroll=null;
    }
    public static void copySelection(){
        if(mode!=Mode.select||!selected){status=Core.bundle.get("cryon.editor.clipboard.no-selection");return;}
        try{
            clipboard=EditorClipboard.copy(Vars.editor,x1,y1,x2,y2,options);
            anchorX=Math.min(x1,x2);anchorY=Math.min(y1,y2);pivotX=anchorX+clipboard.width/2f;pivotY=anchorY+clipboard.height/2f;mode=Mode.paste;stopDragging();
            refreshPreview();rebuildPanel();
        }catch(RuntimeException error){status=Core.bundle.get("cryon.editor.clipboard.copy-failed");}
    }
    public static void setAngle(float angle){
        if(!Float.isFinite(angle)||mode!=Mode.paste)return;
        stopDragging();options.angle=((angle%360f)+360f)%360f;transformChanged();
        if(angleSlider!=null&&!syncing){syncing=true;angleSlider.setValue(options.angle);syncing=false;}
    }
    private static void flip(boolean horizontal){
        if(horizontal)options.flipX=!options.flipX;else options.flipY=!options.flipY;
        // Mirror in screen axes, even after an arbitrary rotation (H R(a) = R(-a) H).
        setAngle(-options.angle);
    }
    private static void transformChanged(){
        if(clipboard==null)return;
        EditorClipboard.Plan next=clipboard.plan(Vars.editor,anchorX,anchorY,options);
        anchorX=Math.round(pivotX-next.width/2f);anchorY=Math.round(pivotY-next.height/2f);refreshPreview();
    }
    private static void moveAnchor(int x,int y){
        pivotX+=x-anchorX;pivotY+=y-anchorY;anchorX=x;anchorY=y;refreshPreview();
    }
    private static void refreshPreview(){
        if(!editing()||clipboard==null)return;
        preview=clipboard.plan(Vars.editor,anchorX,anchorY,options);
        status=excluding?Core.bundle.get("cryon.editor.clipboard.exclude-help"):
            preview.valid()?Core.bundle.format("cryon.editor.clipboard.ready",clipboard.width,clipboard.height,clipboard.partialBuildings)
            :Core.bundle.get("cryon.editor.clipboard.error."+preview.error);
    }
    private static void toggleExclusion(){
        if(mode!=Mode.paste)return;
        excluding=!excluding;stopDragging();refreshPreview();rebuildPanel();
    }
    private static void excludeAt(int x,int y){
        if(preview==null)return;
        mindustry.world.Block block=preview.blockAt(x,y);
        if(block!=null){options.excluded.add(block);refreshPreview();}
    }
    private static void stopDragging(){ dragging=false;activePointer=-1; }
    public static void saveImage(){
        if(!isActive()||!selected)return;
        stopDragging();
        try{
            Pixmap image=mode==Mode.paste&&preview!=null
                ?EditorSelectionImage.create(preview,anchorX,anchorY)
                :EditorSelectionImage.create(Vars.editor,x1,y1,x2,y2,options);
            int width=image.width,height=image.height;
            byte[] png;
            try{png=EditorSelectionImage.encode(image);}finally{image.dispose();}
            // Snapshot before opening the native chooser; canceling retains no native image memory.
            Platform.FileWriter writer=file->{
                file.writeBytes(png,false);
                status=Core.bundle.format("cryon.editor.clipboard.image-saved",width,height);
                Vars.ui.showInfoFade(status);
            };
            // v160 moved Platform.export to FileChooser; keep the older compile API compatible.
            Class.forName("mindustry.ui.FileChooser").getMethod("export",String.class,String.class,Platform.FileWriter.class)
                .invoke(null,"selection-"+width+"x"+height,"png",writer);
        }catch(Exception error){
            status=Core.bundle.get("cryon.editor.clipboard.image-failed");Vars.ui.showErrorMessage(status);
        }
    }
    public static boolean commit(){
        if(mode!=Mode.paste||clipboard==null)return false;
        try{
            refreshPreview();if(!preview.valid())return false;
            clipboard.paste(Vars.editor,anchorX,anchorY,options);Vars.ui.editor.resetSaved();finish();return true;
        }catch(RuntimeException error){status=Core.bundle.get("cryon.editor.clipboard.paste-failed");return false;}
    }
    private static void layersChanged(){
        boolean terrainChanged=options.terrain!=Vars.editor.showTerrain,buildingsChanged=options.blocks!=Vars.editor.showBuildings;
        options.floors=Vars.editor.showFloor;options.terrain=Vars.editor.showTerrain;options.blocks=Vars.editor.showBuildings;
        String[] keys={"editor.showblocks","editor.showterrain","editor.showfloor"};
        boolean[] values={options.blocks,options.terrain,options.floors};
        for(int i=0;i<keys.length;i++){
            String label=Core.bundle.get(keys[i]);
            CheckBox nativeBox=Vars.ui.editor.find(e->e instanceof CheckBox b&&!b.isDescendantOf(panel)&&b.getText().toString().equals(label));
            if(nativeBox!=null)Reflect.invoke(Button.class,nativeBox,"setChecked",new Object[]{values[i],false},boolean.class,boolean.class);
        }
        if(terrainChanged)Reflect.invoke(EditorRenderer.class,Vars.editor.renderer,"recache",new Object[0]);
        else if(buildingsChanged)Reflect.invoke(EditorRenderer.class,Vars.editor.renderer,"recacheShadows",new Object[0]);
        if(mode==Mode.paste){
            clipboard=EditorClipboard.copy(Vars.editor,x1,y1,x2,y2,options);refreshPreview();
        }
    }
    private static void rebuildPanel(){
        panel.clearChildren();Table body=new Table().top(),footer=new Table();
        panel.pane(body).grow().scrollX(false).row();panel.add(footer).growX();
        body.margin(12f);body.defaults().growX().padBottom(8f);
        footer.margin(8f);footer.defaults().growX().padBottom(4f);
        body.add("@cryon.editor.clipboard.title").color(Pal.accent).wrap().height(46f).row();
        body.check("@editor.showblocks",Vars.editor.showBuildings,value->{Vars.editor.showBuildings=value;layersChanged();})
            .name("cryon-editor-clipboard-show-buildings").height(36f).row();
        body.check("@editor.showterrain",Vars.editor.showTerrain,value->{Vars.editor.showTerrain=value;layersChanged();})
            .name("cryon-editor-clipboard-show-terrain").height(36f).row();
        body.check("@editor.showfloor",Vars.editor.showFloor,value->{Vars.editor.showFloor=value;layersChanged();})
            .name("cryon-editor-clipboard-show-floor").height(36f).row();
        body.label(()->status).wrap().height(110f).row();
        if(mode==Mode.select){
            footer.button("@cryon.editor.clipboard.copy",Icon.copy,Styles.flatt,EditorSelectionTool::copySelection).height(54f)
                .name("cryon-editor-clipboard-copy").tooltip("@cryon.editor.clipboard.copy").disabled(b->!selected).row();
        }else{
            footer.button(excluding?"@cryon.editor.clipboard.exclude-done":"@cryon.editor.clipboard.exclude",Icon.eraser,Styles.flatt,EditorSelectionTool::toggleExclusion)
                .height(46f).name("cryon-editor-clipboard-exclude").row();
            body.button("@cryon.editor.clipboard.flip-x",Icon.flipX,Styles.flatt,()->flip(true))
                .height(46f).name("cryon-editor-clipboard-flip-x").row();
            body.button("@cryon.editor.clipboard.flip-y",Icon.flipY,Styles.flatt,()->flip(false))
                .height(46f).name("cryon-editor-clipboard-flip-y").row();
            body.button("@cryon.editor.clipboard.rotate",Icon.rotate,Styles.flatt,()->setAngle(options.angle+90f))
                .height(46f).name("cryon-editor-clipboard-rotate").row();
            body.label(()->Core.bundle.format("cryon.editor.clipboard.angle-value",arc.util.Strings.fixed(options.angle,1))).height(28f).row();
            angleSlider=new Slider(0f,359.9f,0.1f,false);angleSlider.setValue(options.angle);
            angleSlider.moved(value->{if(!syncing){options.angle=value;transformChanged();}});
            body.add(angleSlider).height(42f).name("cryon-editor-clipboard-angle").row();
            body.add("@cryon.editor.clipboard.move").wrap().height(60f).row();
            footer.button("@cryon.editor.clipboard.paste",Icon.paste,Styles.flatt,EditorSelectionTool::commit)
                .height(54f).name("cryon-editor-clipboard-paste").disabled(b->preview==null||!preview.valid()).row();
        }
        footer.button("@cryon.editor.clipboard.save-image",Icon.fileImage,Styles.flatt,EditorSelectionTool::saveImage)
            .height(50f).name("cryon-editor-clipboard-save-image").tooltip("@cryon.editor.clipboard.image-help").disabled(b->!selected).row();
        footer.button(Icon.cancel,Styles.flati,EditorSelectionTool::finish).height(48f)
            .name("cryon-editor-clipboard-cancel").tooltip("@cancel");
        for(Table section:new Table[]{body,footer})for(Element child:section.getChildren())if(child instanceof TextButton button){
            button.getLabel().setFontScale(0.8f);button.getLabelCell().minWidth(0f);
        }
    }
    private static float scale(){return Math.min(view.getWidth(),view.getHeight())*lockedZoom/Vars.editor.width();}
    private static Vec2 viewPosition(){return view.localToAscendantCoordinates(Vars.ui.editor,position.setZero());}
    private static float originX(){return viewPosition().x+view.getWidth()/2f+lockedX*lockedZoom-Vars.editor.width()*scale()/2f;}
    private static float originY(){return viewPosition().y+view.getHeight()/2f+lockedY*lockedZoom-Vars.editor.height()*scale()/2f;}
    private static int gridX(float x){return (int)Math.floor((x-originX())/scale());}
    private static int gridY(float y){return (int)Math.floor((y-originY())/scale());}
    private static final InputListener input=new InputListener(){
        @Override public boolean touchDown(InputEvent event,float x,float y,int pointer,KeyCode button){
            if(!isActive())return false;
            event.stop();
            if(button==KeyCode.mouseRight&&(activePointer==-1||activePointer==pointer)){finish();return true;}
            // Touch may use mouseLeft, unknown, or no button, even on a desktop touch screen.
            if(activePointer!=-1||pointer<0||button!=null&&button!=KeyCode.mouseLeft&&button!=KeyCode.unknown)return true;
            activePointer=pointer;
            int gx=gridX(x),gy=gridY(y);
            if(mode==Mode.select){
                x1=x2=Mathf.clamp(gx,0,Vars.editor.width()-1);y1=y2=Mathf.clamp(gy,0,Vars.editor.height()-1);
                selected=dragging=true;
            }else{
                if(excluding){excludeAt(gx,gy);return true;}
                if(gx<anchorX||gy<anchorY||gx>=anchorX+preview.width||gy>=anchorY+preview.height){
                    moveAnchor(gx-preview.width/2,gy-preview.height/2);
                }
                dragX=gx-anchorX;dragY=gy-anchorY;dragging=true;
            }
            return true;
        }
        @Override public void touchDragged(InputEvent event,float x,float y,int pointer){
            if(!isActive())return;event.stop();if(pointer!=activePointer||!dragging)return;
            if(mode==Mode.select){x2=Mathf.clamp(gridX(x),0,Vars.editor.width()-1);y2=Mathf.clamp(gridY(y),0,Vars.editor.height()-1);}
            else moveAnchor(gridX(x)-dragX,gridY(y)-dragY);
        }
        @Override public void touchUp(InputEvent event,float x,float y,int pointer,KeyCode button){
            if(!isActive())return;event.stop();
            if(pointer!=activePointer)return;
            if(event.isTouchFocusCancel()){stopDragging();return;}
            if(dragging)touchDragged(event,x,y,pointer);
            stopDragging();
            if(mode==Mode.select)status=Core.bundle.format("cryon.editor.clipboard.selected",Math.abs(x2-x1)+1,Math.abs(y2-y1)+1);
        }
        @Override public boolean keyDown(InputEvent event,KeyCode key){
            if(isActive()&&editorOnTop()&&(key==KeyCode.escape||key==KeyCode.back)){event.stop();finish();return true;}
            return false;
        }
        @Override public boolean scrolled(InputEvent event,float x,float y,float amountX,float amountY){event.stop();return true;}
    };
    private static void drawOverlay(){
        if(!editing()||!isActive())return;
        float tile=scale(),ox=originX(),oy=originY(),stroke=Lines.getStroke();
        Vec2 vp=viewPosition();
        if(!ScissorStack.push(new Rect(vp.x+Core.scene.marginLeft,vp.y+Core.scene.marginBottom,view.getWidth(),view.getHeight())))return;
        try{
            if(mode==Mode.select&&selected){
                int left=Math.min(x1,x2),bottom=Math.min(y1,y2),w=Math.abs(x2-x1)+1,h=Math.abs(y2-y1)+1;
                Draw.color(Pal.accent,0.16f);Fill.crect(ox+left*tile,oy+bottom*tile,w*tile,h*tile);
                Draw.color(Pal.accent);Lines.stroke(2f);Lines.rect(ox+left*tile,oy+bottom*tile,w*tile,h*tile);
            }
            if(mode==Mode.paste&&preview!=null){
                Color outline=preview.valid()?Pal.accent:Pal.remove;
                // Draw the exact rasterized plan, including natural/static tiles, rather than a rotated bounding box.
                for(var cell:preview.cells){
                    float px=ox+(cell.x+0.5f)*tile,py=oy+(cell.y+0.5f)*tile;
                    if(px+tile<0||py+tile<0||px-tile>Core.scene.getWidth()||py-tile>Core.scene.getHeight())continue;
                    Draw.color(Color.white,0.62f);
                    if(preview.copiesFloor(cell))Draw.rect(cell.source.floor.fullIcon,px,py,tile,tile);
                    if(preview.copiesOverlay(cell))Draw.rect(cell.source.overlay.fullIcon,px,py,tile,tile);
                    if(cell.source.wall!=Blocks.air&&preview.wallVisible(cell.source.wall)&&!preview.footprint.contains(Point2.pack(cell.x,cell.y)))
                        Draw.rect(cell.source.wall.fullIcon,px,py,tile,tile);
                }
                for(var placed:preview.buildings){
                    float px=ox+(placed.x+0.5f+placed.block.offset/Vars.tilesize)*tile;
                    float py=oy+(placed.y+0.5f+placed.block.offset/Vars.tilesize)*tile;
                    Draw.color(Color.white,0.65f);Draw.rect(placed.block.fullIcon,px,py,placed.block.size*tile,placed.block.size*tile,placed.block.rotate?placed.rotation*90f:0f);
                }
                Draw.color(outline);Lines.stroke(2f);Lines.rect(ox+anchorX*tile,oy+anchorY*tile,preview.width*tile,preview.height*tile);
            }
        }finally{Draw.reset();Lines.stroke(stroke);ScissorStack.pop();}
    }
}
