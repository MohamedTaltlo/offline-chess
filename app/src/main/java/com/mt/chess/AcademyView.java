package com.mt.chess;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;

/** Native offline learning section. Lessons never change or pause a saved match. */
final class AcademyView extends LinearLayout {
 private static final int GOLD=MainActivity.ACCENT,TEXT=MainActivity.TEXT,MUTED=MainActivity.MUTED;
 private static final int SUCCESS=0xffa5e4ca,ERROR=0xffffb8a9;
 private final MainActivity a;
 private final LinearLayout lessons;
 private final TextView progressLabel,continueButton,listButton;
 private final ProgressBar progress;
 private boolean expanded=false;
 private long mask;
 private Dialog active;
 AcademyView(MainActivity a){
  super(a);this.a=a;mask=a.prefs.getLong("academy_progress_v1",0)&ChessLessons.allMask();
  setOrientation(VERTICAL);setPadding(a.dp(12),a.dp(14),a.dp(12),a.dp(12));
  setBackground(a.surface(0xff214536,0xff102b22,18,0xff426653));
  LinearLayout header=a.row();header.setGravity(Gravity.CENTER_VERTICAL);
  ImageView illustration=new ImageView(a);illustration.setImageBitmap(a.board.images[Chess.Q+6]);
  illustration.setBackground(a.surface(0xff49694e,0xff19382b,15,0xffad925a));
  illustration.setPadding(a.dp(6),a.dp(6),a.dp(6),a.dp(6));
  header.addView(illustration,new LayoutParams(a.dp(54),a.dp(54)));
  LinearLayout copy=a.col();TextView title=rtl("تعلّم الشطرنج",19,TEXT,true);
  copy.addView(title);a.add(copy,rtl("دروس مصوّرة وتمارين للمبتدئين",13,MUTED,false),4);
  a.weighted(header,copy,12);addView(header);
  progressLabel=rtl("",13,GOLD,true);a.add(this,progressLabel,12);
  progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(ChessLessons.ALL.length);
  progress.setProgressTintList(ColorStateList.valueOf(GOLD));progress.setProgressBackgroundTintList(ColorStateList.valueOf(0xff395447));
  LayoutParams track=new LayoutParams(-1,a.dp(8));track.topMargin=a.dp(6);addView(progress,track);
  continueButton=a.button("",true,()->open(ChessLessons.nextIncomplete(mask)));continueButton.setTextSize(14);a.add(this,continueButton,12);
  lessons=a.col();lessons.setVisibility(GONE);
  listButton=a.button("عرض جميع الدروس",false,()->{
   expanded=!expanded;lessons.setVisibility(expanded?VISIBLE:GONE);
   refreshProgress();
  });listButton.setMinHeight(a.dp(44));a.add(this,listButton,6);
  a.add(this,lessons,3);refreshProgress();
 }
 private TextView rtl(String s,int sp,int color,boolean bold){
  TextView v=a.text(s,sp,color,bold);v.setTextDirection(View.TEXT_DIRECTION_RTL);v.setLineSpacing(a.dp(3),1f);return v;
 }
 private void refreshProgress(){
  int n=ChessLessons.completedCount(mask),total=ChessLessons.ALL.length;
  progressLabel.setText("أكملت "+n+" من "+total+" درساً");
  progress.setProgress(n);progress.setContentDescription(progressLabel.getText());
  continueButton.setText(n==total?"مراجعة الدروس":n==0?"ابدأ التعلّم":"تابع: "+ChessLessons.ALL[ChessLessons.nextIncomplete(mask)].title);
  listButton.setText(expanded?"إخفاء قائمة الدروس":"عرض جميع الدروس");
  if(expanded)renderList();
 }
 private void renderList(){
  lessons.removeAllViews();String topic="";
  for(int i=0;i<ChessLessons.ALL.length;i++){
   final int index=i;ChessLessons.Lesson lesson=ChessLessons.ALL[i];
   if(!lesson.topic.equals(topic)){topic=lesson.topic;a.add(lessons,rtl(topic,14,GOLD,true),13);}
   LinearLayout item=a.row();item.setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(8));item.setMinimumHeight(a.dp(47));
   item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3388bd9e),a.bg(0xff16382b,10,0xff365748),null));item.setFocusable(true);
   TextView mark=a.text(ChessLessons.completed(mask,i)?"✓":"‹",20,ChessLessons.completed(mask,i)?SUCCESS:GOLD,true);mark.setGravity(Gravity.CENTER);
   item.addView(mark,new LayoutParams(a.dp(27),-2));a.weighted(item,rtl(lesson.title,14,TEXT,true),5);
   item.setOnClickListener(v->open(index));item.setContentDescription(lesson.title+(ChessLessons.completed(mask,i)?"، مكتمل":"، افتح الدرس"));
   a.add(lessons,item,5);
  }
 }
 private void open(int index){
  if(a.isFinishing()||a.isDestroyed())return;
  if(active!=null)active.dismiss();
  ChessLessons.Lesson lesson=ChessLessons.ALL[index];
  Dialog dialog=new Dialog(a);active=dialog;dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout shell=a.col();shell.setPadding(a.dp(16),a.dp(12),a.dp(16),a.dp(10));
  shell.setBackground(a.surface(0xff1b3c2e,0xff0c251c,25,0xff52735e));
  LinearLayout nav=a.row();TextView close=a.button("إغلاق",false,dialog::dismiss);close.setMinHeight(a.dp(42));nav.addView(close,new LayoutParams(-2,-2));
  LinearLayout headings=a.col();headings.addView(rtl("الدرس "+(index+1)+" من "+ChessLessons.ALL.length,12,GOLD,true));a.add(headings,rtl(lesson.title,21,TEXT,true),3);a.weighted(nav,headings,10);shell.addView(nav);
  ScrollView scroll=new ScrollView(a);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(true);
  LinearLayout body=a.col();body.setPadding(a.dp(1),a.dp(7),a.dp(1),a.dp(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
  shell.addView(scroll,new LayoutParams(-1,0,1));
  TextView explanation=rtl(lesson.body,16,TEXT,false);a.add(body,explanation,7);
  LessonBoard diagram=new LessonBoard(a,lesson,a.board.images,a.style);a.add(body,diagram,14);
  TextView caption=rtl(lesson.diagram,13,MUTED,false);a.add(body,caption,8);
  LinearLayout quiz=a.col();quiz.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(12));quiz.setBackground(a.surface(0xff1f4434,0xff132f25,14,0xff496c56));a.add(body,quiz,16);
  a.add(quiz,rtl("جرّب فهمك",13,GOLD,true),0);
  a.add(quiz,rtl(lesson.question,17,TEXT,true),6);
  TextView feedback=rtl("",14,MUTED,false);feedback.setVisibility(GONE);
  LinearLayout answers=a.col();a.add(quiz,answers,7);a.add(quiz,feedback,8);
  LinearLayout footer=a.row();TextView next=a.button(index==ChessLessons.ALL.length-1?"إنهاء":"التالي",true,()->{
   if(index==ChessLessons.ALL.length-1)dialog.dismiss();else open(index+1);
  });TextView prev=a.button("السابق",false,()->open(index-1));prev.setEnabled(index>0);prev.setAlpha(index>0?1f:.38f);
  setNext(next,ChessLessons.completed(mask,index));a.weighted(footer,next,0);a.weighted(footer,prev,8);a.add(shell,footer,9);
  final TextView[] buttons=new TextView[lesson.options.length];final boolean[] solved={false};
  for(int i=0;i<buttons.length;i++){
   final int option=i;
   TextView v=a.button(lesson.options[i],false,()->{
    if(solved[0])return;
    boolean right=option==lesson.correct;feedback.setVisibility(VISIBLE);
    for(int j=0;j<buttons.length;j++){
     buttons[j].setTextColor(j==option?(right?SUCCESS:ERROR):TEXT);
     buttons[j].setBackground(new RippleDrawable(ColorStateList.valueOf(0x337d9983),a.bg(j==option?(right?0xff204f3b:0xff472d29):MainActivity.CARD,11,j==option?(right?0xff70bd95:0xffb87966):MainActivity.EDGE),null));
    }
    if(right){
     solved[0]=true;feedback.setText("أحسنت! "+lesson.explanation);feedback.setTextColor(SUCCESS);
     mask=ChessLessons.complete(mask,index);a.prefs.edit().putLong("academy_progress_v1",mask).apply();refreshProgress();
     setNext(next,true);
    }else{feedback.setText("مو مشكلة، جرّب مرة ثانية.");feedback.setTextColor(ERROR);}
    feedback.announceForAccessibility(feedback.getText());
   });
   v.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);v.setTextDirection(View.TEXT_DIRECTION_RTL);v.setTextSize(14);
   v.setMinHeight(a.dp(46));v.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));buttons[i]=v;a.add(answers,v,6);
  }
  dialog.setContentView(shell);dialog.setOnDismissListener(d->{if(active==dialog)active=null;});
  dialog.show();Window w=dialog.getWindow();
  if(w!=null){
   w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
   w.setDimAmount(.68f);w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
   Rect usable=new Rect();a.root.getWindowVisibleDisplayFrame(usable);
   int width=Math.min(a.dp(560),usable.width()>0?usable.width():a.getResources().getDisplayMetrics().widthPixels);
   int available=usable.height()>0?usable.height():a.getResources().getDisplayMetrics().heightPixels;
   int height=Math.min(a.dp(780),(int)(available*.94f));
   w.setLayout(width,Math.max(a.dp(250),height));
  }
 }
 private void setNext(TextView v,boolean enabled){v.setEnabled(enabled);v.setAlpha(enabled?1f:.45f);}
 void dismiss(){if(active!=null)active.dismiss();}
}
