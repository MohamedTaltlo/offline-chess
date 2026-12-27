package com.mt.chess;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.animation.ValueAnimator;
import java.util.*;
final class BoardView extends View {
 interface Listener{void touch(int square);void drag(int from,int to);}
 Listener listener;
 Chess game;int selected=-1,lastFrom=-1,lastTo=-1,check=-1;
 boolean hints=true,enabled=true;
 int theme=0;
 boolean localPlayers=false,flipped=false,presentationReady=false;
 float angle=0,targetAngle=0,celebration=1;
 int winner=0;ValueAnimator turnAnimator,winAnimator;
 final int[] confettiColors={0xffffdf85,0xfff9faf4,0xffe7b557,0xff73dab1,0xffe8bc79};

 ArrayList<Chess.Move> legal=new ArrayList<>();
 final Paint p=new Paint(3);final Bitmap[] images=new Bitmap[13];final RectF dst=new RectF();float size,cell,left,top;
 int down=-1;float downX,downY,dragX,dragY;boolean dragging;
 int animFrom=-1,animTo=-1,animPiece=0,rookFrom=-1,rookTo=-1,rookPiece=0;float fraction=1;ValueAnimator animator;
 static final int[][] COLORS={{0xffeaece1,0xff54826b},{0xfff2e4cf,0xff94603e},{0xffe9eff4,0xff58748f},{0xffececea,0xff646c76}};
 BoardView(Context ctx){super(ctx);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setFocusable(true);setContentDescription("رقعة الشطرنج، الأبيض بالأسفل والأسود بالأعلى");
  for(int s:new int[]{1,-1})for(int k=1;k<=6;k++){String file=(s==1?"w":"b")+" PNBRQK".charAt(k)+".png";try(java.io.InputStream in=ctx.getAssets().open("pieces/"+file)){images[s*k+6]=BitmapFactory.decodeStream(in);}catch(Exception ex){throw new IllegalStateException("Missing chess art "+file,ex);}}}
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,width);}
 void update(Chess g,int sel,boolean show,boolean can,int style){game=g;selected=sel;hints=show;enabled=can;theme=Math.max(0,Math.min(COLORS.length-1,style));legal=sel<0?new ArrayList<>():g.legal();int n=g.history.size();lastFrom=n==0?-1:g.history.get(n-1).from;lastTo=n==0?-1:g.history.get(n-1).to;check=-1;if(g.check(g.turn))for(int i=0;i<64;i++)if(g.b[i]==g.turn*Chess.K)check=i;invalidate();}
 // Local opponents sit across a fixed board. Only the artwork rotates;
 // computer games instead keep the human side at the bottom.
 void presentation(boolean local,int human,int facing){
  boolean flip=!local&&human==-1;
  float target=local&&facing==-1?180:0;
  boolean changed=!presentationReady||localPlayers!=local||flipped!=flip;
  localPlayers=local;flipped=flip;
  if(changed){
   clearPieceAnimation();if(turnAnimator!=null)turnAnimator.cancel();angle=target;targetAngle=target;
   presentationReady=true;dragging=false;down=-1;
  }else if(target!=targetAngle){
   targetAngle=target;if(turnAnimator!=null)turnAnimator.cancel();
   turnAnimator=ValueAnimator.ofFloat(angle,target);
   turnAnimator.setDuration(280);turnAnimator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
   turnAnimator.addUpdateListener(a->{angle=(float)a.getAnimatedValue();invalidate();});
   turnAnimator.start();
  }
  setContentDescription(local?"رقعة ثابتة، الأحجار باتجاه "+(facing==1?"الأبيض":"الأسود"):"رقعة الشطرنج، "+(human==1?"الأبيض":"الأسود")+" بالأسفل");
  invalidate();
 }
 int display(int logical){return flipped?63-logical:logical;}
 float sx(int logical){return left+(display(logical)%8)*cell;}
 float sy(int logical){return top+(display(logical)/8)*cell;}
 void showWinner(int side,boolean animate){
  if(winner==side)return;
  if(winAnimator!=null)winAnimator.cancel();
  winner=side;celebration=1;
  if(side!=0&&animate){celebration=0;winAnimator=ValueAnimator.ofFloat(0,1);winAnimator.setDuration(2300);
   winAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
   winAnimator.addUpdateListener(a->{celebration=(float)a.getAnimatedValue();invalidate();});winAnimator.start();}
  invalidate();
 }
 void drawVictory(Canvas c){
  if(winner==0)return;
  // Gold halo over the actual winning king, with particles directed to the
  // winner's physical half of the board. No animation for a draw.
  int king=-1;for(int i=0;i<64;i++)if(game.b[i]==winner*Chess.K){king=i;break;}
  if(king>=0){float x=sx(king)+cell/2,y=sy(king)+cell/2;
   p.setStyle(Paint.Style.STROKE);p.setColor(0xffffd56a);p.setStrokeWidth(cell*.045f);
   c.drawCircle(x,y,cell*.46f,p);
   if(celebration<1){float wave=celebration*4%1;p.setAlpha((int)(190*(1-wave)));p.setStrokeWidth(cell*.035f);
    c.drawCircle(x,y,cell*(.47f+wave*.8f),p);p.setAlpha(255);}
   p.setStyle(Paint.Style.FILL);
  }
  if(celebration>=1)return;
  boolean upper=winner==-1&&!flipped||winner==1&&flipped;
  float direction=upper?-1:1,origin=top+size*.5f;
  float fade=Math.min(1,(1-celebration)*4);
  for(int i=0;i<44;i++){
   float t=celebration-(i%7)*.027f;if(t<0)continue;float spread=(float)Math.sin(i*2.399963);
   float x=left+size*.5f+spread*size*(.1f+.43f*t);
   float y=origin+direction*size*(.06f+.40f*t+(i%5)*.021f)*(float)Math.sin(Math.PI*Math.min(.96f,t+.18f));
   p.setColor(confettiColors[i%confettiColors.length]);p.setAlpha((int)(240*fade));
   float w=cell*(.055f+(i%3)*.013f);
   c.save();c.rotate(i*41+direction*t*300,x,y);c.drawRoundRect(x-w,y-w*.4f,x+w,y+w*.4f,w*.25f,w*.25f,p);c.restore();
  }
  p.setAlpha(255);
 }
 void animateMove(int from,int to,int piece){if(animator!=null)animator.cancel();animFrom=from;animTo=to;animPiece=piece;rookFrom=rookTo=-1;rookPiece=0;if(Math.abs(piece)==Chess.K&&Math.abs(to-from)==2){rookFrom=to>from?from+3:from-4;rookTo=to>from?from+1:from-1;rookPiece=piece>0?Chess.R:-Chess.R;}fraction=0;animator=ValueAnimator.ofFloat(0,1);animator.setDuration(rookTo>=0?260:175);animator.setInterpolator(new android.view.animation.DecelerateInterpolator());animator.addUpdateListener(a->{fraction=(float)a.getAnimatedValue();invalidate();});animator.start();}
 void clearPieceAnimation(){if(animator!=null)animator.cancel();fraction=1;invalidate();}
 void fill(Canvas c,int color,float l,float t,float r,float b){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
 void piece(Canvas c,int val,float x,float y,float scale){Bitmap b=images[val+6];if(b==null)return;float inset=cell*(1-scale)/2;dst.set(x+inset,y+inset,x+cell-inset,y+cell-inset);p.setColor(Color.WHITE);p.setAlpha(255);p.setFilterBitmap(true);c.save();c.rotate(angle,x+cell/2,y+cell/2);c.drawBitmap(b,null,dst,p);c.restore();}
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(game==null)return;size=Math.min(getWidth(),getHeight());cell=size/8f;left=(getWidth()-size)/2;top=(getHeight()-size)/2;Path clip=new Path();clip.addRoundRect(new RectF(left,top,left+size,top+size),cell*.17f,cell*.17f,Path.Direction.CW);c.save();c.clipPath(clip);
  for(int i=0;i<64;i++){int r=i/8,col=i%8,screen=display(i),sr=screen/8,sc=screen%8;float x=sx(i),y=sy(i);int base=COLORS[theme][(r+col)%2];fill(c,base,x,y,x+cell,y+cell);
   if(i==lastFrom||i==lastTo)fill(c,0x88e8be51,x,y,x+cell,y+cell);
   if(i==check){p.setShader(new RadialGradient(x+cell/2,y+cell/2,cell*.68f,new int[]{0xffed5b55,0x00ed5b55},null,Shader.TileMode.CLAMP));c.drawRect(x,y,x+cell,y+cell,p);p.setShader(null);}
   if(i==selected){fill(c,0x99e9bd50,x,y,x+cell,y+cell);p.setColor(0xffffdf85);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.045f);c.drawRect(x+2,y+2,x+cell-2,y+cell-2,p);p.setStyle(Paint.Style.FILL);}
   if(game.b[i]!=0&&!(dragging&&i==down)&&!(fraction<1&&(i==animTo||i==rookTo)))piece(c,game.b[i],x,y,.94f);
   if(hints)for(Chess.Move m:legal)if(m.from==selected&&m.to==i){p.setColor(0x80405b43);if(game.b[i]==0)c.drawCircle(x+cell/2,y+cell/2,cell*.115f,p);else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.07f);c.drawCircle(x+cell/2,y+cell/2,cell*.435f,p);p.setStyle(Paint.Style.FILL);}break;}
   p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(cell*.17f);p.setColor((r+col)%2==0?0xff39483e:0xfff9faf4);p.setTextAlign(Paint.Align.LEFT);if(sc==0)c.drawText(""+(8-r),x+cell*.055f,y+cell*.18f,p);if(sr==7){p.setTextAlign(Paint.Align.RIGHT);c.drawText(""+(char)('a'+col),x+cell*.94f,y+cell*.94f,p);}
  }
  if(fraction<1&&animPiece!=0){float x=sx(animFrom)+(sx(animTo)-sx(animFrom))*fraction,y=sy(animFrom)+(sy(animTo)-sy(animFrom))*fraction;piece(c,animPiece,x,y,.94f);if(rookTo>=0){float rx=sx(rookFrom)+(sx(rookTo)-sx(rookFrom))*fraction,ry=sy(rookTo);piece(c,rookPiece,rx,ry,.94f);}}
  if(hints&&selected>=0&&game.b[selected]==game.turn*Chess.K){for(Chess.Move m:legal)if(m.from==selected&&Math.abs(m.to-m.from)==2){int r=m.to>m.from?selected+3:selected-4;float cx=sx(r)+cell/2,cy=sy(r)+cell/2;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.055f);p.setColor(0xffe8c76a);c.drawCircle(cx,cy,cell*.45f,p);p.setStyle(Paint.Style.FILL);}}if(dragging&&down>=0&&game.b[down]!=0)piece(c,game.b[down],dragX-cell/2,dragY-cell/2,1.1f);drawVictory(c);c.restore();}
 int at(float x,float y){int col=(int)Math.floor((x-left)/cell),r=(int)Math.floor((y-top)/cell);return Chess.inside(r,col)?display(r*8+col):-1;}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){if(!enabled||game==null||cell<=0)return true;float x=e.getX(),y=e.getY();switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:down=at(x,y);downX=x;downY=y;dragging=false;if(down>=0&&game.b[down]*game.turn>0)getParent().requestDisallowInterceptTouchEvent(true);return true;case MotionEvent.ACTION_MOVE:if(down>=0&&game.b[down]*game.turn>0&&Math.hypot(x-downX,y-downY)>cell*.16){dragging=true;dragX=x;dragY=y;getParent().requestDisallowInterceptTouchEvent(true);invalidate();}return true;case MotionEvent.ACTION_UP:int to=at(x,y);boolean was=dragging;dragging=false;getParent().requestDisallowInterceptTouchEvent(false);if(listener!=null&&to>=0){if(was)listener.drag(down,to);else listener.touch(to);}down=-1;invalidate();performClick();return true;case MotionEvent.ACTION_CANCEL:dragging=false;down=-1;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;}return true;}
 @Override protected void onDetachedFromWindow(){if(animator!=null)animator.cancel();if(turnAnimator!=null)turnAnimator.cancel();if(winAnimator!=null)winAnimator.cancel();super.onDetachedFromWindow();}
 @Override public boolean performClick(){super.performClick();return true;}
}
