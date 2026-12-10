package com.virtualbody.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import java.io.Closeable;

/** MediaPipe 21-landmark hand tracking. Requires hand_landmarker.task in app/src/main/assets. */
public final class HandTrackingEngine implements Closeable {
 public interface Listener { void onHands(float[][][] landmarks, boolean leftPinch, boolean rightPinch); }
 private final HandLandmarker landmarker;
 public HandTrackingEngine(Context context, Listener listener) throws Exception {
  BaseOptions base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
  HandLandmarker.HandLandmarkerOptions options=HandLandmarker.HandLandmarkerOptions.builder()
   .setBaseOptions(base).setRunningMode(RunningMode.IMAGE).setNumHands(2).setMinHandDetectionConfidence(.55f)
   .setMinHandPresenceConfidence(.5f).setMinTrackingConfidence(.5f).build();
  landmarker=HandLandmarker.createFromOptions(context,options);
 }
 public void detect(Bitmap bitmap, Listener listener) {
  MPImage image=new BitmapImageBuilder(bitmap).build();
  HandLandmarkerResult result=landmarker.detect(image);
  float[][][] hands=new float[result.landmarks().size()][21][3];
  boolean[] pinches=new boolean[2];
  for(int h=0;h<result.landmarks().size();h++){
   for(int i=0;i<21;i++){var p=result.landmarks().get(h).get(i);hands[h][i]=new float[]{p.x(),p.y(),p.z()};}
   var lm=result.landmarks().get(h);
   float dx=lm.get(4).x()-lm.get(8).x(),dy=lm.get(4).y()-lm.get(8).y();
   pinches[Math.min(h,1)]=(float)Math.sqrt(dx*dx+dy*dy)<.065f;
  }
  listener.onHands(hands,pinches[0],pinches[1]);
 }
 public void close(){landmarker.close();}
}
