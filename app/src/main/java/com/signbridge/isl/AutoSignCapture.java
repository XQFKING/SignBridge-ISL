package com.signbridge.isl;

import java.util.*;

/** Guided automatic segmentation: one isolated sign followed by clear hands.
 * No linguistic sentence segmentation or automatic word insertion.
 */
public final class AutoSignCapture {
    public static final long END_GAP_MS=450,MAX_SIGN_MS=3500;
    private static final int MAX_FRAMES=100;
    private boolean capturing=false,waitClear=false;private long first=0,lastVisible=0,clearSince=-1;
    private int visible=0,consecutive=0;
    private final ArrayList<float[]> frames=new ArrayList<>();
    private float[] pendingFirst;
    public static final class Segment {
        public final List<float[]> frames;public final int visible;
        Segment(List<float[]> frames,int visible){this.frames=frames;this.visible=visible;}
    }
    public String state(){return waitClear?"Lower hands to get ready":capturing?"Capturing one sign":"Raise signing hand(s)";}
    public void reset(){capturing=false;waitClear=false;first=0;lastVisible=0;clearSince=-1;visible=0;consecutive=0;pendingFirst=null;frames.clear();}
    public void waitForClear(){reset();waitClear=true;}
    public Segment offer(float[] frame,long now){
        boolean seen=SignEngine.validFrame(frame);
        if(waitClear){
            if(seen)clearSince=-1;
            else if(clearSince<0)clearSince=now;
            else if(now-clearSince>=END_GAP_MS){waitClear=false;clearSince=-1;}
            return null;
        }
        if(!capturing){
            if(!seen){consecutive=0;pendingFirst=null;return null;}
            if(consecutive==0){consecutive=1;pendingFirst=frame.clone();first=now;return null;}
            capturing=true;visible=2;frames.add(pendingFirst);frames.add(frame.clone());lastVisible=now;
            return null;
        }
        if(seen){visible++;lastVisible=now;}
        frames.add(frame==null?SignEngine.emptyFrame():frame.clone());
        if(now-lastVisible>=END_GAP_MS||now-first>=MAX_SIGN_MS||frames.size()>=MAX_FRAMES){
            List<float[]> copy=new ArrayList<>(frames);int count=visible;
            // Always wait until the hand leaves the signing area before a new sign.
            waitForClear();if(!seen)clearSince=now-END_GAP_MS;
            return new Segment(copy,count);
        }
        return null;
    }
}
