package com.virtualbody.app;
import android.content.Context;
import android.media.Image;
import com.google.mediapipe.framework.image.MediaImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.ImageProcessingOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import java.io.Closeable;

/** Live camera hand tracking: 21 landmarks for each detected hand. */
public final class HandTrackingEngine implements Closeable {
 public interface Listener { void onHands(float[][][] landmarks, boolean pinch); }
 private final HandLandmarker landmarker;
 public HandTrackingEngine(Context context) throws Exception {
  BaseOptions base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
  HandLandmarker.HandLandmarkerOptions options=HandLandmarker.HandLandmarkerOptions.builder()
   .setBaseOptions(base).setRunningMode(RunningMode.IMAGE).setNumHands(2)
   .setMinHandDetectionConfidence(.5f).setMinHandPresenceConfidence(.5f)
   .setMinTrackingConfidence(.5f).build();
  landmarker=HandLandmarker.createFromOptions(context,options);
 }
 public void detect(Image mediaImage,int rotation,Listener listener) {
  MPImage image=new MediaImageBuilder(mediaImage).build();
  ImageProcessingOptions processing=ImageProcessingOptions.builder().setRotationDegrees(rotation).build();
  HandLandmarkerResult result=landmarker.detect(image,processing);
  int count=Math.min(2,result.landmarks().size());
  float[][][] hands=new float[count][21][3]; boolean pinch=false;
  for(int h=0;h<count;h++){
   for(int i=0;i<21;i++){var p=result.landmarks().get(h).get(i);hands[h][i]=new float[]{p.x(),p.y(),p.z()};}
   var lm=result.landmarks().get(h);
   float dx=lm.get(4).x()-lm.get(8).x(),dy=lm.get(4).y()-lm.get(8).y();
   if((float)Math.sqrt(dx*dx+dy*dy)<.065f)pinch=true;
  }
  listener.onHands(hands,pinch);
 }
 @Override public void close(){landmarker.close();}
}