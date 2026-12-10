package com.virtualbody.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * A lightweight spatial launcher for tablet screens.
 * The 3D room is rendered with GLES 2.0; the readable glass panels are
 * drawn as a transparent HUD over the room so the UI stays crisp on Mali/Maleoon-class GPUs.
 */
public final class BodySpace3DView extends FrameLayout {
    public interface Listener { void onTileSelected(int tile); }

    private Listener listener;
    private final MenuOverlay overlay;

    public BodySpace3DView(Context context) {
        super(context);
        setBackgroundColor(Color.rgb(5, 9, 22));
        GLSurfaceView room = new GLSurfaceView(context);
        room.setEGLContextClientVersion(2);
        room.setRenderer(new RoomRenderer());
        room.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        addView(room, new FrameLayout.LayoutParams(-1, -1));

        overlay = new MenuOverlay(context);
        addView(overlay, new FrameLayout.LayoutParams(-1, -1));
    }

    public void setListener(Listener value) { listener = value; }

    private void select(int item) {
        if (listener != null) listener.onTileSelected(item);
    }

    private final class MenuOverlay extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d = getResources().getDisplayMetrics().density;
        private float downX, downY;
        private float w, h, scale = 1f;

        MenuOverlay(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        private float dp(float value) { return value * d * scale; }

        private void rounded(Canvas c, float l, float t, float r, float b, float radius, int color) {
            p.setShader(null); p.setColor(color); p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(l, t, r, b, radius, radius, p);
        }

        private void stroke(Canvas c, float l, float t, float r, float b, float radius, int color, float width) {
            p.setShader(null); p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(width));
            c.drawRoundRect(l, t, r, b, radius, radius, p); p.setStyle(Paint.Style.FILL);
        }

        private void text(Canvas c, String value, float x, float y, float size, int color, boolean bold) {
            p.setShader(null); p.setColor(color); p.setTextSize(dp(size));
            p.setTypeface(bold ? Typeface.create("sans-serif", Typeface.BOLD) : Typeface.create("sans-serif", Typeface.NORMAL));
            p.setStyle(Paint.Style.FILL); c.drawText(value, x, y, p);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            w = getWidth(); h = getHeight();
            if (w <= 0 || h <= 0) return;
            scale = Math.min(w / (1000f * d), h / (560f * d));
            scale = Math.max(.35f, Math.min(1.25f, scale));
            float left = dp(30), top = dp(22);
            // Header
            rounded(canvas, left, top, left + dp(42), top + dp(42), dp(14), 0xdd17283b);
            text(canvas, "V", left + dp(14), top + dp(29), 22, 0xff79e7f4, true);
            text(canvas, "VIRTUAL BODY", left + dp(55), top + dp(18), 13, 0xffeaf5ff, true);
            text(canvas, "SPATIAL PLAYGROUND", left + dp(55), top + dp(34), 9, 0xff8fa8c2, true);
            float pillW = dp(148), pillH = dp(34);
            rounded(canvas, w - left - pillW, top + dp(4), w - left, top + dp(4) + pillH, dp(18), 0xb91a2b40);
            rounded(canvas, w - left - pillW + dp(12), top + dp(16), w - left - pillW + dp(20), top + dp(24), dp(5), 0xff65e6b5);
            text(canvas, "TABLET MODE  •  READY", w - left - pillW + dp(28), top + dp(26), 9, 0xffd8e8f5, true);

            float contentTop = dp(92);
            float contentBottom = h - dp(82);
            float heroL = left, heroR = w * .385f;
            // Left welcome panel
            rounded(canvas, heroL, contentTop, heroR, contentBottom, dp(24), 0xd91a2b40);
            stroke(canvas, heroL, contentTop, heroR, contentBottom, dp(24), 0x557de8f5, 1);
            text(canvas, "WELCOME TO", heroL + dp(24), contentTop + dp(42), 10, 0xff8fe8f3, true);
            text(canvas, "BODY SPACE", heroL + dp(24), contentTop + dp(82), 27, Color.WHITE, true);
            text(canvas, "A world controlled by", heroL + dp(24), contentTop + dp(112), 13, 0xffc3d3e6, false);
            text(canvas, "your movement.", heroL + dp(24), contentTop + dp(132), 13, 0xffc3d3e6, false);
            // Decorative orbit
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.2f)); p.setColor(0x6678e8f4);
            canvas.drawCircle(heroR - dp(62), contentTop + dp(68), dp(28), p);
            canvas.drawCircle(heroR - dp(62), contentTop + dp(68), dp(42), p);
            p.setStyle(Paint.Style.FILL);
            rounded(canvas, heroL + dp(22), contentBottom - dp(70), heroR - dp(22), contentBottom - dp(22), dp(14), 0xff397be8);
            text(canvas, "ENTER BODY SPACE   ›", heroL + dp(42), contentBottom - dp(40), 12, Color.WHITE, true);
            text(canvas, "Touch to open • camera tracking starts after entry", heroL + dp(22), contentBottom + dp(22), 9, 0xff9db1c7, false);

            // App library panel
            float panelL = w * .415f, panelR = w - left;
            rounded(canvas, panelL, contentTop, panelR, contentBottom, dp(24), 0xb916263a);
            stroke(canvas, panelL, contentTop, panelR, contentBottom, dp(24), 0x447de8f5, 1);
            text(canvas, "YOUR SPACE", panelL + dp(22), contentTop + dp(28), 10, 0xff8fe8f3, true);
            text(canvas, "Open an experience", panelL + dp(22), contentTop + dp(52), 17, Color.WHITE, true);

            String[] icons = {"◉", "✦", "▦", "◎", "⌁", "⚙"};
            String[] names = {"Body Tracking", "Fruit Cut", "Game Library", "Browser", "Explore", "Settings"};
            String[] hints = {"Hands & body", "Motion game", "Available games", "Web in a window", "Discover features", "Device options"};
            int[] colors = {0xff244c65,0xff4b3456,0xff284e4b,0xff344665,0xff3b3c60,0xff414858};
            float gridL = panelL + dp(18), gridTop = contentTop + dp(70);
            float gap = dp(10), cardW = (panelR - gridL - dp(18) - gap * 2) / 3f;
            float cardH = (contentBottom - gridTop - dp(18) - gap) / 2f;
            for (int i = 0; i < 6; i++) {
                int col = i % 3, row = i / 3;
                float x = gridL + col * (cardW + gap);
                float y = gridTop + row * (cardH + gap);
                rounded(canvas, x, y, x + cardW, y + cardH, dp(15), colors[i]);
                stroke(canvas, x, y, x + cardW, y + cardH, dp(15), 0x5587eaf4, 1);
                text(canvas, icons[i], x + dp(13), y + dp(31), 20, 0xff9af0f6, true);
                text(canvas, names[i], x + dp(13), y + dp(56), 12, Color.WHITE, true);
                text(canvas, hints[i], x + dp(13), y + dp(73), 9, 0xffc2d0e0, false);
            }

            // Floating system dock
            float dockW = dp(370), dockH = dp(48), dockL = (w - dockW) / 2f, dockT = h - dp(62);
            rounded(canvas, dockL, dockT, dockL + dockW, dockT + dockH, dp(20), 0xe51a2b40);
            stroke(canvas, dockL, dockT, dockL + dockW, dockT + dockH, dp(20), 0x6685e8f4, 1);
            String[] dock = {"HOME", "APPS", "TRACK", "GAMES", "WEB"};
            for (int i = 0; i < dock.length; i++) {
                float x = dockL + dp(24) + i * dp(70);
                text(canvas, dock[i], x, dockT + dp(29), 9, i == 0 ? 0xff83eaf4 : 0xffb9c8d8, true);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX(); downY = event.getY(); return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float x = event.getX(), y = event.getY();
                if (Math.abs(x - downX) < dp(28) && Math.abs(y - downY) < dp(28)) {
                    float left = dp(30), contentTop = dp(92), contentBottom = h - dp(82);
                    if (x < w * .385f && y > contentTop && y < contentBottom) { select(0); return true; }
                    float panelL = w * .415f, panelR = w - left;
                    float gridL = panelL + dp(18), gridTop = contentTop + dp(70), gap = dp(10);
                    float cardW = (panelR - gridL - dp(18) - gap * 2) / 3f;
                    float cardH = (contentBottom - gridTop - dp(18) - gap) / 2f;
                    if (x >= gridL && x <= panelR - dp(18) && y >= gridTop && y <= contentBottom - dp(18)) {
                        int col = Math.min(2, Math.max(0, (int)((x - gridL) / (cardW + gap))));
                        int row = Math.min(1, Math.max(0, (int)((y - gridTop) / (cardH + gap))));
                        int card = row * 3 + col;
                        int[] actions = {0, 2, 3, 1, 4, 5};
                        select(actions[card]); return true;
                    }
                }
                return true;
            }
            return true;
        }
    }

    private static final class RoomRenderer implements GLSurfaceView.Renderer {
        private int program, position, color;
        private final float[] projection = new float[16], view = new float[16], vp = new float[16];
        private final FloatBuffer cube;
        private long start;
        private static final float[] CUBE = {
            -.5f,-.5f,-.5f, .5f,-.5f,-.5f, .5f,.5f,-.5f, -.5f,.5f,-.5f,
            -.5f,-.5f,.5f, .5f,-.5f,.5f, .5f,.5f,.5f, -.5f,.5f,.5f
        };
        private static final short[] EDGES = {0,1,1,2,2,3,3,0,4,5,5,6,6,7,7,4,0,4,1,5,2,6,3,7};
        private static final String VS = "attribute vec3 aPos; uniform mat4 uMVP; void main(){gl_Position=uMVP*vec4(aPos,1.0);}";
        private static final String FS = "precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}";

        RoomRenderer() {
            ByteBuffer b = ByteBuffer.allocateDirect(CUBE.length * 4).order(ByteOrder.nativeOrder());
            cube = b.asFloatBuffer(); cube.put(CUBE).position(0);
        }
        private int shader(int type, String source) {
            int s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, source); GLES20.glCompileShader(s); return s;
        }
        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            GLES20.glClearColor(.018f,.028f,.055f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            int vs = shader(GLES20.GL_VERTEX_SHADER, VS), fs = shader(GLES20.GL_FRAGMENT_SHADER, FS);
            program = GLES20.glCreateProgram(); GLES20.glAttachShader(program, vs); GLES20.glAttachShader(program, fs); GLES20.glLinkProgram(program);
            position = GLES20.glGetAttribLocation(program, "aPos");
            color = GLES20.glGetUniformLocation(program, "uColor");
            start = System.currentTimeMillis();
        }
        @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
            GLES20.glViewport(0,0,width,height);
            Matrix.perspectiveM(projection,0,62f,(float)width/Math.max(1,height),.1f,60f);
        }
        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            float t = (System.currentTimeMillis() - start) / 1000f;
            Matrix.setLookAtM(view,0,(float)Math.sin(t*.10f)*.12f,1.35f,6.4f,0,1.1f,0,0,1,0);
            Matrix.multiplyMM(vp,0,projection,0,view,0);
            GLES20.glUseProgram(program);
            // Room frame and luminous floor grid.
            drawBox(0,-.08f,0,12,.06f,12,.06f,.13f,.21f,1);
            drawBox(0,3.8f,0,12,.04f,12,.04f,.09f,.16f,1);
            drawBox(-6,1.8f,0,.04f,3.8f,12,.04f,.18f,.25f,.7f);
            drawBox(6,1.8f,0,.04f,3.8f,12,.04f,.18f,.25f,.7f);
            for (int i=-5;i<=5;i++) {
                drawBox(i*.85f,-.035f,-1.5f,.008f,.008f,8,.03f,.20f,.29f,.65f);
                drawBox(0,-.034f,i*.85f,10,.008f,.008f,.03f,.20f,.29f,.65f);
            }
            // Floating central portal and side light pillars.
            drawBox(0,2.65f,-2.2f,4.9f,.025f,.025f,.10f,.75f,.92f,.9f);
            drawBox(-2.45f,1.7f,-2.2f,.025f,1.9f,.025f,.10f,.75f,.92f,.7f);
            drawBox(2.45f,1.7f,-2.2f,.025f,1.9f,.025f,.10f,.75f,.92f,.7f);
            for (int i=-3;i<=3;i++) {
                float pulse = .05f * (float)Math.sin(t*1.7f+i);
                drawBox(i*1.35f,.55f,-4.5f,.025f,1.1f+pulse,.025f,.05f,.48f,.72f,.7f);
            }
        }
        private void drawBox(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b,float a) {
            float[] model = new float[16], mvp = new float[16];
            Matrix.setIdentityM(model,0); Matrix.translateM(model,0,x,y,z); Matrix.scaleM(model,0,sx,sy,sz);
            Matrix.multiplyMM(mvp,0,vp,0,model,0);
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,mvp,0);
            GLES20.glUniform4f(color,r,g,b,a);
            GLES20.glEnableVertexAttribArray(position);
            GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,0,cube);
            ByteBuffer ib = ByteBuffer.allocateDirect(EDGES.length*2).order(ByteOrder.nativeOrder());
            ib.asShortBuffer().put(EDGES).position(0);
            GLES20.glLineWidth(1.7f);
            GLES20.glDrawElements(GLES20.GL_LINES,EDGES.length,GLES20.GL_UNSIGNED_SHORT,ib);
            GLES20.glDisableVertexAttribArray(position);
        }
    }
}
