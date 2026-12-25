import com.signbridge.isl.*;
import java.util.*;
public class AutoSignCaptureTest {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("PASS "+s);}
 static float[] hand(int index){float[] f=SignEngine.emptyFrame();for(int k=0;k<21;k++){f[k*3]=.2f+(k%5)*.015f+index*.002f;f[k*3+1]=.2f+(k/5)*.025f;f[k*3+2]=0;}return f;}
 public static void main(String[]args){
  AutoSignCapture c=new AutoSignCapture();long t=0;
  for(int i=0;i<12;i++)check(c.offer(SignEngine.emptyFrame(),t+=100)==null,"no hand waits "+i);
  AutoSignCapture.Segment s=null;
  for(int i=0;i<12;i++)s=c.offer(hand(i),t+=100);
  check(s==null,"no early sign event");
  for(int i=0;i<5;i++){var e=c.offer(SignEngine.emptyFrame(),t+=100);if(e!=null)s=e;}
  check(s!=null&&s.visible==12,"end gap emits one segment");
  check(SignEngine.validSequence(SignEngine.normalizeCapture(s.frames)),"auto segment normalizes");
  c.reset();for(int i=0;i<5;i++)c.offer(hand(i),t+=100);
  check(c.offer(SignEngine.emptyFrame(),t+=100)==null,"brief gap does not end sign");
  c.reset();int emitted=0;
  for(int i=0;i<60;i++)if(c.offer(hand(i),t+=100)!=null)emitted++;
  check(emitted==1,"long held hand produces one segment only");
  c.waitForClear();for(int i=0;i<8;i++)check(c.offer(hand(i),t+=100)==null,"review blocks held hand "+i);
  for(int i=0;i<6;i++)c.offer(SignEngine.emptyFrame(),t+=100);
  check(c.state().equals("Raise signing hand(s)"),"clear hands rearms capture");
  c.reset();for(int i=0;i<4;i++)c.offer(hand(i),t+=100);
  for(int i=0;i<5;i++){var e=c.offer(SignEngine.emptyFrame(),t+=100);if(e!=null)s=e;}
  check(SignEngine.normalizeCapture(s.frames)==null,"short capture rejected");
 }
}
