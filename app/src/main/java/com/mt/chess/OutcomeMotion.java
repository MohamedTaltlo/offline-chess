package com.mt.chess;

/** Pure timing and presentation rules for the native result scene. */
final class OutcomeMotion {
 static final long DURATION_MS=6500, DISMISS_MS=220;
 static final int VICTORY=1,DEFEAT=2,DRAW=3;
 static int kind(boolean local,int human,int winner){
  return winner==0?DRAW:!local&&winner!=human?DEFEAT:VICTORY;
 }
 static float centerY(boolean local,int winner){
  return !local||winner==0?.5f:winner==-1?.265f:.735f;
 }
 static float cardHalfHeight(boolean local,boolean draw,boolean showQuip){
  return local&&draw?1.22f:showQuip?1.51f:1.40f;
 }
 static float clamp(float v){return Math.max(0,Math.min(1,v));}
 static float smooth(float t){t=clamp(t);return t*t*(3-2*t);}
 static float opacity(float t){
  return smooth(Math.min(t/.055f,(1-t)/.085f));
 }
 static float scale(float t){return .88f+.12f*smooth(t/.085f);}
 static float remaining(float t){return clamp(1-t);}
 private static final String[] LOSS={
  "الملك طلب إجازة بعد هالمباراة!",
  "حتى البيدق اكتشف خطتك!",
  "كش مات… الخطة بدها صيانة!",
  "الوزير بريء… الخطة هي السبب!",
  "الملك عم يدور على فريق جديد!",
  "الرقعة اليوم ما كانت معك!"
 };
 private static final String[] RESIGN={
  "الملك قال: خلص بكفي!",
  "انسحاب تكتيكي… هيك منسميه!",
  "الراية البيضاء وصلت قبل الخطة!",
  "الملك قرّر يرتاح بكير!"
 };
 private static final String[] CPU_LOSS={
  "الكمبيوتر صار بحاجة تحديث!",
  "شكله الكمبيوتر بده إعادة تشغيل!",
  "الكمبيوتر بدّه درس منك!",
  "اليوم الكمبيوتر ما إله حظ!"
 };
 static String quip(boolean resigned,boolean computerLost,int choice){
  String[] phrases=computerLost?CPU_LOSS:resigned?RESIGN:LOSS;
  return phrases[(choice&Integer.MAX_VALUE)%phrases.length];
 }
 private OutcomeMotion(){}
}
