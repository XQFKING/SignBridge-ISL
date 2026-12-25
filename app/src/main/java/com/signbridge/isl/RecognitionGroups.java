package com.signbridge.isl;

import java.util.*;

/** Context selection narrows possible isolated signs; no sentence translation. */
public final class RecognitionGroups {
    public static final String ALL="All trained signs",ORIGINAL="Original 5 signs",PERSONAL="Personal signs";
    private static final Map<String,Set<String>> GROUPS=new LinkedHashMap<>();
    static {
        GROUPS.put(ORIGINAL,labels("Hello,Thank you,School,Hospital,Market"));
        GROUPS.put("Greetings",labels("Hello,Thank you,Good morning,Good afternoon,Please,Good"));
        GROUPS.put("Basic conversation",labels("Yes,Help,Please,Good,What"));
        GROUPS.put("Food and drink",labels("Food,Water,Tea,Lunch,Thirsty"));
        GROUPS.put("Family and friends",labels("Family,Friend,House"));
        GROUPS.put("Health and needs",labels("Hospital,Medicine,Pain,Bathroom,Doctor,Cold"));
        GROUPS.put("Places, time and questions",labels("School,Market,Go,Tomorrow,Today,What,Car,House"));
        GROUPS.put("School and work",labels("School,Book,Work"));
    }
    private RecognitionGroups(){}
    private static Set<String> labels(String s){Set<String> r=new HashSet<>();for(String l:s.split(","))r.add(l.toLowerCase(Locale.ROOT));return r;}
    public static List<String> groups(){List<String> r=new ArrayList<>();r.add(ALL);r.addAll(GROUPS.keySet());r.add(PERSONAL);return r;}
    public static List<SignEngine.Sample> select(List<SignEngine.Sample> samples,String group){
        List<SignEngine.Sample> r=new ArrayList<>();
        Set<String> labels=GROUPS.get(group);
        for(SignEngine.Sample s:samples)if(s!=null&&(ALL.equals(group)||PERSONAL.equals(group)&&!s.starter||labels!=null&&labels.contains(s.label.toLowerCase(Locale.ROOT))))r.add(s);
        return r;
    }
    public static String supported(List<SignEngine.Sample> samples,String group){
        Map<String,Integer> counts=new TreeMap<>();for(SignEngine.Sample s:select(samples,group))counts.put(s.label,counts.getOrDefault(s.label,0)+1);
        List<String> ready=new ArrayList<>();for(Map.Entry<String,Integer> e:counts.entrySet())if(e.getValue()>=SignEngine.MIN_EXAMPLES)ready.add(e.getKey());
        return String.join(" · ", ready);
    }
}
