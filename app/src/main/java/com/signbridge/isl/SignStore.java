package com.signbridge.isl;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class SignStore {
    private final SharedPreferences prefs;
    private final String namespace;
    private final List<SignEngine.Sample> starter;
    private final List<SignEngine.Sample> unknown;
    SignStore(Context context,String language){
        prefs=context.getSharedPreferences("signbridge",Context.MODE_PRIVATE);
        namespace="samples_v1_"+language;
        starter=new ArrayList<>();unknown=new ArrayList<>();
        if("ISL".equals(language)) {
            try(InputStream in=context.getAssets().open("starter_isl.json");
                ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[8192]; int n;
                while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                for(SignEngine.Sample sample:parse(new String(out.toByteArray(),StandardCharsets.UTF_8),500))starter.add(new SignEngine.Sample(sample.label,sample.sequence,true));
            } catch(IOException e) { /* personal teaching remains available */ }
            // Additional licensed daily-sign landmarks, stored as a compact binary asset.
            try(DataInputStream in=new DataInputStream(new BufferedInputStream(context.getAssets().open("daily_isl.bin")))){
                int count=in.readInt();
                if(count<0||count>1000)throw new IOException("Invalid daily template count");
                List<SignEngine.Sample> daily=new ArrayList<>();
                for(int i=0;i<count;i++){
                    String label=in.readUTF();
                    float[][] sequence=new float[SignEngine.STEPS][SignEngine.DIM];
                    for(int t=0;t<SignEngine.STEPS;t++)for(int j=0;j<SignEngine.DIM;j++)sequence[t][j]=in.readFloat();
                    if(!label.isEmpty()&&label.length()<=80&&SignEngine.validSequence(sequence))daily.add(new SignEngine.Sample(label,sequence,true));
                }
                starter.addAll(daily);
            }catch(IOException e){ /* Original five and personal signs remain available. */ }
            starter.addAll(loadBinary(context,"advanced_isl.bin"));
            unknown.addAll(loadBinary(context,"reject_isl.bin"));
        }
    }
    private List<SignEngine.Sample> loadBinary(Context context,String asset){
        List<SignEngine.Sample> result=new ArrayList<>();
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(context.getAssets().open(asset)))){
            int count=in.readInt();if(count<0||count>1200)throw new IOException("Invalid binary template count");
            for(int i=0;i<count;i++){
                String name=in.readUTF();float[][] seq=new float[SignEngine.STEPS][SignEngine.DIM];
                for(int t=0;t<SignEngine.STEPS;t++)for(int j=0;j<SignEngine.DIM;j++)seq[t][j]=in.readFloat();
                if(!name.isEmpty()&&name.length()<=80&&SignEngine.validSequence(seq))result.add(new SignEngine.Sample(name,seq,true));
            }
        }catch(IOException e){result.clear();}
        return result;
    }
    synchronized List<SignEngine.Sample> unfamiliar(){return new ArrayList<>(unknown);}
    private List<SignEngine.Sample> parse(String json,int limit){
        ArrayList<SignEngine.Sample> list=new ArrayList<>();
        try {
            JSONArray all=new JSONArray(json);
            for(int i=0;i<all.length()&&i<limit;i++){
                JSONObject o=all.optJSONObject(i);if(o==null)continue;
                try{
                    String label=o.optString("label","").trim();
                    JSONArray frames=o.optJSONArray("seq");
                    if(label.isEmpty()||label.length()>80||frames==null||frames.length()!=SignEngine.STEPS)continue;
                    float[][] sequence=new float[SignEngine.STEPS][SignEngine.DIM];
                    for(int j=0;j<SignEngine.STEPS;j++){
                        JSONArray f=frames.getJSONArray(j);
                        if(f.length()!=SignEngine.DIM)throw new JSONException("Incorrect feature shape");
                        for(int k=0;k<SignEngine.DIM;k++)sequence[j][k]=(float)f.getDouble(k);
                    }
                    if(SignEngine.validSequence(sequence))list.add(new SignEngine.Sample(label,sequence));
                }catch(JSONException ignored){/* skip malformed entry */}
            }
        }catch(JSONException e){/* invalid asset or local records */}
        return list;
    }
    private List<SignEngine.Sample> personal(){return parse(prefs.getString(namespace,"[]"),300);}
    private boolean enabled(){return prefs.getBoolean(namespace+"_starter_enabled",true);}
    private Set<String> hidden(){return new HashSet<>(prefs.getStringSet(namespace+"_starter_hidden",Collections.emptySet()));}
    synchronized boolean starterEnabled(){return enabled();}
    synchronized int starterLabelCount(){Set<String> labels=new TreeSet<>();for(SignEngine.Sample e:starter)labels.add(e.label);return labels.size();}
    synchronized void setStarterEnabled(boolean value){prefs.edit().putBoolean(namespace+"_starter_enabled",value).apply();}
    synchronized void restoreStarterLabels(){prefs.edit().remove(namespace+"_starter_hidden").putBoolean(namespace+"_starter_enabled",true).apply();}
    synchronized boolean isStarterLabel(String label){if(!enabled()||hidden().contains(label))return false;for(SignEngine.Sample s:starter)if(s.label.equals(label))return true;return false;}
    synchronized List<SignEngine.Sample> read(){
        List<SignEngine.Sample> result=personal();
        if(enabled()){
            Set<String> hidden=hidden();
            for(SignEngine.Sample s:starter)if(!hidden.contains(s.label))result.add(s);
        }
        return result;
    }
    synchronized boolean add(String label,float[][] sequence){
        List<SignEngine.Sample> list=personal();String name=label==null?"":label.trim();
        if(name.length()>80||name.isEmpty()||!SignEngine.validSequence(sequence)||list.size()>=300)return false;
        int count=0;for(SignEngine.Sample e:list)if(e.label.equals(name))count++;
        if(count>=12)return false;list.add(new SignEngine.Sample(name,sequence));return write(list);
    }
    synchronized int count(String label){int result=0;for(SignEngine.Sample e:personal())if(e.label.equals(label))result++;return result;}
    synchronized Map<String,Integer> counts(){Map<String,Integer> m=new TreeMap<>();for(SignEngine.Sample e:read())m.put(e.label,m.getOrDefault(e.label,0)+1);return m;}
    synchronized void delete(String label){
        List<SignEngine.Sample> list=personal();list.removeIf(e->e.label.equals(label));write(list);
        Set<String> hidden=hidden();hidden.add(label);prefs.edit().putStringSet(namespace+"_starter_hidden",hidden).apply();
    }
    private boolean write(List<SignEngine.Sample> list){
        JSONArray all=new JSONArray();
        try{for(SignEngine.Sample e:list){JSONObject o=new JSONObject();o.put("label",e.label);JSONArray seq=new JSONArray();for(float[] frame:e.sequence){JSONArray f=new JSONArray();for(float v:frame)f.put((double)v);seq.put(f);}o.put("seq",seq);all.put(o);}return prefs.edit().putString(namespace,all.toString()).commit();}catch(JSONException ex){return false;}
    }
}
