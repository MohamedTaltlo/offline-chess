package com.mt.chess;

public final class OutcomeMotionTest {
 static void ok(boolean value,String description){
  if(!value)throw new AssertionError(description);
 }
 public static void main(String[] args){
  ok(OutcomeMotion.DURATION_MS==6500,"result should last 6.5 seconds");
  ok(OutcomeMotion.DISMISS_MS<300,"tap should dismiss promptly");
  ok(OutcomeMotion.opacity(0)==0&&OutcomeMotion.opacity(1)==0,"fade endpoints");
  ok(OutcomeMotion.opacity(.06f)==1&&OutcomeMotion.opacity(.90f)==1,"full visible hold");
  ok(OutcomeMotion.opacity(.025f)>0&&OutcomeMotion.opacity(.025f)<1,"fade in");
  ok(OutcomeMotion.opacity(.96f)>0&&OutcomeMotion.opacity(.96f)<1,"fade out");
  float fullVisible=0;
  for(int i=0;i<=1000;i++){
   float t=i/1000f,o=OutcomeMotion.opacity(t),scale=OutcomeMotion.scale(t);
   ok(o>=0&&o<=1&&scale>=.88f&&scale<=1,"bounded animation");
   if(o==1)fullVisible+=OutcomeMotion.DURATION_MS/1000f;
  }
  ok(fullVisible>5500,"result should remain fully visible for more than 5.5 seconds");
  ok(OutcomeMotion.remaining(0)==1&&OutcomeMotion.remaining(1)==0,"progress line ends");
  for(int human:new int[]{-1,1})for(int winner:new int[]{-1,0,1}){
   int computer=winner==0?OutcomeMotion.DRAW:winner==human?OutcomeMotion.VICTORY:OutcomeMotion.DEFEAT;
   int local=winner==0?OutcomeMotion.DRAW:OutcomeMotion.VICTORY;
   ok(OutcomeMotion.kind(false,human,winner)==computer,"computer outcome mapping");
   ok(OutcomeMotion.kind(true,human,winner)==local,"local outcome mapping");
   ok(OutcomeMotion.centerY(false,winner)==.5f,"computer scene centered");
   float y=OutcomeMotion.centerY(true,winner);
   float halfHeight=OutcomeMotion.cardHalfHeight(true,winner==0,false)/8;
   ok(y-halfHeight>0&&y+halfHeight<1,"local card stays inside board");
   ok(winner==0?y==.5f:winner==-1?y<.5f:y>.5f,"local scene respects winner side");
  }
  ok(OutcomeMotion.cardHalfHeight(false,false,true)>OutcomeMotion.cardHalfHeight(false,false,false),"space reserved for quip only when shown");
  ok(OutcomeMotion.cardHalfHeight(true,true,false)<OutcomeMotion.cardHalfHeight(false,false,false),"compact mirrored draw scene");
  for(boolean resigned:new boolean[]{false,true})for(boolean cpuLost:new boolean[]{false,true}){
   java.util.Set<String> quips=new java.util.HashSet<>();
   for(int i=-100;i<=100;i++)quips.add(OutcomeMotion.quip(resigned,cpuLost,i));
   ok(quips.size()>=4,"varied result commentary");
  }
  System.out.println("Outcome timing, fade, duration, placement and mode tests passed.");
 }
}
