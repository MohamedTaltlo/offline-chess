package com.mt.chess;

import java.util.*;

public final class ChessLessonsTest {
 static void ok(boolean v,String why){if(!v)throw new AssertionError(why);}
 static ChessLessons.Lesson lesson(String id){for(ChessLessons.Lesson l:ChessLessons.ALL)if(l.id.equals(id))return l;throw new AssertionError(id);}
 static boolean target(ChessLessons.Lesson l,String square){for(int t:l.targets())if(t==Chess.index(square))return true;return false;}
 public static void main(String[] args){
  HashSet<String> ids=new HashSet<>();
  for(ChessLessons.Lesson l:ChessLessons.ALL){
   ok(ids.add(l.id),"unique lesson "+l.id);ok(l.correct>=0&&l.correct<l.options.length&&l.options.length>=2,"quiz "+l.id);
   String[] rows=l.fen.split("/");ok(rows.length==8,"8 ranks "+l.id);
   for(String row:rows){int size=0;for(char c:row.toCharArray()){size+=c>='1'&&c<='8'?c-'0':1;}ok(size==8,"8 files "+l.id);}
   Chess g=l.position();int wk=0,bk=0;for(int p:g.b){if(p==Chess.K)wk++;if(p==-Chess.K)bk++;}ok(wk==1&&bk==1,"two kings "+l.id);
   ok(!g.check(-g.turn),"side not moving cannot be in check "+l.id);
   if(l.focus>=0)ok(g.b[l.focus]*g.turn>0,"focused piece belongs to moving side "+l.id);
   if(l.example>=0){boolean found=false;for(int t:l.targets())if(t==l.example)found=true;ok(found,"illustrated move must be legal "+l.id);}
   for(int d:l.danger)ok(d>=0&&d<64,"danger square "+l.id);
   ok(Arrays.equals(l.position().b,g.b),"fresh isolated position "+l.id);
  }
  ChessLessons.Lesson pawn=lesson("pawn");ok(target(pawn,"e3")&&target(pawn,"e4")&&target(pawn,"d3")&&!target(pawn,"f3"),"pawn example");
  ChessLessons.Lesson rook=lesson("rook");ok(target(rook,"d5")&&!target(rook,"d6")&&!target(rook,"d7"),"rook cannot jump");
  ChessLessons.Lesson king=lesson("king");ok(!target(king,"e3")&&!target(king,"e4")&&!target(king,"e5"),"king cannot move into check");
  Chess castle=lesson("castle").position();ok(castle.playCode("e1g1")&&castle.b[Chess.index("f1")]==Chess.R,"castling example");
  Chess promo=lesson("promotion").position();ok(promo.playCode("e7e8q")&&promo.b[Chess.index("e8")]==Chess.Q,"promotion example");
  Chess ep=lesson("enpassant").position();ok(ep.playCode("e5d6")&&ep.b[Chess.index("d5")]==0,"en passant example");
  Chess check=lesson("check").position();ok(check.check(1)&&check.hasLegal(),"check but not mate");
  Chess mate=lesson("mate").position();ok(mate.result().equals("white")&&mate.check(-1),"checkmate example");
  Chess stale=lesson("stalemate").position();ok(stale.result().equals("stalemate")&&!stale.check(1)&&!stale.hasLegal(),"user screenshot stalemate example");
  Chess fork=lesson("fork").position();ok(fork.playCode("e5f7")&&fork.check(-1)&&fork.attacked(Chess.index("d8"),1),"fork example");
  long progress=0;for(int i=0;i<ChessLessons.ALL.length;i++){
   ok(ChessLessons.nextIncomplete(progress)==i,"resume lesson "+i);
   progress=ChessLessons.complete(progress,i);ok(ChessLessons.completed(progress,i),"mark lesson "+i);
   ok(ChessLessons.completedCount(progress)==i+1,"count "+i);
   ok(ChessLessons.complete(progress,i)==progress,"duplicate completion");
  }
  ok(ChessLessons.nextIncomplete(progress)==0,"review after completion");
  ok(ChessLessons.complete(progress,-1)==progress,"invalid lesson ignored");
  ok(ChessLessons.completedCount(-1L)==ChessLessons.ALL.length,"ignore unknown progress bits");
  System.out.println("All "+ids.size()+" illustrated chess lessons, legal examples, special rules, checkmate, stalemate, fork and progress tests passed.");
 }
}
