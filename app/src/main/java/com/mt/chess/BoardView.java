package com.mt.chess;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.animation.PathInterpolator;
import java.util.ArrayList;

final class BoardView extends View {
 interface Listener {void touch(int square);void drag(int from,int to);}
 Listener listener;
 Chess game;
 int selected=-1,lastFrom=-1,lastTo=-1,check=-1,theme=0;
 boolean hints=true,enabled=true,local=false,flipped=false,ready=false;
 ArrayList<Chess.Move> legal=new ArrayList<>();
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Bitmap[] images=new Bitmap[13];final RectF dst=new RectF();
 final Path clip=new Path();final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
 float size,cell,left,top;
 int down=-1,releaseFrom=-1;float downX,downY,dragX,dragY,releaseX,releaseY;boolean dragging;
 int animFrom=-1,animTo=-1,animPiece,rookFrom=-1,rookTo=-1,rookPiece,captureSquare=-1,capturedPiece;
 float moveProgress=1,angle,targetAngle,turnProgress=1,resultProgress=1;
 float startX,startY;boolean releasedMove;
 ValueAnimator motion,rotation,celebration;
 String outcome="",resultTitle="",resultSubtitle="";
 int outcomeWinner=0;boolean pendingOutcome=false;
 static final int[][] COLORS={{0xffeaece1,0xff54826b},{0xfff2e4cf,0xff94603e},{0xffe9eff4,0xff58748f},{0xffececea,0xff646c76}};
 static final int GOLD=0xffefce83,LIGHT=0xfffff7e2,TEAL=0xffa5dfd0;
 BoardView(Context ctx){
  super(ctx);setFocusable(true);
  for(int s:new int[]{1,-1})for(int k=1;k<=6;k++){
   String file=(s==1?"w":"b")+" PNBRQK".charAt(k)+".png";
   try(java.io.InputStream in=ctx.getAssets().open("pieces/"+file)){images[s*k+6]=BitmapFactory.decodeStream(in);}
   catch(Exception ex){throw new IllegalStateException("Missing chess art "+file,ex);}
  }
 }
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,width);}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  size=Math.min(w,h);cell=size/8f;left=(w-size)/2;top=(h-size)/2;
  clip.reset();clip.addRoundRect(new RectF(left,top,left+size,top+size),cell*.17f,cell*.17f,Path.Direction.CW);
 }
 int display(int logical){return flipped?63-logical:logical;}
 float sx(int logical){return left+(display(logical)%8)*cell;}
 float sy(int logical){return top+(display(logical)/8)*cell;}
 boolean moving(){return moveProgress<1;}
 boolean turning(){return turnProgress<1;}
 void update(Chess g,int sel,boolean show,boolean can,int style){
  game=g;selected=sel;hints=show;enabled=can;theme=Math.max(0,Math.min(COLORS.length-1,style));
  legal=sel<0?new ArrayList<>():g.legal();int n=g.history.size();
  lastFrom=n==0?-1:g.history.get(n-1).from;lastTo=n==0?-1:g.history.get(n-1).to;check=-1;
  if(g.check(g.turn))for(int i=0;i<64;i++)if(g.b[i]==g.turn*Chess.K)check=i;
  invalidate();
 }
 void presentation(boolean twoPlayers,int human,int facing){
  boolean flip=!twoPlayers&&human==-1;
  float target=twoPlayers&&facing==-1?180:0;
  if(!ready||twoPlayers!=local||flip!=flipped){
   clearPieceAnimation();local=twoPlayers;flipped=flip;ready=true;angle=target;targetAngle=target;
  }else targetAngle=target;
  setContentDescription(twoPlayers?"رقعة ثابتة، الأحجار باتجاه "+(facing==1?"الأبيض":"الأسود"):"رقعة الشطرنج، "+(human==1?"الأبيض":"الأسود")+" في الأسفل");
  settle();
 }
 void result(String end,int winner,String title,String subtitle,boolean animate){
  if(end.equals(outcome))return;
  if(celebration!=null)celebration.cancel();
  outcome=end;outcomeWinner=winner;resultTitle=title;resultSubtitle=subtitle;resultProgress=1;
  pendingOutcome=animate&&!end.isEmpty();settle();invalidate();
 }
 // One animation at a time: finish the move, then turn the pieces, then
 // show the outcome. This also prevents a quick computer move from cutting
 // off the preceding human move.
 void settle(){
  if(moving()||turning())return;
  if(Math.abs(angle-targetAngle)>.1f){
   final float from=angle,to=targetAngle;
   turnProgress=0;rotation=ValueAnimator.ofFloat(0,1);rotation.setDuration(260);
   rotation.setInterpolator(new PathInterpolator(.35f,0,.25f,1));
   rotation.addUpdateListener(a->{turnProgress=(float)a.getAnimatedValue();angle=from+(to-from)*turnProgress;invalidate();});
   rotation.addListener(new AnimatorListenerAdapter(){
    boolean cancelled;
    @Override public void onAnimationCancel(Animator a){cancelled=true;}
    @Override public void onAnimationEnd(Animator a){if(!cancelled){turnProgress=1;angle=to;settle();}}
   });rotation.start();return;
  }
  if(pendingOutcome){
   pendingOutcome=false;resultProgress=0;celebration=ValueAnimator.ofFloat(0,1);celebration.setDuration(2400);
   celebration.setInterpolator(new android.view.animation.LinearInterpolator());
   celebration.addUpdateListener(a->{resultProgress=(float)a.getAnimatedValue();invalidate();});
   celebration.start();
  }
  invalidate();
 }
 void animateMove(Chess.Move m,int piece,int victim,int victimSquare,Runnable done){
  if(motion!=null)motion.cancel();
  if(cell<=0){moveProgress=1;if(done!=null)done.run();return;}
  animFrom=m.from;animTo=m.to;animPiece=piece;capturedPiece=victim;captureSquare=victimSquare;
  rookFrom=rookTo=-1;rookPiece=0;
  if(Math.abs(piece)==Chess.K&&Math.abs(m.to-m.from)==2){
   rookFrom=m.to>m.from?m.from+3:m.from-4;rookTo=m.to>m.from?m.from+1:m.from-1;rookPiece=piece>0?Chess.R:-Chess.R;
  }
  releasedMove=releaseFrom==m.from&&cell>0;
  startX=releasedMove?releaseX-cell/2:sx(m.from);startY=releasedMove?releaseY-cell/2:sy(m.from);
  float distance=(float)Math.hypot((sx(m.to)-startX)/Math.max(1,cell),(sy(m.to)-startY)/Math.max(1,cell));
  moveProgress=0;motion=ValueAnimator.ofFloat(0,1);
  motion.setDuration(rookTo>=0?245:Math.min(265,(releasedMove?95:155)+(int)(distance*18)));
  motion.setInterpolator(new PathInterpolator(.22f,.65f,.26f,1));
  motion.addUpdateListener(a->{moveProgress=(float)a.getAnimatedValue();invalidate();});
  motion.addListener(new AnimatorListenerAdapter(){
   boolean cancelled;
   @Override public void onAnimationCancel(Animator a){cancelled=true;}
   @Override public void onAnimationEnd(Animator a){if(cancelled)return;moveProgress=1;settle();if(done!=null)done.run();}
  });
  motion.start();
 }
 void clearPieceAnimation(){
  if(motion!=null)motion.cancel();if(rotation!=null)rotation.cancel();if(celebration!=null)celebration.cancel();
  moveProgress=turnProgress=resultProgress=1;angle=targetAngle;pendingOutcome=false;outcome="";
  dragging=false;down=releaseFrom=-1;invalidate();
 }
 void fill(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
 void piece(Canvas c,int val,float x,float y,float scale,int alpha){
  if(val==0)return;Bitmap b=images[val+6];if(b==null)return;
  float inset=cell*(1-scale)/2;dst.set(x+inset,y+inset,x+cell-inset,y+cell-inset);
  p.setColor(Color.WHITE);p.setAlpha(alpha);p.setStyle(Paint.Style.FILL);
  c.save();c.rotate(angle,x+cell/2,y+cell/2);c.drawBitmap(b,null,dst,p);c.restore();p.setAlpha(255);
 }
 float lerp(float a,float b,float t){return a+(b-a)*t;}
 void text(Canvas c,String s,float x,float y,float sp,int color){
  p.setStyle(Paint.Style.FILL);p.setTypeface(medium);p.setColor(color);p.setTextSize(sp);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);
 }
 void drawOutcome(Canvas c){
  if(outcome.isEmpty()||resultProgress>=1)return;
  float t=resultProgress,visibility=Math.min(1,Math.min(t/.10f,(1-t)/.19f));
  if(visibility<=0)return;
  boolean draw=outcomeWinner==0;
  boolean upper=outcomeWinner!=0 && display(outcomeWinner==1?60:4)<32;
  float centerX=left+size*.5f,centerY=top+size*(draw?.5f:upper?.27f:.73f);
  int accent=draw?TEAL:GOLD;
  // A short, softly illuminated result panel; when it fades the final
  // position is fully visible again. Both colors get the same treatment.
  c.saveLayerAlpha(left,top,left+size,top+size,(int)(255*visibility));
  fill(c,0x40091c16,left,top,left+size,top+size);
  float radius=cell*(1.1f+1.8f*t);
  p.setColor(Color.WHITE);p.setShader(new RadialGradient(centerX,centerY,radius,new int[]{draw?0x6652b7a0:0x66ffcd69,0x00000000},null,Shader.TileMode.CLAMP));
  c.drawCircle(centerX,centerY,radius,p);p.setShader(null);
  // Small star glints move outwards; a draw uses symmetric soft teal glints.
  for(int i=0;i<14;i++){
   float phase=(float)(i*Math.PI*2/14),r=cell*(.95f+2.2f*t+(i%3)*.16f);
   float x=centerX+(float)Math.cos(phase)*r,y=centerY+(float)Math.sin(phase)*r*.58f;
   float q=cell*(.055f+.035f*(i%3))*(1-.6f*t);
   p.setColor(i%3==0?LIGHT:accent);p.setStrokeWidth(cell*.025f);p.setStrokeCap(Paint.Cap.ROUND);
   c.drawLine(x-q,y,x+q,y,p);c.drawLine(x,y-q,x,y+q,p);
  }
  float pop=.94f+.06f*Math.min(1,t/.10f);
  c.save();c.translate(centerX,centerY);if(local&&upper)c.rotate(180);c.scale(pop,pop);
  float width=cell*5.62f,height=cell*1.92f;
  RectF card=new RectF(-width/2,-height/2,width/2,height/2);
  p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,-height/2,0,height/2,new int[]{0xff183d30,0xff0a251b},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(card,cell*.25f,cell*.25f,p);p.setShader(null);
  p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.025f);c.drawRoundRect(card,cell*.25f,cell*.25f,p);p.setStyle(Paint.Style.FILL);
  if(draw&&local){
   // The neutral result is readable from either end of the phone.
   c.save();c.rotate(180);text(c,resultTitle,0,cell*.61f,cell*.29f,LIGHT);c.restore();
   text(c,"=",0,cell*.10f,cell*.35f,accent);text(c,resultTitle,0,cell*.61f,cell*.29f,LIGHT);
   c.restore();c.restore();return;
  }
  // Tactile emblem: equal sign for a draw, simple trophy silhouette for a win.
  float iconY=-cell*.54f;
  if(draw){
   p.setColor(accent);p.setStrokeWidth(cell*.07f);p.setStrokeCap(Paint.Cap.ROUND);
   c.drawLine(-cell*.19f,iconY-cell*.065f,cell*.19f,iconY-cell*.065f,p);c.drawLine(-cell*.19f,iconY+cell*.065f,cell*.19f,iconY+cell*.065f,p);
  }else{
   p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.038f);p.setStrokeCap(Paint.Cap.ROUND);
   Path trophy=new Path();trophy.moveTo(-cell*.17f,iconY-cell*.18f);trophy.lineTo(cell*.17f,iconY-cell*.18f);trophy.lineTo(cell*.15f,iconY+cell*.02f);
   trophy.quadTo(cell*.12f,iconY+cell*.18f,0,iconY+cell*.18f);trophy.quadTo(-cell*.12f,iconY+cell*.18f,-cell*.15f,iconY+cell*.02f);trophy.close();
   c.drawPath(trophy,p);c.drawArc(-cell*.29f,iconY-cell*.17f,-cell*.04f,iconY+cell*.13f,90,180,false,p);
   c.drawArc(cell*.04f,iconY-cell*.17f,cell*.29f,iconY+cell*.13f,-90,180,false,p);
   c.drawLine(0,iconY+cell*.18f,0,iconY+cell*.29f,p);c.drawLine(-cell*.13f,iconY+cell*.29f,cell*.13f,iconY+cell*.29f,p);p.setStyle(Paint.Style.FILL);
  }
  text(c,resultTitle,0,cell*.27f,cell*.31f,LIGHT);
  text(c,resultSubtitle,0,cell*.64f,cell*.20f,accent);
  c.restore();c.restore();
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(game==null||cell<=0)return;
  c.save();c.clipPath(clip);
  for(int i=0;i<64;i++){
   int r=i/8,col=i%8;float x=sx(i),y=sy(i);
   fill(c,COLORS[theme][(r+col)%2],x,y,x+cell,y+cell);
   if(i==lastFrom||i==lastTo)fill(c,0x72e8be51,x,y,x+cell,y+cell);
   if(i==check){p.setColor(Color.WHITE);p.setShader(new RadialGradient(x+cell/2,y+cell/2,cell*.66f,new int[]{0xffec6659,0x00ec6659},null,Shader.TileMode.CLAMP));c.drawRect(x,y,x+cell,y+cell,p);p.setShader(null);}
   if(i==selected){fill(c,0x80e9bd50,x,y,x+cell,y+cell);p.setColor(0xffffdf85);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.035f);c.drawRect(x+2,y+2,x+cell-2,y+cell-2,p);p.setStyle(Paint.Style.FILL);}
  }
  float normalScale=.94f-(turning()?.06f*(float)Math.sin(Math.PI*turnProgress):0);
  for(int i=0;i<64;i++){
   float x=sx(i),y=sy(i);int screen=display(i),r=screen/8,col=screen%8;
   if(game.b[i]!=0&&!(dragging&&i==down)&&!(moving()&&(i==animTo||i==rookTo)))piece(c,game.b[i],x,y,normalScale,255);
   if(moving()&&i==captureSquare&&capturedPiece!=0){int alpha=(int)(255*(1-Math.max(0,(moveProgress-.48f)/.52f)));piece(c,capturedPiece,x,y,.94f,alpha);}
   if(hints)for(Chess.Move m:legal)if(m.from==selected&&m.to==i){
    p.setColor(0x80405b43);if(game.b[i]==0)c.drawCircle(x+cell/2,y+cell/2,cell*.11f,p);
    else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.06f);c.drawCircle(x+cell/2,y+cell/2,cell*.435f,p);p.setStyle(Paint.Style.FILL);}break;
   }
   p.setTypeface(medium);p.setTextSize(cell*.16f);p.setColor(((i/8+i%8)&1)==0?0xff39483e:0xfff9faf4);
   p.setTextAlign(Paint.Align.LEFT);if(col==0)c.drawText(""+(8-i/8),x+cell*.055f,y+cell*.18f,p);
   if(r==7){p.setTextAlign(Paint.Align.RIGHT);c.drawText(""+(char)('a'+i%8),x+cell*.94f,y+cell*.94f,p);}
  }
  if(moving()&&animPiece!=0){
   float x=lerp(startX,sx(animTo),moveProgress),y=lerp(startY,sy(animTo),moveProgress);
   float lift=(float)Math.sin(Math.PI*moveProgress);
   piece(c,animPiece,x,y-cell*.045f*lift,.94f+.05f*lift,255);
   if(rookTo>=0)piece(c,rookPiece,lerp(sx(rookFrom),sx(rookTo),moveProgress),sy(rookTo),.94f,255);
  }
  if(hints&&selected>=0&&game.b[selected]==game.turn*Chess.K)for(Chess.Move m:legal)if(m.from==selected&&Math.abs(m.to-m.from)==2){
   int r=m.to>m.from?selected+3:selected-4;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.05f);p.setColor(GOLD);
   c.drawCircle(sx(r)+cell/2,sy(r)+cell/2,cell*.45f,p);p.setStyle(Paint.Style.FILL);
  }
  if(dragging&&down>=0&&game.b[down]!=0)piece(c,game.b[down],dragX-cell/2,dragY-cell/2,1.04f,255);
  drawOutcome(c);c.restore();
 }
 int at(float x,float y){
  int col=(int)Math.floor((x-left)/cell),r=(int)Math.floor((y-top)/cell);
  return Chess.inside(r,col)?display(r*8+col):-1;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!enabled||game==null||cell<=0||moving()||turning())return true;
  float x=e.getX(),y=e.getY();
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:down=at(x,y);downX=x;downY=y;dragging=false;
    if(down>=0&&game.b[down]*game.turn>0)getParent().requestDisallowInterceptTouchEvent(true);return true;
   case MotionEvent.ACTION_MOVE:
    if(down>=0&&game.b[down]*game.turn>0&&Math.hypot(x-downX,y-downY)>cell*.16f){
     dragging=true;dragX=x;dragY=y;getParent().requestDisallowInterceptTouchEvent(true);invalidate();
    }return true;
   case MotionEvent.ACTION_UP:
    int to=at(x,y);boolean was=dragging;dragging=false;getParent().requestDisallowInterceptTouchEvent(false);
    if(listener!=null&&to>=0&&down>=0){if(was){releaseFrom=down;releaseX=x;releaseY=y;listener.drag(down,to);}else listener.touch(to);}
    releaseFrom=down=-1;invalidate();performClick();return true;
   case MotionEvent.ACTION_CANCEL:dragging=false;down=-1;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
  }return true;
 }
 @Override protected void onDetachedFromWindow(){clearPieceAnimation();super.onDetachedFromWindow();}
 @Override public boolean performClick(){super.performClick();return true;}
}
