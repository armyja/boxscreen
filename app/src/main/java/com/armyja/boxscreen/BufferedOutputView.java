package com.armyja.boxscreen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.PixelFormat;
import android.graphics.Region;
import android.graphics.SurfaceTexture;
import android.hardware.HardwareBuffer;
import android.media.Image;
import android.media.ImageReader;
import android.opengl.EGL14;
import android.opengl.EGLExt;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Draws virtual display frames into a separate SurfaceView so the external display can
 * compose them independently of the virtual display's composition pass. Also exports
 * a zero-copy GPU HardwareBuffer strip of the top backdrop at virtual-display frame rate
 * when Liquid Glass chrome is visible.
 */
final class BufferedOutputView extends SurfaceView {

    interface Listener {
        /** The input surface is ready and can be handed to the virtual display. */
        void onOutputReady(BufferedOutputView view);

        /** The display surface went away and the virtual display must be detached. */
        void onOutputLost(BufferedOutputView view);
    }

    interface BackdropListener {
        void onBackdropFrame(BackdropFrame frame);
    }

    static final class BackdropFrame {
        private final Image image;
        final Bitmap bitmap;
        final int captureWidth;
        final int captureHeight;
        final float effectiveLuma;
        final boolean hasLuma;
        private boolean closed;

        BackdropFrame(Image image, Bitmap bitmap, int captureWidth, int captureHeight,
                float effectiveLuma, boolean hasLuma) {
            this.image = image;
            this.bitmap = bitmap;
            this.captureWidth = captureWidth;
            this.captureHeight = captureHeight;
            this.effectiveLuma = effectiveLuma;
            this.hasLuma = hasLuma;
        }

        void close() {
            if (closed) return;
            closed = true;
            try { bitmap.recycle(); } catch (RuntimeException ignored) { }
            try { image.close(); } catch (RuntimeException ignored) { }
        }
    }

    private static final String TAG = "BoxScreenBuffered";
    private static final int BACKDROP_MAX_IMAGES = 6;
    private static final int BACKDROP_MAX_WIDTH = 1280;
    private static final int LUMA_WIDTH = 24;
    private static final int LUMA_HEIGHT = 8;
    private static final long LUMA_SAMPLE_INTERVAL_MS = 140L;

    private final boolean portrait;
    private final HandlerThread renderThread = new HandlerThread("boxscreen-buffered-out");
    private Handler renderHandler;
    private Listener listener;
    private volatile BackdropListener backdropListener;
    private volatile boolean released;

    private EGL14Holder egl;
    private SurfaceTexture inputTexture;
    private Surface inputSurface;
    private volatile int viewportWidth = 1;
    private volatile int viewportHeight = 1;
    private volatile boolean inputReady;
    private volatile boolean hasTexFrame;
    private int bufferWidth;
    private int bufferHeight;

    private volatile int backdropCaptureWidth;
    private volatile int backdropCaptureHeight;
    private volatile boolean sampleBackdropLuma;
    private ImageReader backdropReader;
    private int backdropDstWidth;
    private int backdropDstHeight;
    private long lastLumaSampleAt;
    private final AtomicReference<BackdropFrame> pendingBackdropFrame = new AtomicReference<>();
    private final AtomicBoolean backdropDeliveryScheduled = new AtomicBoolean(false);
    private final Runnable deliverBackdropRunnable = new Runnable() {
        @Override public void run() {
            backdropDeliveryScheduled.set(false);
            BackdropFrame frame = pendingBackdropFrame.getAndSet(null);
            if (frame == null) return;
            BackdropListener target = backdropListener;
            if (released || backdropCaptureHeight <= 0 || target == null) {
                frame.close();
                return;
            }
            target.onBackdropFrame(frame);
        }
    };

    BufferedOutputView(Context context, boolean portrait) {
        super(context);
        this.portrait = portrait;
        getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(SurfaceHolder holder) {
                startRenderer(holder.getSurface());
            }

            @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                viewportWidth = width;
                viewportHeight = height;
            }

            @Override public void surfaceDestroyed(SurfaceHolder holder) {
                stopRenderer();
            }
        });
        renderThread.start();
        renderHandler = new Handler(renderThread.getLooper());
    }

    @Override public boolean gatherTransparentRegion(Region region) {
        return !portrait && super.gatherTransparentRegion(region);
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    void setBackdropListener(BackdropListener listener) {
        this.backdropListener = listener;
    }

    void setBackdropCaptureSize(int captureWidth, int captureHeight, boolean sampleLuma) {
        int clampedW = Math.max(0, captureWidth);
        int clampedH = Math.max(0, captureHeight);
        if (clampedW == backdropCaptureWidth && clampedH == backdropCaptureHeight
                && sampleLuma == sampleBackdropLuma) return;
        sampleBackdropLuma = sampleLuma;
        backdropCaptureWidth = clampedW;
        backdropCaptureHeight = clampedH;
        if (clampedW <= 0 || clampedH <= 0) {
            BackdropFrame dropped = pendingBackdropFrame.getAndSet(null);
            if (dropped != null) dropped.close();
        }
        Handler handler = renderHandler;
        if (handler != null && !released) {
            handler.post(() -> syncBackdropCaptureOnRenderThread(true));
        }
    }

    boolean isReady() {
        return inputReady && inputSurface != null && inputSurface.isValid();
    }

    Surface inputSurface() {
        return inputSurface;
    }

    /** The surface the monitor actually shows; used for screenshots and frame capture. */
    Surface displaySurface() {
        return getHolder().getSurface();
    }

    void setBufferSize(int width, int height) {
        bufferWidth = width;
        bufferHeight = height;
        getHolder().setFixedSize(width, height);
        Handler handler = renderHandler;
        if (handler != null) handler.post(() -> {
            if (inputTexture != null && bufferWidth > 0 && bufferHeight > 0) {
                inputTexture.setDefaultBufferSize(bufferWidth, bufferHeight);
            }
        });
    }

    private void startRenderer(Surface window) {
        Handler handler = renderHandler;
        if (handler == null || released) return;
        handler.post(() -> {
            if (released) return;
            try {
                if (egl == null) egl = new EGL14Holder();
                egl.attachWindow(window);
                if (inputTexture == null) {
                    int[] textures = new int[1];
                    GLES20.glGenTextures(1, textures, 0);
                    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textures[0]);
                    inputTexture = new SurfaceTexture(textures[0]);
                    inputTexture.setOnFrameAvailableListener(t -> {
                        Handler h = renderHandler;
                        if (h != null) h.post(this::drawOneFrame);
                    }, renderHandler);
                    if (bufferWidth > 0 && bufferHeight > 0) {
                        inputTexture.setDefaultBufferSize(bufferWidth, bufferHeight);
                    }
                    inputSurface = new Surface(inputTexture);
                }
                inputReady = true;
                Listener current = listener;
                if (current != null) post(() -> current.onOutputReady(this));
            } catch (RuntimeException e) {
                Log.e(TAG, "could not start the buffered renderer", e);
            }
        });
    }

    private void stopRenderer() {
        Handler handler = renderHandler;
        if (handler == null) return;
        handler.post(() -> {
            inputReady = false;
            releaseBackdropReaderLocked();
            Listener current = listener;
            if (current != null) post(() -> current.onOutputLost(this));
            if (egl != null) egl.detachWindow();
        });
    }

    private void drawOneFrame() {
        EGL14Holder holder = egl;
        if (holder == null || !holder.makeCurrent() || inputTexture == null) return;
        try {
            inputTexture.updateTexImage();
            hasTexFrame = true;
            holder.draw(inputTexture, viewportWidth, viewportHeight);
            // The intermediate surface decouples the two composition passes. Keep the
            // producer timestamp to avoid imposing another refresh interval on the queue.
            EGLExt.eglPresentationTimeANDROID(holder.display, holder.surface,
                    inputTexture.getTimestamp());
            holder.swapBuffers();
            if (backdropCaptureHeight > 0 && backdropCaptureWidth > 0) {
                renderBackdropStripLocked(false);
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "frame dropped by the buffered renderer", e);
        }
    }

    private void syncBackdropCaptureOnRenderThread(boolean sizeChanged) {
        if (released) {
            releaseBackdropReaderLocked();
            return;
        }
        int captureW = backdropCaptureWidth;
        int captureH = backdropCaptureHeight;
        if (captureW <= 0 || captureH <= 0) {
            releaseBackdropReaderLocked();
            return;
        }
        if (hasTexFrame && egl != null && inputTexture != null) {
            renderBackdropStripLocked(sizeChanged);
        }
    }

    private void ensureBackdropReaderLocked(int captureW, int captureH) {
        int dstW = Math.max(64, Math.min(BACKDROP_MAX_WIDTH, Math.round(captureW / 2f)));
        int dstH = Math.max(16, Math.round(dstW * (captureH / (float) Math.max(1, captureW))));
        if (backdropReader != null && dstW == backdropDstWidth && dstH == backdropDstHeight) {
            return;
        }
        releaseBackdropReaderLocked();
        backdropDstWidth = dstW;
        backdropDstHeight = dstH;
        backdropReader = ImageReader.newInstance(
                dstW, dstH, PixelFormat.RGBA_8888, BACKDROP_MAX_IMAGES,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE | HardwareBuffer.USAGE_GPU_COLOR_OUTPUT);
        if (egl != null) {
            egl.attachBackdropWindow(backdropReader.getSurface());
        }
        lastLumaSampleAt = 0L;
    }

    private void releaseBackdropReaderLocked() {
        BackdropFrame dropped = pendingBackdropFrame.getAndSet(null);
        if (dropped != null) dropped.close();
        if (egl != null) {
            egl.detachBackdropWindow();
        }
        if (backdropReader != null) {
            try { backdropReader.close(); } catch (RuntimeException ignored) { }
            backdropReader = null;
        }
        backdropDstWidth = 0;
        backdropDstHeight = 0;
    }

    private void renderBackdropStripLocked(boolean forceLuma) {
        EGL14Holder holder = egl;
        if (holder == null || inputTexture == null || !hasTexFrame) return;
        int captureW = backdropCaptureWidth;
        int captureH = backdropCaptureHeight;
        if (captureW <= 0 || captureH <= 0 || viewportHeight <= 0) return;

        ensureBackdropReaderLocked(captureW, captureH);
        if (backdropReader == null || !holder.hasBackdropSurface()) return;

        float frac = Math.max(0.01f, Math.min(1f, captureH / (float) viewportHeight));
        if (!holder.makeBackdropCurrent()) return;
        holder.drawBackdropStrip(inputTexture, backdropDstWidth, backdropDstHeight, frac);

        float luma = 0f;
        boolean hasLuma = false;
        long now = SystemClock.uptimeMillis();
        // The collapsed bar protects its controls in the shader, without GPU readback.
        if (sampleBackdropLuma && (forceLuma || now - lastLumaSampleAt >= LUMA_SAMPLE_INTERVAL_MS)) {
            luma = holder.sampleStripLuminance(inputTexture, frac);
            hasLuma = luma >= 0f;
            if (hasLuma) lastLumaSampleAt = now;
        }

        holder.swapBackdropBuffers();
        holder.makeCurrent();

        Image image = null;
        try {
            image = backdropReader.acquireLatestImage();
            if (image == null) return;
            HardwareBuffer hwBuffer = image.getHardwareBuffer();
            if (hwBuffer == null) {
                image.close();
                return;
            }
            Bitmap bitmap = Bitmap.wrapHardwareBuffer(
                    hwBuffer, ColorSpace.get(ColorSpace.Named.SRGB));
            if (bitmap == null) {
                image.close();
                return;
            }
            BackdropFrame stale = pendingBackdropFrame.get();
            if (!hasLuma && sampleBackdropLuma && stale != null && stale.hasLuma
                    && stale.captureWidth == captureW && stale.captureHeight == captureH) {
                luma = stale.effectiveLuma;
                hasLuma = true;
            }
            BackdropFrame frame = new BackdropFrame(
                    image, bitmap, captureW, captureH, luma, hasLuma);
            stale = pendingBackdropFrame.getAndSet(frame);
            if (stale != null) stale.close();
            if (!backdropDeliveryScheduled.getAndSet(true)) {
                post(deliverBackdropRunnable);
            }
        } catch (RuntimeException e) {
            if (image != null) {
                try { image.close(); } catch (RuntimeException ignored) { }
            }
            Log.w(TAG, "backdrop GPU capture failed", e);
        }
    }

    void release() {
        released = true;
        Handler handler = renderHandler;
        if (handler == null) return;
        handler.post(() -> {
            inputReady = false;
            hasTexFrame = false;
            releaseBackdropReaderLocked();
            if (inputSurface != null) {
                inputSurface.release();
                inputSurface = null;
            }
            if (inputTexture != null) {
                inputTexture.release();
                inputTexture = null;
            }
            if (egl != null) {
                egl.detachWindow();
                egl.release();
                egl = null;
            }
            renderThread.quitSafely();
        });
    }

    /** Minimal EGL + GLES plumbing: external texture to display surface + backdrop HardwareBuffer strip. */
    private static final class EGL14Holder {
        private static final String VERTEX_SHADER = ""
                + "attribute vec2 aPos;\n"
                + "attribute vec2 aTex;\n"
                + "uniform mat4 uMvp;\n"
                + "varying vec2 vTex;\n"
                + "void main() {\n"
                + "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
                + "  vTex = (uMvp * vec4(aTex, 0.0, 1.0)).xy;\n"
                + "}\n";

        private static final String FRAGMENT_SHADER = ""
                + "#extension GL_OES_EGL_image_external : require\n"
                + "precision mediump float;\n"
                + "uniform samplerExternalOES uTex;\n"
                + "varying vec2 vTex;\n"
                + "void main() { gl_FragColor = texture2D(uTex, vTex); }\n";

        private static final float[] QUAD = {
                -1f, -1f, 0f, 0f,
                1f, -1f, 1f, 0f,
                -1f, 1f, 0f, 1f,
                1f, 1f, 1f, 1f,
        };

        android.opengl.EGLDisplay display = EGL14.EGL_NO_DISPLAY;
        android.opengl.EGLContext context = EGL14.EGL_NO_CONTEXT;
        android.opengl.EGLSurface surface = EGL14.EGL_NO_SURFACE;
        android.opengl.EGLSurface backdropSurface = EGL14.EGL_NO_SURFACE;
        private android.opengl.EGLConfig config;
        private int program;
        private int uMvp;
        private int aPos;
        private int aTex;
        private final FloatBuffer quad;
        private final FloatBuffer stripQuad;
        private float cachedStripFrac = -1f;
        private final float[] matrix = new float[16];
        private int lumaFbo;
        private int lumaTex;
        private ByteBuffer lumaBytes;

        EGL14Holder() {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] version = new int[2];
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                throw new IllegalStateException("eglInitialize failed");
            }
            int[] attribs = {
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE,
            };
            android.opengl.EGLConfig[] configs = new android.opengl.EGLConfig[1];
            int[] count = new int[1];
            if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, count, 0) || count[0] == 0) {
                throw new IllegalStateException("no EGL config");
            }
            config = configs[0];
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                    new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            if (context == EGL14.EGL_NO_CONTEXT) throw new IllegalStateException("no EGL context");
            quad = ByteBuffer.allocateDirect(QUAD.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            quad.put(QUAD).position(0);
            stripQuad = ByteBuffer.allocateDirect(QUAD.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            stripQuad.put(QUAD).position(0);
        }

        void attachWindow(Surface window) {
            detachWindow();
            surface = EGL14.eglCreateWindowSurface(display, config, window,
                    new int[]{EGL14.EGL_NONE}, 0);
            if (surface == EGL14.EGL_NO_SURFACE) throw new IllegalStateException("no EGL window");
            makeCurrent();
            ensureProgram();
        }

        void detachWindow() {
            if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT);
                EGL14.eglDestroySurface(display, surface);
            }
            surface = EGL14.EGL_NO_SURFACE;
        }

        void attachBackdropWindow(Surface window) {
            detachBackdropWindow();
            backdropSurface = EGL14.eglCreateWindowSurface(display, config, window,
                    new int[]{EGL14.EGL_NONE}, 0);
        }

        void detachBackdropWindow() {
            if (backdropSurface != null && backdropSurface != EGL14.EGL_NO_SURFACE) {
                if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglMakeCurrent(display, surface, surface, context);
                } else {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE,
                            EGL14.EGL_NO_CONTEXT);
                }
                EGL14.eglDestroySurface(display, backdropSurface);
            }
            backdropSurface = EGL14.EGL_NO_SURFACE;
        }

        boolean hasBackdropSurface() {
            return backdropSurface != null && backdropSurface != EGL14.EGL_NO_SURFACE;
        }

        boolean makeCurrent() {
            if (surface == null || surface == EGL14.EGL_NO_SURFACE) return false;
            return EGL14.eglMakeCurrent(display, surface, surface, context);
        }

        boolean makeBackdropCurrent() {
            if (backdropSurface == null || backdropSurface == EGL14.EGL_NO_SURFACE) return false;
            return EGL14.eglMakeCurrent(display, backdropSurface, backdropSurface, context);
        }

        void swapBuffers() {
            EGL14.eglSwapBuffers(display, surface);
        }

        void swapBackdropBuffers() {
            EGL14.eglSwapBuffers(display, backdropSurface);
        }

        private void ensureProgram() {
            if (program != 0) return;
            int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
            int fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vs);
            GLES20.glAttachShader(program, fs);
            GLES20.glLinkProgram(program);
            GLES20.glDeleteShader(vs);
            GLES20.glDeleteShader(fs);
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aTex = GLES20.glGetAttribLocation(program, "aTex");
            uMvp = GLES20.glGetUniformLocation(program, "uMvp");
        }

        private int compile(int type, String source) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            return shader;
        }

        void draw(SurfaceTexture texture, int width, int height) {
            drawQuad(texture, width, height, quad, true);
        }

        void drawBackdropStrip(SurfaceTexture texture, int width, int height, float frac) {
            updateStripQuad(frac);
            drawQuad(texture, width, height, stripQuad, false);
        }

        float sampleStripLuminance(SurfaceTexture texture, float frac) {
            if (!ensureLumaTarget()) return -1f;
            updateStripQuad(frac);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, lumaFbo);
            drawQuad(texture, LUMA_WIDTH, LUMA_HEIGHT, stripQuad, false);
            lumaBytes.clear();
            GLES20.glReadPixels(0, 0, LUMA_WIDTH, LUMA_HEIGHT,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, lumaBytes);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);

            float leftLimit = LUMA_WIDTH * 0.38f;
            double totalSum = 0d;
            double leftSum = 0d;
            int totalCount = 0;
            int leftCount = 0;
            for (int y = 0; y < LUMA_HEIGHT; y++) {
                for (int x = 0; x < LUMA_WIDTH; x++) {
                    int idx = (y * LUMA_WIDTH + x) * 4;
                    int r = lumaBytes.get(idx) & 0xff;
                    int g = lumaBytes.get(idx + 1) & 0xff;
                    int b = lumaBytes.get(idx + 2) & 0xff;
                    double luma = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
                    totalSum += luma;
                    totalCount++;
                    if (x < leftLimit) {
                        leftSum += luma;
                        leftCount++;
                    }
                }
            }
            if (totalCount == 0) return -1f;
            float avgLuma = (float) (totalSum / totalCount);
            float leftLuma = leftCount > 0 ? (float) (leftSum / leftCount) : avgLuma;
            return avgLuma * 0.55f + leftLuma * 0.45f;
        }

        private boolean ensureLumaTarget() {
            if (lumaFbo != 0) return true;
            int[] tex = new int[1];
            GLES20.glGenTextures(1, tex, 0);
            lumaTex = tex[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lumaTex);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, LUMA_WIDTH, LUMA_HEIGHT,
                    0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
            int[] fbo = new int[1];
            GLES20.glGenFramebuffers(1, fbo, 0);
            lumaFbo = fbo[0];
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, lumaFbo);
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
                    GLES20.GL_TEXTURE_2D, lumaTex, 0);
            int status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
                releaseLumaTarget();
                return false;
            }
            lumaBytes = ByteBuffer.allocateDirect(LUMA_WIDTH * LUMA_HEIGHT * 4)
                    .order(ByteOrder.nativeOrder());
            return true;
        }

        private void releaseLumaTarget() {
            if (lumaFbo != 0) {
                GLES20.glDeleteFramebuffers(1, new int[]{lumaFbo}, 0);
                lumaFbo = 0;
            }
            if (lumaTex != 0) {
                GLES20.glDeleteTextures(1, new int[]{lumaTex}, 0);
                lumaTex = 0;
            }
            lumaBytes = null;
        }

        private void updateStripQuad(float frac) {
            if (Math.abs(frac - cachedStripFrac) < 0.0005f) return;
            cachedStripFrac = frac;
            float minV = 1f - frac;
            stripQuad.clear();
            stripQuad.put(new float[]{
                    -1f, -1f, 0f, minV,
                    1f, -1f, 1f, minV,
                    -1f, 1f, 0f, 1f,
                    1f, 1f, 1f, 1f,
            }).position(0);
        }

        private void drawQuad(SurfaceTexture texture, int width, int height,
                FloatBuffer verts, boolean clear) {
            GLES20.glViewport(0, 0, Math.max(1, width), Math.max(1, height));
            if (clear) {
                GLES20.glClearColor(0f, 0f, 0f, 1f);
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            }
            if (program == 0) return;
            GLES20.glUseProgram(program);
            texture.getTransformMatrix(matrix);
            GLES20.glUniformMatrix4fv(uMvp, 1, false, matrix, 0);
            verts.position(0);
            GLES20.glEnableVertexAttribArray(aPos);
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, verts);
            verts.position(2);
            GLES20.glEnableVertexAttribArray(aTex);
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, verts);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GLES20.glDisableVertexAttribArray(aPos);
            GLES20.glDisableVertexAttribArray(aTex);
        }

        void release() {
            detachBackdropWindow();
            releaseLumaTarget();
            if (program != 0) {
                GLES20.glDeleteProgram(program);
                program = 0;
            }
            if (display != null && display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglTerminate(display);
            }
            display = EGL14.EGL_NO_DISPLAY;
            context = EGL14.EGL_NO_CONTEXT;
        }
    }
}
