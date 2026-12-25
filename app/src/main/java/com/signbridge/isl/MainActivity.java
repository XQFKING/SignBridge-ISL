package com.signbridge.isl;

import android.Manifest;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.net.Uri;
import android.speech.tts.*;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import org.json.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends ComponentActivity {
    private static final int BG=0xff0b1323, CARD=0xff17263b, BORDER=0xff294159, MINT=0xff69e5c1, TEXT=0xfff1f5fc, MUTED=0xffadbed5, LAVENDER=0xffaebbff, ALERT=0xffffcd90;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService cameraThread=Executors.newSingleThreadExecutor();
    private final ExecutorService recognitionThread=Executors.newSingleThreadExecutor();
    private final AutoSignCapture autoCapture=new AutoSignCapture();
    private Button autoButton;
    private boolean autoEnabled=false,autoProcessing=false,autoReview=false,manualProcessing=false;
    private int recognitionJob=0;
    private boolean strictMode=true;
    private String practiceTarget=null;
    private TextView practiceStatus,listenStatus;
    private EditText heardText;
    private String heardDraft="";
    private SpeechRecognizer inputSpeech;
    private Button listenStart,listenStop;
    private boolean listening=false;
    private String listenLang="en-IN";
    private VideoView lessonVideo;
    private final ArrayList<float[]> recording=new ArrayList<>();
    private ProcessCameraProvider provider;
    private HandLandmarker landmarker;
    private PreviewView preview;
    private TextView status, captureStatus, candidate, trainedCount, privacy, videoStatus;
    private Button sampleVideoButton, thanksVideoButton, chooseVideoButton, speakVideoButton;
    private String videoSuggestion=null;
    private boolean videoBusy=false;
    private volatile int videoGeneration=0;
    private static final int PICK_VIDEO=42;
    private Button recordButton, learnButton, acceptButton;
    private EditText transcript, label;
    private LinearLayout root, body, nav;
    private String page="Translate", text="", suggestion=null;
    private SignStore store;
    private TextToSpeech tts;
    private boolean ttsReady=false, front=true, isRecording=false, learning=false, recordingPending=false, cameraReady=false, cameraStarted=false;
    private volatile boolean cameraActive=false, destroyed=false;
    private volatile long lastAnalyzed=0;
    private int captureGeneration=0;
    private volatile int cameraGeneration=0;
    private int modelGeneration=-1;
    private long lastVideoTimestamp=-1;
    private int trackedCaptureFrames=0;
    private String selectedLabel="";
    private String recognitionGroup=RecognitionGroups.ORIGINAL;
    private String captureGroup=RecognitionGroups.ORIGINAL;
    private Locale speechLocale=Locale.forLanguageTag("en-IN");
    private float voiceSpeed=0.95f;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("signbridge",MODE_PRIVATE);
        speechLocale=prefs.getBoolean("hindi",false)?Locale.forLanguageTag("hi-IN"):Locale.forLanguageTag("en-IN");
        voiceSpeed=prefs.getFloat("voice_speed",.95f);store=new SignStore(this,"ISL");
        strictMode=prefs.getBoolean("strict_recognition",true);recognitionGroup=prefs.getString("recognition_group",RecognitionGroups.ORIGINAL);if(!RecognitionGroups.groups().contains(recognitionGroup))recognitionGroup=RecognitionGroups.ORIGINAL;
        if(state!=null)text=state.getString("transcript","");
        tts=new TextToSpeech(this,code->{ttsReady=code==TextToSpeech.SUCCESS;if(!ttsReady)showToast("Speech engine unavailable. Text still works.");});
        showPage("Translate");
    }
    @Override protected void onSaveInstanceState(Bundle out){rememberTranscript();out.putString("transcript",text);super.onSaveInstanceState(out);}
    @Override protected void onStop(){cancelRecording();stopAuto();cancelSpeech();if(lessonVideo!=null)lessonVideo.stopPlayback();if(tts!=null)tts.stop();super.onStop();}
    @Override protected void onDestroy(){destroyed=true;stopCamera();cameraThread.execute(()->{if(landmarker!=null){landmarker.close();landmarker=null;}});cameraThread.shutdown();recognitionThread.shutdownNow();cancelSpeech();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}

    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private GradientDrawable bg(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private TextView txt(String value,float sp,int color,boolean bold){TextView v=new TextView(this);v.setText(value);v.setTextSize(sp);v.setTextColor(color);if(bold)v.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);return v;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout parent,int space){View view=new View(this);parent.addView(view,new LinearLayout.LayoutParams(1,dp(space)));}
    private void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
    private LinearLayout card(){LinearLayout c=col();c.setBackground(bg(CARD,BORDER,20));pad(c,16);body.addView(c,new LinearLayout.LayoutParams(-1,-2));gap(body,12);return c;}
    private Button button(String name,boolean primary,Runnable action){Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextSize(15);b.setMinHeight(dp(49));b.setPadding(dp(10),dp(8),dp(10),dp(8));b.setTextColor(primary?BG:TEXT);b.setBackground(bg(primary?MINT:CARD,primary?0:BORDER,13));b.setOnClickListener(v->action.run());return b;}
    private void full(LinearLayout c,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);c.addView(b,p);}
    private void pair(LinearLayout c,Button left,Button right){LinearLayout l=row();LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1);a.setMargins(0,dp(6),dp(5),0);l.addView(left,a);LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,-2,1);b.setMargins(dp(5),dp(6),0,0);l.addView(right,b);c.addView(l);}
    private void note(LinearLayout c,String s){TextView t=txt(s,14,MUTED,false);t.setLineSpacing(dp(3),1);c.addView(t);}
    private void headline(LinearLayout c,String s){c.addView(txt(s,20,TEXT,true));gap(c,7);}
    private void showToast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void rememberTranscript(){if(transcript!=null)text=transcript.getText().toString();}
    private void showPage(String next){
        rememberTranscript();if(!next.equals("Translate")&&!next.equals("Learn"))practiceTarget=null;if(heardText!=null)heardDraft=heardText.getText().toString();cancelSpeech();heardText=null;listenStatus=null;if(lessonVideo!=null){lessonVideo.stopPlayback();lessonVideo=null;}practiceStatus=null;autoButton=null;cancelRecording();stopCamera();++videoGeneration;videoBusy=false;videoStatus=null;sampleVideoButton=null;thanksVideoButton=null;chooseVideoButton=null;speakVideoButton=null;videoSuggestion=null;page=next;preview=null;status=null;captureStatus=null;recordButton=null;learnButton=null;candidate=null;acceptButton=null;transcript=null;label=null;trainedCount=null;
        root=col();root.setBackgroundColor(BG);root.setFitsSystemWindows(true);setContentView(root);
        LinearLayout header=row();pad(header,16);
        TextView brand=txt("SignBridge",25,TEXT,true);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView chip=txt("● ISL  ·  OFFLINE",12,MINT,true);header.addView(chip);root.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=col();body.setPadding(dp(16),dp(3),dp(16),dp(20));scroll.addView(body,new ViewGroup.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(next.equals("Translate"))translatePage();else if(next.equals("Teach"))teachPage();else if(next.equals("Phrases"))phrasePage();else if(next.equals("Learn"))learnPage();else if(next.equals("Listen"))listenPage();else historyPage();
        nav=row();nav.setBackgroundColor(CARD);nav.setPadding(dp(6),dp(9),dp(6),dp(9));
        for(String name:new String[]{"Translate","Listen","Learn","Phrases","Teach","History"}){Button b=button(name,name.equals(page),()->showPage(name));b.setTextSize(13);b.setMinWidth(dp(85));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(3),0,dp(3),0);nav.addView(b,p);}
        HorizontalScrollView nx=new HorizontalScrollView(this);nx.setHorizontalScrollBarEnabled(false);nx.addView(nav);root.addView(nx);
    }
    private void intro(String small,String title,String sub){body.addView(txt(small,12,MINT,true));gap(body,5);body.addView(txt(title,28,TEXT,true));gap(body,5);note(body,sub);gap(body,16);}
    private void cameraCard(boolean teacher){
        LinearLayout c=card();headline(c,teacher?"Capture a training example":"Camera workspace");
        status=txt("Camera is off",14,MUTED,true);c.addView(status);gap(c,7);
        FrameLayout f=new FrameLayout(this);f.setBackground(bg(BG,BORDER,14));
        preview=new PreviewView(this);preview.setScaleType(PreviewView.ScaleType.FIT_CENTER);preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);f.addView(preview,new FrameLayout.LayoutParams(-1,-1));c.addView(f,new LinearLayout.LayoutParams(-1,dp(285)));
        captureStatus=txt("Keep your signing hand(s) in view, with good lighting.",15,ALERT,true);gap(c,8);c.addView(captureStatus);
        pair(c,button("Start camera",true,()->requestCamera()),button("Flip camera",false,()->{if(recordingPending||isRecording){showToast("Finish the capture first.");return;}front=!front;if(cameraStarted)requestCamera();else showToast(front?"Front camera selected":"Back camera selected");}));
        if(teacher){learnButton=button("Record training example",true,()->startCapture(true));full(c,learnButton);}
        else {recordButton=button("Recognize a sign",true,()->startCapture(false));full(c,recordButton);
            autoButton=button("Start automatic capture",false,()->toggleAuto());full(c,autoButton);
            note(c,"Automatic mode: start camera once, raise your hands to sign, then lower them out of the frame. Review each suggestion before the next sign.");}
        full(c,button("Stop camera",false,()->{cancelRecording();stopCamera();if(status!=null)status.setText("Camera is off");if(captureStatus!=null)captureStatus.setText("Camera stopped.");}));
        note(c,"The camera needs your permission. Frames are processed in memory; no video, image or audio recordings are uploaded or saved.");
    }
    private void translatePage(){
        intro("ISOLATED ISL SIGN RECOGNITION","Make your signs heard","Capture a starter or personally taught sign, review its suggested label, and add it to an editable message.");
        LinearLayout overview=card();headline(overview,"Two-way conversation");
        pair(overview,button("Listen to speech",true,()->showPage("Listen")),button("Learn ISL",false,()->showPage("Learn")));
        if(practiceTarget!=null){practiceStatus=txt("Practice target: "+practiceTarget,16,MINT,true);overview.addView(practiceStatus);full(overview,button("Exit practice",false,()->{practiceTarget=null;showPage("Translate");}));}
        LinearLayout vocabulary=card();headline(vocabulary,"Choose recognition vocabulary");
        note(vocabulary,"Select a daily topic to narrow the words the experimental recognizer compares. Original 5 signs preserves the earlier tests.");
        Spinner group=new Spinner(this);ArrayAdapter<String> groups=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,RecognitionGroups.groups());group.setAdapter(groups);group.setSelection(RecognitionGroups.groups().indexOf(recognitionGroup));vocabulary.addView(group);
        TextView available=txt(RecognitionGroups.supported(store.read(),recognitionGroup),13,MINT,false);vocabulary.addView(available);
        CheckBox strict=new CheckBox(this);strict.setText("Conservative recognition (recommended)");strict.setTextColor(TEXT);strict.setChecked(strictMode);strict.setOnCheckedChangeListener((b,checked)->{strictMode=checked;prefs.edit().putBoolean("strict_recognition",checked).apply();});vocabulary.addView(strict);
        group.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int pos,long id){recognitionGroup=RecognitionGroups.groups().get(pos);prefs.edit().putString("recognition_group",recognitionGroup).apply();available.setText(RecognitionGroups.supported(store.read(),recognitionGroup));}public void onNothingSelected(AdapterView<?> a){}});
        LinearLayout test=card();headline(test,"Test from Video");
        note(test,"No hand gesture needed. Analyze a licensed Hello example or a short video showing one ISL sign. Processing stays on this phone.");
        videoStatus=txt("Ready to test · examples: Hello and Thank you",15,MINT,true);test.addView(videoStatus);
        sampleVideoButton=button("Test built-in Hello video",true,()->runVideoTest(null,VideoTest.SAMPLE));full(test,sampleVideoButton);
        thanksVideoButton=button("Test built-in Thank you video",true,()->runVideoTest(null,VideoTest.THANKS_SAMPLE));full(test,thanksVideoButton);
        chooseVideoButton=button("Choose your own video",false,()->pickVideo());full(test,chooseVideoButton);
        speakVideoButton=button("Speak video result",false,()->{if(videoSuggestion!=null)speak(videoSuggestion);});speakVideoButton.setEnabled(false);full(test,speakVideoButton);
        note(test,"The built-in clips use the original five-sign vocabulary (AI4Bharat INCLUDE, CC BY 4.0). Selected videos use your chosen vocabulary. Results are calculated, not preset.");
        cameraCard(false);
        LinearLayout rec=card();headline(rec,"Recognition result");candidate=txt("No sign captured yet",22,LAVENDER,true);rec.addView(candidate);gap(rec,8);note(rec,"Confirm every suggestion. An unknown sign may be mistaken for a starter word. A match score is not a verified translation probability.");
        acceptButton=button("Add to message",true,()->addSuggestion());acceptButton.setEnabled(false);full(rec,acceptButton);
        full(rec,button("Skip / next sign",false,()->{suggestion=null;autoReview=false;autoCapture.waitForClear();if(acceptButton!=null)acceptButton.setEnabled(false);if(candidate!=null)candidate.setText("Skipped. Try another sign.");}));
        LinearLayout output=card();headline(output,"Message");transcript=new EditText(this);transcript.setText(text);transcript.setTextColor(TEXT);transcript.setHintTextColor(MUTED);transcript.setHint("Edit the translated text or type directly");transcript.setTextSize(22);transcript.setMinLines(3);transcript.setGravity(Gravity.TOP);transcript.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);transcript.setBackground(bg(BG,BORDER,12));pad(transcript,12);output.addView(transcript,new LinearLayout.LayoutParams(-1,-2));
        pair(output,button("Speak message",true,()->{rememberTranscript();speak(text);}),button("Undo word",false,()->{rememberTranscript();String t=text.trim();int idx=t.lastIndexOf(' ');setText(idx>=0?t.substring(0,idx):"");}));
        pair(output,button("Save privately",false,()->saveMessage()),button("Share text",false,()->shareMessage()));
        pair(output,button("Clear message",false,()->new AlertDialog.Builder(this).setTitle("Clear current message?").setPositiveButton("Clear",(d,w)->setText("")).setNegativeButton("Cancel",null).show()),button("Voice options",false,()->voiceOptions()));
        LinearLayout info=card();headline(info,"Recognition library");Map<String,Integer> counts=store.counts();long ready=counts.values().stream().filter(x->x>=SignEngine.MIN_EXAMPLES).count();note(info,ready+" trained labels ready · "+counts.size()+" labels available. Open Teach to see the starter vocabulary and record your own examples.");full(info,button("Teach a sign",true,()->showPage("Teach")));
    }
    private void teachPage(){
        intro("TRAIN ON YOUR DEVICE","Teach your signs","Use authentic ISL signs from a fluent signer or teacher. Record 5 varied examples per label; at least 3 are needed for recognition.");
        LinearLayout info=card();headline(info,"Sign label");label=new EditText(this);label.setTextColor(TEXT);label.setHintTextColor(MUTED);label.setHint("e.g. Thank you / धन्यवाद");label.setSingleLine(true);label.setTextSize(18);label.setBackground(bg(BG,BORDER,12));pad(label,12);info.addView(label,new LinearLayout.LayoutParams(-1,dp(52)));gap(info,8);
        trainedCount=txt("No example recorded this session",14,MINT,true);info.addView(trainedCount);note(info,"Use the exact wording you want displayed and spoken. Labels are not automatically translated.");
        cameraCard(true);
        LinearLayout library=card();headline(library,"My ISL library");Map<String,Integer> labels=store.counts();
        if(store.starterLabelCount()>0){note(library,"Experimental built-in vocabulary: "+store.starterLabelCount()+" isolated signs using licensed INCLUDE and ISL-Connect examples. Review every prediction.");full(library,button(store.starterEnabled()?"Disable starter vocabulary":"Enable starter vocabulary",false,()->{store.setStarterEnabled(!store.starterEnabled());showPage("Teach");}));full(library,button("Restore starter labels",false,()->{store.restoreStarterLabels();showPage("Teach");}));}
        if(labels.isEmpty())note(library,"Your library is empty. Add a label and record examples.");
        for(Map.Entry<String,Integer> e:labels.entrySet()){
            LinearLayout x=row();TextView a=txt(e.getKey()+"\n"+e.getValue()+" templates · "+(store.isStarterLabel(e.getKey())?"Starter / personal":e.getValue()>=3?"Ready":"Needs more samples"),15,TEXT,true);x.addView(a,new LinearLayout.LayoutParams(0,-2,1));Button del=button("Remove",false,()->new AlertDialog.Builder(this).setTitle("Remove "+e.getKey()+"?").setMessage("Delete personal templates and hide any starter templates for this label.").setNegativeButton("Keep",null).setPositiveButton("Remove",(d,w)->{store.delete(e.getKey());showPage("Teach");}).show());x.addView(del);library.addView(x);gap(library,8);
        }
        LinearLayout ethics=card();headline(ethics,"What this model can and cannot do");note(ethics,"It matches short one- or two-handed landmark sequences against starter and personal labels. It does not understand facial grammar, body contact, untrained signs or full ISL sentences. Use it as experimental communication assistance, not an interpreter or emergency substitute. Unknown signs may be confidently misclassified.");
        full(ethics,button("Official ISL dictionary · learn a sign",false,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://divyangjan.depwd.gov.in/islrtc/")));}catch(ActivityNotFoundException e){showToast("No browser available.");}}));
        full(ethics,button("Go to Translate",false,()->showPage("Translate")));
    }
    private void phrasePage(){
        intro("DAILY COMMUNICATION","Say it your way","Search everyday English and Hindi phrases. These are text shortcuts, not camera translations.");
        LinearLayout c=card();headline(c,"Speech language");note(c,"Choose a locally installed voice. Hindi reads Hindi text; language selection does not translate automatically.");
        full(c,button(speechLocale.getLanguage().equals("hi")?"Hindi selected · Change":"English selected · Change",false,()->voiceOptions()));
        LinearLayout controls=card();headline(controls,"Find a phrase");
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search: water, help, travel…");search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setInputType(InputType.TYPE_CLASS_TEXT);controls.addView(search);
        Spinner category=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,DailyPhrases.categories());category.setAdapter(adapter);controls.addView(category);
        TextView count=txt("",14,MINT,true);controls.addView(count);
        LinearLayout list=col();body.addView(list);
        Runnable render=()->{
            list.removeAllViews();String selected=(String)category.getSelectedItem();
            List<DailyPhrases.Phrase> phrases=DailyPhrases.find(selected,search.getText().toString());count.setText(phrases.size()+" available phrases");
            for(DailyPhrases.Phrase phrase:phrases){
                LinearLayout item=col();item.setBackground(bg(CARD,BORDER,20));pad(item,14);list.addView(item);gap(list,9);
                item.addView(txt(phrase.category,11,MINT,true));item.addView(txt(phrase.english,19,TEXT,true));item.addView(txt(phrase.hindi,18,LAVENDER,false));
                pair(item,button("Speak",true,()->speak(speechLocale.getLanguage().equals("hi")?phrase.hindi:phrase.english)),button("Add to message",false,()->{rememberTranscript();text=(text.trim()+" "+(speechLocale.getLanguage().equals("hi")?phrase.hindi:phrase.english)).trim();showToast("Added to message");}));
            }
        };
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence x,int a,int b,int d){}public void onTextChanged(CharSequence x,int a,int b,int d){render.run();}public void afterTextChanged(android.text.Editable e){}});
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){render.run();}public void onNothingSelected(android.widget.AdapterView<?> p){}});
        render.run();full(body,button("Open my message",true,()->showPage("Translate")));
    }
    private void listenPage(){
        intro("SPEECH TO TEXT","Read what someone says","Ask the speaker's permission, then tap Start listening. This uses Android's on-device speech recognizer only; no online fallback.");
        LinearLayout c=card();headline(c,"Choose spoken language");
        Spinner lang=new Spinner(this);ArrayAdapter<String> langs=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,Arrays.asList("English (India)","Hindi (India)"));lang.setAdapter(langs);lang.setSelection(listenLang.equals("hi-IN")?1:0);c.addView(lang);
        lang.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int pos,long id){listenLang=pos==1?"hi-IN":"en-IN";}public void onNothingSelected(AdapterView<?> a){}});
        listenStatus=txt("Microphone off",15,MINT,true);c.addView(listenStatus);
        listenStart=button("Start listening",true,()->startListening());listenStop=button("Stop",false,()->{if(inputSpeech!=null&&listening)inputSpeech.stopListening();});listenStop.setEnabled(false);pair(c,listenStart,listenStop);
        LinearLayout result=card();headline(result,"Incoming message");
        heardText=new EditText(this);heardText.setText(heardDraft);heardText.setTextColor(TEXT);heardText.setHintTextColor(MUTED);heardText.setHint("The speaker's message appears here. You can also type.");heardText.setTextSize(25);heardText.setMinLines(4);heardText.setGravity(Gravity.TOP);heardText.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);heardText.setBackground(bg(BG,BORDER,12));pad(heardText,14);result.addView(heardText,new LinearLayout.LayoutParams(-1,-2));
        pair(result,button("Clear",false,()->{heardText.setText("");heardDraft="";}),button("Reply with signs",true,()->showPage("Translate")));
        note(result,"Confirm any speech transcript with the speaker. Nothing is saved automatically. If on-device speech recognition is unavailable on this phone, type instead.");
    }
    private void startListening(){
        if(!page.equals("Listen")||listening)return;
        if(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){if(listenStatus!=null)listenStatus.setText("On-device speech recognition unavailable. Type the message instead.");return;}
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},2);return;}
        try{
            cancelSpeech();inputSpeech=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);listening=true;
            if(listenStart!=null)listenStart.setEnabled(false);if(listenStop!=null)listenStop.setEnabled(true);
            if(listenStatus!=null)listenStatus.setText("Preparing microphone…");
            final SpeechRecognizer current=inputSpeech;
            current.setRecognitionListener(new RecognitionListener(){
                private boolean active(){return inputSpeech==current&&page.equals("Listen")&&!destroyed;}
                public void onReadyForSpeech(Bundle b){if(active()&&listenStatus!=null)listenStatus.setText("Listening · speak now");}
                public void onBeginningOfSpeech(){if(active()&&listenStatus!=null)listenStatus.setText("Recording speech on device…");}
                public void onRmsChanged(float rms){}
                public void onBufferReceived(byte[] buffer){}
                public void onEndOfSpeech(){if(active()&&listenStatus!=null)listenStatus.setText("Processing speech…");}
                public void onPartialResults(Bundle b){if(active())showSpeechResult(b,false);}
                public void onResults(Bundle b){if(active()){showSpeechResult(b,true);finishSpeech(current);}}
                public void onError(int error){if(active()){if(listenStatus!=null)listenStatus.setText(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT?"No speech recognized. Try again.":"On-device speech unavailable or not ready. You can type instead.");finishSpeech(current);}}
                public void onEvent(int type,Bundle b){}
            });
            Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,listenLang);intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);current.startListening(intent);
        }catch(Exception e){cancelSpeech();if(listenStatus!=null)listenStatus.setText("On-device speech could not start. Type instead.");}
    }
    private void showSpeechResult(Bundle b,boolean finalResult){
        ArrayList<String> results=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if(results==null||results.isEmpty())return;
        heardDraft=results.get(0);if(heardText!=null){heardText.setText(heardDraft);heardText.setSelection(heardText.length());}
        if(finalResult&&listenStatus!=null)listenStatus.setText("Speech captured · check the text");
    }
    private void finishSpeech(SpeechRecognizer current){
        if(inputSpeech==current)inputSpeech=null;listening=false;try{current.destroy();}catch(Exception ignored){}
        if(listenStart!=null)listenStart.setEnabled(true);if(listenStop!=null)listenStop.setEnabled(false);
    }
    private void cancelSpeech(){
        SpeechRecognizer current=inputSpeech;inputSpeech=null;listening=false;if(current!=null){try{current.cancel();current.destroy();}catch(Exception ignored){}}
        if(listenStart!=null)listenStart.setEnabled(true);if(listenStop!=null)listenStop.setEnabled(false);
    }
    private void learnPage(){
        intro("LEARN INDIAN SIGN LANGUAGE","Learn and practice","Watch authentic references, practice one sign and check your suggested result. Progress is a local recognition exercise, not a qualification.");
        Map<String,Integer> counts=store.counts();List<String> words=new ArrayList<>();
        for(Map.Entry<String,Integer> e:counts.entrySet())if(e.getValue()>=3)words.add(e.getKey());
        LinearLayout c=card();headline(c,"Choose a sign");
        if(words.isEmpty()){note(c,"Enable the starter library or teach an authentic sign first.");full(c,button("Open Teach",true,()->showPage("Teach")));return;}
        Set<String> done=new HashSet<>(prefs.getStringSet("practice_matches",Collections.emptySet()));
        TextView progress=txt(done.size()+" practice matches recorded on this phone",15,MINT,true);c.addView(progress);
        Spinner word=new Spinner(this);ArrayAdapter<String> labels=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,words);word.setAdapter(labels);int hello=words.indexOf("Hello");if(hello>=0)word.setSelection(hello);c.addView(word);
        TextView guidance=txt("Select a word, then look it up in the official dictionary.",15,TEXT,false);c.addView(guidance);
        full(c,button("Open official ISL dictionary",true,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://divyangjan.depwd.gov.in/islrtc/")));}catch(ActivityNotFoundException e){showToast("No browser available.");}}));
        full(c,button("Practice selected sign",true,()->{practiceTarget=(String)word.getSelectedItem();recognitionGroup=RecognitionGroups.ALL;showPage("Translate");}));
        word.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int pos,long id){guidance.setText("Look up "+words.get(pos)+" in the official ISL dictionary, then Practice.");}public void onNothingSelected(AdapterView<?> a){}});
        LinearLayout clip=card();headline(clip,"Offline reference videos");
        lessonVideo=new VideoView(this);clip.addView(lessonVideo,new LinearLayout.LayoutParams(-1,dp(240)));
        MediaController controls=new MediaController(this);controls.setAnchorView(lessonVideo);lessonVideo.setMediaController(controls);
        pair(clip,button("Watch Hello",true,()->playLesson("learn_hello")),button("Watch Thank you",false,()->playLesson("learn_thanks")));
        note(clip,"Actual INCLUDE videos, CC BY 4.0. Thank you is cropped to keep the hands clearer. Other words are available from the official dictionary.");
        full(body,button("Teach your own signs",false,()->showPage("Teach")));
    }
    private void playLesson(String resource){
        int id=getResources().getIdentifier(resource,"raw",getPackageName());if(id==0||lessonVideo==null){showToast("Reference video not available.");return;}
        lessonVideo.setVideoURI(Uri.parse("android.resource://"+getPackageName()+"/"+id));lessonVideo.start();
    }
    private void historyPage(){
        intro("LOCAL PRIVACY","Saved messages","Nothing is saved automatically. Only messages you explicitly save appear here.");
        JSONArray history=getHistory();if(history.length()==0){LinearLayout c=card();note(c,"No saved messages.");full(c,button("Write a message",true,()->showPage("Translate")));}
        for(int i=0;i<history.length();i++){String val=history.optString(i);LinearLayout c=card();c.addView(txt(val,20,TEXT,true));pair(c,button("Speak",true,()->speak(val)),button("Use message",false,()->{text=val;showPage("Translate");}));}
        if(history.length()>0)full(body,button("Delete all saved messages",false,()->new AlertDialog.Builder(this).setTitle("Delete saved messages?").setMessage("This permanently removes your saved transcript history from this device.").setNegativeButton("Keep",null).setPositiveButton("Delete",(d,w)->{prefs.edit().remove("history").apply();showPage("History");}).show()));
        LinearLayout c=card();headline(c,"About SignBridge ISL");note(c,"Native Android · MediaPipe hand landmarks · Dynamic Time Warping template classifier · Offline Android speech. Educational MCA portfolio prototype; consent before recording anyone and verify communication with the signer.");
    }
    private JSONArray getHistory(){try{return new JSONArray(prefs.getString("history","[]"));}catch(JSONException e){return new JSONArray();}}
    private void saveMessage(){rememberTranscript();if(text.trim().isEmpty()){showToast("Write or recognize a message first.");return;}new AlertDialog.Builder(this).setTitle("Save message on this phone?").setMessage("The text will remain until you delete your history. Avoid private or sensitive content on shared devices.").setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{JSONArray old=getHistory(),next=new JSONArray();next.put(text.trim());for(int i=0;i<Math.min(49,old.length());i++)next.put(old.optString(i));prefs.edit().putString("history",next.toString()).apply();showToast("Message saved locally.");}).show();}
    private void shareMessage(){rememberTranscript();if(text.trim().isEmpty()){showToast("Message is empty.");return;}Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text);startActivity(Intent.createChooser(i,"Share confirmed text"));}
    private void setText(String s){text=s;if(transcript!=null){transcript.setText(s);transcript.setSelection(transcript.length());}}
    private void addSuggestion(){if(suggestion==null)return;rememberTranscript();setText((text.trim()+" "+suggestion).trim());suggestion=null;if(acceptButton!=null)acceptButton.setEnabled(false);if(candidate!=null)candidate.setText("Added to message. Capture your next sign.");autoReview=false;autoCapture.waitForClear();}
    private void voiceOptions(){
        LinearLayout c=col();pad(c,20);RadioGroup g=new RadioGroup(this);
        RadioButton en=new RadioButton(this);en.setId(View.generateViewId());en.setText("English (India)");RadioButton hi=new RadioButton(this);hi.setId(View.generateViewId());hi.setText("Hindi (India)");g.addView(en);g.addView(hi);g.check(speechLocale.getLanguage().equals("hi")?hi.getId():en.getId());c.addView(g);
        TextView speed=txt("Speaking speed: "+String.format(Locale.US,"%.2f",voiceSpeed),16,TEXT,true);c.addView(speed);SeekBar bar=new SeekBar(this);bar.setMax(9);bar.setProgress(Math.round((voiceSpeed-.6f)*10));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean from){speed.setText("Speaking speed: "+String.format(Locale.US,"%.2f",.6f+p/10f));}});c.addView(bar);
        new AlertDialog.Builder(this).setTitle("Voice and language").setView(c).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{speechLocale=Locale.forLanguageTag(g.getCheckedRadioButtonId()==hi.getId()?"hi-IN":"en-IN");voiceSpeed=.6f+bar.getProgress()/10f;prefs.edit().putBoolean("hindi",speechLocale.getLanguage().equals("hi")).putFloat("voice_speed",voiceSpeed).apply();showToast("Voice selected. Language selection does not translate text.");}).show();
    }
    private void speak(String value){
        if(value==null||value.trim().isEmpty()){showToast("No text to speak.");return;}
        if(!ttsReady||tts==null){showToast("Speech engine is not ready.");return;}
        try{
            Set<Voice> voices=tts.getVoices();Voice offline=null;
            if(voices!=null)for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&v.getLocale().getLanguage().equals(speechLocale.getLanguage())){if(offline==null||v.getLocale().getCountry().equals(speechLocale.getCountry()))offline=v;if(v.getLocale().getCountry().equals(speechLocale.getCountry()))break;}
            if(offline==null){showToast("Install an offline "+speechLocale.getDisplayLanguage()+" voice in Android text-to-speech settings. Your message is still available as text.");return;}
            if(tts.setVoice(offline)!=TextToSpeech.SUCCESS){showToast("Could not select offline voice.");return;}
            tts.setSpeechRate(voiceSpeed);tts.speak(value,TextToSpeech.QUEUE_FLUSH,null,"signbridge-"+SystemClock.uptimeMillis());
        }catch(Exception e){showToast("Speech unavailable on this device. Text still works.");}
    }
    private void pickVideo(){
        if(videoBusy)return;
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(intent,PICK_VIDEO);}catch(ActivityNotFoundException e){showToast("No video file picker found.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_VIDEO&&result==RESULT_OK&&data!=null&&data.getData()!=null&&page.equals("Translate"))runVideoTest(data.getData(),null);
    }
    private void runVideoTest(Uri uri,String sampleAsset){
        if(videoBusy||!page.equals("Translate"))return;
        cancelRecording();stopCamera();videoBusy=true;int job=++videoGeneration;
        suggestion=null;videoSuggestion=null;if(speakVideoButton!=null)speakVideoButton.setEnabled(false);if(acceptButton!=null)acceptButton.setEnabled(false);
        if(candidate!=null)candidate.setText("Analyzing video…");
        if(status!=null)status.setText("Camera off · video test active");
        if(videoStatus!=null)videoStatus.setText("Analyzing video on this device…");
        if(sampleVideoButton!=null)sampleVideoButton.setEnabled(false);if(thanksVideoButton!=null)thanksVideoButton.setEnabled(false);
        if(chooseVideoButton!=null)chooseVideoButton.setEnabled(false);
        final List<SignEngine.Sample> all=store.read(),library=RecognitionGroups.select(all,uri==null?RecognitionGroups.ORIGINAL:recognitionGroup),unknown=store.unfamiliar();final boolean guard=uri!=null&&strictMode;
        if(library.isEmpty()){finishVideoTest(job,null,"Enable starter signs or teach a sign first.");return;}
        cameraThread.execute(()->{
            try{
                if(landmarker!=null){landmarker.close();landmarker=null;modelGeneration=-1;}
                VideoTest.Result r=VideoTest.run(this,uri,sampleAsset,library,all,unknown,guard,()->destroyed||job!=videoGeneration);
                ui.post(()->finishVideoTest(job,r,null));
            }catch(Exception ex){android.util.Log.e("SignBridge","Video test failed",ex);String message=ex instanceof IllegalArgumentException?ex.getMessage():"Could not analyze this video. Try a short MP4 clip.";ui.post(()->finishVideoTest(job,null,message));}
        });
    }
    private void finishVideoTest(int job,VideoTest.Result result,String error){
        if(destroyed||job!=videoGeneration||!page.equals("Translate"))return;
        videoBusy=false;if(sampleVideoButton!=null)sampleVideoButton.setEnabled(true);if(thanksVideoButton!=null)thanksVideoButton.setEnabled(true);
        if(chooseVideoButton!=null)chooseVideoButton.setEnabled(true);
        if(status!=null)status.setText("Camera is off");
        if(error!=null||result==null){if(videoStatus!=null)videoStatus.setText(error==null?"Video test failed.":error);if(candidate!=null)candidate.setText("No prediction");return;}
        SignEngine.Match match=result.match;videoSuggestion=match.label;if(speakVideoButton!=null)speakVideoButton.setEnabled(match.accepted());
        if(videoStatus!=null)videoStatus.setText((match.accepted()?"Result: "+match.label:"Not recognized")+" · "+result.tracked+" / "+result.total+" frames tracked");
        displayMatch(match);
    }
    private void displayMatch(SignEngine.Match match){
        suggestion=match.label;
        if(practiceTarget!=null&&practiceStatus!=null){
            boolean correct=match.accepted()&&practiceTarget.equalsIgnoreCase(match.label);
            if(correct){Set<String> done=new HashSet<>(prefs.getStringSet("practice_matches",Collections.emptySet()));done.add(practiceTarget);prefs.edit().putStringSet("practice_matches",done).apply();}
            practiceStatus.setText(correct?"Practice match: "+practiceTarget+" ✓":"Practice target: "+practiceTarget+" · Try again or check the reference");
        }
        if(candidate!=null){String score=Double.isFinite(match.distance)?String.format(Locale.US,"\nDistance %.3f (lower is closer)",match.distance):"";candidate.setText((match.accepted()?match.label:"Not recognized")+"\n"+match.reason+score);}
        if(acceptButton!=null)acceptButton.setEnabled(match.accepted());
    }
    private void requestCamera(){
        if(videoBusy){showToast("Wait for the video test to finish.");return;}
        if(preview==null)return;
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},1);return;}
        startCamera();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==1){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&preview!=null)startCamera();else showToast("Camera permission denied. You can still type, save and speak messages.");}
        else if(request==2&&page.equals("Listen")){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startListening();else if(listenStatus!=null)listenStatus.setText("Microphone permission denied. Type instead.");}}
    private void startCamera(){
        stopCamera();cameraStarted=true;int generation=++cameraGeneration;PreviewView target=preview;if(status!=null)status.setText("Loading on-device camera…");ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
        future.addListener(()->{try{
            if(destroyed||generation!=cameraGeneration||target!=preview)return;
            provider=future.get();CameraSelector wanted=front?CameraSelector.DEFAULT_FRONT_CAMERA:CameraSelector.DEFAULT_BACK_CAMERA;if(!provider.hasCamera(wanted)){wanted=front?CameraSelector.DEFAULT_BACK_CAMERA:CameraSelector.DEFAULT_FRONT_CAMERA;front=!front;}
            if(!provider.hasCamera(wanted))throw new IllegalStateException("No usable camera.");
            final boolean mirror=front;
            Preview p=new Preview.Builder().build();p.setSurfaceProvider(target.getSurfaceProvider());
            ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).setTargetResolution(new android.util.Size(640,480)).build();
            analysis.setAnalyzer(cameraThread,img->analyze(img,mirror,generation));
            provider.unbindAll();cameraActive=true;lastAnalyzed=0;provider.bindToLifecycle(this,wanted,p,analysis);
            if(status!=null)status.setText("Camera connected · locating hands");
        }catch(Exception error){cameraActive=false;cameraReady=false;cameraStarted=false;if(status!=null)status.setText("Camera unavailable");showToast("Camera could not start: "+error.getMessage());}},ContextCompat.getMainExecutor(this));
    }
    private void stopCamera(){stopAuto();++recognitionJob;manualProcessing=false;setCaptureEnabled(true);++cameraGeneration;cameraActive=false;cameraReady=false;cameraStarted=false;lastAnalyzed=0;if(provider!=null)try{provider.unbindAll();}catch(Exception ignored){}}
    private void ensureModel(int generation){
        if(landmarker!=null&&modelGeneration==generation)return;
        if(landmarker!=null){landmarker.close();landmarker=null;}
        BaseOptions base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
        HandLandmarker.HandLandmarkerOptions o=HandLandmarker.HandLandmarkerOptions.builder().setBaseOptions(base).setRunningMode(RunningMode.VIDEO).setNumHands(2).setMinHandDetectionConfidence(.40f).setMinHandPresenceConfidence(.40f).setMinTrackingConfidence(.45f).build();
        landmarker=HandLandmarker.createFromOptions(this,o);modelGeneration=generation;lastVideoTimestamp=-1;
    }
    private void analyze(ImageProxy image,boolean mirror,int generation){
        Bitmap raw=null,rotated=null;
        try{
            long now=SystemClock.uptimeMillis();if(!cameraActive||destroyed||generation!=cameraGeneration||now-lastAnalyzed<50)return;lastAnalyzed=now;
            ensureModel(generation);if(!cameraActive||generation!=cameraGeneration)return;
            // Use CameraX's supported conversion, respecting pixel format and row stride.
            raw=image.toBitmap();
            Matrix m=new Matrix();m.postRotate(image.getImageInfo().getRotationDegrees());if(mirror)m.postScale(-1,1);
            rotated=Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),m,true);
            // VIDEO mode reuses a hand region between frames and detects again if tracking is lost.
            long timestamp=Math.max(image.getImageInfo().getTimestamp()/1000000L,lastVideoTimestamp+1);
            lastVideoTimestamp=timestamp;
            try(MPImage mp=new BitmapImageBuilder(rotated).build()){
                HandLandmarkerResult result=landmarker.detectForVideo(mp,timestamp);float[] frame=SignEngine.emptyFrame();int count=0;
                for(int i=0;i<result.landmarks().size()&&i<2;i++){
                    List<NormalizedLandmark> points=result.landmarks().get(i);if(points.size()!=21)continue;
                    String hand=result.handedness().get(i).get(0).categoryName();int slot=hand.equalsIgnoreCase("Left")?0:1;if(Float.isFinite(frame[slot*63]))slot=1-slot;
                    for(int k=0;k<21;k++){NormalizedLandmark p=points.get(k);int off=slot*63+k*3;frame[off]=p.x();frame[off+1]=p.y();frame[off+2]=p.z();}
                    count++;
                }
                final int seen=count;ui.post(()->receiveFrame(frame,seen,generation));
            }
        }catch(Exception e){android.util.Log.e("SignBridge","Frame analysis failed",e);ui.post(()->{if(generation==cameraGeneration&&status!=null){status.setText("Hand model error — camera recognition paused");cameraReady=false;cancelRecording();stopCamera();showToast("Recognition model could not initialize. Please check the app installation.");}});}
        finally{if(rotated!=null&&rotated!=raw)rotated.recycle();if(raw!=null)raw.recycle();image.close();}
    }
    private void receiveFrame(float[] frame,int seen,int generation){
        if(generation!=cameraGeneration||!cameraActive||destroyed)return;cameraReady=true;
        if(status!=null)status.setText(seen==0?"Camera active · no hands detected": "● "+seen+(seen==1?" hand":" hands")+" tracked · on device");
        if(isRecording){recording.add(frame);if(seen>0)trackedCaptureFrames++;if(captureStatus!=null)captureStatus.setText("Recording · "+trackedCaptureFrames+" / "+recording.size()+" frames with hands");}
        else if(autoEnabled&&!autoProcessing&&!autoReview&&page.equals("Translate")){
            AutoSignCapture.Segment segment=autoCapture.offer(frame,SystemClock.uptimeMillis());
            if(captureStatus!=null)captureStatus.setText("Auto · "+autoCapture.state());
            if(segment!=null)finishAutoSegment(segment);
        }
    }
    private void toggleAuto(){
        if(autoEnabled){stopAuto();if(captureStatus!=null)captureStatus.setText("Automatic capture stopped.");return;}
        if(!cameraReady||!cameraActive){showToast("Start the camera first.");return;}
        if(videoBusy||manualProcessing||isRecording||recordingPending){showToast("Finish the current test first.");return;}
        if(RecognitionGroups.supported(store.read(),recognitionGroup).isEmpty()){showToast("Choose a trained vocabulary.");return;}
        autoEnabled=true;autoCapture.waitForClear();autoProcessing=false;autoReview=false;
        if(autoButton!=null)autoButton.setText("Stop automatic capture");if(recordButton!=null)recordButton.setEnabled(false);
        if(captureStatus!=null)captureStatus.setText("Auto · lower hands, then perform one sign.");
    }
    private void stopAuto(){
        if(autoEnabled||autoProcessing)++recognitionJob;autoEnabled=false;autoProcessing=false;autoReview=false;autoCapture.reset();
        if(autoButton!=null)autoButton.setText("Start automatic capture");if(recordButton!=null&&!manualProcessing)recordButton.setEnabled(true);
    }
    private void finishAutoSegment(AutoSignCapture.Segment segment){
        float[][] seq=SignEngine.normalizeCapture(segment.frames);
        if(seq==null){if(captureStatus!=null)captureStatus.setText("Auto · not enough tracked frames. Repeat the sign.");return;}
        autoProcessing=true;int job=++recognitionJob;List<SignEngine.Sample> all=store.read(),selected=RecognitionGroups.select(all,recognitionGroup),unknown=store.unfamiliar();
        if(captureStatus!=null)captureStatus.setText("Auto · checking sign…");
        recognitionThread.execute(()->{SignEngine.Match result=SignEngine.classifyGuarded(seq,selected,all,unknown);ui.post(()->{
            if(destroyed||job!=recognitionJob||!autoEnabled||!page.equals("Translate"))return;
            autoProcessing=false;autoReview=result.accepted();displayMatch(result);
            if(captureStatus!=null)captureStatus.setText(result.accepted()?"Auto · review and Add or Skip before the next sign.":"Auto · uncertain. Lower hands and repeat.");
        });});
    }
    private void startCapture(boolean teaching){
        if(recordingPending||isRecording||manualProcessing)return;
        if(autoEnabled){showToast("Stop automatic capture before a manual capture.");return;}
        if(!cameraReady){showToast("Start the camera and wait for hand tracking first.");return;}
        if(teaching){selectedLabel=label==null?"":label.getText().toString().trim();if(selectedLabel.isEmpty()||selectedLabel.length()>80){showToast("Enter a sign label of 1–80 characters.");return;}if(store.count(selectedLabel)>=12){showToast("Maximum 12 examples per sign. Remove the label to retrain.");return;}}
        if(!teaching&&RecognitionGroups.supported(store.read(),recognitionGroup).isEmpty()){showToast("No ready signs in the selected group. Choose another group or teach a sign.");return;}
        learning=teaching;captureGroup=recognitionGroup;recordingPending=true;recording.clear();trackedCaptureFrames=0;int g=++captureGeneration;setCaptureEnabled(false);countdown(g,3);
    }
    private void setCaptureEnabled(boolean ok){if(recordButton!=null)recordButton.setEnabled(ok);if(learnButton!=null)learnButton.setEnabled(ok);}
    private void countdown(int g,int n){
        if(g!=captureGeneration||!cameraReady||destroyed){cancelRecording();return;}
        if(n>0){if(captureStatus!=null)captureStatus.setText("Get ready · "+n);ui.postDelayed(()->countdown(g,n-1),1000);}
        else{recordingPending=false;isRecording=true;if(captureStatus!=null)captureStatus.setText("Perform one sign now");ui.postDelayed(()->finishCapture(g),2500);}
    }
    private void cancelRecording(){++captureGeneration;recordingPending=false;isRecording=false;recording.clear();setCaptureEnabled(true);}
    private void finishCapture(int g){
        if(g!=captureGeneration||destroyed)return;isRecording=false;recordingPending=false;setCaptureEnabled(true);
        float[][] sequence=SignEngine.normalizeCapture(recording);int captured=recording.size();recording.clear();
        if(sequence==null){if(captureStatus!=null)captureStatus.setText("Capture unclear · "+trackedCaptureFrames+" / "+captured+" frames tracked. Keep hands visible; try brighter light or the back camera.");return;}
        if(learning){
            if(!store.add(selectedLabel,sequence)){if(captureStatus!=null)captureStatus.setText("Could not save example. Library may be full.");return;}
            int n=store.count(selectedLabel);if(trainedCount!=null)trainedCount.setText(selectedLabel+": "+n+" samples"+(n>=3?" · Ready":" · Need "+(3-n)+" more"));
            if(captureStatus!=null)captureStatus.setText("Example saved. Repeat the sign with small natural variation.");return;
        }
        manualProcessing=true;setCaptureEnabled(false);int job=++recognitionJob;
        List<SignEngine.Sample> all=store.read(),selected=RecognitionGroups.select(all,captureGroup),unknown=store.unfamiliar();boolean strict=strictMode;
        if(captureStatus!=null)captureStatus.setText("Checking sign…");
        recognitionThread.execute(()->{SignEngine.Match result=strict?SignEngine.classifyGuarded(sequence,selected,all,unknown):SignEngine.classify(sequence,selected);
            ui.post(()->{if(destroyed||job!=recognitionJob||!page.equals("Translate"))return;manualProcessing=false;setCaptureEnabled(true);displayMatch(result);if(captureStatus!=null)captureStatus.setText(result.accepted()?"Suggestion ready. Confirm before adding.":"Uncertain result. No word added.");});});
    }
}
