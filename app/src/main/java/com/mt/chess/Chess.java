package com.mt.chess;
import java.util.*;
final class Chess {
 static final int P=1,N=2,B=3,R=4,Q=5,K=6;
 static final int[] VAL={0,100,320,335,500,900,20000};
 static final int[][] KN={{1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1}};
 static final int[][] DIR={{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}};
 final int[] b=new int[64];
 int turn=1,rights=15,ep=-1,half=0,full=1;
 static final class Move {
  final int from,to,promo;
  Move(int f,int t,int p){from=f;to=t;promo=p;}
  Move(int f,int t){this(f,t,0);}
  String code(){return square(from)+square(to)+(promo==0?"":String.valueOf(" pnbrqk".charAt(promo)));}
 }
 static final class State {
  final int[] board; final int turn,rights,ep,half,full;
  State(Chess g){board=g.b.clone();turn=g.turn;rights=g.rights;ep=g.ep;half=g.half;full=g.full;}
 }
 final ArrayList<Move> history=new ArrayList<>();
 final ArrayList<State> previous=new ArrayList<>();
 final ArrayList<String> notation=new ArrayList<>();
 final ArrayList<Integer> captures=new ArrayList<>();
 final ArrayList<String> keys=new ArrayList<>();
 Chess(){int[] back={R,N,B,Q,K,B,N,R};for(int i=0;i<8;i++){b[i]=-back[i];b[8+i]=-P;b[48+i]=P;b[56+i]=back[i];}keys.add(key());}
 Chess(Chess other){restore(new State(other));keys.addAll(other.keys);}
 static boolean inside(int r,int c){return r>=0&&r<8&&c>=0&&c<8;}
 static String square(int i){return ""+(char)('a'+i%8)+(8-i/8);}
 static int index(String s){return (8-(s.charAt(1)-'0'))*8+s.charAt(0)-'a';}
 void restore(State s){System.arraycopy(s.board,0,b,0,64);turn=s.turn;rights=s.rights;ep=s.ep;half=s.half;full=s.full;}
 State make(Move m){State s=new State(this);int p=b[m.from],victim=b[m.to],kind=Math.abs(p),side=turn;
  if(kind==P&&m.to==ep&&victim==0&&m.from%8!=m.to%8){b[m.to+side*8]=0;victim=-side*P;}
  b[m.from]=0;b[m.to]=m.promo!=0?side*m.promo:p;
  if(kind==K&&Math.abs(m.to-m.from)==2){int rook=m.to>m.from?m.from+3:m.from-4, dest=m.to>m.from?m.from+1:m.from-1;b[dest]=b[rook];b[rook]=0;}
  if(kind==K)rights&=side==1?~3:~12;
  if(m.from==63||m.to==63)rights&=~1;if(m.from==56||m.to==56)rights&=~2;
  if(m.from==7||m.to==7)rights&=~4;if(m.from==0||m.to==0)rights&=~8;
  ep=kind==P&&Math.abs(m.to-m.from)==16?(m.to+m.from)/2:-1;
  half=kind==P||victim!=0?0:half+1;if(side==-1)full++;turn=-side;return s;
 }
 boolean attacked(int sq,int side){int r=sq/8,c=sq%8,pr=r+side;for(int dc:new int[]{-1,1})if(inside(pr,c+dc)&&b[pr*8+c+dc]==side*P)return true;
  for(int[] d:KN)if(inside(r+d[0],c+d[1])&&b[(r+d[0])*8+c+d[1]]==side*N)return true;
  for(int i=0;i<DIR.length;i++){int[] d=DIR[i];for(int n=1;n<8;n++){int rr=r+d[0]*n,cc=c+d[1]*n;if(!inside(rr,cc))break;int p=b[rr*8+cc];if(p==0)continue;if(p==side*Q||p==side*(i<4?R:B)||n==1&&p==side*K)return true;break;}}
  return false;
 }
 boolean check(int side){for(int i=0;i<64;i++)if(b[i]==side*K)return attacked(i,-side);return true;}
 void pawn(ArrayList<Move> a,int f,int t){if(t/8==0||t/8==7)for(int p:new int[]{Q,R,B,N})a.add(new Move(f,t,p));else a.add(new Move(f,t));}
 ArrayList<Move> pseudo(){ArrayList<Move>a=new ArrayList<>();for(int f=0;f<64;f++){int p=b[f];if(p*turn<=0)continue;int k=Math.abs(p),r=f/8,c=f%8;
  if(k==P){int rr=r-turn;if(inside(rr,c)){int t=rr*8+c;if(b[t]==0){pawn(a,f,t);if(r==(turn==1?6:1)&&b[t-turn*8]==0)a.add(new Move(f,t-turn*8));}
   for(int dc:new int[]{-1,1})if(inside(rr,c+dc)){t=rr*8+c+dc;if((b[t]*turn<0&&Math.abs(b[t])!=K)||(t==ep&&b[t]==0&&b[t+turn*8]==-turn*P))pawn(a,f,t);}}continue;}
  if(k==N){for(int[] d:KN){int rr=r+d[0],cc=c+d[1];if(inside(rr,cc)){int t=rr*8+cc;if(b[t]*turn<=0&&Math.abs(b[t])!=K)a.add(new Move(f,t));}}continue;}
  int start=k==B?4:0,end=k==R?4:8;
  for(int i=start;i<end;i++){int[]d=DIR[i];for(int n=1;n<=(k==K?1:7);n++){int rr=r+d[0]*n,cc=c+d[1]*n;if(!inside(rr,cc))break;int t=rr*8+cc;if(b[t]*turn>0)break;if(Math.abs(b[t])!=K)a.add(new Move(f,t));if(b[t]!=0)break;}}
  if(k==K&&f==(turn==1?60:4)&&!check(turn)){int mask=turn==1?1:4;
    if((rights&mask)!=0&&b[f+1]==0&&b[f+2]==0&&b[f+3]==turn*R&&!attacked(f+1,-turn)&&!attacked(f+2,-turn))a.add(new Move(f,f+2));
    if((rights&(mask*2))!=0&&b[f-1]==0&&b[f-2]==0&&b[f-3]==0&&b[f-4]==turn*R&&!attacked(f-1,-turn)&&!attacked(f-2,-turn))a.add(new Move(f,f-2));}
 }return a;}
 ArrayList<Move> legal(){ArrayList<Move>a=new ArrayList<>();int side=turn;for(Move m:pseudo()){State s=make(m);boolean ok=!check(side);restore(s);if(ok)a.add(m);}return a;}
 String key(){StringBuilder s=new StringBuilder();for(int p:b)s.append((char)(p+65));int legalEp=-1;if(ep>=0){for(Move m:pseudo())if(m.to==ep&&Math.abs(b[m.from])==P&&m.from%8!=m.to%8){int side=turn;State st=make(m);boolean ok=!check(side);restore(st);if(ok){legalEp=ep;break;}}}return s.append('/').append(turn).append('/').append(rights).append('/').append(legalEp).toString();}
 int castleTarget(int from,int tapped){if(from<0||from>=64||tapped<0||tapped>=64||b[from]!=turn*K||b[tapped]!=turn*R||from/8!=tapped/8)return tapped;for(Move m:legal())if(m.from==from&&Math.abs(m.to-from)==2&&tapped==(m.to>from?from+3:from-4))return m.to;return tapped;}
 boolean play(Move m){ArrayList<Move> legal=legal();Move chosen=null;for(Move x:legal)if(x.from==m.from&&x.to==m.to&&x.promo==m.promo){chosen=x;break;}if(chosen==null)return false;m=chosen;
  int kind=Math.abs(b[m.from]),capt=b[m.to];if(kind==P&&m.to==ep&&capt==0&&m.from%8!=m.to%8)capt=-turn*P;
  String san;if(kind==K&&Math.abs(m.to-m.from)==2)san=m.to>m.from?"O-O":"O-O-O";else{
   StringBuilder s=new StringBuilder();if(kind!=P){s.append(" PNBRQK".charAt(kind));boolean sameFile=false,sameRank=false,other=false;for(Move x:legal)if(x.from!=m.from&&x.to==m.to&&b[x.from]==b[m.from]){other=true;sameFile|=x.from%8==m.from%8;sameRank|=x.from/8==m.from/8;}if(other){if(!sameFile)s.append((char)('a'+m.from%8));else if(!sameRank)s.append(8-m.from/8);else s.append(square(m.from));}}
   else if(capt!=0)s.append((char)('a'+m.from%8));if(capt!=0)s.append('x');s.append(square(m.to));if(m.promo!=0)s.append('=').append(" PNBRQK".charAt(m.promo));san=s.toString();}
  previous.add(make(m));history.add(m);captures.add(capt);keys.add(key());if(check(turn))san+=legal().isEmpty()?"#":"+";notation.add(san);return true;
 }
 boolean playCode(String s){try{int p=s.length()==5?" pnbrqk".indexOf(s.charAt(4)):0;return play(new Move(index(s.substring(0,2)),index(s.substring(2,4)),p));}catch(Exception e){return false;}}
 boolean undo(){int n=history.size()-1;if(n<0)return false;restore(previous.remove(n));history.remove(n);notation.remove(n);captures.remove(n);keys.remove(n+1);return true;}
 boolean insufficient(){int minors=0,bishopColor=-1;boolean allB=true;for(int i=0;i<64;i++){int p=Math.abs(b[i]);if(p==0||p==K)continue;if(p!=B&&p!=N)return false;minors++;if(p==N)allB=false;else{int c=(i/8+i%8)&1;if(bishopColor<0)bishopColor=c;else if(bishopColor!=c)allB=false;}}return minors<=1||allB;}
 boolean repeated(){String k=keys.get(keys.size()-1);int n=0;for(String s:keys)if(s.equals(k)&&++n>=3)return true;return false;}
 String result(){if(legal().isEmpty())return check(turn)?(turn==1?"black":"white"):"stalemate";if(half>=100||insufficient()||repeated())return "draw";return "";}
 // Phase-aware evaluation in centipawns, from the side to move.
 int evaluate(){
  int score=0,phase=0,material=0;int[][] pawns=new int[2][8];int[] bishops=new int[2];
  for(int i=0;i<64;i++){int p=b[i],k=Math.abs(p);if(p==0)continue;int side=p>0?1:-1;
   if(k==P)pawns[side==1?0:1][i%8]++;
   if(k==B)bishops[side==1?0:1]++;
   phase+=k==Q?4:k==R?2:k==B||k==N?1:0;
   if(k!=K)material+=side*VAL[k];
  }
  phase=Math.min(24,phase);
  for(int i=0;i<64;i++){int p=b[i],k=Math.abs(p);if(p==0)continue;
   int side=p>0?1:-1,r=i/8,c=i%8,advance=side==1?6-r:r-1;
   int center=14-Math.abs(2*c-7)-Math.abs(2*r-7),v=VAL[k],idx=side==1?0:1;
   if(k==P){
    v+=advance*(8+(24-phase)/4)+center*2;
    if(pawns[idx][c]>1)v-=13;
    if((c==0||pawns[idx][c-1]==0)&&(c==7||pawns[idx][c+1]==0))v-=12;
    boolean passed=true;
    for(int rr=r-side;rr>=0&&rr<8&&passed;rr-=side)
     for(int cc=Math.max(0,c-1);cc<=Math.min(7,c+1);cc++)if(b[rr*8+cc]==-side*P){passed=false;break;}
    if(passed)v+=10+advance*advance*3;
    if(inside(r+side,c-1)&&b[(r+side)*8+c-1]==p||inside(r+side,c+1)&&b[(r+side)*8+c+1]==p)v+=9;
   }else if(k==N){v+=center*5+(r==(side==1?7:0)?-12:0);}
   else if(k==B){v+=center*3+(r==(side==1?7:0)?-10:0);}
   else if(k==R){v+=center+(pawns[idx][c]==0?(pawns[1-idx][c]==0?24:13):0)+(advance==5?18:0);}
   else if(k==Q){v+=center;if(phase>=20&&advance>=1)v-=12;}
   else if(k==K){
    int shelter=0;
    for(int cc=Math.max(0,c-1);cc<=Math.min(7,c+1);cc++)
     if(inside(r-side,cc)&&b[(r-side)*8+cc]==side*P)shelter+=12;
    int middle=-center*4+shelter+(r==(side==1?7:0)&&(c<=2||c>=6)?24:0);
    int end=center*5;
    if(material*side < -400)end-=center*7;
    v+=(middle*phase+end*(24-phase))/24;
   }
   // Activity for sliding pieces and knights, independent of whose turn it is.
   if(k==N){for(int[] d:KN){int rr=r+d[0],cc=c+d[1];if(inside(rr,cc)&&b[rr*8+cc]*side<=0)v+=3;}}
   else if(k==B||k==R||k==Q){int first=k==B?4:0,last=k==R?4:8;
    for(int j=first;j<last;j++)for(int n=1;n<8;n++){int rr=r+DIR[j][0]*n,cc=c+DIR[j][1]*n;if(!inside(rr,cc)||b[rr*8+cc]*side>0)break;v+=k==B?3:k==R?2:1;if(b[rr*8+cc]!=0)break;}
   }
   score+=side*v;
  }
  if(bishops[0]>=2)score+=28;if(bishops[1]>=2)score-=28;
  return score*turn;
 }
 boolean tactical(Move m){return b[m.to]!=0||m.promo!=0||Math.abs(b[m.from])==P&&m.to==ep&&m.from%8!=m.to%8;}
 int priority(Move m){int victim=Math.abs(b[m.to]),piece=Math.abs(b[m.from]);if(victim==0&&piece==P&&m.to==ep&&m.from%8!=m.to%8)victim=P;
  return (victim==0?0:10000+10*VAL[victim]-VAL[piece])+(m.promo==0?0:10000+VAL[m.promo]);}
 static final int MATE=100000,INF=1000000;
 static final class TimeUp extends RuntimeException {}
 long deadline;
 final int[][] quietHistory=new int[2][4096];
 final ArrayList<String> searchKeys=new ArrayList<>();
 boolean aborted(){return Thread.currentThread().isInterrupted()||System.nanoTime()>deadline;}
 int orderScore(Move m){return priority(m)+quietHistory[turn==1?0:1][m.from*64+m.to];}
 void order(ArrayList<Move> moves){Collections.sort(moves,(x,y)->Integer.compare(orderScore(y),orderScore(x)));}
 boolean searchDraw(){
  if(half>=100||insufficient())return true;
  if(half<4)return false;
  String current=searchKeys.get(searchKeys.size()-1);int count=0;
  // Previous positions since the last irreversible pawn move or capture.
  for(int i=searchKeys.size()-1;i>=0&&i>=searchKeys.size()-1-half;i-=2)
   if(current.equals(searchKeys.get(i))&&++count>=3)return true;
  return false;
 }
 int child(Move m,int d,int a,int z,int ply,int q){
  State st=make(m);searchKeys.add(key());
  try{return -search(d,-z,-a,ply,q);}finally{searchKeys.remove(searchKeys.size()-1);restore(st);}
 }
 int search(int d,int a,int z,int ply,int q){
  if(aborted())throw new TimeUp();
  ArrayList<Move> moves=legal();boolean checked=check(turn);
  if(moves.isEmpty())return checked?-MATE+ply:0;
  if(searchDraw())return 0;
  if(d<=0){
   // Continue tactical exchanges (and all forced check evasions) so a
   // capture is not judged before the opponent can recapture.
   int stand=evaluate();
   if(q<=0)return stand;
   if(!checked){if(stand>=z)return stand;if(stand>a)a=stand;for(Iterator<Move> it=moves.iterator();it.hasNext();)if(!tactical(it.next()))it.remove();}
   order(moves);
   for(Move m:moves){int v=child(m,0,a,z,ply+1,q-1);if(v>=z)return v;if(v>a)a=v;}
   return a;
  }
  order(moves);
  for(Move m:moves){boolean quiet=!tactical(m);int v=child(m,d-1,a,z,ply+1,q);
   if(v>=z){if(quiet){int idx=m.from*64+m.to,side=turn==1?0:1;quietHistory[side][idx]=Math.min(8000,quietHistory[side][idx]+d*d*12);}return v;}
   if(v>a)a=v;
  }
  return a;
 }
 static final class Scored {final Move move;final int score;Scored(Move m,int s){move=m;score=s;}}
 Move choose(int level){return choose(level,new Random());}
 Move choose(int level,Random rng){
  level=Math.max(0,Math.min(3,level));
  ArrayList<Move> moves=legal();if(moves.isEmpty())return null;if(moves.size()==1)return moves.get(0);
  Collections.shuffle(moves,rng);order(moves);
  int[] depths={2,3,5,7},tolerance={90,42,16,7},qDepth={2,4,5,6};
  long[] ms={230,700,1700,3500};
  int margin=tolerance[level];if(full<=5)margin+=level==3?5:10;
  deadline=System.nanoTime()+ms[level]*1000000L;
  Arrays.fill(quietHistory[0],0);Arrays.fill(quietHistory[1],0);
  searchKeys.clear();searchKeys.addAll(keys);
  if(searchKeys.isEmpty()||!searchKeys.get(searchKeys.size()-1).equals(key()))searchKeys.add(key());
  Move best=moves.get(0);ArrayList<Scored> completed=new ArrayList<>();
  for(int d=1;d<=depths[level];d++){
   ArrayList<Scored> scored=new ArrayList<>();int bestScore=-INF;
   try{
    for(Move m:moves){
     int lower=bestScore==-INF?-INF:bestScore-margin-1;
     int v=child(m,d-1,lower,INF,1,qDepth[level]);
     if(v>lower){scored.add(new Scored(m,v));bestScore=Math.max(bestScore,v);}
    }
    Collections.sort(scored,(x,y)->Integer.compare(y.score,x.score));
    if(scored.isEmpty())break;
    best=scored.get(0).move;completed=scored;
    // Principal variation and promising alternatives first next iteration.
    ArrayList<Move> reordered=new ArrayList<>();for(Scored x:scored)reordered.add(x.move);
    for(Move m:moves)if(!reordered.contains(m))reordered.add(m);moves=reordered;
    if(Math.abs(bestScore)>MATE-100)break;
   }catch(TimeUp ex){break;}
  }
  if(completed.isEmpty())return best;
  int high=completed.get(0).score;
  // Never trade a forced win for a merely good position, or introduce a
  // forced loss for variety. Otherwise sample only genuinely close choices.
  if(Math.abs(high)>MATE-100)return best;
  ArrayList<Scored> near=new ArrayList<>();int total=0;
  for(Scored x:completed)if(x.score>=high-margin&&x.score>-MATE+100){near.add(x);total+=margin+1-(high-x.score);}
  if(total==0)return best;int pick=rng.nextInt(total);
  for(Scored x:near){pick-=margin+1-(high-x.score);if(pick<0)return x.move;}
  return best;
 }
}
