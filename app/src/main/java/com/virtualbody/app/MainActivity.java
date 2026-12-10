package com.virtualbody.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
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
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseLandmark;
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
 private static final int CAMERA_REQUEST=41;
 private FrameLayout root;
 private PreviewView previewView;
 private GameView gameView;
 private TextView statusView;
 private WebView browser;
 private EditText addressBar;
 private ProgressBar browserProgress;
 private ExecutorService cameraExecutor;
 private PoseDetector poseDetector;
 private HandTrackingEngine handTracker;
 private ProcessCameraProvider cameraProvider;
 private SensorManager sensorManager;
 private Sensor gyro;
 private boolean tracking=false;
 private boolean fruitMode=false;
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
  transformFactory.setUsingCropRect(true);
  transformFactory.setUsingRotationDegrees(true);
  showHome();
 }

 private TextView text(String value,int size,int color){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;
 }
 private Button button(String label,int color){
  Button b=new Button(this);b.setText(label);b.setTextColor(Color.WHITE);
  b.setAllCaps(false);b.setTextSize(15);
  b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
  return b;
 }
 private LinearLayout pageBase(){
  LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);
  p.setPadding(24,20,24,24);p.setBackgroundColor(0xff101522);return p;
 }
 private void heading(LinearLayout page,String eyebrow,String title,String subtitle){
  TextView e=text(eyebrow,12,0xff9ba8ff);e.setTypeface(null,Typeface.BOLD);page.addView(e);
  TextView t=text(title,30,Color.WHITE);t.setTypeface(null,Typeface.BOLD);
  LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=8;page.addView(t,tp);
  TextView s=text(subtitle,15,0xffb8c0d4);
  LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=8;page.addView(s,sp);
 }
 private void addSectionLabel(LinearLayout page,String label){
  TextView t=text(label,13,0xff8be9fd);t.setTypeface(null,Typeface.BOLD);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=22;lp.bottomMargin=8;page.addView(t,lp);
 }
 private Button tile(GridLayout grid,String icon,String title,String description,int color,Runnable action){
  LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
  card.setPadding(16,16,14,16);card.setBackgroundColor(color);
  TextView glyph=text(icon,30,Color.WHITE);
  TextView name=text(title,17,Color.WHITE);name.setTypeface(null,Typeface.BOLD);
  TextView desc=text(description,12,0xffc2cbe0);
  card.addView(glyph);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=10;card.addView(name,np);
  LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2);dp.topMargin=5;card.addView(desc,dp);
  card.setOnClickListener(v->action.run());
  GridLayout.LayoutParams gp=new GridLayout.LayoutParams();gp.width=0;gp.height=-2;gp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);gp.setMargins(5,5,5,5);
  grid.addView(card,gp);return null;
 }
 private GridLayout tileGrid(){
  GridLayout g=new GridLayout(this);g.setColumnCount(2);g.setUseDefaultMargins(false);return g;
 }
 private void showHome(){
  tracking=false;
  if(handTracker!=null){handTracker.close();handTracker=null;}
  if(cameraProvider!=null)cameraProvider.unbindAll();
  if(browser!=null){browser.onPause();browser.destroy();browser=null;}
  BodySpace3DView scene=new BodySpace3DView(this);
  FrameLayout sceneRoot=new FrameLayout(this);sceneRoot.addView(scene,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout page=pageBase();page.setBackgroundColor(Color.TRANSPARENT);page.setPadding(20,14,20,14);sceneRoot.addView(page,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout brandRow=new LinearLayout(this);brandRow.setGravity(Gravity.CENTER_VERTICAL);
  TextView logo=text("◉",28,0xff8be9fd);brandRow.addView(logo);
  TextView brand=text("  VIRTUAL BODY",14,0xffcbd3ff);brand.setTypeface(null,Typeface.BOLD);brandRow.addView(brand);
  TextView badge=text("  BETA",10,0xff8be9fd);brandRow.addView(badge);page.addView(brandRow);
  heading(page,"YOUR PERSONAL PLAY SPACE","Welcome to Body Space","Move, explore and play. Your MatePad becomes a motion-powered space for apps and experiences.");
  Button start=button("▶   ENTER BODY SPACE",0xff5865f2);
  LinearLayout.LayoutParams startP=new LinearLayout.LayoutParams(-1,58);startP.topMargin=20;page.addView(start,startP);
  start.setOnClickListener(v->beginTracking(false));
  addSectionLabel(page,"EXPLORE");
  GridLayout grid=tileGrid();
  tile(grid,"🧍","Body Tracking","Hands, feet and full skeleton",0xff263b58,()->beginTracking(false));
  tile(grid,"🌐","Web Browser","Browse websites inside Virtual Body",0xff293451,()->showBrowser("https://www.google.com"));
  tile(grid,"🍉","Fruit Cut","Slice fruit with hand and foot pointers",0xff49324a,()->beginTracking(true));
  tile(grid,"🎮","Game Library","Open the games currently available",0xff28483f,()->showLibrary());
  tile(grid,"🧭","Explore","Discover the features in Body Space",0xff3c3b58,()->showExplore());
  tile(grid,"⚙️","Settings","Camera, motion and app information",0xff394354,()->showSettings());
  page.addView(grid);
  addSectionLabel(page,"QUICK STATUS");
  TextView status=text("CAMERA  •  Starts when you enter Body Space\nGYROSCOPE  •  "+(gyro==null?"Not available on this device":"Available")+"\nBROWSER  •  Built-in web view",13,0xffaebbd0);
  status.setPadding(16,14,16,14);status.setBackgroundColor(0xff1b2638);page.addView(status);
  TextView foot=text("Virtual Body is an experimental motion playground. Tracking works while body landmarks are visible to the camera.",12,0xff7f8ba2);
  LinearLayout.LayoutParams footP=new LinearLayout.LayoutParams(-1,-2);footP.topMargin=20;page.addView(foot,footP);
  scene.setListener(tile->{switch(tile){case 0:beginTracking(false);break;case 1:showBrowser("https://www.google.com");break;case 2:beginTracking(true);break;case 3:showLibrary();break;case 4:showExplore();break;case 5:showSettings();break;}});
  setContentView(sceneRoot);
 }
 private void showLibrary(){
  ScrollView scroll=new ScrollView(this);LinearLayout page=pageBase();scroll.addView(page);
  page.addView(navBar("GAME LIBRARY"));
  heading(page,"PLAY","Your Library","Choose an experience. More games can be added as they are built and tested.");
  Button fruit=button("🍉   Fruit Cut",0xff5865f2);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,58);p.topMargin=22;page.addView(fruit,p);fruit.setOnClickListener(v->beginTracking(true));
  TextView coming=text("COMING NEXT\n\n• Pointer playground\n• Body movement challenges\n• More lightweight mini-games",15,0xffbdc8dc);coming.setPadding(16,18,16,18);coming.setBackgroundColor(0xff1b2638);
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=14;page.addView(coming,cp);
  setContentView(scroll);
 }
 private void showExplore(){
  LinearLayout page=pageBase();page.addView(navBar("EXPLORE"));
  heading(page,"BODY SPACE","Move beyond games","Virtual Body is designed as a small motion-controlled environment, not just a Fruit Cut launcher.");
  String[] rows={"🧍  Body Tracking  — follow visible body landmarks","🖐️  Hand Pointers  — left and right wrist cursors","🦶  Foot Pointers  — left and right ankle cursors","🌐  Web Browser  — visit websites without leaving the app","🎮  Game Library  — launch available motion games"};
  for(String row:rows){TextView t=text(row,15,Color.WHITE);t.setPadding(14,16,14,16);t.setBackgroundColor(0xff1b2638);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=9;page.addView(t,p);}
  setContentView(page);
 }
 private void showSettings(){
  LinearLayout page=pageBase();page.addView(navBar("SETTINGS"));
  heading(page,"PREFERENCES","Settings & information","Simple controls and device information for this experimental build.");
  TextView info=text("DEVICE SENSORS\nGyroscope: "+(gyro==null?"Not detected":"Available")+
   "\n\nCAMERA PRIVACY\nThe camera is used for live body tracking while Body Space is open. The app does not need an account.\n\nTRACKING LIMITS\nThe camera must see your body. This build tracks wrists and ankles as pointers; it does not yet track individual fingers.\n\nBUILD STATUS\nThe current library contains Fruit Cut. A large collection of games is a future goal, not included yet.",14,0xffc5cee0);
  info.setPadding(18,18,18,18);info.setBackgroundColor(0xff1b2638);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=20;page.addView(info,p);
  setContentView(page);
 }
 private LinearLayout navBar(String section){
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  Button back=button("‹ Home",0xff26334b);row.addView(back,new LinearLayout.LayoutParams(-2,44));back.setOnClickListener(v->showHome());
  TextView label=text("   "+section,12,0xff9ba8ff);label.setTypeface(null,Typeface.BOLD);row.addView(label);
  return row;
 }
 private void beginTracking(boolean playFruit){
  fruitMode=playFruit;
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)showTracking();
  else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},CAMERA_REQUEST);
 }
 private void showTracking(){
  tracking=true;
  try{handTracker=new HandTrackingEngine(this);}catch(Exception e){handTracker=null;}root=new FrameLayout(this);root.setBackgroundColor(0xff101827);
  previewView=new PreviewView(this);previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
  root.addView(previewView,new FrameLayout.LayoutParams(-1,-1));
  gameView=new GameView(this);gameView.setFruitMode(fruitMode);root.addView(gameView,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(10,4,10,4);top.setBackgroundColor(0xbb101522);
  Button back=button("‹ Home",0xff26334b);top.addView(back,new LinearLayout.LayoutParams(-2,44));back.setOnClickListener(v->showHome());
  statusView=text("Starting camera…",13,Color.WHITE);statusView.setPadding(12,8,8,8);top.addView(statusView,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(top,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));setContentView(root);startCamera();
 }
 private void showBrowser(String initialUrl){
  tracking=false;if(cameraProvider!=null)cameraProvider.unbindAll();
  LinearLayout page=pageBase();page.setPadding(12,10,12,8);
  LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);
  Button home=button("⌂",0xff26334b);toolbar.addView(home,new LinearLayout.LayoutParams(48,48));home.setOnClickListener(v->showHome());
  addressBar=new EditText(this);addressBar.setSingleLine(true);addressBar.setTextColor(Color.WHITE);addressBar.setHintTextColor(0xff9aa6bc);addressBar.setHint("Search or enter website");addressBar.setTextSize(14);addressBar.setImeOptions(EditorInfo.IME_ACTION_GO);addressBar.setPadding(12,0,12,0);addressBar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff8291b2));
  LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,48,1);ap.setMargins(8,0,8,0);toolbar.addView(addressBar,ap);
  Button go=button("GO",0xff5865f2);toolbar.addView(go,new LinearLayout.LayoutParams(58,48));
  page.addView(toolbar);
  browserProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);browserProgress.setMax(100);browserProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff8be9fd));page.addView(browserProgress,new LinearLayout.LayoutParams(-1,3));
  browser=new WebView(this);browser.setBackgroundColor(Color.WHITE);
  browser.getSettings().setJavaScriptEnabled(true);browser.getSettings().setDomStorageEnabled(true);browser.getSettings().setSafeBrowsingEnabled(true);
  browser.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return false;}
   @Override public void onPageFinished(WebView view,String url){if(addressBar!=null)addressBar.setText(url);}
  });
  browser.setWebChromeClient(new WebChromeClient(){@Override public void onProgressChanged(WebView view,int progress){if(browserProgress!=null)browserProgress.setProgress(progress);}});
  page.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout bottom=new LinearLayout(this);bottom.setGravity(Gravity.CENTER);
  Button back=button("←",0xff26334b),forward=button("→",0xff26334b),refresh=button("↻",0xff26334b);
  bottom.addView(back,new LinearLayout.LayoutParams(0,46,1));bottom.addView(forward,new LinearLayout.LayoutParams(0,46,1));bottom.addView(refresh,new LinearLayout.LayoutParams(0,46,1));page.addView(bottom);
  back.setOnClickListener(v->{if(browser!=null&&browser.canGoBack())browser.goBack();});
  forward.setOnClickListener(v->{if(browser!=null&&browser.canGoForward())browser.goForward();});
  refresh.setOnClickListener(v->{if(browser!=null)browser.reload();});
  Runnable load=()->loadAddress(addressBar.getText().toString());
  go.setOnClickListener(v->load.run());addressBar.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_GO){load.run();return true;}return false;});
  setContentView(page);browser.loadUrl(initialUrl);
 }
 private void loadAddress(String raw){
  if(raw==null||raw.trim().isEmpty())return;
  String value=raw.trim();String url;
  if(value.matches("(?i)^https?://.*"))url=value;
  else if(value.contains(" ")||!value.contains("."))url="https://www.google.com/search?q="+Uri.encode(value);
  else url="https://"+value;
  browser.loadUrl(url);
 }
 @Override public void onBackPressed(){
  if(browser!=null&&browser.canGoBack()){browser.goBack();return;}
  if(tracking||browser!=null){if(browser!=null){browser.onPause();browser.destroy();browser=null;}showHome();}
  else super.onBackPressed();
 }
 private void startCamera(){
  ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
  future.addListener(()->{try{
   if(!tracking)return;cameraProvider=future.get();
   Preview preview=new Preview.Builder().build();preview.setSurfaceProvider(previewView.getSurfaceProvider());
   ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
   analysis.setAnalyzer(cameraExecutor,imageProxy->{
    android.media.Image media=imageProxy.getImage();if(media==null){imageProxy.close();return;}
    if(handTracker!=null){try{handTracker.detect(media,imageProxy.getImageInfo().getRotationDegrees(),(handPoints,pinch)->runOnUiThread(()->{if(tracking&&gameView!=null)gameView.updateHands(handPoints,pinch);}));}catch(Exception handError){runOnUiThread(()->{if(tracking&&statusView!=null)statusView.setText("Hand tracking error: "+handError.getMessage());});}}
    InputImage input=InputImage.fromMediaImage(media,imageProxy.getImageInfo().getRotationDegrees());
    OutputTransform imageTransform=transformFactory.getOutputTransform(imageProxy);
    poseDetector.process(input).addOnSuccessListener(pose->onPose(pose,imageTransform))
     .addOnFailureListener(err->{if(tracking)runOnUiThread(()->{if(statusView!=null)statusView.setText("Tracking error: "+err.getMessage());});})
     .addOnCompleteListener(task->imageProxy.close());
   });
   cameraProvider.unbindAll();cameraProvider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,preview,analysis);
   runOnUiThread(()->{if(statusView!=null)statusView.setText("Show your full body to the camera");});
  }catch(Exception e){runOnUiThread(()->{if(statusView!=null)statusView.setText("Camera error: "+e.getMessage());});}},ContextCompat.getMainExecutor(this));
 }
 private void onPose(com.google.mlkit.vision.pose.Pose pose,OutputTransform imageTransform){
  if(!tracking)return;runOnUiThread(()->{
   if(!tracking||previewView==null||gameView==null)return;
   OutputTransform viewTransform=previewView.getOutputTransform();if(viewTransform==null||imageTransform==null)return;
   CoordinateTransform transform=new CoordinateTransform(imageTransform,viewTransform);
   int[] ids={PoseLandmark.NOSE,PoseLandmark.LEFT_SHOULDER,PoseLandmark.RIGHT_SHOULDER,PoseLandmark.LEFT_ELBOW,PoseLandmark.RIGHT_ELBOW,PoseLandmark.LEFT_WRIST,PoseLandmark.RIGHT_WRIST,PoseLandmark.LEFT_HIP,PoseLandmark.RIGHT_HIP,PoseLandmark.LEFT_KNEE,PoseLandmark.RIGHT_KNEE,PoseLandmark.LEFT_ANKLE,PoseLandmark.RIGHT_ANKLE};
   float[][] points=new float[ids.length][];
   for(int i=0;i<ids.length;i++){PoseLandmark lm=pose.getPoseLandmark(ids[i]);if(lm!=null&&lm.getInFrameLikelihood()>0.45f){float[] xy={lm.getPosition().x,lm.getPosition().y};transform.mapPoints(xy);points[i]=new float[]{xy[0]/Math.max(1f,previewView.getWidth()),xy[1]/Math.max(1f,previewView.getHeight())};}}
   gameView.updateTracking(points);boolean feet=points[11]!=null&&points[12]!=null;boolean hands=points[5]!=null&&points[6]!=null;
   statusView.setText((hands?"Wrists ✓":"Wrists —")+"   "+(feet?"Feet ✓":"Feet —")+"   "+(handTracker!=null?"21-point hand tracking":"Hand model unavailable"));
  });
 }
 @Override public void onSensorChanged(SensorEvent e){if(e.sensor.getType()==Sensor.TYPE_GYROSCOPE&&gameView!=null)gameView.updateGyro(e.values[0],e.values[1],e.values[2]);}
 @Override public void onAccuracyChanged(Sensor s,int a){}
 @Override protected void onResume(){super.onResume();if(gyro!=null)sensorManager.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME);if(browser!=null)browser.onResume();}
 @Override protected void onPause(){super.onPause();sensorManager.unregisterListener(this);if(browser!=null)browser.onPause();}
 @Override public void onRequestPermissionsResult(int request,@NonNull String[] permissions,@NonNull int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==CAMERA_REQUEST&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)showTracking();else if(request==CAMERA_REQUEST)showHome();}
 @Override protected void onDestroy(){super.onDestroy();if(poseDetector!=null)poseDetector.close();if(cameraExecutor!=null)cameraExecutor.shutdown();if(browser!=null)browser.destroy();}
}