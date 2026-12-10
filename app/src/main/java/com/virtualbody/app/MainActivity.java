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
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.camera.view.transform.CoordinateTransform;
import androidx.camera.view.transform.ImageProxyTransformFactory;
import androidx.camera.view.transform.OutputTransform;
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
 private final ImageProxyTransformFactory transformFactory = new ImageProxyTransformFactory();
 @Override protected void onCreate(Bundle state) {
  super.onCreate(state); cameraExecutor=Executors.newSingleThreadExecutor();
  sensorManager=(SensorManager)getSystemService(SENSOR_SERVICE); gyro=sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
  AccuratePoseDetectorOptions options=new AccuratePoseDetectorOptions.Builder().setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE).setPreferredHardwareConfigs(AccuratePoseDetectorOptions.CPU).build();
  poseDetector=PoseDetection.getClient(options);
  transformFactory.setUsingCropRect(true);
  transformFactory.setUsingRotationDegrees(true);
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
   analysis.setAnalyzer(cameraExecutor,imageProxy->{
    android.media.Image media=imageProxy.getImage();
    if(media==null){imageProxy.close();return;}
    InputImage input=InputImage.fromMediaImage(media,imageProxy.getImageInfo().getRotationDegrees());
    OutputTransform imageTransform=transformFactory.getOutputTransform(imageProxy);
    poseDetector.process(input)
     .addOnSuccessListener(pose->onPose(pose,imageTransform))
     .addOnFailureListener(err->runOnUiThread(()->statusView.setText("Tracking error: "+err.getMessage())))
     .addOnCompleteListener(task->imageProxy.close());
   });
   provider.unbindAll(); provider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,preview,analysis);
   runOnUiThread(()->statusView.setText("VIRTUAL-BODY • Fruit Cut • Stand back so your full body is visible"));
  } catch(Exception e){runOnUiThread(()->statusView.setText("Camera could not start: "+e.getMessage()));}},ContextCompat.getMainExecutor(this));
 }
 private void onPose(Pose pose,OutputTransform imageTransform) {
  runOnUiThread(()->{
   OutputTransform viewTransform=previewView.getOutputTransform();
   if(viewTransform==null||imageTransform==null)return;
   CoordinateTransform transform=new CoordinateTransform(imageTransform,viewTransform);
   int[] ids={
    PoseLandmark.NOSE,
    PoseLandmark.LEFT_SHOULDER,PoseLandmark.RIGHT_SHOULDER,
    PoseLandmark.LEFT_ELBOW,PoseLandmark.RIGHT_ELBOW,
    PoseLandmark.LEFT_WRIST,PoseLandmark.RIGHT_WRIST,
    PoseLandmark.LEFT_HIP,PoseLandmark.RIGHT_HIP,
    PoseLandmark.LEFT_KNEE,PoseLandmark.RIGHT_KNEE,
    PoseLandmark.LEFT_ANKLE,PoseLandmark.RIGHT_ANKLE
   };
   float[][] points=new float[ids.length][];
   for(int i=0;i<ids.length;i++){
    PoseLandmark landmark=pose.getPoseLandmark(ids[i]);
    if(landmark!=null){
     float[] xy={landmark.getPosition().x,landmark.getPosition().y};
     transform.mapPoints(xy);
     points[i]=new float[]{xy[0]/Math.max(1f,previewView.getWidth()),xy[1]/Math.max(1f,previewView.getHeight())};
    }
   }
   boolean body=points[1]!=null&&points[2]!=null&&points[7]!=null&&points[8]!=null;
   gameView.updateTracking(points);
   statusView.setText("VIRTUAL-BODY • Fruit Cut • "+(body?"Body tracked":"Move back; show head to feet")+" • Gyro: "+(gyro==null?"unavailable":"ready"));
  });
 }
 @Override public void onSensorChanged(SensorEvent e){if(e.sensor.getType()==Sensor.TYPE_GYROSCOPE&&gameView!=null)gameView.updateGyro(e.values[0],e.values[1],e.values[2]);}
 @Override public void onAccuracyChanged(Sensor s,int a){}
 @Override protected void onResume(){super.onResume();if(gyro!=null)sensorManager.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME);}
 @Override protected void onPause(){super.onPause();sensorManager.unregisterListener(this);}
 @Override public void onRequestPermissionsResult(int request,@NonNull String[] permissions,@NonNull int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==CAMERA_REQUEST&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();else if(statusView!=null)statusView.setText("Camera permission is needed for body tracking.");}
 @Override protected void onDestroy(){super.onDestroy();if(poseDetector!=null)poseDetector.close();if(cameraExecutor!=null)cameraExecutor.shutdown();}
}