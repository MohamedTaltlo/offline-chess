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
 int humanSide=1;
 ArrayList<Chess.Move> legal=new ArrayList<>();
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Bitmap[] images=new Bitmap[13];final RectF dst=new RectF();
 private LinearGradient boardSheen;
 final Path clip=new Path();final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
 float size,cell,left,top;
 int down=-1,releaseFrom=-1;float downX,downY,dragX,dragY,releaseX,releaseY;boolean dragging;
 int animFrom=-1,animTo=-1,animPiece,rookFrom=-1,rookTo=-1,rookPiece,captureSquare=-1,capturedPiece;
 float moveProgress=1,angle,targetAngle,turnProgress=1,resultProgress=1,resultDismiss=1;
 float startX,startY;boolean releasedMove;
 ValueAnimator motion,rotation,celebration,dismissal;
 final OutcomeRenderer outcomeRenderer=new OutcomeRenderer();
 boolean resultTouch=false;float resultTouchX,resultTouchY;
 String outcome="",resultTitle="",resultQuip="";
 final java.util.Random resultRandom=new java.util.Random();String lastQuip="";
 int outcomeWinner=0;boolean pendingOutcome=false;
 static final int[][] COLORS={{0xffeaece1,0xff54826b},{0xfff2e4cf,0xff94603e},{0xffe9eff4,0xff58748f},{0xffececea,0xff646c76}};
 static final int GOLD=0xffefce83;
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
  boardSheen=size>0?new LinearGradient(left,top,left+size,top+size,new int[]{0x15ffffff,0x00ffffff,0x11062418},null,Shader.TileMode.CLAMP):null;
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
  humanSide=human;boolean flip=!twoPlayers&&human==-1;
  float target=twoPlayers&&facing==-1?180:0;
  if(!ready||twoPlayers!=local||flip!=flipped){
   clearPieceAnimation();local=twoPlayers;flipped=flip;ready=true;angle=target;targetAngle=target;
  }else targetAngle=target;
  setContentDescription(twoPlayers?"رقعة ثابتة، الأحجار باتجاه "+(facing==1?"الأبيض":"الأسود"):"رقعة الشطرنج، "+(human==1?"الأبيض":"الأسود")+" في الأسفل");
  settle();
 }
 void result(String end,int winner,String title,boolean animate){
  if(end.equals(outcome))return;
  cancelResultAnimation();
  outcome=end;outcomeWinner=winner;resultTitle=title;resultProgress=1;
  resultQuip="";
  if(winner!=0&&!end.isEmpty()){
   boolean computerLost=!local&&winner==humanSide;
   int choice=resultRandom.nextInt();resultQuip=OutcomeMotion.quip(end.startsWith("resign"),computerLost,choice);
   // Replaying the result retains its line; consecutive games get a new one.
   for(int next=1;next<=6&&resultQuip.equals(lastQuip);next++)
    resultQuip=OutcomeMotion.quip(end.startsWith("resign"),computerLost,choice+next);
   lastQuip=resultQuip;
  }
  pendingOutcome=animate&&!end.isEmpty();settle();invalidate();
 }
 boolean resultVisible(){return !outcome.isEmpty()&&resultProgress<1&&resultDismiss>0;}
 void cancelResultAnimation(){
  if(celebration!=null)celebration.cancel();if(dismissal!=null)dismissal.cancel();
  resultProgress=1;resultDismiss=1;pendingOutcome=false;resultTouch=false;
 }
 void replayOutcome(){
  if(outcome.isEmpty())return;
  cancelResultAnimation();pendingOutcome=true;settle();
 }
 void dismissOutcome(){
  if(!resultVisible())return;
  if(dismissal!=null&&dismissal.isRunning())return;
  if(celebration!=null)celebration.cancel();
  dismissal=ValueAnimator.ofFloat(resultDismiss,0);dismissal.setDuration(OutcomeMotion.DISMISS_MS);
  dismissal.addUpdateListener(a->{resultDismiss=(float)a.getAnimatedValue();invalidate();});
  dismissal.addListener(new AnimatorListenerAdapter(){
   boolean cancelled;
   @Override public void onAnimationCancel(Animator a){cancelled=true;}
   @Override public void onAnimationEnd(Animator a){if(!cancelled){resultProgress=1;resultDismiss=1;invalidate();}}
  });dismissal.start();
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
   pendingOutcome=false;resultProgress=0;resultDismiss=1;celebration=ValueAnimator.ofFloat(0,1);celebration.setDuration(OutcomeMotion.DURATION_MS);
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
  if(motion!=null)motion.cancel();if(rotation!=null)rotation.cancel();cancelResultAnimation();
  moveProgress=turnProgress=1;angle=targetAngle;outcome="";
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
 void drawOutcome(Canvas c){
  if(!resultVisible())return;
  outcomeRenderer.draw(c,left,top,size,cell,local,humanSide,outcomeWinner,resultTitle,resultQuip,resultProgress,resultDismiss,images);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(game==null||cell<=0)return;
  c.save();c.clipPath(clip);
  for(int i=0;i<64;i++){
   int r=i/8,col=i%8;float x=sx(i),y=sy(i);
   fill(c,COLORS[theme][(r+col)%2],x,y,x+cell,y+cell);
  }
  if(boardSheen!=null){p.setColor(Color.WHITE);p.setShader(boardSheen);c.drawRect(left,top,left+size,top+size,p);p.setShader(null);}
  for(int i=0;i<64;i++){
   float x=sx(i),y=sy(i);
   if(i==lastFrom||i==lastTo)fill(c,0x72e8be51,x,y,x+cell,y+cell);
   if(i==check){p.setColor(Color.WHITE);p.setShader(new RadialGradient(x+cell/2,y+cell/2,cell*.66f,new int[]{0xffec6659,0x00ec6659},null,Shader.TileMode.CLAMP));c.drawRect(x,y,x+cell,y+cell,p);p.setShader(null);}
   if(i==selected){fill(c,0x80e9bd50,x,y,x+cell,y+cell);p.setColor(0xffffdf85);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.035f);c.drawRoundRect(x+cell*.045f,y+cell*.045f,x+cell*.955f,y+cell*.955f,cell*.10f,cell*.10f,p);p.setStyle(Paint.Style.FILL);}
  }
  float normalScale=.94f-(turning()?.06f*(float)Math.sin(Math.PI*turnProgress):0);
  for(int i=0;i<64;i++){
   float x=sx(i),y=sy(i);int screen=display(i),r=screen/8,col=screen%8;
   if(game.b[i]!=0&&!(dragging&&i==down)&&!(moving()&&(i==animTo||i==rookTo)))piece(c,game.b[i],x,y,normalScale,255);
   if(moving()&&i==captureSquare&&capturedPiece!=0){int alpha=(int)(255*(1-Math.max(0,(moveProgress-.48f)/.52f)));piece(c,capturedPiece,x,y,.94f,alpha);}
   if(hints)for(Chess.Move m:legal)if(m.from==selected&&m.to==i){
    p.setColor(((i/8+i%8)&1)==0?0xbb315641:0xbbe1efc8);if(game.b[i]==0)c.drawCircle(x+cell/2,y+cell/2,cell*.105f,p);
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
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,cell*.024f));p.setColor(0xff79957d);
  float edge=p.getStrokeWidth()/2;dst.set(left+edge,top+edge,left+size-edge,top+size-edge);
  c.drawRoundRect(dst,cell*.17f,cell*.17f,p);p.setStyle(Paint.Style.FILL);
 }
 int at(float x,float y){
  int col=(int)Math.floor((x-left)/cell),r=(int)Math.floor((y-top)/cell);
  return Chess.inside(r,col)?display(r*8+col):-1;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  float x=e.getX(),y=e.getY();
  // Board is disabled after the game, but remains tappable to dismiss its
  // result scene. A swipe is not treated as a dismissal.
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN&&resultVisible()){
   resultTouch=true;resultTouchX=x;resultTouchY=y;return true;
  }
  if(resultTouch){
   if(e.getActionMasked()==MotionEvent.ACTION_UP){
    resultTouch=false;if(Math.hypot(x-resultTouchX,y-resultTouchY)<Math.max(12,cell*.25f)){dismissOutcome();performClick();}
   }else if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){resultTouch=false;}
   return true;
  }
  if(!enabled||game==null||cell<=0||moving()||turning())return true;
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
