package com.signbridge.isl;

import java.util.*;

/** Text-to-speech communication shortcuts. These are NOT recognized ISL signs. */
public final class DailyPhrases {
    public static final class Phrase {
        public final String category,english,hindi;
        Phrase(String c,String e,String h){category=c;english=e;hindi=h;}
    }
    private static Phrase p(String c,String e,String h){return new Phrase(c,e,h);}
    private static final List<Phrase> ALL=Collections.unmodifiableList(Arrays.asList(
      p("Greetings","Hello","नमस्ते"),p("Greetings","Good morning","सुप्रभात"),p("Greetings","Good afternoon","शुभ दोपहर"),p("Greetings","Good evening","शुभ संध्या"),p("Greetings","Good night","शुभ रात्रि"),p("Greetings","How are you?","आप कैसे हैं?"),p("Greetings","I am fine","मैं ठीक हूँ"),p("Greetings","Nice to meet you","आपसे मिलकर अच्छा लगा"),p("Greetings","Thank you","धन्यवाद"),p("Greetings","Please","कृपया"),p("Greetings","Sorry","माफ़ कीजिए"),p("Greetings","Goodbye","अलविदा"),p("Greetings","See you later","फिर मिलेंगे"),
      p("Basic conversation","Yes","हाँ"),p("Basic conversation","No","नहीं"),p("Basic conversation","Maybe","शायद"),p("Basic conversation","I understand","मैं समझ गया हूँ"),p("Basic conversation","I don't understand","मुझे समझ नहीं आया"),p("Basic conversation","Please repeat","कृपया दोबारा कहें"),p("Basic conversation","Please write it down","कृपया लिखकर बताएं"),p("Basic conversation","Please speak slowly","कृपया धीरे बोलें"),p("Basic conversation","Please wait","कृपया इंतज़ार करें"),p("Basic conversation","I need help","मुझे मदद चाहिए"),p("Basic conversation","I use sign language","मैं सांकेतिक भाषा का उपयोग करता हूँ"),p("Basic conversation","What is your name?","आपका नाम क्या है?"),p("Basic conversation","I can read text","मैं लिखे हुए शब्द पढ़ सकता हूँ"),
      p("Food and drink","I need water","मुझे पानी चाहिए"),p("Food and drink","I am hungry","मुझे भूख लगी है"),p("Food and drink","I am thirsty","मुझे प्यास लगी है"),p("Food and drink","I want to eat","मुझे खाना खाना है"),p("Food and drink","Please give me food","कृपया मुझे खाना दें"),p("Food and drink","I want tea","मुझे चाय चाहिए"),p("Food and drink","I do not eat this","मैं यह नहीं खाता हूँ"),p("Food and drink","I am full","मेरा पेट भर गया है"),
      p("Family and home","Where is my family?","मेरा परिवार कहाँ है?"),p("Family and home","Please call my family","कृपया मेरे परिवार को फोन करें"),p("Family and home","I am going home","मैं घर जा रहा हूँ"),p("Family and home","Where is my phone?","मेरा फोन कहाँ है?"),p("Family and home","I need to rest","मुझे आराम करना है"),p("Family and home","Please open the door","कृपया दरवाज़ा खोलें"),p("Family and home","Please close the door","कृपया दरवाज़ा बंद करें"),
      p("Travel and directions","Where is the washroom?","शौचालय कहाँ है?"),p("Travel and directions","Where is the bus stop?","बस स्टॉप कहाँ है?"),p("Travel and directions","Where is the railway station?","रेलवे स्टेशन कहाँ है?"),p("Travel and directions","Which way should I go?","मुझे किस तरफ जाना चाहिए?"),p("Travel and directions","How far is it?","यह कितनी दूर है?"),p("Travel and directions","Please stop here","कृपया यहाँ रुकें"),p("Travel and directions","I am lost","मैं रास्ता भूल गया हूँ"),p("Travel and directions","Please show me the way","कृपया मुझे रास्ता दिखाएं"),p("Travel and directions","Take me to this address","मुझे इस पते पर ले चलें"),
      p("Health and safety","I am not feeling well","मेरी तबीयत ठीक नहीं है"),p("Health and safety","I am in pain","मुझे दर्द हो रहा है"),p("Health and safety","I need a doctor","मुझे डॉक्टर की ज़रूरत है"),p("Health and safety","Where is the hospital?","अस्पताल कहाँ है?"),p("Health and safety","Please call emergency services","कृपया आपातकालीन सेवा को फोन करें"),p("Health and safety","I need medicine","मुझे दवा चाहिए"),p("Health and safety","I have an allergy","मुझे एलर्जी है"),p("Health and safety","Please give me space","कृपया मुझे थोड़ी जगह दें"),
      p("School and work","I have a question","मेरा एक सवाल है"),p("School and work","Please explain again","कृपया फिर से समझाएं"),p("School and work","I have completed my work","मैंने अपना काम पूरा कर लिया है"),p("School and work","Where is the classroom?","कक्षा कहाँ है?"),p("School and work","I need a pen","मुझे पेन चाहिए"),p("School and work","Can you help me?","क्या आप मेरी मदद कर सकते हैं?"),p("School and work","Please send me the information","कृपया मुझे जानकारी भेजें"),
      p("Shopping","How much does it cost?","इसकी कीमत कितनी है?"),p("Shopping","I want this","मुझे यह चाहिए"),p("Shopping","That is too expensive","यह बहुत महँगा है"),p("Shopping","Can I pay by UPI?","क्या मैं यूपीआई से भुगतान कर सकता हूँ?"),p("Shopping","Please give me the bill","कृपया मुझे बिल दें"),p("Shopping","I am just looking","मैं सिर्फ़ देख रहा हूँ"),
      p("Time and questions","What time is it?","अभी कितने बजे हैं?"),p("Time and questions","Where are we going?","हम कहाँ जा रहे हैं?"),p("Time and questions","When will you come?","आप कब आएंगे?"),p("Time and questions","What happened?","क्या हुआ?"),p("Time and questions","I will come tomorrow","मैं कल आऊंगा"),p("Time and questions","I am ready","मैं तैयार हूँ"),p("Time and questions","I need more time","मुझे और समय चाहिए")
    ));
    private DailyPhrases(){}
    public static List<String> categories(){LinkedHashSet<String> result=new LinkedHashSet<>();result.add("All");for(Phrase p:ALL)result.add(p.category);return new ArrayList<>(result);}
    public static List<Phrase> find(String category,String search){
        String q=search==null?"":search.trim().toLowerCase(Locale.ROOT);
        List<Phrase> result=new ArrayList<>();
        for(Phrase p:ALL)if((category==null||category.equals("All")||p.category.equals(category))&&(q.isEmpty()||p.english.toLowerCase(Locale.ROOT).contains(q)||p.hindi.contains(q)))result.add(p);
        return result;
    }
}
