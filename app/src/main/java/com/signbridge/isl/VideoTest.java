package com.signbridge.isl;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Offline isolated-sign test from selected footage. Nothing is copied or uploaded. */
final class VideoTest {
    static final String SAMPLE="samples/hello_isl.mp4",THANKS_SAMPLE="samples/thank_you_isl.mp4";
    static final class Result {
        final SignEngine.Match match; final int tracked,total;
        Result(SignEngine.Match match,int tracked,int total){this.match=match;this.tracked=tracked;this.total=total;}
    }
    static Result run(Context context, Uri video, String sampleAsset, List<SignEngine.Sample> examples, List<SignEngine.Sample> all, List<SignEngine.Sample> unknown, boolean strict, BooleanSupplier cancelled) throws Exception {
        MediaMetadataRetriever retriever=new MediaMetadataRetriever();
        HandLandmarker model=null;
        AssetFileDescriptor sample=null;
        try{
            if(video==null){sample=context.getAssets().openFd(THANKS_SAMPLE.equals(sampleAsset)?THANKS_SAMPLE:SAMPLE);retriever.setDataSource(sample.getFileDescriptor(),sample.getStartOffset(),sample.getLength());}
            else retriever.setDataSource(context,video);
            long duration=parse(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION),0);
            long[] times=VideoTestPlan.timestampsUs(duration);
            int width=(int)parse(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH),640);
            int height=(int)parse(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT),480);
            int rotation=(int)parse(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION),0);
            if(rotation==90||rotation==270){int swap=width;width=height;height=swap;}
            if(width<=0||height<=0)throw new IllegalArgumentException("Video dimensions unavailable.");
            double scale=Math.min(1.0,854.0/Math.max(width,height));
            int scaledW=Math.max(2,(int)Math.round(width*scale)), scaledH=Math.max(2,(int)Math.round(height*scale));
            // Match original research extraction: independent IMAGE-mode frames at ~10 fps.
            BaseOptions base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
            HandLandmarker.HandLandmarkerOptions options=HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base).setRunningMode(RunningMode.IMAGE).setNumHands(2)
                .setMinHandDetectionConfidence(.55f).setMinHandPresenceConfidence(.55f).build();
            model=HandLandmarker.createFromOptions(context,options);
            ArrayList<float[]> frames=new ArrayList<>();int tracked=0;
            for(long ts:times){
                if(cancelled.getAsBoolean())throw new InterruptedException("Video test cancelled.");
                Bitmap original=null,bitmap=null,converted=null;float[] frame=SignEngine.emptyFrame();
                try{
                    if(Build.VERSION.SDK_INT>=27)original=retriever.getScaledFrameAtTime(ts,MediaMetadataRetriever.OPTION_CLOSEST,scaledW,scaledH);
                    else original=retriever.getFrameAtTime(ts,MediaMetadataRetriever.OPTION_CLOSEST);
                    if(original!=null){
                        bitmap=original;
                        if(Math.max(original.getWidth(),original.getHeight())>854){
                            double f=854.0/Math.max(original.getWidth(),original.getHeight());
                            bitmap=Bitmap.createScaledBitmap(original,Math.max(2,(int)Math.round(original.getWidth()*f)),Math.max(2,(int)Math.round(original.getHeight()*f)),true);
                        }
                        if(bitmap.getConfig()!=Bitmap.Config.ARGB_8888){converted=bitmap.copy(Bitmap.Config.ARGB_8888,false);if(converted==null)throw new IllegalArgumentException("Unable to convert video frame.");}
                        try(MPImage image=new BitmapImageBuilder(converted!=null?converted:bitmap).build()){
                            HandLandmarkerResult result=model.detect(image);
                            for(int i=0;i<result.landmarks().size()&&i<2;i++){
                                List<NormalizedLandmark> points=result.landmarks().get(i);if(points.size()!=21)continue;
                                String hand=result.handedness().get(i).get(0).categoryName();
                                int slot=hand.equalsIgnoreCase("Left")?0:1;if(Float.isFinite(frame[slot*63]))slot=1-slot;
                                for(int k=0;k<21;k++){NormalizedLandmark p=points.get(k);int j=slot*63+k*3;frame[j]=p.x();frame[j+1]=p.y();frame[j+2]=p.z();}
                            }
                        }
                    }
                }finally{if(converted!=null&&converted!=bitmap)converted.recycle();if(bitmap!=null&&bitmap!=original)bitmap.recycle();if(original!=null)original.recycle();}
                if(SignEngine.validFrame(frame))tracked++;
                frames.add(frame);
            }
            // The same trimming and actual-tracking checks as the live capture.
            float[][] sequence=SignEngine.normalizeCapture(frames);
            return new Result(strict?SignEngine.classifyGuarded(sequence,examples,all,unknown):SignEngine.classify(sequence,examples),tracked,frames.size());
        }finally{
            if(model!=null)model.close();
            try{retriever.release();}catch(Exception ignored){}
            if(sample!=null)try{sample.close();}catch(Exception ignored){}
        }
    }
    private static long parse(String s,long fallback){try{return Long.parseLong(s);}catch(Exception ignored){return fallback;}}
}
