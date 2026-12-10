package com.virtualbody.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseLandmark;
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
 private static final int CAMERA_REQUEST=41;
 private PreviewView previewView; private GameView gameView; private TextView statusView;
 private ExecutorService cameraExecutor; private PoseDetector poseDetector;
 private SensorManager sensorManager; private Sensor gyro;
 @Override protected void onCreate(Bundle state) {
  super.onCreate(state); cameraExecutor=Executors.newSingleThreadExecutor();
  sensorManager=(SensorManager)getSystemService(SENSOR_SERVICE); gyro=sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
  AccuratePoseDetectorOptions options=new AccuratePoseDetectorOptions.Builder().setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE).setPreferredHardwareConfigs(AccuratePoseDetectorOptions.CPU).build();
  poseDetector=PoseDetection.getClient(options);
  FrameLayout root=new FrameLayout(this); root.setBackgroundColor(Color.rgb(16,24,39));
  previewView=new PreviewView(this); previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
  root.addView(previewView,new FrameLayout.LayoutParams(-1,-1));
  gameView=new GameView(this); root.addView(gameView,new FrameLayout.LayoutParams(-1,-1));
  statusView=new TextView(this); statusView.setTextColor(Color.WHITE); statusView.setTextSize(15); statusView.setPadding(22,14,22,14); statusView.setBackgroundColor(0x99000000); statusView.setText("VIRTUAL-BODY • Fruit Cut • Starting camera…");
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START); root.addView(statusView,p); setContentView(root);
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) startCamera();
  else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},CAMERA_REQUEST);
 }
 private void startCamera() {
  ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
  future.addListener(()->{ try {
   ProcessCameraProvider provider=future.get(); Preview preview=new Preview.Builder().build(); preview.setSurfaceProvider(previewView.getSurfaceProvider());
   ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
   analysis.setAnalyzer(cameraExecutor,imageProxy->{ android.media.Image media=imageProxy.getImage(); if(media==null){imageProxy.close();return;}
    InputImage input=InputImage.fromMediaImage(media,imageProxy.getImageInfo().getRotationDegrees());
    poseDetector.process(input).addOnSuccessListener(pose->onPose(pose,input.getWidth(),input.getHeight()))
     .addOnFailureListener(err->runOnUiThread(()->statusView.setText("Tracking error: "+err.getMessage())))
     .addOnCompleteListener(task->imageProxy.close());
   });
   provider.unbindAll(); provider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,preview,analysis);
   runOnUiThread(()->statusView.setText("VIRTUAL-BODY • Fruit Cut • Show your full body"));
  } catch(Exception e){runOnUiThread(()->statusView.setText("Camera could not start: "+e.getMessage()));}},ContextCompat.getMainExecutor(this));
 }
 private void onPose(Pose pose,int width,int height) {
  float[] lw=point(pose.getPoseLandmark(PoseLandmark.LEFT_WRIST),width,height), rw=point(pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST),width,height);
  float[] la=point(pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE),width,height), ra=point(pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE),width,height);
  boolean body=pose.getPoseLandmark(PoseLandmark.LEFT_HIP)!=null&&pose.getPoseLandmark(PoseLandmark.RIGHT_HIP)!=null;
  runOnUiThread(()->{gameView.updateTracking(lw,rw,la,ra);statusView.setText("VIRTUAL-BODY • Fruit Cut • Body: "+(body?"detected":"find full body")+" • Gyro: "+(gyro==null?"unavailable":"ready"));});
 }
 private float[] point(PoseLandmark p,int w,int h){if(p==null)return null;return new float[]{p.getPosition().x/Math.max(1f,w),p.getPosition().y/Math.max(1f,h)};}
 @Override public void onSensorChanged(SensorEvent e){if(e.sensor.getType()==Sensor.TYPE_GYROSCOPE&&gameView!=null)gameView.updateGyro(e.values[0],e.values[1],e.values[2]);}
 @Override public void onAccuracyChanged(Sensor s,int a){}
 @Override protected void onResume(){super.onResume();if(gyro!=null)sensorManager.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME);}
 @Override protected void onPause(){super.onPause();sensorManager.unregisterListener(this);}
 @Override public void onRequestPermissionsResult(int request,@NonNull String[] permissions,@NonNull int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==CAMERA_REQUEST&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();else if(statusView!=null)statusView.setText("Camera permission is needed for body tracking.");}
 @Override protected void onDestroy(){super.onDestroy();if(poseDetector!=null)poseDetector.close();if(cameraExecutor!=null)cameraExecutor.shutdown();}
}
