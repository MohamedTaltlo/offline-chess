package com.mt.chess;
public class NativeChessTest {
 static void ok(boolean v){if(!v)throw new AssertionError();}
 static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 static void moves(Chess g,String... m){for(String s:m)if(!g.playCode(s))throw new AssertionError("illegal "+s);}
 static long perft(Chess g,int d){if(d==0)return 1;long n=0;for(Chess.Move m:g.legal()){Chess.State s=g.make(m);n+=perft(g,d-1);g.restore(s);}return n;}
 static Chess castlePosition(int side){Chess g=new Chess();java.util.Arrays.fill(g.b,0);g.b[60]=6;g.b[56]=4;g.b[63]=4;g.b[4]=-6;g.b[0]=-4;g.b[7]=-4;g.turn=side;g.keys.clear();g.keys.add(g.key());return g;}
 static void castleTests(){for(int side:new int[]{1,-1})for(boolean shortSide:new boolean[]{true,false}){Chess g=castlePosition(side);int f=side==1?60:4,rook=shortSide?f+3:f-4,t=shortSide?f+2:f-2,d=shortSide?f+1:f-1;String before=g.key();ok(g.castleTarget(f,rook)==t);ok(g.play(new Chess.Move(f,t)));ok(g.b[t]==side*6&&g.b[d]==side*4&&g.b[rook]==0&&g.b[f]==0);ok(g.notation.get(0).startsWith(shortSide?"O-O":"O-O-O"));ok(g.undo()&&g.key().equals(before));}
 Chess g=castlePosition(1);g.b[53]=1;g.b[61]=2;ok(!g.playCode("e1g1"));g=castlePosition(1);g.b[13]=-4;ok(!g.playCode("e1g1"));g=castlePosition(1);g.b[12]=-4;ok(!g.playCode("e1g1"));g=castlePosition(1);g.b[14]=-4;ok(!g.playCode("e1g1"));g=castlePosition(1);g.rights&=~1;ok(!g.playCode("e1g1"));ok(g.castleTarget(60,63)==63);g=castlePosition(1);moves(g,"h1h2","h8h7","h2h1","h7h8");ok(!g.playCode("e1g1"));}
 static Chess fen(String fen){
  String[] f=fen.split(" ");Chess g=new Chess();java.util.Arrays.fill(g.b,0);int i=0;
  for(char c:f[0].toCharArray()){
   if(c=='/')continue;
   if(Character.isDigit(c)){i+=c-'0';continue;}
   int k=" PNBRQK".indexOf(Character.toUpperCase(c));g.b[i++]=Character.isUpperCase(c)?k:-k;
  }
  ok(i==64);g.turn=f[1].equals("w")?1:-1;g.rights=0;
  for(char c:f[2].toCharArray()){int r="KQkq".indexOf(c);if(r>=0)g.rights|=1<<r;}
  g.ep=f[3].equals("-")?-1:Chess.index(f[3]);g.half=Integer.parseInt(f[4]);g.full=Integer.parseInt(f[5]);
  g.keys.clear();g.keys.add(g.key());return g;
 }
 static void verifyPerft(String name,String f,long... expected){
  Chess g=fen(f);String before=g.key();
  for(int d=1;d<=expected.length;d++){long actual=perft(g,d);ok(actual==expected[d-1],name+" depth "+d+": "+actual);ok(g.key().equals(before));}
  System.out.println("Perft "+name+" passed "+java.util.Arrays.toString(expected));
 }
 static void rulesTests(){
  verifyPerft("Kiwipete","r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",48,2039,97862);
  verifyPerft("endgame","8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",14,191,2812,43238);
  verifyPerft("promotions and checks","r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",6,264,9467);
  verifyPerft("promotion and castling","rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8",44,1486,62379);
  Chess photo=fen("r2qk1n1/2pp4/bpn1p1p1/p5P1/P2P1P2/4P3/1PPB4/RN1QKr2 w - - 0 1");
  ok(photo.attacked(Chess.index("f1"),-1),"bishop a6 protects f1");
  ok(photo.attacked(Chess.index("e2"),-1),"bishop a6 protects e2");
  ok(photo.check(1)&&photo.legal().isEmpty()&&photo.result().equals("black"),"screenshot checkmate");
  ok(!photo.playCode("e1f1")&&!photo.playCode("e1e2")&&!photo.playCode("e1f2"));
  // Remove the bishop: king capture must now be legal, so it is NOT mate.
  photo.b[Chess.index("a6")]=0;photo.keys.clear();photo.keys.add(photo.key());
  ok(photo.result().isEmpty()&&photo.playCode("e1f1"),"same position without bishop permits capture");
  Chess pin=fen("k3r3/8/8/8/8/8/4R3/4K3 w - - 0 1");ok(!pin.playCode("e2f2"));
  Chess ep=fen("k3r3/8/8/3pP3/8/8/8/4K3 w - d6 0 1");
  ok(!ep.playCode("e5d6"),"en passant exposes own king");
  Chess stalemate=fen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");ok(stalemate.result().equals("stalemate"));
  Chess draw=fen("7k/8/8/8/8/8/8/K7 w - - 0 1");ok(draw.result().equals("draw")&&draw.choose(3)==null);
  Chess fifty=fen("7k/8/8/8/8/8/8/KR6 w - - 99 50");ok(fifty.playCode("b1b2")&&fifty.result().equals("draw"));
  ok(fifty.undo()&&fifty.result().isEmpty());
  Chess repeat=new Chess();moves(repeat,"g1f3","g8f6","f3g1","f6g8","g1f3","g8f6","f3g1","f6g8");
  Chess snapshot=new Chess(repeat);ok(snapshot.repeated()&&snapshot.choose(2)==null);
  ok(repeat.undo()&&!repeat.repeated());ok(repeat.playCode("f6g8")&&repeat.repeated());
  System.out.println("Screenshot mate, legal escape counterexample, pins, en passant, stalemate, repetition, fifty-move and undo passed");
 }
 static void levelTests(){
  // Distinct completed depths in a quiet position with enough time.
  Chess quiet=fen("4k3/8/2p5/8/3P4/8/8/4K3 w - - 0 18");
  int previous=0;
  for(int level=0;level<4;level++){
   Chess ai=new Chess(quiet);String before=ai.key();Chess.Move move=ai.choose(level,new java.util.Random(31),12000);
   ok(move!=null&&ai.key().equals(before)&&ai.completedDepth==Chess.DEPTH[level],"requested depth "+level+": "+ai.completedDepth);
   ok(ai.visitedNodes>previous,"deeper level searched more nodes");previous=ai.visitedNodes;
   ok(ai.play(move),"legal AI move");
   System.out.println("Level "+level+": depth "+ai.completedDepth+", nodes "+ai.visitedNodes+", move "+move.code());
  }
  // Easy can miss the recapture, medium and above must see it.
  Chess trap=fen("3q2k1/p2r4/8/8/8/8/P7/3Q2K1 w - - 0 20");
  String bait="d1d7";
  Chess easy=new Chess(trap);Chess.Move simple=easy.choose(0,new java.util.Random(7),12000);
  ok(simple.code().equals(bait),"easy deliberately sees only one ply; got "+simple.code());
  for(int level=1;level<4;level++){
   Chess ai=new Chess(trap);Chess.Move m=ai.choose(level,new java.util.Random(7),12000);
   ok(!m.code().equals(bait),"level "+level+" must avoid the queen loss");ok(ai.play(m));
  }
  // All difficulty levels must take an immediate mate.
  Chess mate=new Chess();moves(mate,"f2f3","e7e5","g2g4");
  for(int level=0;level<4;level++){Chess ai=new Chess(mate);Chess.Move m=ai.choose(level,new java.util.Random(level),10000);ok(m!=null&&ai.play(m)&&ai.result().equals("black"));}
  for(int level=0;level<4;level++){
   java.util.Set<String> openings=new java.util.HashSet<>();
   // Real default time budgets (not untimed depth tests).
   for(int seed=0;seed<5;seed++){
    Chess ai=new Chess();String before=ai.key();Chess.Move m=ai.choose(level,new java.util.Random(127+seed*163));
    ok(m!=null&&ai.key().equals(before)&&ai.play(m));openings.add(m.code());
   }
   ok(openings.size()>=2,"opening diversity at level "+level+": "+openings);
   System.out.println("Opening variety level "+level+": "+openings);
   java.util.Set<String> replies=new java.util.HashSet<>();
   for(int seed=0;seed<5;seed++){
    Chess g=new Chess();moves(g,"e2e4");Chess ai=new Chess(g);Chess.Move m=ai.choose(level,new java.util.Random(811+seed*1943));
    ok(m!=null&&ai.play(m));replies.add(m.code());
   }
   ok(replies.size()>=2,"Black opening variety level "+level+": "+replies);
   System.out.println("Black replies level "+level+": "+replies);
  }
  Chess middle=new Chess();moves(middle,"e2e4","e7e5","g1f3","b8c6","f1c4","g8f6");
  for(int level=0;level<4;level++){
   Chess ai=new Chess(middle);Chess.Move m=ai.choose(level,new java.util.Random(1));
   ok(m!=null&&ai.play(m));
   ok(ai.completedDepth>=(level==3?3:Chess.DEPTH[level]),"real-time depth level "+level+": "+ai.completedDepth);
   System.out.println("Real-time midgame level "+level+": depth "+ai.completedDepth+", nodes "+ai.visitedNodes);
  }
  // Interrupted search must restore position and return a legal fallback.
  Chess ai=new Chess();moves(ai,"e2e4","e7e5");String before=ai.key();Thread.currentThread().interrupt();
  Chess.Move move=ai.choose(3,new java.util.Random(8));
  Thread.interrupted();ok(ai.key().equals(before)&&move!=null&&ai.play(move));
 }
 public static void main(String[] args){Chess g=new Chess();ok(perft(g,1)==20);ok(perft(g,2)==400);ok(perft(g,3)==8902);ok(perft(g,4)==197281);String k=g.key();moves(g,"e2e4","e7e5");ok(g.undo()&&g.undo()&&g.key().equals(k));moves(g,"f2f3","e7e5","g2g4","d8h4");ok(g.result().equals("black"));
 g=new Chess();moves(g,"e2e4","a7a6","e4e5","d7d5","e5d6");ok(g.b[Chess.index("d5")]==0);g.undo();ok(g.b[Chess.index("d5")]==-1);
 g=new Chess();moves(g,"e2e4","e7e5","g1f3","b8c6","f1c4","g8f6","e1g1");ok(g.b[61]==4&&g.b[62]==6);
 g=new Chess();java.util.Arrays.fill(g.b,0);g.b[60]=6;g.b[7]=-6;g.b[8]=1;g.rights=0;ok(g.playCode("a7a8n"));ok(g.b[0]==2);
 g=new Chess();moves(g,"g1f3","g8f6","f3g1","f6g8","g1f3","g8f6","f3g1","f6g8");ok(g.repeated());
 g=new Chess();for(int level=0;level<4;level++){Chess.Move m=new Chess(g).choose(level);ok(m!=null);ok(g.play(m));g.undo();}
 castleTests();rulesTests();levelTests();System.out.println("Native chess tests passed (including all four castling variants and restrictions)");}
}
