package com.voidclient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public class VoidClient implements ClientModInitializer{
static boolean fb,fps=true,ping=true,sat=true,armor=true,zoom,sprint,reach=true,offhand=true,nofall,step,speed,autototem,autoarmor;
static boolean trigger,autocrit,hitbox,wtap,autoweapon,macedmg,speardmg,menuWasDown;
static int wtapTicks,armorDelay;
static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
static final String[] DRUM_FULL={"..XXXX...",".XXXXXX..","XXXXXXXX.","XXXXXXXXX","XXXXXXXXX","XXXXXXXXX",".XXXXXXX.","..XXXXX..","...XXX..."};
static final String[] DRUM_HALF={"..XXXX...",".XXXX....","XXXX.....","XXXX.....","XXXX.....","XXXX.....",".XXXX....","..XXX....","...X....."};
static KeyMapping menuKey,zoomKey;

@Override public void onInitializeClient(){
menuKey=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.void.menu",com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,344,KeyMapping.Category.MISC));
zoomKey=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.void.zoom",com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,67,KeyMapping.Category.MISC));
net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->{
dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("void")
.executes(ctx->{Minecraft c=Minecraft.getInstance();c.execute(()->c.gui.setScreen(new VoidGui(c.gui.screen())));return 1;}));
});
ClientTickEvents.END_CLIENT_TICK.register(c->{
boolean down=menuKey.isDown();
if(down&&!menuWasDown&&c.gui.screen()==null)c.gui.setScreen(new VoidGui(null));
menuWasDown=down;
zoom=zoomKey.isDown();
if(c.player==null||c.level==null)return;
if(sprint&&c.player.input.hasForwardImpulse())c.player.setSprinting(true);
var stepAttr=c.player.getAttribute(Attributes.STEP_HEIGHT);
if(stepAttr!=null)stepAttr.setBaseValue(step?1.5:0.6);
if(nofall&&c.player.fallDistance>2.5f)c.player.fallDistance=0;
if(speed&&c.player.onGround()&&c.player.input.hasForwardImpulse()){
Vec3 v=c.player.getLookAngle();c.player.setDeltaMovement(v.x*0.45,c.player.getDeltaMovement().y,v.z*0.45);}
if(fb)c.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION,400,0,false,false));
else c.player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
if(autototem&&c.player.getOffhandItem().isEmpty())
for(int i=0;i<36;i++){ItemStack s=c.player.getInventory().getItem(i);
if(s.is(Items.TOTEM_OF_UNDYING)){swap(c,i,40);break;}}
if(autoarmor&&--armorDelay<=0){armorDelay=5;autoArmor(c);}
combat(c);
});
registerHud();
}
static void swap(Minecraft c,int from,int to){
if(c.gameMode==null)return;
int f=from<9?from+36:from,t=to<9?to+36:to;
var click=net.minecraft.world.inventory.ContainerInput.PICKUP;
c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,f,0,click,c.player);
c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,t,0,click,c.player);
c.gameMode.handleContainerInput(c.player.inventoryMenu.containerId,f,0,click,c.player);
}
static int armorScore(ItemStack s){
var eq=s.get(DataComponents.EQUIPPABLE);if(eq==null)return -1;
int score=0;var mods=s.get(DataComponents.ATTRIBUTE_MODIFIERS);
if(mods!=null)for(var m:mods.modifiers())score+=(int)(m.modifier().amount()*10);
return score;
}
static void autoArmor(Minecraft c){
for(var slot:SLOTS){
ItemStack cur=c.player.getItemBySlot(slot);
if(slot==EquipmentSlot.CHEST&&cur.is(Items.ELYTRA))continue;
int best=-1,bestScore=armorScore(cur);
for(int i=0;i<36;i++){ItemStack s=c.player.getInventory().getItem(i);
var eq=s.get(DataComponents.EQUIPPABLE);
if(eq==null||eq.slot()!=slot||s.is(Items.ELYTRA))continue;
int sc=armorScore(s);if(sc>bestScore){bestScore=sc;best=i;}}
if(best!=-1){int armorSlot=switch(slot){case HEAD->39;case CHEST->38;case LEGS->37;default->36;};
swap(c,best,armorSlot);return;}
}
}
static double weaponScore(ItemStack s){
double d=0;var mods=s.get(DataComponents.ATTRIBUTE_MODIFIERS);
if(mods!=null)for(var m:mods.modifiers())
if(m.attribute().equals(Attributes.ATTACK_DAMAGE))d+=m.modifier().amount();
return d;
}
static void combat(Minecraft c){
if(hitbox)for(Entity e:c.level.entitiesForRendering()){
if(e instanceof LivingEntity&&e!=c.player){
double w=e.getBbWidth()+0.4,h=e.getBbHeight();
e.setBoundingBox(AABB.ofSize(e.position().add(0,h/2,0),w,h,w));}}
LivingEntity target=null;
if(c.hitResult!=null&&c.hitResult.getType()==HitResult.Type.ENTITY
&&((EntityHitResult)c.hitResult).getEntity() instanceof LivingEntity l)target=l;
if(autoweapon&&target!=null){
int best=c.player.getInventory().getSelectedSlot();double bs=weaponScore(c.player.getMainHandItem());
for(int i=0;i<9;i++){double sc=weaponScore(c.player.getInventory().getItem(i));
if(sc>bs){bs=sc;best=i;}}
c.player.getInventory().setSelectedSlot(best);
}
  if(target!=null&&(macedmg||speardmg)){
boolean falling=!c.player.onGround()&&c.player.getDeltaMovement().y<-0.08&&c.player.fallDistance>1.5f;
double spd=Math.hypot(c.player.getDeltaMovement().x,c.player.getDeltaMovement().z);
String want=(macedmg&&falling)?"mace":(speardmg&&c.player.isSprinting()&&spd>0.25)?"spear":null;
if(want!=null)for(int i=0;i<9;i++)
if(c.player.getInventory().getItem(i).getItem().toString().contains(want)){
c.player.getInventory().setSelectedSlot(i);break;}
  }
if(autocrit&&target!=null&&c.player.onGround()&&c.player.getAttackStrengthScale(0)>0.9f)
c.player.jumpFromGround();
if(trigger&&target!=null&&target.isAlive()&&c.player.getAttackStrengthScale(0)>=1f
&&(!autocrit||(!c.player.onGround()&&c.player.getDeltaMovement().y<-0.08))){
c.gameMode.attack(c.player,target);
if(wtap)wtapTicks=2;
}
if(wtapTicks>0){wtapTicks--;c.options.keyUp.setDown(wtapTicks==0);}
}
static void registerHud(){
HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,Identifier.fromNamespaceAndPath("void-client","hud"),(g,t)->{
var c=Minecraft.getInstance();if(c.player==null)return;int y=40;
if(fps||ping){int p=0;
if(ping&&c.getConnection()!=null){PlayerInfo i=c.getConnection().getPlayerInfo(c.player.getUUID());if(i!=null)p=i.getLatency();}
String txt=(fps&&ping)?c.getFps()+" FPS | "+p+" ms":fps?c.getFps()+" FPS":p+" ms";
g.fill(3,y,10+c.font.width(txt),y+12,0x9014141E);g.fill(3,y,5,y+12,0xFF7B3FE4);
g.text(c.font,txt,7,y+2,0xFFFFFFFF,true);y+=15;}
if(armor)for(var s:SLOTS){ItemStack st=c.player.getItemBySlot(s);if(st.isEmpty())continue;
int max=st.getMaxDamage(),rem=max-st.getDamageValue();String d=max>0?String.valueOf(rem):"";
int col=(max>0&&rem<max*0.2f)?0xFFFF5555:(max>0&&rem<max*0.5f)?0xFFFFFF55:0xFFFFFFFF;
  g.fill(3,y,25+(d.isEmpty()?0:c.font.width(d)+4),y+18,0x9014141E);g.fill(3,y,5,y+18,0xFF7B3FE4);
g.item(st,6,y+1);if(!d.isEmpty())g.text(c.font,d,24,y+5,col,true);y+=19;}
});
HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Identifier.fromNamespaceAndPath("void-client","offhand"),(g,t)->{
var c=Minecraft.getInstance();if(!offhand||c.player==null)return;
ItemStack st=c.player.getOffhandItem();
int x=c.getWindow().getGuiScaledWidth()/2-142,y=c.getWindow().getGuiScaledHeight()-21;
g.fill(x,y,x+22,y+20,0x9014141E);g.fill(x,y,x+2,y+20,st.isEmpty()?0xFFFF5555:0xFF7B3FE4);
if(!st.isEmpty()){g.item(st,x+4,y+2);
if(st.getCount()>1){String cnt=String.valueOf(st.getCount());g.text(c.font,cnt,x+20-c.font.width(cnt),y+11,0xFFFFFFFF,true);}
}else g.text(c.font,"-",x+9,y+6,0xFFFF5555,true);
});
HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,Identifier.fromNamespaceAndPath("void-client","reach"),(g,t)->{
var c=Minecraft.getInstance();if(!reach||c.player==null||c.level==null)return;
if(c.hitResult!=null&&c.hitResult.getType()==HitResult.Type.ENTITY){
var target=((EntityHitResult)c.hitResult).getEntity();
if(target instanceof LivingEntity living&&living.isAlive()){
double min=0,max=c.player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
var ar=c.player.getMainHandItem().get(DataComponents.ATTACK_RANGE);
if(ar!=null){min=ar.minReach();max=ar.maxReach();}
double ds=c.player.getEyePosition().distanceToSqr(c.hitResult.getLocation());
if(ds>=min*min&&ds<=max*max){
int cx=c.getWindow().getGuiScaledWidth()/2,cy=c.getWindow().getGuiScaledHeight()/2,r=8;
int col=c.level.getMaxLocalRawBrightness(c.player.blockPosition())>=8?0xFF7B3FE4:0xFFFF5555;
g.fill(cx-r,cy-r,cx+r,cy-r+1,col);g.fill(cx-r,cy+r-1,cx+r,cy+r,col);
g.fill(cx-r,cy-r,cx-r+1,cy+r,col);g.fill(cx+r-1,cy-r,cx+r,cy+r,col);
}}}
});
HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR,Identifier.fromNamespaceAndPath("void-client","sat"),(g,t)->{
var c=Minecraft.getInstance();
if(!sat||c.player==null||c.gameMode==null||!c.gameMode.canHurtPlayer())return;
int r=c.getWindow().getGuiScaledWidth()/2+91,top=c.getWindow().getGuiScaledHeight()-39;
float s=c.player.getFoodData().getSaturationLevel();
for(int i=0;i<10;i++){float pts=s-i*2f;if(pts<=0f)break;
int x=r-i*8-9;String[] shape=pts>=1.5f?DRUM_FULL:DRUM_HALF;
for(int py=0;py<9;py++)for(int px=0;px<9;px++)
if(shape[py].charAt(px)=='X')g.fill(x+px,top+py,x+px+1,top+py+1,0xFFFFD700);}
});
}
                                          public static class VoidGui extends Screen{
private final Screen p;
private static String section="Combat";
private static final String[] SECTIONS={"Combat","Movement","Render","Player","HUD","Misc"};
public VoidGui(Screen p){super(Component.literal("Void Client"));this.p=p;}
@Override protected void init(){
int x=(width-360)/2,y=(height-240)/2;
for(int i=0;i<SECTIONS.length;i++){String s=SECTIONS[i];
addRenderableWidget(Button.builder(Component.literal((s.equals(section)?"§d> ":"")+s),b->{section=s;clearWidgets();init();}).bounds(x+8,y+34+i*24,84,20).build());}
int mx=x+104,my=y+34;
switch(section){
case "Combat"->{
toggle(mx+128,my+72,"MaceDmg",()->macedmg,v->macedmg=v);
toggle(mx,my+96,"SpearDmg",()->speardmg,v->speardmg=v);
toggle(mx,my,"AutoTotem",()->autototem,v->autototem=v);
toggle(mx+128,my,"Reach HUD",()->reach,v->reach=v);
toggle(mx,my+24,"TriggerBot",()->trigger,v->trigger=v);
toggle(mx+128,my+24,"AutoCrit",()->autocrit,v->autocrit=v);
toggle(mx,my+48,"Hitboxes",()->hitbox,v->hitbox=v);
toggle(mx+128,my+48,"WTap",()->wtap,v->wtap=v);
toggle(mx,my+72,"AutoWeapon",()->autoweapon,v->autoweapon=v);
}
case "Movement"->{toggle(mx,my,"Auto-Sprint",()->sprint,v->sprint=v);toggle(mx+128,my,"NoFall",()->nofall,v->nofall=v);toggle(mx,my+24,"Step",()->step,v->step=v);toggle(mx+128,my+24,"Speed",()->speed,v->speed=v);}
case "Render"->{toggle(mx,my,"Fullbright",()->fb,v->fb=v);toggle(mx+128,my,"Zoom",()->zoom,v->zoom=v);}
case "Player"->{toggle(mx,my,"AppleSkin",()->sat,v->sat=v);toggle(mx+128,my,"AutoArmor",()->autoarmor,v->autoarmor=v);}
case "HUD"->{toggle(mx,my,"FPS HUD",()->fps,v->fps=v);toggle(mx+128,my,"Ping HUD",()->ping,v->ping=v);toggle(mx,my+24,"Armor HUD",()->armor,v->armor=v);toggle(mx+128,my+24,"Offhand HUD",()->offhand,v->offhand=v);toggle(mx,my+48,"Reach HUD",()->reach,v->reach=v);}
case "Misc"->{addRenderableWidget(Button.builder(Component.literal("Disable All"),b->{fb=fps=ping=sat=armor=zoom=sprint=reach=offhand=nofall=step=speed=autototem=autoarmor=trigger=autocrit=hitbox=wtap=autoweapon=macedmg=speardmg=false;clearWidgets();init();}).bounds(mx,my,120,20).build());
addRenderableWidget(Button.builder(Component.literal("Enable All"),b->{fb=fps=ping=sat=armor=sprint=reach=offhand=nofall=step=speed=autototem=autoarmor=trigger=autocrit=hitbox=wtap=autoweapon=macedmg=speardmg=true;clearWidgets();init();}).bounds(mx+128,my,120,20).build());}
}
addRenderableWidget(Button.builder(Component.literal("Close Menu"),b->onClose()).bounds(x+104,y+204,248,20).build());
}
private void toggle(int x,int y,String n,java.util.function.Supplier<Boolean> get,java.util.function.Consumer<Boolean> set){
addRenderableWidget(Button.builder(lbl(n,get.get()),b->{set.accept(!get.get());b.setMessage(lbl(n,get.get()));}).bounds(x,y,120,20).build());
}
private Component lbl(String n,boolean on){return Component.literal(n+": "+(on?"§aON":"§cOFF"));}
@Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float pt){
g.fill(0,0,width,height,0x88000000);
int x=(width-360)/2,y=(height-240)/2;
g.fill(x,y,x+360,y+240,0xE614141E);g.fill(x,y,x+360,y+24,0xFF5B2C8E);
g.fill(x+96,y+24,x+97,y+240,0xFF5B2C8E);
g.centeredText(font,"VOID CLIENT 26.3",width/2,y+8,0xFFFFFFFF);
super.extractRenderState(g,mx,my,pt);
}
@Override public void onClose(){if(minecraft!=null)minecraft.gui.setScreen(p);}
@Override public boolean isPauseScreen(){return false;}
}
                         }
