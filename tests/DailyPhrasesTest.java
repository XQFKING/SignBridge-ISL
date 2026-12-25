import com.signbridge.isl.*;
import java.util.*;
public class DailyPhrasesTest{
 static void require(boolean c,String message){if(!c)throw new AssertionError(message);System.out.println("PASS "+message);}
 public static void main(String[] args){
  require(DailyPhrases.find("All","").size()>=70,"70+ bilingual shortcuts");
  require(DailyPhrases.categories().size()>=9,"daily situation categories");
  require(DailyPhrases.find("Food and drink","water").size()==1,"category and English search");
  require(!DailyPhrases.find("All","पानी").isEmpty(),"Hindi search");
  require(DailyPhrases.find("Greetings","water").isEmpty(),"category filter excludes other topics");
  require(DailyPhrases.find("All","no-such-phrase-123").isEmpty(),"empty results handled");
  float[][] seq=new float[16][128];
  List<SignEngine.Sample> samples=Arrays.asList(new SignEngine.Sample("Hello",seq,true),new SignEngine.Sample("Water",seq,true),new SignEngine.Sample("Custom",seq));
  require(RecognitionGroups.select(samples,RecognitionGroups.ALL).size()==3,"all group includes personal plus built-in");
  require(RecognitionGroups.select(samples,RecognitionGroups.ORIGINAL).size()==1,"original group preserves original labels");
  require(RecognitionGroups.select(samples,"Food and drink").size()==1,"food group narrows vocabulary");
  require(RecognitionGroups.select(samples,RecognitionGroups.PERSONAL).size()==1,"personal group isolates user signs");
  System.out.println("Daily phrase count "+DailyPhrases.find("All","").size());
 }
}
