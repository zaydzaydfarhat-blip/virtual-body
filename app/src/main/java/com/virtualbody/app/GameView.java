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
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); private final List<Fruit> fruits=new ArrayList<>(); private final Random random=new Random();
 private float[] leftHand,rightHand,leftFoot,rightFoot; private float lx=-1,ly=-1,rx=-1,ry=-1; private int score=0; private long lastSpawn=0;
 private final int[] colors={0xffff5252,0xffffca28,0xff66bb6a,0xff42a5f5};
 public GameView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
 public void updateTracking(float[] lw,float[] rw,float[] la,float[] ra){leftHand=lw;rightHand=rw;leftFoot=la;rightFoot=ra;postInvalidate();}
 public void updateGyro(float x,float y,float z) { }
 @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();long now=System.currentTimeMillis();
  if(now-lastSpawn>1100){fruits.add(new Fruit(w*(.15f+random.nextFloat()*.7f),h+35,24+random.nextInt(12),4+random.nextFloat()*3,colors[random.nextInt(colors.length)]));lastSpawn=now;}
  for(Fruit f:fruits){f.y-=f.s;paint.setColor(f.c);canvas.drawCircle(f.x,f.y,f.r,paint);paint.setColor(0x88ffffff);canvas.drawCircle(f.x-f.r*.25f,f.y-f.r*.25f,f.r*.17f,paint);}
  cut(canvas,leftHand,true);cut(canvas,rightHand,false);
  Iterator<Fruit> it=fruits.iterator();while(it.hasNext())if(it.next().y < -40)it.remove();
  paint.setColor(0xffffffff);paint.setTextSize(29);paint.setFakeBoldText(true);canvas.drawText("FRUIT CUT",26,h-28,paint);paint.setTextSize(21);canvas.drawText("Score: "+score,26,h-58,paint);paint.setFakeBoldText(false);paint.setTextSize(14);canvas.drawText("Move your wrists through the fruit",26,34,paint);postInvalidateDelayed(16);
 }
 private void cut(Canvas canvas,float[] hand,boolean left){if(hand==null)return;float x=hand[0]*getWidth(),y=hand[1]*getHeight();float px=left?lx:rx,py=left?ly:ry;
  paint.setColor(left?0xff80deea:0xffff80ab);paint.setStrokeWidth(7);if(px>=0)canvas.drawLine(px,py,x,y,paint);if(left){lx=x;ly=y;}else{rx=x;ry=y;}
  if(px>=0)for(Fruit f:fruits){float dx=f.x-x,dy=f.y-y;if(dx*dx+dy*dy<(f.r+18)*(f.r+18)){f.y=-1000;score++;}}
 }
}
