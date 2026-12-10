package com.virtualbody.app;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.opengl.Matrix;
import android.view.MotionEvent;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Lightweight stereoless 3D room and floating menu for the MatePad display. */
public final class BodySpace3DView extends GLSurfaceView {
 public interface Listener { void onTileSelected(int tile); }
 private final RoomRenderer renderer;
 private Listener listener;
 private float downX,downY;
 public BodySpace3DView(Context context) {
  super(context); setEGLContextClientVersion(2);
  renderer=new RoomRenderer(); setRenderer(renderer);
  setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
 }
 public void setListener(Listener l){listener=l;}
 @Override public boolean onTouchEvent(MotionEvent e){
  if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
  if(e.getAction()==MotionEvent.ACTION_UP){
   float x=e.getX()/Math.max(1,getWidth()),y=e.getY()/Math.max(1,getHeight());
   if(Math.abs(e.getX()-downX)<40 && Math.abs(e.getY()-downY)<40 && listener!=null){
    if(y>.34f&&y<.82f){int col=Math.min(2,(int)(x*3));int row=Math.min(1,(int)((y-.34f)/.24f));listener.onTileSelected(row*3+col);}
   } return true;
  } return true;
 }
 private static final class RoomRenderer implements Renderer {
  private int program; private FloatBuffer vertices; private final float[] projection=new float[16],view=new float[16],vp=new float[16];
  private long start; private int pos, color;
  private static final String V="attribute vec3 aPos; uniform mat4 uMVP; void main(){gl_Position=uMVP*vec4(aPos,1.0);}";
  private static final String F="precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}";
  private static final float[] CUBE={-.5f,-.5f,-.5f, .5f,-.5f,-.5f, .5f,.5f,-.5f, -.5f,.5f,-.5f, -.5f,-.5f,.5f, .5f,-.5f,.5f, .5f,.5f,.5f, -.5f,.5f,.5f};
  private static final short[] EDGES={0,1,1,2,2,3,3,0,4,5,5,6,6,7,7,4,0,4,1,5,2,6,3,7};
  private final FloatBuffer cube;
  RoomRenderer(){ByteBuffer b=ByteBuffer.allocateDirect(CUBE.length*4).order(ByteOrder.nativeOrder());cube=b.asFloatBuffer();cube.put(CUBE).position(0);}
  public void onSurfaceCreated(GL10 gl,EGLConfig cfg){
   GLES20.glClearColor(.025f,.035f,.075f,1);GLES20.glEnable(GLES20.GL_DEPTH_TEST);
   int vs=shader(GLES20.GL_VERTEX_SHADER,V),fs=shader(GLES20.GL_FRAGMENT_SHADER,F);
   program=GLES20.glCreateProgram();GLES20.glAttachShader(program,vs);GLES20.glAttachShader(program,fs);GLES20.glLinkProgram(program);
   pos=GLES20.glGetAttribLocation(program,"aPos");color=GLES20.glGetUniformLocation(program,"uColor");start=System.currentTimeMillis();
  }
  private int shader(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s;}
  public void onSurfaceChanged(GL10 gl,int w,int h){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(projection,0,58f,(float)w/Math.max(1,h),.1f,50f);}
  public void onDrawFrame(GL10 gl){
   GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
   float t=(System.currentTimeMillis()-start)/1000f;
   Matrix.setLookAtM(view,0,(float)Math.sin(t*.12f)*.15f,1.15f,5.6f,0,.7f,0,0,1,0);
   Matrix.multiplyMM(vp,0,projection,0,view,0);GLES20.glUseProgram(program);
   // Floor, ceiling and side walls form a simple immersive room.
   drawBox(0,-.1f,0,8,.08f,8, .10f,.15f,.25f,1);
   drawBox(0,3.2f,0,8,.06f,8, .08f,.12f,.21f,1);
   drawBox(-4,1.5f,0,.06f,3,8, .08f,.25f,.35f,1);
   drawBox(4,1.5f,0,.06f,3,8, .08f,.25f,.35f,1);
   // Glowing-looking floating hologram panels.
   drawBox(0,2.05f,-1.35f,3.8f,.06f,.12f, .12f,.75f,.95f,1);
   for(int i=0;i<6;i++){
    float x=(i%3-1)*1.35f, y=1.05f-(i/3)*1.05f;
    float pulse=.04f*(float)Math.sin(t*2+i);
    drawBox(x,y,-1.15f,1.05f,.68f,.10f, .12f+.05f*i,.25f+.04f*i,.55f+.04f*i,1);
    drawBox(x,y,-1.08f,1.08f,.70f,.035f,.20f,.85f,.98f,1);
   }
   // Distant light columns.
   for(int i=-3;i<=3;i++)drawBox(i*1.05f,.45f,-3.5f,.025f,.9f,.025f,.08f,.55f,.8f,.7f);
  }
  private void drawBox(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b,float a){
   float[] m=new float[16],mvp=new float[16];Matrix.setIdentityM(m,0);Matrix.translateM(m,0,x,y,z);Matrix.scaleM(m,0,sx,sy,sz);Matrix.multiplyMM(mvp,0,vp,0,m,0);
   GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,mvp,0);
   GLES20.glUniform4f(color,r,g,b,a);GLES20.glEnableVertexAttribArray(pos);GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,cube);
   // Wireframe cube: edges convey a holographic panel without expensive textures.
   short[] edges={0,1,1,2,2,3,3,0,4,5,5,6,6,7,7,4,0,4,1,5,2,6,3,7};
   ByteBuffer ib=ByteBuffer.allocateDirect(edges.length*2).order(ByteOrder.nativeOrder());ib.asShortBuffer().put(edges).position(0);
   GLES20.glLineWidth(2.2f);GLES20.glDrawElements(GLES20.GL_LINES,edges.length,GLES20.GL_UNSIGNED_SHORT,ib);
   GLES20.glDisableVertexAttribArray(pos);
  }
 }
}
