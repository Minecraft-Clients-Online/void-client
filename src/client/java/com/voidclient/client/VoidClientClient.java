package com.voidclient.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import java.util.function.*;

public class VoidClientClient implements ClientModInitializer {
  public static KeyMapping key;
  public static boolean fb=false,fps=true,ping=true,zoom=false,sprint=false,armor=true,sat=true,reach=true,offhand=true,nofall=false,step=false,speed=false,autototem=false;
  private static int fov=70,ticks=0,totemTicks=0;
  private static boolean zooming=false;
  private static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
  private static final String[] DRUM_FULL={"..XXXX...",".X....X..","X......X.","X......X.","X.....X..",".X...XX..","..XXX..X.",".......XX","........X"};
  private static final String[] DRUM_HALF={".....X...","......X..",".......X.",".......X.","......X..",".....XX..",".......X.",".......XX","........X"};

  @Override public void onInitializeClient() {
    var cat=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("void-client","main"));
    key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.void-client.clickgui",InputConstants.Type.KEYBOARD,InputConstants.KEY_RSHIFT,cat));
    ClientTickEvents.END_CLIENT_TICK.register(c->{
      while(key.consumeClick())if(c.gui.screen()==null)c.gui.setScreen(new VoidGui(null));
      if(c.player==null)return;
      if(fb&&!c.player.hasEffect(MobEffects.NIGHT_VISION))c.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,-1,0,false,false,false));
      else if(!fb&&c.player.hasEffect(MobEffects.NIGHT_VISION)){var e=c.player.getEffect(MobEffects.NIGHT_VISION);if(e!=null&&e.isInfiniteDuration())c.player.removeEffect(MobEffects.NIGHT_VISION);}
      if(c.options!=null){
        if(sprint&&c.options.keyUp.isDown()&&!c.player.isShiftKeyDown()){if(++ticks>=7)c.options.keySprint.setDown(true);}
        else if(ticks>0){ticks=0;c.options.keySprint.setDown(false);}
        if(zoom&&!zooming){fov=c.options.fov().get();c.options.fov().set(30);zooming=true;}
        else if(!zoom&&zooming){c.options.fov().set(fov);zooming=false;}
      }
      if(nofall&&!c.player.isFallFlying()&&!c.player.getMainHandItem().is(Items.MACE)&&c.player.fallDistance>2.5f&&c.getConnection()!=null){c.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true,false));c.player.fallDistance=0;}
      var sa=c.player.getAttribute(Attributes.STEP_HEIGHT);if(sa!=null)sa.setBaseValue(step?1.1:0.6);
      var sp=c.player.getAttribute(Attributes.MOVEMENT_SPEED);if(sp!=null)sp.setBaseValue(speed?0.14:0.1);
      if(autototem&&c.gameMode!=null&&c.player.getOffhandItem().getItem()!=Items.TOTEM_OF_UNDYING&&++totemTicks>=4){
        totemTicks=0;
        for(int i=9;i<45;i++)if(c.player.inventoryMenu.getSlot(i).getItem().getItem()==Items.TOTEM_OF_UNDYING){
          c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,i,0,ContainerInput.PICKUP,c.player);
          c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,45,0,ContainerInput.PICKUP,c.player);
          c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,i,0,ContainerInput.PICKUP,c.player);
          break;
        }
      }
    });
    HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,Identifier.fromNamespaceAndPath("void-client","hud"),(g,t)->{
      var c=Minecraft.getInstance();if(c.player==null)return;int y=40;
      if(fps||ping){
        int p=0;if(ping&&c.getConnection()!=null){PlayerInfo i=c.getConnection().getPlayerInfo(c.player.getUUID());if(i!=null)p=i.getLatency();}
        String txt=(fps&&ping)?c.getFps()+" FPS | "+p+" ms":fps?c.getFps()+" FPS":p+" ms";
        g.fill(3,y,10+c.font.width(txt),y+12,0x9014141E);g.fill(3,y,5,y+12,0xFF7B3FE4);g.text(c.font,txt,7,y+2,0xFFFFFFFF,true);y+=15;
      }
      if(armor)for(var s:SLOTS){
        ItemStack st=c.player.getItemBySlot(s);if(st.isEmpty())continue;
        int max=st.getMaxDamage(),rem=max-st.getDamageValue();String d=max>0?String.valueOf(rem):"";
        int col=(max>0&&rem<max*0.2f)?0xFFFF5555:(max>0&&rem<max*0.5f)?0xFFFFFF55:0xFFFFFFFF;
        g.fill(3,y,25+(d.isEmpty()?0:c.font.width(d)+4),y+18,0x9014141E);g.fill(3,y,5,y+18,0xFF7B3FE4);
        g.item(st,6,y+1);if(!d.isEmpty())g.text(c.font,d,24,y+5,col,true);y+=19;
      }
    });
    HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Identifier.fromNamespaceAndPath("void-client","offhand"),(g,t)->{
      var c=Minecraft.getInstance();if(!offhand||c.player==null)return;
      ItemStack st=c.player.getOffhandItem();int x=c.getWindow().getGuiScaledWidth()/2-142,y=c.getWindow().getGuiScaledHeight()-21;
      g.fill(x,y,x+22,y+20,0x9014141E);g.fill(x,y,x+2,y+20,st.isEmpty()?0xFFFF5555:0xFF7B3FE4);
      if(!st.isEmpty()){g.item(st,x+4,y+2);if(st.getCount()>1){String cnt=String.valueOf(st.getCount());g.text(c.font,cnt,x+20-c.font.width(cnt),y+11,0xFFFFFFFF,true);}}
      else g.text(c.font,"-",x+9,y+6,0xFFFF5555,true);
    });
    HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,Identifier.fromNamespaceAndPath("void-client","reach"),(g,t)->{
      var c=Minecraft.getInstance();if(!reach||c.player==null||c.level==null)return;
      if(c.hitResult!=null&&c.hitResult.getType()==HitResult.Type.ENTITY&&c.hitResult instanceof EntityHitResult ehr){
        String txt=String.format("%.2f blocks",c.player.getEyePosition().distanceTo(ehr.getLocation()));
        int w=c.font.width(txt),x=(c.getWindow().getGuiScaledWidth()-w)/2,y=c.getWindow().getGuiScaledHeight()/2+12;
        g.fill(x-3,y-2,x+w+3,y+10,0x9014141E);g.text(c.font,txt,x,y,0xFFFFFFFF,true);
      }
    });
  }

  public static class VoidGui extends Screen {
    private final Screen p;private static String section="HUD";
    private static final String[] SECTIONS={"Combat","Movement","Render","Player","HUD","Misc"};
    public VoidGui(Screen p){super(Component.literal("Void Client"));this.p=p;}
    @Override protected void init(){
      int x=(width-360)/2,y=(height-240)/2;
      for(int i=0;i<SECTIONS.length;i++){String s=SECTIONS[i];addRenderableWidget(Button.builder(Component.literal((s.equals(section)?"§d> ":"")+s),b->{section=s;clearWidgets();init();}).bounds(x+8,y+34+i*24,84,20).build());}
      int mx=x+104,my=y+34;
      switch(section){
        case "Combat"->{toggle(mx,my,"AutoTotem",()->autototem,v->autototem=v);toggle(mx+128,my,"Reach HUD",()->reach,v->reach=v);}
        case "Movement"->{toggle(mx,my,"Auto-Sprint",()->sprint,v->sprint=v);toggle(mx+128,my,"NoFall",()->nofall,v->nofall=v);toggle(mx,my+24,"Step",()->step,v->step=v);toggle(mx+128,my+24,"Speed",()->speed,v->speed=v);}
        case "Render"->{toggle(mx,my,"Fullbright",()->fb,v->fb=v);toggle(mx+128,my,"Zoom",()->zoom,v->zoom=v);}
        case "Player"->toggle(mx,my,"AppleSkin",()->sat,v->sat=v);
        case "HUD"->{toggle(mx,my,"FPS HUD",()->fps,v->fps=v);toggle(mx+128,my,"Ping HUD",()->ping,v->ping=v);toggle(mx,my+24,"Armor HUD",()->armor,v->armor=v);toggle(mx+128,my+24,"Offhand HUD",()->offhand,v->offhand=v);toggle(mx,my+48,"Reach HUD",()->reach,v->reach=v);}
        case "Misc"->addRenderableWidget(Button.builder(Component.literal("Disable All"),b->{fb=fps=ping=sat=armor=zoom=sprint=reach=offhand=nofall=step=speed=autototem=false;clearWidgets();init();}).bounds(mx,my,120,20).build());
      }
      addRenderableWidget(Button.builder(Component.literal("Close Menu"),b->onClose()).bounds(x+104,y+204,248,20).build());
    }
    private void toggle(int x,int y,String n,Supplier<Boolean> get,Consumer<Boolean> set){addRenderableWidget(Button.builder(lbl(n,get.get()),b->{set.accept(!get.get());b.setMessage(lbl(n,get.get()));}).bounds(x,y,120,20).build());}
    private Component lbl(String n,boolean on){return Component.literal(n+": "+(on?"§aON":"§cOFF"));}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float pt){
      g.fill(0,0,width,height,0x88000000);int x=(width-360)/2,y=(height-240)/2;
      g.fill(x,y,x+360,y+240,0xE614141E);g.fill(x,y,x+360,y+24,0xFF5B2C8E);g.fill(x+96,y+24,x+97,y+240,0xFF5B2C8E);
      g.centeredText(font,"VOID CLIENT 26.3",width/2,y+8,0xFFFFFFFF);super.extractRenderState(g,mx,my,pt);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.gui.setScreen(p);}
    @Override public boolean isPauseScreen(){return false;}
  }
}
