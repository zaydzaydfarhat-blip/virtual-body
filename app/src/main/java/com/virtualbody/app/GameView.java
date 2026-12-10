package com.virtualbody.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends View {
 private static class Fruit {float x,y,r,s;int c;Fruit(float x,float y,float r,float s,int c){this.x=x;this.y=y;this.r=r;this.s=s;this.c=c;}}
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final List<Fruit> fruits=new ArrayList<>();
 private final Random random=new Random();
 private float[][] body=new float[13][];
 private float[][][] hands=new float[0][][]; private boolean handPinch=false;
 private final float[] lastX={-1,-1,-1,-1},lastY={-1,-1,-1,-1};
 private int score=0;private long lastSpawn=0;private boolean fruitMode=false;
 private final int[] colors={0xffff5252,0xffffca28,0xff66bb6a,0xff42a5f5};
 private static final int[][] BONES={{0,1},{0,2},{1,3},{3,5},{2,4},{4,6},{1,2},{1,7},{2,8},{7,8},{7,9},{9,11},{8,10},{10,12}};
 private static final int[] CURSOR_POINTS={5,6,11,12};
 private static final int[] CURSOR_COLORS={0xff57e3ff,0xffff83bd,0xffa5f36b,0xffffc66e};
 public GameView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
 public void setFruitMode(boolean enabled){fruitMode=enabled;}
 public void updateTracking(float[][] points){body=points;postInvalidate();}
 public void updateHands(float[][][] points,boolean pinch){hands=points==null?new float[0][][]:points;handPinch=pinch;postInvalidate();}
 public void updateGyro(float x,float y,float z){/* Gyro data reserved for a future calibrated pointer mode. */}
 @Override protected void onDraw(Canvas canvas){
  super.onDraw(canvas);float w=getWidth(),h=getHeight();long now=System.currentTimeMillis();
  if(fruitMode){
   if(now-lastSpawn>1100){fruits.add(new Fruit(w*(.15f+random.nextFloat()*.7f),h+35,24+random.nextInt(12),4+random.nextFloat()*3,colors[random.nextInt(colors.length)]));lastSpawn=now;}
   for(Fruit f:fruits){f.y-=f.s;paint.setColor(f.c);canvas.drawCircle(f.x,f.y,f.r,paint);paint.setColor(0x88ffffff);canvas.drawCircle(f.x-f.r*.25f,f.y-f.r*.25f,f.r*.17f,paint);}
  }
  drawBody(canvas);
  drawHands(canvas);
  for(int i=0;i<CURSOR_POINTS.length;i++)drawCursor(canvas,i,point(CURSOR_POINTS[i]));
  if(fruitMode){
   Iterator<Fruit> it=fruits.iterator();while(it.hasNext())if(it.next().y < -40)it.remove();
   paint.setColor(ColorWhite());paint.setTextSize(28);paint.setFakeBoldText(true);canvas.drawText("FRUIT CUT",24,h-25,paint);
   paint.setTextSize(20);canvas.drawText("Score: "+score,24,h-54,paint);paint.setFakeBoldText(false);
   paint.setTextSize(14);canvas.drawText("Move your hands OR feet through fruit",24,35,paint);
   postInvalidateDelayed(16);
  }else{
   paint.setColor(0xeeffffff);paint.setTextSize(18);paint.setFakeBoldText(true);canvas.drawText("BODY POINTERS",24,84,paint);
   paint.setFakeBoldText(false);paint.setTextSize(13);canvas.drawText("Cyan / pink = hands     Green / gold = feet",24,106,paint);
  }
 }
 private void drawHands(Canvas canvas){
  for(int h=0;h<hands.length;h++){float[][] hand=hands[h];if(hand==null||hand.length<21)continue;
   float tx=hand[4][0]*getWidth(),ty=hand[4][1]*getHeight();float ix=hand[8][0]*getWidth(),iy=hand[8][1]*getHeight();
   paint.setColor(h==0?0xff00e5ff:0xffff80ab);paint.setStrokeWidth(5);canvas.drawLine(tx,ty,ix,iy,paint);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);canvas.drawCircle(ix,iy,handPinch?25:17,paint);paint.setStyle(Paint.Style.FILL);canvas.drawCircle(ix,iy,7,paint);
   paint.setTextSize(17);paint.setFakeBoldText(true);canvas.drawText(handPinch?"PINCH":"HAND "+(h+1),ix+18,iy-18,paint);paint.setFakeBoldText(false);
  }
 }
 private int ColorWhite(){return 0xffffffff;}
 private float[] point(int index){return body!=null&&index<body.length?body[index]:null;}
 private void drawBody(Canvas canvas){
  if(body==null)return;
  paint.setStrokeWidth(5);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xff00e5ff);
  for(int[] bone:BONES){float[] a=point(bone[0]),b=point(bone[1]);if(a!=null&&b!=null)canvas.drawLine(a[0]*getWidth(),a[1]*getHeight(),b[0]*getWidth(),b[1]*getHeight(),paint);}
  for(int i=0;i<body.length;i++){float[] p=body[i];if(p!=null){paint.setColor(i==5||i==6?0xffff80ab:0xffe1f5fe);canvas.drawCircle(p[0]*getWidth(),p[1]*getHeight(),i==5||i==6?9:6,paint);}}
 }
 private void drawCursor(Canvas canvas,int slot,float[] target){
  if(target==null){lastX[slot]=-1;lastY[slot]=-1;return;}
  float x=target[0]*getWidth(),y=target[1]*getHeight();
  if(fruitMode&&lastX[slot]>=0){
   paint.setColor(CURSOR_COLORS[slot]);paint.setStrokeWidth(slot<2?7:5);
   canvas.drawLine(lastX[slot],lastY[slot],x,y,paint);
   for(Fruit f:fruits){float dx=f.x-x,dy=f.y-y;if(dx*dx+dy*dy<(f.r+16)*(f.r+16)){f.y=-1000;score++;}}
  }
  lastX[slot]=x;lastY[slot]=y;
  paint.setColor(CURSOR_COLORS[slot]);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);
  canvas.drawCircle(x,y,18,paint);paint.setStyle(Paint.Style.FILL);canvas.drawCircle(x,y,5,paint);
 }
}