package com.realmeparts;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/**
 * Hardware 64MP QCFA Remosaic capture activity for Realme X2 Pro (samurai / sm8150).
 * Reads org.codeaurora.qcamera3.quadra_cfa.qcfa_dimension (9280x6944) and opens a
 * Qualcomm QCFA Camera2 session so com.qti.node.remosaic produces true 64MP JPEGs.
 */
public class Camera64Activity extends Activity {
    private static final String TAG = "Jikka64MP";
    private static final int REQ_CAMERA = 101;
    // Qualcomm CamX QCFA & OPPO HighPixel operating modes to probe in order
    private static final int[] QCFA_OP_MODES = new int[] {
            0x8007, // QTI STREAM_CONFIG_MODE_QCFA (32775)
            0x8016, // OPLUS HighPixel 64MP (32790)
            0x8021, // OPLUS SuperPhoto/Remosaic (32801)
            SessionConfiguration.SESSION_REGULAR
    };

    private TextureView mTextureView;
    private TextView mStatusView;
    private Button mShutterBtn;

    private CameraDevice mCameraDevice;
    private CameraCaptureSession mSession;
    private ImageReader mImageReader;
    private HandlerThread mBgThread;
    private Handler mBgHandler;

    private int mTargetW = 9280;
    private int mTargetH = 6944;
    private int mModeIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 4:3 portrait viewfinder matching the 9280x6944 (4:3) Samsung GW1 sensor without stretching
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int previewH = (screenW * 4) / 3;
        mTextureView = new TextureView(this);
        FrameLayout.LayoutParams tvLp = new FrameLayout.LayoutParams(
                screenW, previewH, Gravity.CENTER);
        root.addView(mTextureView, tvLp);

        mStatusView = new TextView(this);
        mStatusView.setTextColor(Color.WHITE);
        mStatusView.setBackgroundColor(0x99000000);
        mStatusView.setPadding(36, 20, 36, 20);
        mStatusView.setTextSize(14f);
        mStatusView.setText("64MP QCFA • Initializing...");
        FrameLayout.LayoutParams statusLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        statusLp.topMargin = 120;
        root.addView(mStatusView, statusLp);

        mShutterBtn = new Button(this);
        mShutterBtn.setText("64MP");
        mShutterBtn.setTextColor(Color.WHITE);
        mShutterBtn.setBackgroundColor(0xFFE02437);
        mShutterBtn.setTextSize(18f);
        mShutterBtn.setEnabled(false);
        mShutterBtn.setOnClickListener(v -> capture64MP());
        FrameLayout.LayoutParams btnLp = new FrameLayout.LayoutParams(240, 240,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        btnLp.bottomMargin = 140;
        root.addView(mShutterBtn, btnLp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBgThread();
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
            return;
        }
        if (mTextureView.isAvailable()) {
            openCamera();
        } else {
            mTextureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                    openCamera();
                }
                @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {}
                @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
                @Override public void onSurfaceTextureUpdated(SurfaceTexture st) {}
            });
        }
    }

    @Override
    protected void onPause() {
        closeCamera();
        stopBgThread();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        if (req == REQ_CAMERA && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
            if (mTextureView.isAvailable()) openCamera();
        } else {
            Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void startBgThread() {
        mBgThread = new HandlerThread("Jikka64MPBg");
        mBgThread.start();
        mBgHandler = new Handler(mBgThread.getLooper());
    }

    private void stopBgThread() {
        if (mBgThread != null) {
            mBgThread.quitSafely();
            try { mBgThread.join(); } catch (InterruptedException ignored) {}
            mBgThread = null;
            mBgHandler = null;
        }
    }

    private void openCamera() {
        CameraManager mgr = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            CameraCharacteristics cc = mgr.getCameraCharacteristics("0");
            try {
                CameraCharacteristics.Key<int[]> qcfaDimKey = new CameraCharacteristics.Key<>(
                        "org.codeaurora.qcamera3.quadra_cfa.qcfa_dimension", int[].class);
                int[] dims = cc.get(qcfaDimKey);
                if (dims != null && dims.length >= 2 && dims[0] > 0 && dims[1] > 0) {
                    mTargetW = dims[0];
                    mTargetH = dims[1];
                }
            } catch (Exception e) {
                Log.w(TAG, "Using fallback 9280x6944 QCFA dims: " + e.getMessage());
            }
            mModeIndex = 0;
            mgr.openCamera("0", new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice camera) {
                    mCameraDevice = camera;
                    createQcfaSession();
                }
                @Override
                public void onDisconnected(CameraDevice camera) {
                    camera.close();
                    mCameraDevice = null;
                }
                @Override
                public void onError(CameraDevice camera, int error) {
                    camera.close();
                    mCameraDevice = null;
                    updateStatus("Camera error: " + error);
                }
            }, mBgHandler);
        } catch (CameraAccessException | SecurityException e) {
            Log.e(TAG, "openCamera failed", e);
            updateStatus("Open failed: " + e.getMessage());
        }
    }

    private void createQcfaSession() {
        if (mCameraDevice == null || !mTextureView.isAvailable()) return;
        int opMode = QCFA_OP_MODES[mModeIndex];
        Log.i(TAG, "Trying QCFA session " + mTargetW + "x" + mTargetH + " opMode=0x" + Integer.toHexString(opMode));
        try {
            if (mImageReader != null) mImageReader.close();
            mImageReader = ImageReader.newInstance(mTargetW, mTargetH, ImageFormat.JPEG, 2);
            mImageReader.setOnImageAvailableListener(reader -> {
                try (Image img = reader.acquireLatestImage()) {
                    if (img != null) saveJpeg(img);
                }
            }, mBgHandler);

            SurfaceTexture st = mTextureView.getSurfaceTexture();
            st.setDefaultBufferSize(1440, 1080);
            Surface previewSurface = new Surface(st);

            SessionConfiguration config = new SessionConfiguration(
                    opMode,
                    Arrays.asList(
                            new OutputConfiguration(previewSurface),
                            new OutputConfiguration(mImageReader.getSurface())
                    ),
                    cmd -> mBgHandler.post(cmd),
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(CameraCaptureSession session) {
                            mSession = session;
                            try {
                                CaptureRequest.Builder b = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                b.addTarget(previewSurface);
                                b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                                b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
                                session.setRepeatingRequest(b.build(), null, mBgHandler);
                                double mp = (mTargetW * (double) mTargetH) / 1_000_000.0;
                                updateStatus(String.format(Locale.US, "READY • %dx%d (%.1f MP) • mode 0x%x",
                                        mTargetW, mTargetH, mp, opMode));
                                runOnUiThread(() -> mShutterBtn.setEnabled(true));
                            } catch (Exception e) {
                                Log.e(TAG, "Preview start failed", e);
                            }
                        }
                        @Override
                        public void onConfigureFailed(CameraCaptureSession session) {
                            Log.w(TAG, "Configure failed for opMode=0x" + Integer.toHexString(opMode));
                            if (mModeIndex + 1 < QCFA_OP_MODES.length) {
                                mModeIndex++;
                                createQcfaSession();
                            } else {
                                updateStatus("QCFA session configure failed");
                            }
                        }
                    });
            mCameraDevice.createCaptureSession(config);
        } catch (Exception e) {
            Log.e(TAG, "createQcfaSession error", e);
            if (mModeIndex + 1 < QCFA_OP_MODES.length) {
                mModeIndex++;
                createQcfaSession();
            } else {
                updateStatus("Error: " + e.getMessage());
            }
        }
    }

    private void capture64MP() {
        if (mCameraDevice == null || mSession == null || mImageReader == null) return;
        runOnUiThread(() -> {
            mShutterBtn.setEnabled(false);
            mStatusView.setText("Capturing 64MP Remosaic...");
        });
        try {
            CaptureRequest.Builder b = mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            b.addTarget(mImageReader.getSurface());
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
            b.set(CaptureRequest.JPEG_QUALITY, (byte) 96);
            b.set(CaptureRequest.JPEG_ORIENTATION, 90);
            mSession.capture(b.build(), null, mBgHandler);
        } catch (Exception e) {
            Log.e(TAG, "capture64MP failed", e);
            updateStatus("Capture error: " + e.getMessage());
            runOnUiThread(() -> mShutterBtn.setEnabled(true));
        }
    }

    private void saveJpeg(Image img) {
        ByteBuffer buf = img.getPlanes()[0].getBuffer();
        byte[] bytes = new byte[buf.remaining()];
        buf.get(bytes);
        int w = img.getWidth();
        int h = img.getHeight();
        String fname = "JIKKA_64MP_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fname);
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/Camera");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri != null) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(bytes);
                }
            }
            double mp = (w * (double) h) / 1_000_000.0;
            String msg = String.format(Locale.US, "Saved %s (%dx%d • %.1f MP • %.1f MB)",
                    fname, w, h, mp, bytes.length / (1024.0 * 1024.0));
            Log.i(TAG, msg);
            updateStatus(msg);
            runOnUiThread(() -> {
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                mShutterBtn.setEnabled(true);
            });
        } catch (Exception e) {
            Log.e(TAG, "saveJpeg failed", e);
            updateStatus("Save error: " + e.getMessage());
            runOnUiThread(() -> mShutterBtn.setEnabled(true));
        }
    }

    private void updateStatus(String msg) {
        runOnUiThread(() -> mStatusView.setText(msg));
    }

    private void closeCamera() {
        if (mSession != null) { mSession.close(); mSession = null; }
        if (mCameraDevice != null) { mCameraDevice.close(); mCameraDevice = null; }
        if (mImageReader != null) { mImageReader.close(); mImageReader = null; }
    }
}
