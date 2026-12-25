import com.signbridge.isl.VideoTestPlan;
public final class VideoTestPlanTest {
 static void require(boolean v,String msg){if(!v)throw new AssertionError(msg);System.out.println("PASS "+msg);}
 static boolean rejects(long n){try{VideoTestPlan.timestampsUs(n);return false;}catch(IllegalArgumentException e){return true;}}
 public static void main(String[] args){
  long[] t=VideoTestPlan.timestampsUs(2533);require(t.length==26,"Hello clip samples 26 timestamps");
  require(t[0]==0&&t[25]==2500000,"10-Hz timestamps within clip");
  require(VideoTestPlan.timestampsUs(1000).length==10,"minimum clip samples");
  require(VideoTestPlan.timestampsUs(10000).length==100,"maximum bounded sample count");
  require(rejects(0)&&rejects(999)&&rejects(10001),"invalid and overlong videos rejected");
 }
}
