package com.mt.chess;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** A static teaching diagram, independent from the match and sharing its artwork. */
final class LessonBoard extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final Path path=new Path();
 private final RectF rect=new RectF();
 private final Bitmap[] images;
 private final ChessLessons.Lesson lesson;
 private final Chess position;
 private final boolean[] destinations=new boolean[64],danger=new boolean[64];
 private final int style;
 LessonBoard(Context context,ChessLessons.Lesson lesson,Bitmap[] images,int style){
  super(context);this.lesson=lesson;this.images=images;this.style=Math.max(0,Math.min(BoardView.COLORS.length-1,style));
  position=lesson.position();
  for(int sq:lesson.targets())destinations[sq]=true;
  for(int sq:lesson.danger)danger[sq]=true;
  setContentDescription(lesson.diagram);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
 }
 @Override protected void onMeasure(int w,int h){
  int limit=(int)(340*getResources().getDisplayMetrics().density);
  int width=MeasureSpec.getMode(w)==MeasureSpec.UNSPECIFIED?limit:MeasureSpec.getSize(w);
  int board=Math.min(width,limit);setMeasuredDimension(resolveSize(width,w),resolveSize(board,h));
 }
 private void fill(Canvas c,int color,float x,float y,float size){
  p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(x,y,x+size,y+size,p);
 }
 private void arrow(Canvas c,float x,float y,float xx,float yy,float cell){
  float len=(float)Math.hypot(xx-x,yy-y);if(len<1)return;
  float ux=(xx-x)/len,uy=(yy-y)/len;
  float startX=x+ux*cell*.28f,startY=y+uy*cell*.28f;
  float endX=xx-ux*cell*.20f,endY=yy-uy*cell*.20f;
  p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xff6a501f);p.setStrokeWidth(cell*.10f);c.drawLine(startX,startY,endX,endY,p);
  p.setColor(0xffffd873);p.setStrokeWidth(cell*.055f);c.drawLine(startX,startY,endX,endY,p);
  path.reset();path.moveTo(endX,endY);
  path.lineTo(endX-ux*cell*.25f+uy*cell*.12f,endY-uy*cell*.25f-ux*cell*.12f);
  path.lineTo(endX-ux*cell*.25f-uy*cell*.12f,endY-uy*cell*.25f+ux*cell*.12f);
  path.close();c.drawPath(path,p);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float size=Math.min(getWidth(),getHeight()),cell=size/8f,x0=(getWidth()-size)/2f,y0=(getHeight()-size)/2f;
  if(cell<=0)return;
  c.save();path.reset();rect.set(x0,y0,x0+size,y0+size);path.addRoundRect(rect,cell*.17f,cell*.17f,Path.Direction.CW);c.clipPath(path);
  for(int i=0;i<64;i++){
   float x=x0+i%8*cell,y=y0+i/8*cell;
   fill(c,BoardView.COLORS[style][(i/8+i%8)&1],x,y,cell);
   if(lesson.id.equals("opening")&&(i==Chess.index("d4")||i==Chess.index("e4")||i==Chess.index("d5")||i==Chess.index("e5")))fill(c,0x64e7c368,x,y,cell);
   if(danger[i])fill(c,0x98cb5146,x,y,cell);
   if(i==lesson.focus)fill(c,0x99f0cc60,x,y,cell);
  }
  if(lesson.focus>=0&&lesson.example>=0)
   arrow(c,x0+(lesson.focus%8+.5f)*cell,y0+(lesson.focus/8+.5f)*cell,x0+(lesson.example%8+.5f)*cell,y0+(lesson.example/8+.5f)*cell,cell);
  p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(cell*.15f);
  for(int i=0;i<64;i++){
   float x=x0+i%8*cell,y=y0+i/8*cell;
   if(position.b[i]!=0&&images[position.b[i]+6]!=null){
    p.setColor(Color.WHITE);rect.set(x+cell*.04f,y+cell*.04f,x+cell*.96f,y+cell*.96f);
    c.drawBitmap(images[position.b[i]+6],null,rect,p);
   }
   if(destinations[i]){
    if(position.b[i]==0){p.setColor(0xd8355845);c.drawCircle(x+cell*.5f,y+cell*.5f,cell*.10f,p);}
    else{p.setStyle(Paint.Style.STROKE);p.setColor(0xfff9d881);p.setStrokeWidth(cell*.052f);c.drawCircle(x+cell*.5f,y+cell*.5f,cell*.42f,p);p.setStyle(Paint.Style.FILL);}
   }
   if(i==lesson.example){
    p.setColor(0xffffd873);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(cell*.048f);
    c.drawRoundRect(x+cell*.05f,y+cell*.05f,x+cell*.95f,y+cell*.95f,cell*.10f,cell*.10f,p);p.setStyle(Paint.Style.FILL);
   }
   p.setColor(((i/8+i%8)&1)==0?0xff284337:0xfff3f5ec);
   p.setTextAlign(Paint.Align.LEFT);if(i%8==0)c.drawText(""+(8-i/8),x+cell*.05f,y+cell*.17f,p);
   p.setTextAlign(Paint.Align.RIGHT);if(i/8==7)c.drawText(""+(char)('a'+i%8),x+cell*.95f,y+cell*.93f,p);
  }
  c.restore();
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,cell*.025f));p.setColor(0xff789785);
  rect.set(x0+1,y0+1,x0+size-1,y0+size-1);c.drawRoundRect(rect,cell*.17f,cell*.17f,p);p.setStyle(Paint.Style.FILL);
 }
}
