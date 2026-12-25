import com.signbridge.isl.*;import java.util.*;
public class GuardedRecognitionTest {
 static void req(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
 static float[][] sequence(float offset){float[][] x=new float[16][128];for(int t=0;t<16;t++){x[t][0]=1;for(int i=1;i<64;i++)x[t][i]=(i%7)*offset+(t*.005f);}return x;}
 static List<SignEngine.Sample> samples(String label,float[][] x){List<SignEngine.Sample> r=new ArrayList<>();for(int i=0;i<3;i++)r.add(new SignEngine.Sample(label,x,true));return r;}
 public static void main(String[] a){
  float[][] known=sequence(.1f),far=sequence(.6f);
  List<SignEngine.Sample> selected=samples("Hello",known),all=new ArrayList<>(selected);all.addAll(samples("Other sign",far));
  req(SignEngine.classifyGuarded(known,selected,all,Collections.emptyList()).accepted(),"known candidate separated from other labels");
  req(SignEngine.classify(known,selected).accepted(),"unrestricted candidate would be accepted");
  req(!SignEngine.classifyGuarded(known,selected,all,samples("__unknown__",known)).accepted(),"unknown lookalike rejected");
  List<SignEngine.Sample> outside=new ArrayList<>(selected);outside.addAll(samples("Other sign",known));
  req(!SignEngine.classifyGuarded(known,selected,outside,Collections.emptyList()).accepted(),"out-of-topic known lookalike rejected");
  req(!SignEngine.classifyGuarded(null,selected,all,Collections.emptyList()).accepted(),"invalid sequence rejected");
 }
}
