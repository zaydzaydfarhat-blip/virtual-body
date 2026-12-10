package com.virtualbody.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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
 private FrameLayout root; private PreviewView previewView; private GameView gameView; private TextView statusView;
 private ExecutorService cameraExecutor; private PoseDetector poseDetector; private ProcessCameraProvider cameraProvider;
 private SensorManager sensorManager; private Sensor gyro; private boolean tracking=false; private boolean fruitMode=false;
 private final ImageProxyTransformFactory transformFactory=new ImageProxyTransformFactory();

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  cameraExecutor=Executors.newSingleThreadExecutor();
  sensorManager=(SensorManager)getSystemService(SENSOR_SERVICE);
  gyro=sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
  AccuratePoseDetectorOptions options=new AccuratePoseDetectorOptions.Builder()
   .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
   .setPreferredHardwareConfigs(AccuratePoseDetectorOptions.CPU).build();
  poseDetector=PoseDetection.getClient(options);
  transformFactory.setUsingCropRect(true); transformFactory.setUsingRotationDegrees(true);
  showHome();
 }

 private TextView text(String value,int size,int color){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;
 }
 private Button actionButton(String label){
  Button b=new Button(this);b.setText(label);b.setTextColor(Color.WHITE);
  b.setAllCaps(false);b.setTextSize(16);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff5865f2));
  return b;
 }
 private void showHome(){
  tracking=false;
  if(cameraProvider!=null)cameraProvider.unbindAll();
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
  page.setPadding(34,22,34,18);page.setBackgroundColor(0xff101522);
  TextView brand=text("VIRTUAL BODY",15,0xffaab4ff);brand.setTypeface(null,Typeface.BOLD);
  page.addView(brand);
  TextView title=text("Your body is the controller.",34,Color.WHITE);title.setTypeface(null,Typeface.BOLD);
  LinearLayout.LayoutParams titleP=new LinearLayout.LayoutParams(-1,-2);titleP.topMargin=20;page.addView(title,titleP);
  TextView subtitle=text("A camera-powered play space. Move naturally and see your body become the pointer.",16,0xffb8c0d4);
  LinearLayout.LayoutParams subP=new LinearLayout.LayoutParams(-1,-2);subP.topMargin=10;page.addView(subtitle,subP);
  TextView feature=text("BODY SPACE     •     HANDS + FEET     •     GYROSCOPE",12,0xff8be9fd);
  LinearLayout.LayoutParams featureP=new LinearLayout.LayoutParams(-1,-2);featureP.topMargin=22;page.addView(feature,featureP);
  Button body=actionButton("Enter Body Space  →");
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,58);bp.topMargin=24;page.addView(body,bp);
  body.setOnClickListener(v->beginTracking(false));
  Button fruit=actionButton("Play Fruit Cut");
  fruit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff26334b));
  LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,54);fp.topMargin=12;page.addView(fruit,fp);
  fruit.setOnClickListener(v->beginTracking(true));
  LinearLayout cards=new LinearLayout(this);cards.setOrientation(LinearLayout.HORIZONTAL);
  String[] names={"HAND POINTER","FOOT POINTER","FULL SKELETON"};
  String[] details={"Both wrists","Both ankles","13 body points"};
  for(int i=0;i<3;i++){
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
   card.setPadding(12,14,8,12);card.setBackgroundColor(0xff1b2638);
   TextView n=text(names[i],11,0xff8be9fd);n.setTypeface(null,Typeface.BOLD);
   TextView d=text(details[i],13,Color.WHITE);
   card.addView(n);card.addView(d);
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(0,20,8,0);cards.addView(card,cp);
  }
  page.addView(cards);
  TextView note=text("Tip: place the tablet far enough away to keep your head, hands and feet inside the camera view. This is an in-app pointer, not Android-wide cursor control.",13,0xff8d98ad);
  LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=20;page.addView(note,np);
  setContentView(page);
 }

 private void beginTracking(boolean playFruit){
  fruitMode=playFruit;
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)showTracking();
  else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},CAMERA_REQUEST);
 }
 private void showTracking(){
  tracking=true;
  root=new FrameLayout(this);root.setBackgroundColor(0xff101827);
  previewView=new PreviewView(this);previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
  root.addView(previewView,new FrameLayout.LayoutParams(-1,-1));
  gameView=new GameView(this);gameView.setFruitMode(fruitMode);
  root.addView(gameView,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);
  top.setPadding(10,4,10,4);top.setBackgroundColor(0xbb101522);
  Button back=actionButton("‹ Home");back.setTextSize(13);back.setMinHeight(42);back.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff26334b));
  top.addView(back,new LinearLayout.LayoutParams(-2,44));back.setOnClickListener(v->showHome());
  statusView=text("Starting camera…",13,Color.WHITE);statusView.setPadding(12,8,8,8);
  top.addView(statusView,new LinearLayout.LayoutParams(0,-2,1));
  FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);root.addView(top,tp);
  setContentView(root);startCamera();
 }
 private void startCamera(){
  ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
  future.addListener(()->{try{
   if(!tracking)return;
   cameraProvider=future.get();
   Preview preview=new Preview.Builder().build();preview.setSurfaceProvider(previewView.getSurfaceProvider());
   ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
   analysis.setAnalyzer(cameraExecutor,imageProxy->{
    android.media.Image media=imageProxy.getImage();
    if(media==null){imageProxy.close();return;}
    InputImage input=InputImage.fromMediaImage(media,imageProxy.getImageInfo().getRotationDegrees());
    OutputTransform imageTransform=transformFactory.getOutputTransform(imageProxy);
    poseDetector.process(input).addOnSuccessListener(pose->onPose(pose,imageTransform))
     .addOnFailureListener(err->{if(tracking)runOnUiThread(()->{if(statusView!=null)statusView.setText("Tracking error: "+err.getMessage());});})
     .addOnCompleteListener(task->imageProxy.close());
   });
   cameraProvider.unbindAll();
   cameraProvider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,preview,analysis);
   runOnUiThread(()->{if(statusView!=null)statusView.setText("Show your full body to the camera");});
  }catch(Exception e){runOnUiThread(()->{if(statusView!=null)statusView.setText("Camera error: "+e.getMessage());});}},ContextCompat.getMainExecutor(this));
 }
 private void onPose(Pose pose,OutputTransform imageTransform){
  if(!tracking)return;
  runOnUiThread(()->{
   if(!tracking||previewView==null||gameView==null)return;
   OutputTransform viewTransform=previewView.getOutputTransform();if(viewTransform==null||imageTransform==null)return;
   CoordinateTransform transform=new CoordinateTransform(imageTransform,viewTransform);
   int[] ids={PoseLandmark.NOSE,PoseLandmark.LEFT_SHOULDER,PoseLandmark.RIGHT_SHOULDER,
    PoseLandmark.LEFT_ELBOW,PoseLandmark.RIGHT_ELBOW,PoseLandmark.LEFT_WRIST,PoseLandmark.RIGHT_WRIST,
    PoseLandmark.LEFT_HIP,PoseLandmark.RIGHT_HIP,PoseLandmark.LEFT_KNEE,PoseLandmark.RIGHT_KNEE,
    PoseLandmark.LEFT_ANKLE,PoseLandmark.RIGHT_ANKLE};
   float[][] points=new float[ids.length][];
   for(int i=0;i<ids.length;i++){
    PoseLandmark lm=pose.getPoseLandmark(ids[i]);
    if(lm!=null&&lm.getInFrameLikelihood()>0.45f){
     float[] xy={lm.getPosition().x,lm.getPosition().y};transform.mapPoints(xy);
     points[i]=new float[]{xy[0]/Math.max(1f,previewView.getWidth()),xy[1]/Math.max(1f,previewView.getHeight())};
    }
   }
   gameView.updateTracking(points);
   boolean feet=points[11]!=null&&points[12]!=null;
   boolean hands=points[5]!=null&&points[6]!=null;
   statusView.setText((hands?"Hands ✓":"Hands —")+"   "+(feet?"Feet ✓":"Feet —")+"   "+(gyro==null?"No gyro":"Gyro ready"));
  });
 }
 @Override public void onSensorChanged(SensorEvent e){if(e.sensor.getType()==Sensor.TYPE_GYROSCOPE&&gameView!=null)gameView.updateGyro(e.values[0],e.values[1],e.values[2]);}
 @Override public void onAccuracyChanged(Sensor s,int a){}
 @Override protected void onResume(){super.onResume();if(gyro!=null)sensorManager.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME);}
 @Override protected void onPause(){super.onPause();sensorManager.unregisterListener(this);}
 @Override public void onRequestPermissionsResult(int request,@NonNull String[] permissions,@NonNull int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==CAMERA_REQUEST&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)showTracking();
  else if(request==CAMERA_REQUEST)showHome();
 }
 @Override public void onBackPressed(){if(tracking)showHome();else super.onBackPressed();}
 @Override protected void onDestroy(){super.onDestroy();if(poseDetector!=null)poseDetector.close();if(cameraExecutor!=null)cameraExecutor.shutdown();}
}