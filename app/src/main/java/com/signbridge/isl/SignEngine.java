package com.signbridge.isl;

import java.util.*;

/**
 * Explainable, on-device isolated sign template matching.
 * Each frame is two ordered hand slots (left/right) with 21 xyz landmarks.
 * NaN means that slot is absent. No raw camera images are stored.
 */
public final class SignEngine {
    public static final int HAND=63, RAW=126, STEPS=16, DIM=128, MIN_FRAMES=8, MIN_EXAMPLES=3;
    public static final double MAX_DISTANCE=.42, MIN_MARGIN=.085;
    public static final class Sample {
        public final String label;
        public final float[][] sequence;
        public final boolean starter;
        public Sample(String label,float[][] sequence){this(label,sequence,false);}
        public Sample(String label,float[][] sequence,boolean starter){this.label=label;this.sequence=sequence;this.starter=starter;}
    }
    public static final class Match {
        public final String label;
        public final double distance,margin;
        public final String reason;
        Match(String l,double d,double m,String r){label=l;distance=d;margin=m;reason=r;}
        public boolean accepted(){return label!=null;}
    }
    private SignEngine(){}
    public static float[] emptyFrame(){float[] f=new float[RAW];Arrays.fill(f,Float.NaN);return f;}
    static boolean present(float[] f,int slot){return f.length==RAW&&Float.isFinite(f[slot*HAND]);}
    static boolean validFrame(float[] f){if(f==null||f.length!=RAW)return false;boolean any=false;for(int s=0;s<2;s++)if(present(f,s)){any=true;for(int k=s*HAND;k<(s+1)*HAND;k++)if(!Float.isFinite(f[k]))return false;}return any;}
    /** Trim brief no-hand lead-in/outro; reject prolonged gaps and too few real detections. */
    public static float[][] normalizeCapture(List<float[]> frames){
        if(frames==null||frames.size()<MIN_FRAMES)return null;
        int first=0,last=frames.size()-1,visible=0;
        for(float[] f:frames)if(validFrame(f))visible++;
        if(visible<MIN_FRAMES||visible<frames.size()*.50)return null;
        while(first<=last&&!validFrame(frames.get(first)))first++;
        while(last>=first&&!validFrame(frames.get(last)))last--;
        return normalize(frames.subList(first,last+1));
    }
    public static float[][] normalize(List<float[]> frames){
        if(frames==null||frames.size()<MIN_FRAMES)return null;
        ArrayList<float[]> good=new ArrayList<>();for(float[] f:frames)if(validFrame(f))good.add(f);
        if(good.size()<MIN_FRAMES||good.size()<frames.size()*.75)return null;
        float[] first=good.get(0);double cx=0,cy=0;int n=0;
        for(int s=0;s<2;s++)if(present(first,s)){cx+=first[s*HAND];cy+=first[s*HAND+1];n++;}
        cx/=n;cy/=n;
        ArrayList<Double> scales=new ArrayList<>();
        for(float[] f:good)for(int s=0;s<2;s++)if(present(f,s)){int z=s*HAND;double dx=f[z+27]-f[z],dy=f[z+28]-f[z+1];double span=Math.hypot(dx,dy);if(span>.015&&span<1.5)scales.add(span);}
        if(scales.isEmpty())return null;
        Collections.sort(scales);double scale=scales.get(scales.size()/2);
        float[][] result=new float[STEPS][DIM];
        for(int i=0;i<STEPS;i++){
            int index=(int)Math.round(i*(good.size()-1.0)/(STEPS-1));
            float[] raw=good.get(index),out=result[i];
            for(int s=0;s<2;s++){
                int base=s*HAND, start=s*64;
                if(!present(raw,s))continue;
                out[start]=1;
                for(int k=0;k<21;k++){
                    int j=base+k*3, q=start+1+k*3;
                    out[q]=bounded((raw[j]-cx)/scale);
                    out[q+1]=bounded((raw[j+1]-cy)/scale);
                    out[q+2]=bounded((raw[j+2]-raw[base+2])/scale);
                }
            }
        }
        return result;
    }
    private static float bounded(double x){return (float)Math.max(-8,Math.min(8,x));}
    public static boolean validSequence(float[][] sequence){
        if(sequence==null||sequence.length!=STEPS)return false;
        int visible=0;for(float[] f:sequence){if(f==null||f.length!=DIM)return false;for(float v:f)if(!Float.isFinite(v)||Math.abs(v)>8.01)return false;if((f[0]!=0&&f[0]!=1)||(f[64]!=0&&f[64]!=1))return false;if(f[0]==1||f[64]==1)visible++;}
        return visible>=12;
    }
    private static double frameDistance(float[] a,float[] b){
        double cost=0;int matched=0;
        for(int s=0;s<2;s++){
            int start=s*64;boolean ap=a[start]==1,bp=b[start]==1;
            if(!ap&&!bp)continue;
            if(ap!=bp){cost+=1.25;matched++;continue;}
            double ss=0;for(int j=1;j<64;j++){double d=a[start+j]-b[start+j];ss+=d*d*(j%3==0?.45:1);}
            cost+=Math.sqrt(ss/63.0);matched++;
        }
        return matched==0?1.25:cost/matched;
    }
    public static double distance(float[][] a,float[][] b){return distance(a,b,false);}
    private static double starterFrameDistance(float[] a,float[] b){
        double cost=0;int matched=0;
        for(int s=0;s<2;s++){int start=s*64;boolean ap=a[start]==1,bp=b[start]==1;if(!ap&&!bp)continue;if(ap!=bp){cost+=.6;matched++;continue;}
            double shape=0,motion=0;for(int k=0;k<21;k++)for(int axis=0;axis<3;axis++){int j=start+1+k*3+axis;double d=(a[j]-a[start+1+axis])-(b[j]-b[start+1+axis]);double w=axis==2?.45:1;shape+=w*d*d;}
            for(int axis=0;axis<3;axis++){double d=a[start+1+axis]-b[start+1+axis];motion+=(axis==2?.45:1)*d*d;}
            cost+=.8*Math.sqrt(shape/63.0)+.2*Math.sqrt(motion/3.0);matched++;}
        return matched==0?.6:cost/matched;
    }
    public static double starterDistance(float[][] a,float[][] b){return distance(a,b,true);}
    private static double distance(float[][] a,float[][] b,boolean starter){
        if(!validSequence(a)||!validSequence(b))return Double.POSITIVE_INFINITY;
        int n=STEPS;double[][] dp=new double[n+1][n+1];for(double[] row:dp)Arrays.fill(row,Double.POSITIVE_INFINITY);
        dp[0][0]=0;
        for(int i=1;i<=n;i++)for(int j=Math.max(1,i-3);j<=Math.min(n,i+3);j++){
            double x=starter?starterFrameDistance(a[i-1],b[j-1]):frameDistance(a[i-1],b[j-1]);dp[i][j]=Math.min(dp[i-1][j-1]+2*x,Math.min(dp[i-1][j]+x+.04,dp[i][j-1]+x+.04));
        }
        return dp[n][n]/(2*n);
    }
    public static Match classify(float[][] captured,List<Sample> examples){
        ArrayList<Sample> personal=new ArrayList<>(), starter=new ArrayList<>();
        if(examples!=null)for(Sample e:examples)if(e!=null)(e.starter?starter:personal).add(e);
        Match p=classifyMetric(captured,personal,false),s=classifyMetric(captured,starter,true);
        if(p.accepted()&&s.accepted()&&!p.label.equalsIgnoreCase(s.label))return new Match(null,Math.min(p.distance,s.distance),0,"Starter and personal examples disagree. Repeat or type the label.");
        if(p.accepted())return p;if(s.accepted())return s;
        return starter.isEmpty()?p:s;
    }
    /** Conservative decision for auto capture: compare other known labels and
     * unfamiliar-sign references as alternatives; never output an unknown label. */
    public static Match classifyGuarded(float[][] captured,List<Sample> selected,List<Sample> all,List<Sample> unknown){
        Match match=classify(captured,selected);
        if(!match.accepted())return match;
        // Only compare globally calibrated starter distances for a starter label.
        double best=Double.POSITIVE_INFINITY,second=Double.POSITIVE_INFINITY;
        if(selected!=null)for(Sample s:selected)if(s!=null&&s.starter&&s.label.equalsIgnoreCase(match.label)&&validSequence(s.sequence)){
            double d=starterDistance(captured,s.sequence);if(d<best){second=best;best=d;}else if(d<second)second=d;
        }
        if(!Double.isFinite(second))return match;
        double candidate=(best+second)/2;
        double nearest=Double.POSITIVE_INFINITY;
        if(all!=null)for(Sample s:all)if(s!=null&&s.starter&&!s.label.equalsIgnoreCase(match.label)&&validSequence(s.sequence))
            nearest=Math.min(nearest,starterDistance(captured,s.sequence));
        if(unknown!=null)for(Sample s:unknown)if(s!=null&&validSequence(s.sequence))
            nearest=Math.min(nearest,starterDistance(captured,s.sequence));
        if(nearest-candidate<.025)return new Match(null,candidate,nearest-candidate,"Another known or unfamiliar sign is too similar. Repeat or type the word.");
        return match;
    }
    private static Match classifyMetric(float[][] captured,List<Sample> examples,boolean starter){
        if(!validSequence(captured))return new Match(null,Double.NaN,0,"Keep your hands visible and record again.");
        Map<String,List<Double>> per=new TreeMap<>();
        if(examples!=null)for(Sample e:examples)if(e!=null&&e.label!=null&&validSequence(e.sequence))per.computeIfAbsent(e.label,k->new ArrayList<>()).add(distance(captured,e.sequence,starter));
        ArrayList<Map.Entry<String,Double>> ranked=new ArrayList<>();
        for(Map.Entry<String,List<Double>> entry:per.entrySet())if(entry.getValue().size()>=MIN_EXAMPLES){List<Double> v=entry.getValue();Collections.sort(v);ranked.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(),(v.get(0)+v.get(1))/2));}
        ranked.sort(Comparator.comparingDouble(Map.Entry::getValue));
        if(ranked.isEmpty())return new Match(null,Double.NaN,0,"Teach at least 3 examples of a sign first.");
        double d=ranked.get(0).getValue(), margin=ranked.size()>1?ranked.get(1).getValue()-d:Double.POSITIVE_INFINITY;
        if(d>MAX_DISTANCE)return new Match(null,d,margin,"No close match. Try again or teach this sign.");
        if(margin<(starter?.045:MIN_MARGIN))return new Match(null,d,margin,"Ambiguous sign. Please repeat or type the word.");
        return new Match(ranked.get(0).getKey(),d,margin,"Review the suggested label before speaking.");
    }
}
