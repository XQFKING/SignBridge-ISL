import com.signbridge.isl.SignEngine;
import java.util.*;
public final class SignEngineTest {
 static int pass;
 static void require(boolean c,String label){if(!c)throw new AssertionError(label);System.out.println("PASS "+(++pass)+" "+label);}
 static List<float[]> clip(int kind,float factor,float tx,float ty,boolean two,int n){
  List<float[]> out=new ArrayList<>();for(int t=0;t<n;t++){
   float[] f=SignEngine.emptyFrame();
   for(int side=0;side<(two?2:1);side++){int base=side*63;for(int k=0;k<21;k++){
    double theta=(k%5)*.47;float x=(float)((k%5)*.035+side*.35),y=(k/5)*.04f;
    if(kind==1){x=(float)(Math.cos(theta)*.14f+side*.35f);y=(float)(Math.sin(theta)*.10f+(k/5)*.08f);}
    if(kind==2){x+=t*.035f; y+=(float)(Math.sin(t/3.0)*.10);}
    if(kind==3){x-=t*.05f;y+=t*.04f;}
    if(k==9){x=side*.35f+.04f;y=.16f;}
    if(kind>=2){if(k==9){x+=kind==2?t*.035f:-t*.05f;y+=kind==2?(float)(Math.sin(t/3.0)*.10):t*.04f;}}
    f[base+k*3]=tx+factor*x;f[base+k*3+1]=ty+factor*y;f[base+k*3+2]=factor*(k%3)*.005f;
   }}out.add(f);}return out;
 }
 static float[][] seq(int k,float f,float x,float y,boolean two){return SignEngine.normalize(clip(k,f,x,y,two,24));}
 static List<SignEngine.Sample> examples(String label,float[][] seq,int n){ArrayList<SignEngine.Sample> r=new ArrayList<>();for(int i=0;i<n;i++)r.add(new SignEngine.Sample(label,seq));return r;}
 public static void main(String[] args){
  float[][] a=seq(0,1,.1f,.1f,false),scaled=seq(0,.7f,.4f,.3f,false),b=seq(1,1,.1f,.1f,false),c=seq(2,.5f,.2f,.2f,true),d=seq(3,.5f,.2f,.2f,true);
  require(SignEngine.validSequence(a),"valid one-hand representation");
  require(SignEngine.validSequence(c),"valid two-hand representation");
  require(SignEngine.distance(a,scaled)<.0001,"translation and scale invariance");
  require(SignEngine.distance(a,b)>0.05,"different finger shapes separate");
  require(SignEngine.distance(c,d)>.30,"opposite motions differ");
  require(SignEngine.distance(a,seq(0,1,.1f,.1f,true))>.4,"one vs two hands not conflated");
  require(SignEngine.normalize(clip(0,1,0,0,false,4))==null,"too-few frames rejected");
  List<float[]> missed=clip(0,1,0,0,false,24);for(int i=0;i<12;i++)missed.set(i,SignEngine.emptyFrame());require(SignEngine.normalize(missed)==null,"missing hand tracking rejected");
  require(!SignEngine.classify(a,examples("one",a,2)).accepted(),"minimum 3 enrolled templates enforced");
  require(SignEngine.classify(a,examples("one",a,3)).accepted(),"local learned template recognized");
  List<SignEngine.Sample> labels=examples("one",a,3);labels.addAll(examples("two",b,3));require("one".equals(SignEngine.classify(a,labels).label),"correct nearest distinct label");
  require(!SignEngine.classify(c,labels).accepted(),"unknown motion rejected");
  List<SignEngine.Sample> ambiguous=examples("one",a,3);ambiguous.addAll(examples("other",a,3));require(!SignEngine.classify(a,ambiguous).accepted(),"ambiguous labels rejected");
  require(!SignEngine.classify(null,labels).accepted(),"invalid input rejected");
  List<float[]> edges=clip(2,1,0,0,false,16);for(int i=0;i<4;i++){edges.add(0,SignEngine.emptyFrame());edges.add(SignEngine.emptyFrame());}
  require(SignEngine.validSequence(SignEngine.normalizeCapture(edges)),"brief capture edge gaps trimmed");
  List<float[]> middle=clip(2,1,0,0,false,24);for(int i=8;i<16;i++)middle.set(i,SignEngine.emptyFrame());
  require(SignEngine.normalizeCapture(middle)==null,"prolonged missing movement rejected");
  List<float[]> absent=clip(2,1,0,0,false,8);for(int i=0;i<12;i++)absent.add(SignEngine.emptyFrame());
  require(SignEngine.normalizeCapture(absent)==null,"mostly invisible capture rejected");
  System.out.println("All "+pass+" core tests passed; synthetic feature tests, not human sign-language accuracy.");
 }
}
