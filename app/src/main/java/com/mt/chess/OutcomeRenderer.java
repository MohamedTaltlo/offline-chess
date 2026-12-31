package com.mt.chess;

import android.graphics.*;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** The result scene is drawn in board-cell units; it does not own game state. */
final class OutcomeRenderer {
 private static final int GOLD=0xfff4d794,IVORY=0xfffff6de,TEAL=0xffa5e4d6,SILVER=0xffc5d7e6;
 private static final int[] CONFETTI={0xffefd28a,0xfffff1c0,0xffb88c43,0xffa5dfd0,0xffe8b65a};
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final Typeface title=Typeface.create("sans-serif-medium",Typeface.NORMAL);
 private final Typeface body=Typeface.create("sans-serif",Typeface.NORMAL);
 // Text must be shaped at real pixel sizes, not in fractional cell units.
 private final Map<String,StaticLayout> textLayouts=new HashMap<>();
 private float textCellPx;
 private final RectF rect=new RectF();
 private final Path path=new Path();
 private final float[] delay=new float[44],dx=new float[44],dy=new float[44],spin=new float[44],width=new float[44],life=new float[44],start=new float[44];
 private final LinearGradient gold=new LinearGradient(-.64f,-.77f,.69f,.72f,
  new int[]{0xffaa7431,0xfffbe9a7,0xffd5a344,0xffffedaf,0xff9d6527},
  new float[]{0,.25f,.51f,.73f,1},Shader.TileMode.CLAMP);
 private final LinearGradient darkGold=new LinearGradient(-.38f,0,.45f,.5f,
  new int[]{0xff85531e,0xfff4d283,0xffb57e30},null,Shader.TileMode.CLAMP);
 OutcomeRenderer(){
  Random rng=new Random(20270101);
  for(int i=0;i<delay.length;i++){
   delay[i]=(i<30?0:2.2f)+rng.nextFloat()*.85f;
   float side=i%2==0?-1:1;
   start[i]=side*(.45f+rng.nextFloat()*.9f);
   dx[i]=side*(1.65f+rng.nextFloat()*3.35f);
   dy[i]=-4.25f-rng.nextFloat()*2.95f;
   spin[i]=(rng.nextFloat()-.5f)*700;
   width[i]=.055f+rng.nextFloat()*.075f;life[i]=2.15f+rng.nextFloat()*2.35f;
  }
 }
 private void color(int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private void line(Canvas c,float x,float y,float xx,float yy,float width,int color){
  color(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,p);
 }
 private void circle(Canvas c,float x,float y,float r,int color){color(color);c.drawCircle(x,y,r,p);}
 private int alpha(int color,float opacity){return ((int)(Color.alpha(color)*OutcomeMotion.clamp(opacity))<<24)|(color&0xffffff);}
 private void rounded(Canvas c,float l,float t,float r,float b,float radius,int color){
  color(color);c.drawRoundRect(l,t,r,b,radius,radius,p);
 }
 private void border(Canvas c,float l,float t,float r,float b,float radius,float stroke,int color){
  color(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);c.drawRoundRect(l,t,r,b,radius,radius,p);p.setStyle(Paint.Style.FILL);
 }
 private void text(Canvas c,String text,float x,float y,float size,float maxWidth,int color,boolean heading){
  if(text==null||text.isEmpty())return;
  String key=text+"|"+size+"|"+maxWidth+"|"+color+"|"+heading;
  StaticLayout layout=textLayouts.get(key);
  if(layout==null){
   // Android's Arabic ligatures, bidi runs and advances are calculated here
   // in actual device pixels. Fractional text sizes collapse those advances.
   TextPaint tp=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
   tp.setTypeface(heading?title:body);tp.setColor(color);
   tp.setTextSize(Math.max(1f,size*textCellPx));
   int width=Math.max(1,(int)Math.floor(maxWidth*textCellPx));
   float available=Math.max(1,width-4);
   float measured=Layout.getDesiredWidth(text,tp);
   if(measured>available)tp.setTextSize(tp.getTextSize()*available/measured);
   layout=StaticLayout.Builder.obtain(text,0,text.length(),tp,width)
    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
    .setAlignment(Layout.Alignment.ALIGN_CENTER)
    .setIncludePad(false).setMaxLines(1).build();
   if(textLayouts.size()>=64)textLayouts.clear();
   textLayouts.put(key,layout);
  }
  c.save();c.translate(x,y);
  // Cancel only the board-cell conversion. Keep the scene's entry animation
  // and the 180-degree orientation for the opposite local player.
  c.scale(1f/textCellPx,1f/textCellPx);
  c.translate(-layout.getWidth()*.5f,-layout.getLineBaseline(0));
  layout.draw(c);c.restore();
 }
 private void glow(Canvas c,float x,float y,float radius,int color){
  color(Color.WHITE);p.setShader(new RadialGradient(x,y,radius,new int[]{color,color&0xffffff},null,Shader.TileMode.CLAMP));
  c.drawCircle(x,y,radius,p);p.setShader(null);
 }
 private void star(Canvas c,float x,float y,float r,int color){
  color(color);path.reset();path.moveTo(x,y-r);path.quadTo(x+r*.12f,y-r*.12f,x+r*.65f,y);
  path.quadTo(x+r*.12f,y+r*.12f,x,y+r);path.quadTo(x-r*.12f,y+r*.12f,x-r*.65f,y);
  path.quadTo(x-r*.12f,y-r*.12f,x,y-r);path.close();c.drawPath(path,p);
 }
 private void confetti(Canvas c,float seconds){
  for(int i=0;i<delay.length;i++){
   float age=seconds-delay[i];if(age<=0||age>=life[i])continue;
   float q=age/life[i],opacity=Math.min(1,Math.min(age/.15f,(1-q)/.19f));
   float x=start[i]+dx[i]*(1-(1-q)*(1-q))*.75f;
   float y=-.2f+dy[i]*q+5.65f*q*q;
   float w=width[i],h=w*(1.8f+.55f*(i%3));
   c.save();c.translate(x,y);c.rotate(spin[i]*q+i*17);
   color(alpha(CONFETTI[i%CONFETTI.length],opacity*.9f));
   c.drawRoundRect(-w*.52f,-h*.5f,w*.52f,h*.5f,w*.2f,w*.2f,p);c.restore();
  }
  for(int i=0;i<12;i++){
   float phase=i*(float)Math.PI/6;
   float time=seconds*.95f+i*.72f;
   float pulse=(float)Math.pow(.5+.5*Math.sin(time),2);
   float x=(float)Math.cos(phase)*(3.05f+(i%3)*.3f),y=(float)Math.sin(phase)*(1.7f+(i%4)*.21f);
   star(c,x,y,.06f+.10f*pulse,alpha(i%3==0?IVORY:GOLD,.35f+.65f*pulse));
  }
 }
 private void quietRings(Canvas c,float seconds,int accent,boolean draw){
  for(int i=0;i<3;i++){
   float q=(seconds/3f+i/3f)%1f;
   color(alpha(accent,.23f*(1-q)));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.018f);
   c.drawOval(-2.3f-q*1.8f,-1.1f-q*1.7f,2.3f+q*1.8f,1.1f+q*1.7f,p);p.setStyle(Paint.Style.FILL);
  }
  for(int i=0;i<10;i++){
   float a=i*(float)Math.PI/5+(draw?.10f:-.06f)*seconds;
   float pulse=.5f+.5f*(float)Math.sin(seconds*1.5f+i);
   star(c,(float)Math.cos(a)*3.3f,(float)Math.sin(a)*1.82f,.065f+.035f*pulse,alpha(accent,.3f+.4f*pulse));
  }
 }
 private void leaves(Canvas c,boolean right){
  c.save();if(!right)c.scale(-1,1);
  color(0xffcfaa64);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.025f);p.setStrokeCap(Paint.Cap.ROUND);
  path.reset();path.moveTo(.51f,.60f);path.cubicTo(1.08f,.36f,1.24f,-.21f,1.02f,-.67f);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
  for(int i=0;i<5;i++){
   float y=.45f-i*.235f,x=.79f+(float)Math.sin(i*.66f)*.30f;
   c.save();c.translate(x,y);c.rotate(-27-i*14);color(i%2==0?GOLD:0xffc49a52);c.drawOval(-.09f,-.20f,.09f,.10f,p);c.restore();
   c.save();c.translate(x+.11f,y+.06f);c.rotate(48+i*11);color(0xffb78c46);c.drawOval(-.07f,-.16f,.07f,.09f,p);c.restore();
  }c.restore();
 }
 private void trophy(Canvas c,float seconds){
  // Sculpted solid cup, inset rim, handles, foot and laurel branches.
  c.save();c.translate(0,-.73f);
  glow(c,0,0,1.23f,0x65e5bf61);
  leaves(c,false);leaves(c,true);
  color(0xff9b672c);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.13f);p.setStrokeCap(Paint.Cap.ROUND);
  path.reset();path.moveTo(-.50f,-.39f);path.cubicTo(-1.05f,-.67f,-1.06f,.14f,-.38f,.18f);c.drawPath(path,p);
  path.reset();path.moveTo(.50f,-.39f);path.cubicTo(1.05f,-.67f,1.06f,.14f,.38f,.18f);c.drawPath(path,p);
  p.setStrokeWidth(.055f);p.setColor(GOLD);
  path.reset();path.moveTo(-.53f,-.40f);path.cubicTo(-.96f,-.53f,-.91f,.03f,-.40f,.12f);c.drawPath(path,p);
  path.reset();path.moveTo(.53f,-.40f);path.cubicTo(.96f,-.53f,.91f,.03f,.40f,.12f);c.drawPath(path,p);
  color(Color.WHITE);p.setShader(darkGold);c.drawRoundRect(-.11f,.29f,.11f,.61f,.07f,.07f,p);
  c.drawRoundRect(-.38f,.58f,.38f,.73f,.05f,.05f,p);p.setShader(null);
  rounded(c,-.50f,.73f,.50f,.83f,.035f,0xffbd8e47);
  color(Color.WHITE);p.setShader(gold);
  path.reset();path.moveTo(-.59f,-.58f);path.lineTo(.59f,-.58f);path.cubicTo(.59f,-.08f,.40f,.29f,.13f,.37f);
  path.quadTo(0,.46f,-.13f,.37f);path.cubicTo(-.40f,.29f,-.59f,-.08f,-.59f,-.58f);path.close();c.drawPath(path,p);
  p.setShader(null);
  color(0xffa9762e);c.drawOval(-.59f,-.69f,.59f,-.48f,p);
  color(0xfff9e4a0);c.drawOval(-.54f,-.66f,.54f,-.54f,p);
  color(0xff805524);c.drawOval(-.46f,-.64f,.46f,-.57f,p);
  // Embossed star on the cup.
  star(c,0,-.14f,.26f,0xff986b31);star(c,-.018f,-.17f,.21f,0xfffff1b8);
  line(c,-.40f,-.40f,-.35f,-.13f,.035f,0xfff6e7b7);
  float shimmer=.5f+.5f*(float)Math.sin(seconds*2.1);
  star(c,.73f,-.58f,.09f+.11f*shimmer,alpha(IVORY,.55f+.45f*shimmer));
  star(c,-.68f,.30f,.055f+.07f*(1-shimmer),GOLD);c.restore();
 }
 private void bitmap(Canvas c,Bitmap image,float x,float y,float size,boolean upsideDown){
  if(image==null)return;color(Color.WHITE);
  rect.set(x-size/2,y-size/2,x+size/2,y+size/2);c.save();if(upsideDown)c.rotate(180,x,y);c.drawBitmap(image,null,rect,p);c.restore();
 }
 private void lossMedal(Canvas c,Bitmap winner,float seconds){
  c.save();c.translate(0,-.72f);glow(c,0,0,1.12f,0x50b3cbdc);
  color(Color.WHITE);p.setShader(new RadialGradient(-.16f,-.30f,1.12f,new int[]{0xff48606d,0xff172e35,0xff101c26},null,Shader.TileMode.CLAMP));
  c.drawCircle(0,0,.79f,p);p.setShader(null);color(SILVER);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.035f);c.drawCircle(0,0,.79f,p);
  p.setStrokeWidth(.013f);p.setColor(0xff859dab);c.drawCircle(0,0,.70f,p);p.setStyle(Paint.Style.FILL);
  bitmap(c,winner,0,-.01f,1.31f,false);star(c,.68f,-.50f,.075f+.045f*(float)(.5+.5*Math.sin(seconds)),SILVER);c.restore();
 }
 private void drawMedal(Canvas c,Bitmap white,Bitmap black,float y,boolean opposite){
  glow(c,0,y,1.3f,0x4576ddb9);
  circle(c,-.86f,y,.61f,0xff20483d);circle(c,.86f,y,.61f,0xff20483d);
  color(TEAL);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.025f);c.drawCircle(-.86f,y,.61f,p);c.drawCircle(.86f,y,.61f,p);p.setStyle(Paint.Style.FILL);
  bitmap(c,white,-.86f,y,1.04f,false);bitmap(c,black,.86f,y,1.04f,opposite);
  line(c,-.19f,y-.085f,.19f,y-.085f,.055f,TEAL);line(c,-.19f,y+.085f,.19f,y+.085f,.055f,TEAL);
 }
 void draw(Canvas c,float left,float top,float size,float cell,boolean local,int human,int winner,
           String heading,String subtitle,String quip,float progress,float dismissal,Bitmap[] images){
  float visibility=OutcomeMotion.opacity(progress)*OutcomeMotion.clamp(dismissal);
  if(visibility<=0||cell<=0)return;
  if(textCellPx!=cell){textCellPx=cell;textLayouts.clear();}
  int kind=OutcomeMotion.kind(local,human,winner);
  boolean victory=kind==OutcomeMotion.VICTORY,draw=kind==OutcomeMotion.DRAW;
  int accent=victory?GOLD:draw?TEAL:SILVER;
  float seconds=progress*OutcomeMotion.DURATION_MS/1000f;
  float cx=left+size*.5f,cy=top+size*OutcomeMotion.centerY(local,winner);
  // Use an offscreen layer only during fade, not throughout the celebration.
  if(visibility<.999f)c.saveLayerAlpha(left,top,left+size,top+size,(int)(255*visibility));else c.save();
  color(0x5a071b14);c.drawRect(left,top,left+size,top+size,p);
  c.save();c.translate(cx,cy);c.scale(cell,cell);if(local&&winner==-1)c.rotate(180);
  glow(c,0,0,3.6f,victory?0x5de2b956:draw?0x4a72d4b6:0x3c93b6cc);
  if(victory)confetti(c,seconds);else quietRings(c,seconds,accent,draw);
  float scale=OutcomeMotion.scale(progress);c.scale(scale,scale);
  float w=3.06f,h=draw&&local?1.76f:1.74f;
  rounded(c,-w-.06f,-h+.10f,w+.06f,h+.12f,.34f,0x66040f0a);
  color(Color.WHITE);p.setShader(new LinearGradient(0,-h,0,h,new int[]{0xff1f4838,0xff102f25,0xff081f18},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(-w,-h,w,h,.30f,.30f,p);p.setShader(null);
  glow(c,0,-.70f,1.55f,victory?0x2ce7c477:draw?0x2577ddbc:0x2688abc1);
  border(c,-w,-h,w,h,.30f,.032f,accent);
  border(c,-w+.105f,-h+.105f,w-.105f,h-.105f,.22f,.012f,alpha(accent,.43f));
  if(draw&&local){
   drawMedal(c,images[Chess.K+6],images[-Chess.K+6],0,true);
   for(int i=0;i<2;i++){
    c.save();if(i==1)c.rotate(180);
    text(c,heading,0,.93f,.35f,5.5f,IVORY,true);
    text(c,subtitle,0,1.25f,.23f,5.5f,accent,false);
    text(c,"المس للإغلاق",0,1.53f,.19f,5.5f,0xffa9c5b8,false);c.restore();
   }
  }else{
   if(victory)trophy(c,seconds);
   else if(draw)drawMedal(c,images[Chess.K+6],images[-Chess.K+6],-.68f,false);
   else lossMedal(c,images[winner*Chess.K+6],seconds);
   boolean showQuip=!local&&!draw&&!quip.isEmpty();
   text(c,heading,0,.51f,.44f,5.38f,IVORY,true);
   if(showQuip){
    text(c,quip,0,.88f,.29f,5.38f,accent,false);
    text(c,subtitle,0,1.23f,.23f,5.38f,0xffbdcfc6,false);
   }else text(c,subtitle,0,.98f,.28f,5.38f,accent,false);
   text(c,"المس الرقعة للإغلاق",0,1.49f,.19f,5.38f,0xffb1c9bd,false);
   rounded(c,-1.02f,1.59f,1.02f,1.65f,.03f,0x40ffffff);
   rounded(c,-1.02f,1.59f,-1.02f+2.04f*OutcomeMotion.remaining(progress),1.65f,.03f,accent);
  }
  c.restore();
  if(local&&winner!=0){
   // The other end of the phone gets a playful consolation ribbon,
   // oriented to the losing player rather than to the winner.
   float losingY=top+size*OutcomeMotion.centerY(true,-winner);
   c.save();c.translate(cx,losingY);c.scale(cell,cell);if(winner==1)c.rotate(180);
   float entry=OutcomeMotion.scale(progress);c.scale(entry,entry);
   rounded(c,-2.96f,-.73f,2.96f,.73f,.24f,0xff142c2b);
   border(c,-2.96f,-.73f,2.96f,.73f,.24f,.023f,0xff91a8b4);
   text(c,"لقد خسرت!",0,-.10f,.37f,5.45f,IVORY,true);
   text(c,quip,0,.36f,.28f,5.45f,SILVER,false);
   c.restore();
  }
  c.restore();
 }
}
