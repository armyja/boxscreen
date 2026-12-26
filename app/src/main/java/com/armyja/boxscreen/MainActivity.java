package com.armyja.boxscreen;

import android.app.Activity;
import android.app.Presentation;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.res.Configuration;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.display.DisplayManager;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Bundle;
import android.os.Build;
import android.os.BatteryManager;
import android.os.IBinder;
import android.os.RemoteException;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.PointerIcon;
import android.view.Surface;
import android.view.SurfaceControl;
import android.graphics.SurfaceTexture;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.InputDevice;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.PixelCopy;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.net.Uri;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.text.SimpleDateFormat;
import java.util.Date;

import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private static final String TAG = "BoxScreen";
    private static final String GUIDE_ASSET_NAME = "operation_guide_zh_cn.html";
    private static final String GUIDE_BASE_URL = "https://boxscreen.local/";
    private static final int PANEL_SCREENSHOT = 2;
    private static final int SHIZUKU_REQUEST = 410;
    private static final int PICK_WALLPAPER_REQUEST = 411;
    private static final int MAX_DISPLAY_RECOVERY_ATTEMPTS = 12;
    private static final long DISPLAY_RECOVERY_DELAY_MS = 250;

    private static final class SmartisanPalette {
        boolean isDark;
        final ThemeStyle style;
        final boolean glass;
        final boolean clearGlass;
        float darkFactor;
        int pageBg;
        int titleBarTop;
        int titleBarBottom;
        int titleBarBorder;
        int titleBarShadowStart;
        int titleBarIcon;
        int cardBg;
        int appsCardBg;
        int cardBorder;
        int cardShadow;
        int divider;
        int textPrimary;
        int textSecondary;
        int textMuted;
        int textSection;
        int textDisabled;
        int chipBg;
        int chipBorder;
        int accentRedTop;
        int accentRedBottom;
        int accentRedBorder;
        int accentRedPressedTop;
        int accentRedPressedBottom;
        int accentRedPressedBorder;
        int softRedTop;
        int softRedBottom;
        int softRedBorder;
        int softRedPressedTop;
        int softRedPressedBottom;
        int softRedText;
        int accentBlue;
        int accentBlueSoftBg;
        int accentBlueSoftBorder;
        int accentBlueText;
        int amberSoftBg;
        int amberSoftBorder;
        int amberText;
        int btnTop;
        int btnBottom;
        int btnBorder;
        int btnPressedTop;
        int btnPressedBottom;
        int btnPressedBorder;
        int btnShadow;
        int btnDisabledBg;
        int btnDisabledBorder;
        int searchBgTop;
        int searchBgBottom;
        int searchBorder;
        int tilePressedBg;
        int tileFavEditBg;
        int tileFavEditBorder;
        int sliderTrackTop;
        int sliderTrackBottom;
        int sliderTrackBorder;
        int sliderThumbTop;
        int sliderThumbBottom;
        int sliderThumbBorder;
        int switchOffTrack;
        int switchOffBorder;
        int switchOnTrack;
        int switchOnBorder;
        int webBg;

        private SmartisanPalette(boolean dark, ThemeStyle style) {
            this.isDark = dark;
            this.style = style;
            glass = style != ThemeStyle.SMARTISAN;
            clearGlass = style == ThemeStyle.CLEAR;
            this.darkFactor = dark ? 1f : 0f;
            if (dark) {
                pageBg = glass ? 0xff090c12 : 0xff25282d;
                titleBarTop = glass ? 0xd4111620 : 0xff292c31;
                titleBarBottom = glass ? 0xda0c1018 : 0xff292c31;
                titleBarBorder = glass ? 0x30000000 : 0xff1c1e22;
                titleBarShadowStart = glass ? 0x36000000 : 0x48000000;
                titleBarIcon = glass ? 0xfff4f7fc : 0xffd2d3d5;
                cardBg = glass ? 0x7c1d2430 : 0xff34373c;
                appsCardBg = glass ? 0x7c1d2430 : 0xff34373c;
                cardBorder = glass ? 0x34000000 : 0xff23262b;
                cardShadow = glass ? 0x38000000 : 0x40000000;
                divider = glass ? 0x26ffffff : 0xff404348;
                textPrimary = glass ? 0xfff4f7fc : 0xfff2f2f3;
                textSecondary = glass ? 0xffd6deea : 0xffd2d3d5;
                textMuted = glass ? 0xffaeb9ca : 0xff9fa1a4;
                textSection = glass ? 0xff98a4b8 : 0xffd2d3d5;
                textDisabled = glass ? 0xff5f6b7d : 0xff717377;
                chipBg = glass ? 0x2cffffff : 0xff2a2d32;
                chipBorder = glass ? 0x36000000 : 0xff404348;
                accentRedTop = 0xffe45c53;
                accentRedBottom = 0xffcb433b;
                accentRedBorder = glass ? 0x48e45c53 : 0xff962c26;
                accentRedPressedTop = 0xffb3362f;
                accentRedPressedBottom = 0xffc44038;
                accentRedPressedBorder = 0xff82241f;
                softRedTop = glass ? 0x4ce45c53 : 0xff463235;
                softRedBottom = glass ? 0x38c44038 : 0xff3d2b2e;
                softRedBorder = glass ? 0x60f07c74 : 0xff6b4247;
                softRedPressedTop = glass ? 0x68c44038 : 0xff352427;
                softRedPressedBottom = glass ? 0x52b3362f : 0xff3a282b;
                softRedText = 0xfff6948e;
                accentBlue = 0xff5e80d0;
                accentBlueSoftBg = glass ? 0x583b82f6 : 0xff2e3748;
                accentBlueSoftBorder = glass ? 0x8560a5fa : 0xff465875;
                accentBlueText = glass ? 0xffbad6ff : 0xff8eaef6;
                amberSoftBg = glass ? 0x44d97706 : 0xff3f3526;
                amberSoftBorder = glass ? 0x68f59e0b : 0xff675334;
                amberText = 0xfff5bc63;
                btnTop = glass ? 0x2effffff : 0xff41464d;
                btnBottom = glass ? 0x1affffff : 0xff34373c;
                btnBorder = glass ? 0x34000000 : 0xff23262b;
                btnPressedTop = glass ? 0x42ffffff : 0xff484d54;
                btnPressedBottom = glass ? 0x2cffffff : 0xff484d54;
                btnPressedBorder = glass ? 0x42000000 : 0xff1e2025;
                btnShadow = glass ? 0x34000000 : 0x42000000;
                btnDisabledBg = glass ? 0x18ffffff : 0xff303338;
                btnDisabledBorder = glass ? 0x22000000 : 0xff292c31;
                searchBgTop = glass ? 0x24000000 : 0xff292c32;
                searchBgBottom = glass ? 0x1a000000 : 0xff2f3339;
                searchBorder = glass ? 0x28ffffff : 0xff404348;
                tilePressedBg = glass ? 0x30ffffff : 0xff41464d;
                tileFavEditBg = glass ? 0x42e45c53 : 0xff453235;
                tileFavEditBorder = glass ? 0x68f07c74 : 0xff7e484d;
                sliderTrackTop = glass ? 0x34ffffff : 0xff1e2126;
                sliderTrackBottom = glass ? 0x22ffffff : 0xff282c32;
                sliderTrackBorder = glass ? 0x28000000 : 0xff15171b;
                sliderThumbTop = glass ? 0xf2ffffff : 0xff555b65;
                sliderThumbBottom = glass ? 0xd2e4ecf8 : 0xff41464f;
                sliderThumbBorder = glass ? 0x40000000 : 0xff202328;
                switchOffTrack = glass ? 0x34ffffff : 0xff292c32;
                switchOffBorder = glass ? 0x2c000000 : 0xff1c1e22;
                switchOnTrack = glass ? 0xff2d7df6 : 0xff5378ce;
                switchOnBorder = glass ? 0xff1e62d0 : 0xff3c5ca6;
                webBg = glass ? 0xff090c12 : 0xff25282d;
            } else {
                pageBg = glass ? 0xfff5f7fa : 0xfff5f5f5;
                titleBarTop = glass ? 0xdcffffff : 0xffffffff;
                titleBarBottom = glass ? 0xcef2f6fc : 0xffffffff;
                titleBarBorder = glass ? 0x16000000 : 0xffe5e5e6;
                titleBarShadowStart = glass ? 0x120a182c : 0x16000000;
                titleBarIcon = glass ? 0xff18202c : 0xcc000000;
                cardBg = glass ? 0xceffffff : 0xffffffff;
                appsCardBg = glass ? 0xceffffff : 0xffffffff;
                cardBorder = glass ? 0x16000000 : 0xffdedfe2;
                cardShadow = glass ? 0x140a182c : 0x14000000;
                divider = glass ? 0x1e0e1c30 : 0xffe5e5e6;
                textPrimary = glass ? 0xff121720 : 0xcc000000;
                textSecondary = glass ? 0xff495466 : 0x9a000000;
                textMuted = glass ? 0xff6e788a : 0x62000000;
                textSection = glass ? 0xff576274 : 0x66000000;
                textDisabled = glass ? 0xff9aa5b6 : 0xffb3b5ba;
                chipBg = glass ? 0x7affffff : 0xfff5f6f7;
                chipBorder = glass ? 0x18000000 : 0xffdedfe2;
                accentRedTop = 0xffe65c53;
                accentRedBottom = 0xffd1483f;
                accentRedBorder = glass ? 0x48c93d35 : 0xffb43830;
                accentRedPressedTop = 0xffc33d34;
                accentRedPressedBottom = 0xffd1473e;
                accentRedPressedBorder = 0xff9e2e27;
                softRedTop = glass ? 0x2ce65c53 : 0xfffef4f3;
                softRedBottom = glass ? 0x1fd1483f : 0xfffbe9e7;
                softRedBorder = glass ? 0x4de65c53 : 0xffecc5c2;
                softRedPressedTop = glass ? 0x44d1483f : 0xfff2d7d4;
                softRedPressedBottom = glass ? 0x36e65c53 : 0xfff7e2e0;
                softRedText = 0xffce453d;
                accentBlue = glass ? 0xff2875ed : 0xff5e80d0;
                accentBlueSoftBg = glass ? 0x90e4efff : 0xffedf3fc;
                accentBlueSoftBorder = glass ? 0x662875ed : 0xffc7d7f4;
                accentBlueText = glass ? 0xff1655bd : 0xff4a69b3;
                amberSoftBg = glass ? 0x24d97706 : 0xfffef6e8;
                amberSoftBorder = glass ? 0x48d97706 : 0xffedd4a7;
                amberText = 0xffb46b14;
                btnTop = glass ? 0xc6ffffff : 0xffffffff;
                btnBottom = glass ? 0x9ef2f6fc : 0xfff7f7f7;
                btnBorder = glass ? 0x1c000000 : 0xffd7d7d7;
                btnPressedTop = glass ? 0xd6e8f0fa : 0xffececec;
                btnPressedBottom = glass ? 0xc0edf4fc : 0xffececec;
                btnPressedBorder = glass ? 0x26000000 : 0xffc6c6c6;
                btnShadow = glass ? 0x140a182c : 0x16000000;
                btnDisabledBg = glass ? 0x62f2f5fa : 0xfff2f2f2;
                btnDisabledBorder = glass ? 0x14000000 : 0xffe3e4e6;
                searchBgTop = glass ? 0x52ffffff : 0xffeceeef;
                searchBgBottom = glass ? 0x76ffffff : 0xfff4f5f7;
                searchBorder = glass ? 0x18000000 : 0xffdadce0;
                tilePressedBg = glass ? 0x402875ed : 0xffeaecef;
                tileFavEditBg = glass ? 0x26e65c53 : 0xfffdf2f1;
                tileFavEditBorder = glass ? 0x55e65c53 : 0xffe6a9a4;
                sliderTrackTop = glass ? 0x280e1c30 : 0xffd2d5dc;
                sliderTrackBottom = glass ? 0x1c0e1c30 : 0xffe7e9ed;
                sliderTrackBorder = glass ? 0x1e0e1c30 : 0xffbec2ca;
                sliderThumbTop = glass ? 0xfcffffff : 0xffffffff;
                sliderThumbBottom = glass ? 0xe8eef4fc : 0xffeaedf0;
                sliderThumbBorder = glass ? 0x24000000 : 0xffbcbfc6;
                switchOffTrack = glass ? 0x2a0e1c30 : 0xffd7dade;
                switchOffBorder = glass ? 0x1c0e1c30 : 0xffc1c4ca;
                switchOnTrack = glass ? 0xff2875ed : 0xff5378ce;
                switchOnBorder = glass ? 0xff1e5ec4 : 0xff3e61b5;
                webBg = glass ? 0xfff5f7fa : 0xfff5f5f5;
            }
            if (clearGlass) {
                textSecondary = dark ? 0xffecf2fb : 0xff202839;
                textSection = textMuted = dark ? 0xffc3d7e9 : 0xff40526a;
                accentBlueText = dark ? 0xffe1f3ff : 0xff002a69;
                softRedText = dark ? 0xffffdcda : 0xff740f18;
                cardBg = appsCardBg = dark ? 0x3004111e : 0x48ffffff;
                cardBorder = dark ? 0x38ffffff : 0xb8ffffff;
                btnTop = btnBottom = chipBg = dark ? 0x22ffffff : 0x68ffffff;
                btnPressedTop = btnPressedBottom = tilePressedBg = dark ? 0x96030812 : 0x64b7bfcb;
                searchBgTop = searchBgBottom = dark ? 0x4204111e : 0x300c4268;
                searchBorder = chipBorder = btnBorder = btnPressedBorder = accentBlueSoftBorder =
                        dark ? 0x2cffffff : 0x1c000000;
                accentBlueSoftBg = dark ? 0x66245387 : 0x5cafd9ff;
            }
        }

        static SmartisanPalette of(boolean dark) {
            return new SmartisanPalette(dark, ThemeStyle.SMARTISAN);
        }

        void setInterpolated(SmartisanPalette light, SmartisanPalette dark, float factor) {
            float t = Math.max(0f, Math.min(1f, factor));
            this.darkFactor = t;
            this.isDark = t >= 0.5f;
            this.pageBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.pageBg, dark.pageBg, t);
            this.titleBarTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.titleBarTop, dark.titleBarTop, t);
            this.titleBarBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.titleBarBottom, dark.titleBarBottom, t);
            this.titleBarBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.titleBarBorder, dark.titleBarBorder, t);
            this.titleBarShadowStart = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.titleBarShadowStart, dark.titleBarShadowStart, t);
            this.titleBarIcon = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.titleBarIcon, dark.titleBarIcon, t);
            this.cardBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.cardBg, dark.cardBg, t);
            this.appsCardBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.appsCardBg, dark.appsCardBg, t);
            this.cardBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.cardBorder, dark.cardBorder, t);
            this.cardShadow = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.cardShadow, dark.cardShadow, t);
            this.divider = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.divider, dark.divider, t);
            this.textPrimary = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.textPrimary, dark.textPrimary, t);
            this.textSecondary = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.textSecondary, dark.textSecondary, t);
            this.textMuted = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.textMuted, dark.textMuted, t);
            this.textSection = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.textSection, dark.textSection, t);
            this.textDisabled = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.textDisabled, dark.textDisabled, t);
            this.chipBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.chipBg, dark.chipBg, t);
            this.chipBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.chipBorder, dark.chipBorder, t);
            this.accentRedTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedTop, dark.accentRedTop, t);
            this.accentRedBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedBottom, dark.accentRedBottom, t);
            this.accentRedBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedBorder, dark.accentRedBorder, t);
            this.accentRedPressedTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedPressedTop, dark.accentRedPressedTop, t);
            this.accentRedPressedBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedPressedBottom, dark.accentRedPressedBottom, t);
            this.accentRedPressedBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentRedPressedBorder, dark.accentRedPressedBorder, t);
            this.softRedTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedTop, dark.softRedTop, t);
            this.softRedBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedBottom, dark.softRedBottom, t);
            this.softRedBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedBorder, dark.softRedBorder, t);
            this.softRedPressedTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedPressedTop, dark.softRedPressedTop, t);
            this.softRedPressedBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedPressedBottom, dark.softRedPressedBottom, t);
            this.softRedText = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.softRedText, dark.softRedText, t);
            this.accentBlue = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentBlue, dark.accentBlue, t);
            this.accentBlueSoftBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentBlueSoftBg, dark.accentBlueSoftBg, t);
            this.accentBlueSoftBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentBlueSoftBorder, dark.accentBlueSoftBorder, t);
            this.accentBlueText = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.accentBlueText, dark.accentBlueText, t);
            this.amberSoftBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.amberSoftBg, dark.amberSoftBg, t);
            this.amberSoftBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.amberSoftBorder, dark.amberSoftBorder, t);
            this.amberText = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.amberText, dark.amberText, t);
            this.btnTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnTop, dark.btnTop, t);
            this.btnBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnBottom, dark.btnBottom, t);
            this.btnBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnBorder, dark.btnBorder, t);
            this.btnPressedTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnPressedTop, dark.btnPressedTop, t);
            this.btnPressedBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnPressedBottom, dark.btnPressedBottom, t);
            this.btnPressedBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnPressedBorder, dark.btnPressedBorder, t);
            this.btnShadow = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnShadow, dark.btnShadow, t);
            this.btnDisabledBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnDisabledBg, dark.btnDisabledBg, t);
            this.btnDisabledBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.btnDisabledBorder, dark.btnDisabledBorder, t);
            this.searchBgTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.searchBgTop, dark.searchBgTop, t);
            this.searchBgBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.searchBgBottom, dark.searchBgBottom, t);
            this.searchBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.searchBorder, dark.searchBorder, t);
            this.tilePressedBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.tilePressedBg, dark.tilePressedBg, t);
            this.tileFavEditBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.tileFavEditBg, dark.tileFavEditBg, t);
            this.tileFavEditBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.tileFavEditBorder, dark.tileFavEditBorder, t);
            this.sliderTrackTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderTrackTop, dark.sliderTrackTop, t);
            this.sliderTrackBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderTrackBottom, dark.sliderTrackBottom, t);
            this.sliderTrackBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderTrackBorder, dark.sliderTrackBorder, t);
            this.sliderThumbTop = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderThumbTop, dark.sliderThumbTop, t);
            this.sliderThumbBottom = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderThumbBottom, dark.sliderThumbBottom, t);
            this.sliderThumbBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.sliderThumbBorder, dark.sliderThumbBorder, t);
            this.switchOffTrack = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.switchOffTrack, dark.switchOffTrack, t);
            this.switchOffBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.switchOffBorder, dark.switchOffBorder, t);
            this.switchOnTrack = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.switchOnTrack, dark.switchOnTrack, t);
            this.switchOnBorder = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.switchOnBorder, dark.switchOnBorder, t);
            this.webBg = LiquidGlassEngine.LiquidGlassParams.lerpColor(light.webBg, dark.webBg, t);
        }
    }

    private static final int THEME_MODE_SYSTEM = 0;
    private static final int THEME_MODE_LIGHT = 1;
    private static final int THEME_MODE_DARK = 2;
    private static final String PREF_THEME_MODE = "theme_mode";
    private static final String PREF_APP_ICON_PACK = "app_icon_pack";
    private static final int LAYOUT_CONFIG_MASK = ActivityInfo.CONFIG_ORIENTATION
            | ActivityInfo.CONFIG_SCREEN_SIZE
            | ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE
            | ActivityInfo.CONFIG_SCREEN_LAYOUT
            | ActivityInfo.CONFIG_DENSITY
            | ActivityInfo.CONFIG_FONT_SCALE
            | ActivityInfo.CONFIG_LAYOUT_DIRECTION
            | ActivityInfo.CONFIG_UI_MODE;
    private Configuration lastConfiguration;
    private ThemeStyle themeStyle = ThemeStyle.SMARTISAN;
    private android.app.Dialog settingsDialog;
    private Runnable applySettingsTheme;
    private TextView externalWallpaperStatusView;
    private TextView quickTileSummaryView;
    private TextView notificationAccessSummaryView;
    private QuickTileManager quickTileManager;
    private final BoxScreenNotificationService.Listener notificationListener = this::invalidateMousePointer;
    private boolean updateCheckRunning;

    private void invalidateMousePointer() {
        if (mousePointerView != null) mousePointerView.invalidate();
    }
    private int batteryPercent = -1;
    private int batteryStatus = BatteryManager.BATTERY_STATUS_UNKNOWN;
    private boolean batteryPlugged;
    private String statusClock;
    private final BroadcastReceiver statusInfoReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 0);
                int percent = level >= 0 && scale > 0 ? Math.min(100, Math.round(100f * level / scale)) : -1;
                int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN);
                boolean plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                if (batteryPercent == percent && batteryStatus == status && batteryPlugged == plugged) return;
                batteryPercent = percent;
                batteryStatus = status;
                batteryPlugged = plugged;
            } else {
                statusClock = null;
            }
            if (mousePointerView != null && mousePointerView.statusBarVisible) mousePointerView.invalidate();
        }
    };
    private int themeMode = THEME_MODE_SYSTEM;
    private boolean systemNightMode;
    private boolean darkMode;
    private SmartisanPalette theme = SmartisanPalette.of(false);
    private final Handler densityResizeHandler = new Handler();
    private final Runnable applyPendingDensity = this::resizeVirtualDisplayForDensity;
    private final Handler displayRecoveryHandler = new Handler();
    private final Runnable recoverExternalDisplay = this::recoverExternalDisplay;
    private int densityRefreshGeneration;

    private DisplayManager displayManager;
    private InputManager inputManager;
    private volatile boolean gamepadClearPending;
    private int baseWidth;
    private int baseHeight;
    private int densityDpi = 250;
    private int landscapeDensityDpi = 250;
    private int portraitDensityDpi = 250;
    private boolean densityInitialized;
    private volatile int virtualDisplayId = -1;
    private boolean captureBlockedDisplay;
    private int transitionFramesRemaining;
    private int displayRecoveryAttempts;
    private boolean portraitMode;
    private boolean startPending;
    private boolean reconnectOutputAfterDisplayChange;
    private String pendingLaunchPackage;
    private boolean splitOpening;
    private boolean splitActive;
    private boolean splitChoosing;
    private boolean splitPickerFirst;
    private boolean splitLastFirst = true;
    private String splitFirstPackage;
    private String splitSecondPackage;
    private float splitRatio = 0.5f;
    private String pendingLaunchActivity;
    private boolean autoMouseSuppressed;
    private boolean phoneScreenDimmed;
    private boolean systemBarsHiddenForBlackout;
    private int previousSystemUiVisibility;
    private float previousWindowBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;

    private LinearLayout content;
    private FrameLayout rootLayout;
    private FrameLayout homeBackdropSource;
    private FrameLayout topBarHost;
    private LiquidGlassEngine.LiquidGlassBackdropView homeTopBarGlass;
    private LinearLayout topBarContainer;
    private TextView topBarTitle;
    private View topBarDivider;
    private View topBarShadow;
    private ScrollView mainScroll;
    private ImageView settingsButton;
    private View blackScreenOverlay;
    private TextView statusView;
    private TextView sectionControlTitle;
    private LiquidGlassEngine.LiquidGlassCardLayout controlCard;
    private View cardDivider1;
    private View cardDivider2;
    private View monitorStatusDot;
    private TextView monitorView;
    private TextView monitorMetaView;
    private TextView shizukuBadge;
    private Button blackoutButton;
    private Button stopButton;
    private TextView densityTitleView;
    private TextView densityRangeView;
    private TextView densityView;
    private SmartisanSliderView densitySlider;
    private TextView appsSectionTitle;
    private LinearLayout searchContainer;
    private ImageView searchIconView;
    private LiquidGlassEngine.LiquidGlassCardLayout appsCard;
    private GridLayout appGrid;
    private EditText appSearch;
    private TextView searchClearButton;
    private TextView appsCountView;
    private TextView appsEmptyView;
    private android.app.Dialog guideDialog;
    private WebView guideWebView;
    private LinearLayout guideContainer;
    private LinearLayout guideTopBar;
    private TextView guideTitleView;
    private ImageView guideCloseButton;
    private View guideTopDivider;
    private View guideTopShadow;
    /**
     * Large outputs (above roughly 1200p) hold each frame for one vsync before presenting:
     * at those sizes the direct path loses ~1 frame in 8. Smaller outputs compose fast
     * enough to stay direct, which keeps latency and CPU at their minimum.
     */
    private static final long BUFFERED_OUTPUT_MIN_PIXELS = 2_500_000L;
    private Button editFavoritesButton;
    private List<ResolveInfo> appEntries = Collections.emptyList();
    private final ArrayList<String> recentAppPackages = new ArrayList<>();
    private String currentVirtualPackage;
    private Set<String> favoritePackages = new HashSet<>();
    private Set<String> mouseModePackages = new HashSet<>();
    private Set<String> densityCompatPackages = new HashSet<>();
    private ArrayList<ResolveInfo> quickPanelAppCache;
    private final java.util.HashMap<String, ResolveInfo> launcherByPackage = new java.util.HashMap<>();
    private final java.util.HashMap<String, String> launcherLabelCache = new java.util.HashMap<>();
    private final java.util.HashMap<String, android.graphics.drawable.Drawable> launcherIconCache = new java.util.HashMap<>();
    private final java.util.HashMap<String, android.graphics.drawable.Drawable> panelLauncherIconCache = new java.util.HashMap<>();
    private final java.util.HashMap<String, android.graphics.drawable.Drawable> recentIconCache = new java.util.HashMap<>();
    private IconPackManager iconPackManager;
    private String selectedIconPack = "";
    private final java.util.HashMap<String, String> panelDisplayLabelCache = new java.util.HashMap<>();
    private boolean showSystemApps;
    private boolean editFavorites;
    private int appColumns;
    private float appGridDensity;
    private boolean appGridRetryScheduled;

    /**
     * Retry populating the grid until it really has a width and a column count. A single
     * post() is not enough: after a density change the grid can be measured again with
     * width 0 for several frames, and a one-shot retry leaves the list empty for good.
     */
    private void scheduleAppGridRetry() {
        if (appGrid == null) return;
        if (appGridRetryScheduled) return;
        appGridRetryScheduled = true;
        appGrid.getViewTreeObserver().addOnPreDrawListener(
                new android.view.ViewTreeObserver.OnPreDrawListener() {
                    @Override public boolean onPreDraw() {
                        if (appGrid == null || !appGridRetryScheduled) {
                            removeListener(this);
                            return true;
                        }
                        if (appGrid.getWidth() <= 0) return true;
                        appGridRetryScheduled = false;
                        removeListener(this);
                        updateAppGridColumns(appGrid.getWidth());
                        return true;
                    }
                });
    }

    private void removeListener(android.view.ViewTreeObserver.OnPreDrawListener listener) {
        if (appGrid == null) return;
        android.view.ViewTreeObserver observer = appGrid.getViewTreeObserver();
        if (observer.isAlive() && observer != null) observer.removeOnPreDrawListener(listener);
    }
    private Button modeButton;
    private Button mouseRouteButton;
    private boolean mouseBound;
    private String boundMouseDescriptor;
    private View outputSurface;
    private View previousOutputSurface;
    private MousePointerView mousePointerView;
    private Presentation presentation;
    // The instance holding the physical presentation owns the running virtual screen.
    private static MainActivity outputOwner;
    private static final Set<MainActivity> controlActivities = new HashSet<>();
    private boolean returningControls;
    private boolean blackoutWhenOnPrimary;
    private boolean screenshotInProgress;
    private Bitmap screenshotPreviewBitmap;
    private Uri screenshotPreviewUri;
    private boolean screenshotPreviewExpanded;
    private String screenshotPreviewMessage;
    private final Handler screenshotPreviewHandler = new Handler();
    private final Runnable hideScreenshotPreview = this::dismissScreenshotPreview;
    private final Runnable clearScreenshotPreviewMessage = () -> {
        screenshotPreviewMessage = null;
        if (mousePointerView != null) mousePointerView.invalidate();
    };
    private volatile IDisplayService displayService;
    private Shizuku.UserServiceArgs shizukuServiceArgs;
    private final ServiceConnection shizukuServiceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            displayService = IDisplayService.Stub.asInterface(binder);
            updateMonitorLabel();
            if (virtualDisplayId < 0) restorePrimaryDensity();
            updateShizukuBadge();
            ensureNotificationListenerPermissionAsync();
            status("Shizuku 主机服务已连接");
            if (startPending) {
                startPending = false;
                showExternalOutput();
            }
            syncSplitState();
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            displayService = null;
            virtualDisplayId = -1;
            if (outputOwner == MainActivity.this) stopOutput();
            updateMonitorLabel();
            updateMouseRouteButton();
            updateShizukuBadge();
            status("Shizuku 服务已断开");
        }
    };

    private final Shizuku.OnRequestPermissionResultListener permissionListener = (requestCode, grantResult) -> {
        updateShizukuBadge();
        if (requestCode == SHIZUKU_REQUEST && grantResult == PackageManager.PERMISSION_GRANTED) {
            bindShizukuService();
        } else if (requestCode == SHIZUKU_REQUEST) {
            startPending = false;
            status("未授予 Shizuku 权限");
        }
    };

    private final Shizuku.OnBinderReceivedListener binderReceivedListener =
            () -> runOnUiThread(this::updateShizukuBadge);

    private final Shizuku.OnBinderDeadListener binderDeadListener =
            () -> runOnUiThread(this::updateShizukuBadge);

    private final InputManager.InputDeviceListener inputDeviceListener = new InputManager.InputDeviceListener() {
        @Override public void onInputDeviceAdded(int deviceId) {
            if (presentation != null && virtualDisplayId >= 0) clearGamepadDisplayAssociations();
        }
        @Override public void onInputDeviceRemoved(int deviceId) { }
        @Override public void onInputDeviceChanged(int deviceId) { }
    };

    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int displayId) {
            handleMonitorChange(displayId, 0);
        }
        @Override public void onDisplayRemoved(int displayId) {
            if (presentation != null) {
                if (displayId != presentation.getDisplay().getDisplayId()) return;
                beginExternalDisplayRecovery();
            }
            updateMonitorLabel();
        }
        @Override public void onDisplayChanged(int displayId) {
            handleMonitorChange(displayId, DISPLAY_RECOVERY_DELAY_MS);
        }
    };

    private void handleMonitorChange(int displayId, long delayMs) {
        // A running output belongs to its Presentation, even if a larger display appears.
        if (presentation != null) {
            if (displayId != presentation.getDisplay().getDisplayId()) return;
            if (!isPhysicalOutput(presentation.getDisplay())) {
                beginExternalDisplayRecovery();
            } else {
                if (refreshExternalDisplayGeometry()) resizeVirtualDisplay();
                updateOutputLayout();
            }
        } else {
            Display display = displayManager.getDisplay(displayId);
            if (!isPresentationCandidate(display)) return;
            if (displayService != null && !isPhysicalOutput(display)) return;
            if (reconnectOutputAfterDisplayChange && displayService != null) {
                scheduleExternalDisplayRecovery(delayMs);
            }
        }
        updateMonitorLabel();
    }

    /**
     * The phone panel is laid out once and must fit whatever density the device reports. A
     * DPI-sync override or a restore after an update can swing it from ~400 to 560 dpi, which
     * pushes the app list below the fold on a short landscape screen. Pin the panel's own
     * density so the layout (and the visible app list) never depends on that global value.
     */
    @Override
    protected void attachBaseContext(android.content.Context base) {
        android.content.res.Configuration config =
                new android.content.res.Configuration(base.getResources().getConfiguration());
        // Keep the panel near the density it was designed for: about 1000dp across the long
        // side, but never coarser than 480 dpi (which is what used to hide the app list).
        int currentDpi = config.densityDpi;
        int longSidePx = Math.round(Math.max(config.screenWidthDp, config.screenHeightDp)
                * currentDpi / 160f);
        int targetDpi = longSidePx > 0 ? Math.round(longSidePx / 1000f * 160f) : 400;
        config.densityDpi = Math.max(320, Math.min(480, targetDpi));
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            nativeStatusBar = getPackageManager().getApplicationInfo(
                    "com.armyja.boxscreenstatusbarhook", 0).enabled;
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            nativeStatusBar = false;
        }
        IntentFilter statusFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        statusFilter.addAction(Intent.ACTION_TIME_TICK);
        statusFilter.addAction(Intent.ACTION_TIME_CHANGED);
        statusFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        statusFilter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        registerReceiver(statusInfoReceiver, statusFilter);
        Intent stickyBattery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (stickyBattery != null) statusInfoReceiver.onReceive(this, stickyBattery);
        controlActivities.add(this);
        android.content.SharedPreferences preferences = getPreferences(MODE_PRIVATE);
        themeStyle = ThemeStyle.read(preferences);
        themeMode = preferences.getInt(PREF_THEME_MODE, THEME_MODE_SYSTEM);
        if (themeMode < THEME_MODE_SYSTEM || themeMode > THEME_MODE_DARK) {
            themeMode = THEME_MODE_SYSTEM;
        }
        systemNightMode = isNightConfig(currentSystemConfiguration());
        lastConfiguration = new Configuration(currentSystemConfiguration());
        darkMode = resolveDarkMode();
        theme = new SmartisanPalette(darkMode, themeStyle);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applySystemBarTheme(getWindow(), theme);
        displayManager = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        displayManager.registerDisplayListener(displayListener, new Handler());
        inputManager = (InputManager) getSystemService(INPUT_SERVICE);
        if (inputManager != null) {
            inputManager.registerInputDeviceListener(inputDeviceListener, new Handler());
        }
        Shizuku.addRequestPermissionResultListener(permissionListener);
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
        Shizuku.addBinderDeadListener(binderDeadListener);
        showSystemApps = preferences.getBoolean("show_system_apps", false);
        selectedIconPack = preferences.getString(PREF_APP_ICON_PACK, "");
        iconPackManager = new IconPackManager(this);
        iconPackManager.select(selectedIconPack);
        quickTileManager = new QuickTileManager(this, preferences, () -> {
            if (mousePointerView != null) mousePointerView.invalidate();
        });
        BoxScreenNotificationService.addListener(notificationListener);
        BoxScreenNotificationService.requestRebindIfNeeded(this);
        favoritePackages = new HashSet<>(preferences.getStringSet("favorite_apps", Collections.emptySet()));
        mouseModePackages = new HashSet<>(preferences.getStringSet("mouse_mode_apps", Collections.emptySet()));
        densityCompatPackages = new HashSet<>(preferences.getStringSet("density_compat_apps", Collections.emptySet()));
        String savedRecentApps = preferences.getString("recent_apps", "");
        if (!savedRecentApps.isEmpty()) {
            for (String packageName : savedRecentApps.split("\\n")) {
                if (!packageName.isEmpty() && !recentAppPackages.contains(packageName)) {
                    recentAppPackages.add(packageName);
                }
            }
        }
        int savedDensity = preferences.getInt("virtual_density", 0);
        int savedLandscapeDensity = preferences.getInt("virtual_density_landscape", 0);
        int savedPortraitDensity = preferences.getInt("virtual_density_portrait", 0);
        int fallbackDensity = savedDensity >= 140 && savedDensity <= 600
                ? normalizeDensity(savedDensity) : 250;
        landscapeDensityDpi = savedLandscapeDensity >= 140 && savedLandscapeDensity <= 600
                ? normalizeDensity(savedLandscapeDensity) : fallbackDensity;
        portraitDensityDpi = savedPortraitDensity >= 140 && savedPortraitDensity <= 600
                ? normalizeDensity(savedPortraitDensity) : fallbackDensity;
        densityDpi = landscapeDensityDpi;
        densityInitialized = (savedDensity >= 140 && savedDensity <= 600)
                || (savedLandscapeDensity >= 140 && savedLandscapeDensity <= 600)
                || (savedPortraitDensity >= 140 && savedPortraitDensity <= 600);
        showRoleScreen();
        if (outputOwner == null && preferences.getBoolean("primary_density_restore_pending", false)
                && Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            bindShizukuService();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        statusClock = null;
        systemNightMode = isNightConfig(currentSystemConfiguration());
        ThemeStyle savedStyle = ThemeStyle.read(getPreferences(MODE_PRIVATE));
        int savedMode = getPreferences(MODE_PRIVATE).getInt(PREF_THEME_MODE, THEME_MODE_SYSTEM);
        if (savedMode < THEME_MODE_SYSTEM || savedMode > THEME_MODE_DARK) savedMode = THEME_MODE_SYSTEM;
        int prevMode = themeMode;
        ThemeStyle prevStyle = themeStyle;
        themeMode = savedMode;
        themeStyle = savedStyle;
        boolean savedDark = resolveDarkMode();
        if (savedMode != prevMode || savedStyle != prevStyle || savedDark != darkMode) {
            applyThemeModeState(savedMode);
        }
        applyPendingPrimaryBlackout();
        updateMonitorLabel();
        updateShizukuBadge();
        ensureNotificationListenerPermissionAsync();
        refreshSettingsSummaries();
        if (mousePointerView != null) mousePointerView.invalidate();
        if (appGrid != null) refreshLaunchableApps();
        syncSplitState();
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        int diff = lastConfiguration == null ? ~0 : lastConfiguration.diff(newConfig);
        lastConfiguration = new Configuration(newConfig);
        syncSystemNightAcrossInstances(isNightConfig(newConfig));
        if ((diff & LAYOUT_CONFIG_MASK) != 0) {
            applyPendingPrimaryBlackout();
            updateMonitorLabel();
            if (refreshExternalDisplayGeometry()) resizeVirtualDisplay();
            updateOutputLayout();
            if (appGrid != null) {
                GridLayout grid = appGrid;
                grid.post(() -> {
                    if (appGrid != grid || grid.getWidth() <= 0) return;
                    updateAppGridColumns(grid.getWidth());
                    rebuildAppsGrid();
                });
            }
        }
        Log.i(TAG, "phone configuration changed diff=0x" + Integer.toHexString(diff)
                + " orientation=" + newConfig.orientation
                + " dark=" + darkMode + " virtualDisplay=" + virtualDisplayId);
    }

    @Override protected void onDestroy() {
        controlActivities.remove(this);
        if (outputOwner == this) outputOwner = null;
        dismissScreenshotPreview();
        if (outputOwner == null) restorePrimaryDensity();
        densityResizeHandler.removeCallbacks(applyPendingDensity);
        displayRecoveryHandler.removeCallbacks(recoverExternalDisplay);
        splitCheckHandler.removeCallbacks(splitCheck);
        splitCheckExecutor.shutdown();
        if (displayService != null && virtualDisplayId >= 0) {
            try { displayService.releaseDisplay(); }
            catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "failed to release display on activity destroy", e);
            }
            virtualDisplayId = -1;
        }
        if (settingsDialog != null) settingsDialog.dismiss();
        try {
            unregisterReceiver(statusInfoReceiver);
        } catch (IllegalArgumentException ignored) { }
        BoxScreenNotificationService.removeListener(notificationListener);
        if (quickTileManager != null) quickTileManager.release();
        dismissGuideDialog();
        restorePhoneScreen();
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        Shizuku.removeBinderReceivedListener(binderReceivedListener);
        Shizuku.removeBinderDeadListener(binderDeadListener);
        if (presentation != null) presentation.dismiss();
        if (displayManager != null) displayManager.unregisterDisplayListener(displayListener);
        if (inputManager != null) inputManager.unregisterInputDeviceListener(inputDeviceListener);
        if (shizukuServiceArgs != null) {
            try { Shizuku.unbindUserService(shizukuServiceArgs, shizukuServiceConnection, outputOwner == null); }
            catch (RuntimeException ignored) { }
        }
        if (outputOwner == null) KeepAliveService.stop(this);
        super.onDestroy();
    }

    private void showRoleScreen() {
        rootLayout = new FrameLayout(this);

        homeBackdropSource = new FrameLayout(this);
        mainScroll = new ScrollView(this);
        mainScroll.setClipToPadding(false);
        mainScroll.setVerticalScrollBarEnabled(false);
        mainScroll.setHorizontalScrollBarEnabled(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(12), dp(14), dp(18));
        mainScroll.addView(content, new FrameLayout.LayoutParams(-1, -2));
        mainScroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int bottomInset;
            if (Build.VERSION.SDK_INT >= 30) {
                bottomInset = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            } else {
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            content.setPadding(dp(14), dp(12), dp(14), dp(20) + bottomInset);
            return insets;
        });
        mainScroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> {
            if (homeTopBarGlass != null) homeTopBarGlass.invalidateBackdrop();
        });
        homeBackdropSource.addView(mainScroll, new FrameLayout.LayoutParams(-1, -1));
        rootLayout.addView(homeBackdropSource, new FrameLayout.LayoutParams(-1, -1));

        topBarHost = new FrameLayout(this);
        homeTopBarGlass = new LiquidGlassEngine.LiquidGlassBackdropView(this);
        homeTopBarGlass.bindBackdropSource(homeBackdropSource);
        topBarHost.addView(homeTopBarGlass, new FrameLayout.LayoutParams(-1, 0, Gravity.TOP));

        topBarContainer = new LinearLayout(this);
        topBarContainer.setOrientation(LinearLayout.VERTICAL);
        topBarContainer.setOnApplyWindowInsetsListener((view, insets) -> {
            int topInset;
            if (Build.VERSION.SDK_INT >= 30) {
                topInset = insets.getInsets(WindowInsets.Type.statusBars()).top;
            } else {
                topInset = insets.getSystemWindowInsetTop();
            }
            view.setPadding(0, topInset, 0, 0);
            return insets;
        });

        FrameLayout barInner = new FrameLayout(this);
        barInner.setPadding(dp(14), 0, dp(14), 0);
        topBarContainer.addView(barInner, new LinearLayout.LayoutParams(-1, dp(52)));

        topBarTitle = text("BoxScreen", 18, true, theme.textPrimary);
        topBarTitle.setLetterSpacing(0.02f);
        barInner.addView(topBarTitle, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        settingsButton = createTitleBarIconButton(R.drawable.ic_settings, "设置", v -> showSettings());
        barInner.addView(settingsButton, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.END | Gravity.CENTER_VERTICAL));

        topBarDivider = new View(this);
        topBarContainer.addView(topBarDivider, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        topBarHost.addView(topBarContainer, new FrameLayout.LayoutParams(-1, -2));
        rootLayout.addView(topBarHost, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        topBarShadow = new View(this);
        FrameLayout.LayoutParams shadowParams = new FrameLayout.LayoutParams(-1, dp(4), Gravity.TOP);
        rootLayout.addView(topBarShadow, shadowParams);

        topBarContainer.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> {
            int barH = Math.max(0, b - t);
            if (homeTopBarGlass != null && homeTopBarGlass.getLayoutParams() instanceof FrameLayout.LayoutParams glp
                    && glp.height != barH) {
                glp.height = barH;
                homeTopBarGlass.setLayoutParams(glp);
            }
            if (mainScroll != null && mainScroll.getPaddingTop() != barH) {
                mainScroll.setPadding(0, barH, 0, 0);
            }
            if (topBarShadow != null && topBarShadow.getLayoutParams() instanceof FrameLayout.LayoutParams lp
                    && lp.topMargin != barH) {
                lp.topMargin = barH;
                topBarShadow.setLayoutParams(lp);
            }
            if (homeTopBarGlass != null) homeTopBarGlass.invalidateBackdrop();
        });

        setContentView(rootLayout);

        statusView = text("", 12, false, theme.accentBlueText);
        statusView.setPadding(dp(12), dp(8), dp(12), dp(8));
        statusView.setVisibility(View.GONE);
        content.addView(statusView, margins(0, 0, 0, 10));

        showHostControls();
        applySmartisanTheme();
    }

    private void showHostControls() {
        sectionControlTitle = text("外接显示器与控制", 12, true, theme.textSection);
        content.addView(sectionControlTitle, margins(6, 0, 6, 6));

        controlCard = new LiquidGlassEngine.LiquidGlassCardLayout(this);
        controlCard.setOrientation(LinearLayout.VERTICAL);
        controlCard.setPadding(dp(14), dp(13), dp(14), dp(12));
        content.addView(controlCard, margins(0, 0, 0, 14));

        LinearLayout monitorHeader = new LinearLayout(this);
        monitorHeader.setOrientation(LinearLayout.HORIZONTAL);
        monitorHeader.setGravity(Gravity.CENTER_VERTICAL);
        controlCard.addView(monitorHeader, fullWidth());

        monitorStatusDot = new View(this);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(9), dp(9));
        dotParams.setMargins(0, 0, dp(10), 0);
        monitorHeader.addView(monitorStatusDot, dotParams);

        LinearLayout monitorCol = new LinearLayout(this);
        monitorCol.setOrientation(LinearLayout.VERTICAL);
        monitorHeader.addView(monitorCol, new LinearLayout.LayoutParams(0, -2, 1f));

        monitorView = text("", 14, true, theme.textPrimary);
        monitorCol.addView(monitorView, fullWidth());

        monitorMetaView = text("", 11.5f, false, theme.textSecondary);
        monitorCol.addView(monitorMetaView, margins(0, 2, 0, 0));

        shizukuBadge = text("", 11, true, theme.textSecondary);
        shizukuBadge.setPadding(dp(9), dp(4), dp(9), dp(4));
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(-2, -2);
        badgeParams.setMargins(dp(8), 0, 0, 0);
        monitorHeader.addView(shizukuBadge, badgeParams);

        cardDivider1 = new View(this);
        LinearLayout.LayoutParams div1Params = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        div1Params.setMargins(0, dp(11), 0, dp(11));
        controlCard.addView(cardDivider1, div1Params);

        LinearLayout primaryActions = new LinearLayout(this);
        primaryActions.setOrientation(LinearLayout.HORIZONTAL);
        controlCard.addView(primaryActions, margins(0, 0, 0, 8));
        mouseRouteButton = button("开启鼠标");
        LinearLayout.LayoutParams actionCell = weighted();
        actionCell.setMargins(0, 0, dp(4), 0);
        primaryActions.addView(mouseRouteButton, actionCell);
        mouseRouteButton.setOnClickListener(v -> toggleMouseRoute());

        modeButton = button(portraitMode ? "竖屏 · 切换横屏" : "横屏 · 切换竖屏");
        LinearLayout.LayoutParams modeCell = weighted();
        modeCell.setMargins(dp(4), 0, 0, 0);
        primaryActions.addView(modeButton, modeCell);
        modeButton.setOnClickListener(v -> setPortraitMode(!portraitMode));

        LinearLayout secondaryActions = new LinearLayout(this);
        secondaryActions.setOrientation(LinearLayout.HORIZONTAL);
        controlCard.addView(secondaryActions, margins(0, 0, 0, 0));

        blackoutButton = button("手机黑屏");
        LinearLayout.LayoutParams blackoutCell = weighted();
        blackoutCell.setMargins(0, 0, dp(4), 0);
        secondaryActions.addView(blackoutButton, blackoutCell);
        blackoutButton.setOnClickListener(v -> dimAndBlackoutPhoneScreen());

        stopButton = button("停止输出");
        LinearLayout.LayoutParams stopCell = weighted();
        stopCell.setMargins(dp(4), 0, 0, 0);
        secondaryActions.addView(stopButton, stopCell);
        stopButton.setOnClickListener(v -> stopOutput());

        cardDivider2 = new View(this);
        LinearLayout.LayoutParams div2Params = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        div2Params.setMargins(0, dp(11), 0, dp(10));
        controlCard.addView(cardDivider2, div2Params);

        LinearLayout densityRow = new LinearLayout(this);
        densityRow.setOrientation(LinearLayout.HORIZONTAL);
        densityRow.setGravity(Gravity.CENTER_VERTICAL);
        controlCard.addView(densityRow, margins(0, 0, 0, 4));

        densityTitleView = text("虚拟屏 DPI", 13, true, theme.textPrimary);
        densityRow.addView(densityTitleView, new LinearLayout.LayoutParams(-2, -2));

        densityView = text(densityDpi + " DPI", 11, true, theme.accentBlueText);
        densityView.setPadding(dp(7), dp(2), dp(7), dp(2));
        LinearLayout.LayoutParams densityChipParams = new LinearLayout.LayoutParams(-2, -2);
        densityChipParams.setMargins(dp(8), 0, 0, 0);
        densityRow.addView(densityView, densityChipParams);

        View densitySpacer = new View(this);
        densityRow.addView(densitySpacer, new LinearLayout.LayoutParams(0, dp(1), 1f));

        densityRangeView = text("140 — 600", 11, false, theme.textMuted);
        densityRow.addView(densityRangeView, new LinearLayout.LayoutParams(-2, -2));

        densitySlider = new SmartisanSliderView(this);
        densitySlider.setMax(46);
        densitySlider.setProgress(Math.max(0, Math.min(46, (densityDpi - 140) / 10)));
        controlCard.addView(densitySlider, margins(0, 4, 0, 0));
        densitySlider.setListener(new SmartisanSliderView.OnSliderChangeListener() {
            @Override public void onProgressChanged(int progress, boolean fromUser) {
                updateDensitySetting(140 + progress * 10, fromUser);
            }
            @Override public void onStopTrackingTouch() {
                densityResizeHandler.removeCallbacks(applyPendingDensity);
                if (mousePointerView != null) mousePointerView.applyPanelDensity();
                resizeVirtualDisplay();
            }
        });

        LinearLayout appsHeader = new LinearLayout(this);
        appsHeader.setOrientation(LinearLayout.HORIZONTAL);
        appsHeader.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(appsHeader, margins(6, 0, 2, 8));

        appsSectionTitle = text("可启动的应用", 12.5f, true, theme.textSection);
        appsHeader.addView(appsSectionTitle, new LinearLayout.LayoutParams(-2, -2));

        appsCountView = text("0", 10.5f, true, theme.textSecondary);
        appsCountView.setPadding(dp(7), dp(2), dp(7), dp(2));
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-2, -2);
        countParams.setMargins(dp(7), 0, 0, 0);
        appsHeader.addView(appsCountView, countParams);

        View appsSpacer = new View(this);
        appsHeader.addView(appsSpacer, new LinearLayout.LayoutParams(0, dp(1), 1f));

        editFavoritesButton = button("编辑收藏");
        editFavoritesButton.setTextSize(11.5f);
        editFavoritesButton.setMinHeight(dp(30));
        editFavoritesButton.setMinimumHeight(dp(30));
        editFavoritesButton.setMinWidth(0);
        editFavoritesButton.setMinimumWidth(0);
        editFavoritesButton.setPadding(dp(10), 0, dp(10), 0);
        appsHeader.addView(editFavoritesButton, new LinearLayout.LayoutParams(-2, dp(30)));
        editFavoritesButton.setOnClickListener(v -> {
            editFavorites = !editFavorites;
            editFavoritesButton.setText(editFavorites ? "完成" : "编辑收藏");
            updateEditFavoritesButtonStyle();
            rebuildAppsGrid();
        });
        searchContainer = new LinearLayout(this);
        searchContainer.setOrientation(LinearLayout.HORIZONTAL);
        searchContainer.setGravity(Gravity.CENTER_VERTICAL);
        searchContainer.setMinimumHeight(dp(40));
        searchContainer.setPadding(dp(11), 0, dp(4), 0);
        content.addView(searchContainer, margins(0, 0, 0, 10));

        searchIconView = new ImageView(this);
        LinearLayout.LayoutParams searchIconParams = new LinearLayout.LayoutParams(dp(15), dp(15));
        searchIconParams.setMargins(0, 0, dp(8), 0);
        searchContainer.addView(searchIconView, searchIconParams);

        appSearch = new EditText(this);
        appSearch.setSingleLine(true);
        appSearch.setBackground(null);
        appSearch.setTextSize(13.5f);
        appSearch.setHint("搜索应用名称或包名…");
        appSearch.setPadding(0, dp(8), 0, dp(8));
        appSearch.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        searchContainer.addView(appSearch, new LinearLayout.LayoutParams(0, -2, 1f));

        searchClearButton = text("×", 16, true, theme.textSecondary);
        searchClearButton.setGravity(Gravity.CENTER);
        searchClearButton.setVisibility(View.GONE);
        searchContainer.addView(searchClearButton, new LinearLayout.LayoutParams(dp(30), dp(30)));
        searchClearButton.setOnClickListener(v -> appSearch.setText(""));

        appSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchClearButton != null) {
                    searchClearButton.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
                }
                rebuildAppsGrid();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        appsCard = new LiquidGlassEngine.LiquidGlassCardLayout(this);
        appsCard.setOrientation(LinearLayout.VERTICAL);
        appsCard.setPadding(dp(6), dp(8), dp(6), dp(10));
        content.addView(appsCard, margins(0, 0, 0, 4));

        appsEmptyView = text("没有找到匹配的应用，换个关键词试试", 13, false, theme.textMuted);
        appsEmptyView.setGravity(Gravity.CENTER);
        appsEmptyView.setPadding(0, dp(24), 0, dp(24));
        appsEmptyView.setVisibility(View.GONE);
        appsCard.addView(appsEmptyView, fullWidth());

        addLaunchableApps();
    }

    private void requestShizukuAndStart() {
        if (startPending) return;
        if (!hasPresentationCandidate()) {
            pendingLaunchPackage = pendingLaunchActivity = null;
            status("没有检测到外接显示器");
            updateMonitorLabel();
            return;
        }
        if (!Shizuku.pingBinder()) {
            updateShizukuBadge();
            status("请先在本机启动 Shizuku");
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            startPending = true;
            Shizuku.requestPermission(SHIZUKU_REQUEST);
            status("请在 Shizuku 提示中授权 BoxScreen");
            return;
        }
        if (displayService == null) {
            startPending = true;
            bindShizukuService();
        } else {
            showExternalOutput();
        }
    }

    private void bindShizukuService() {
        try {
            shizukuServiceArgs = new Shizuku.UserServiceArgs(
                    new ComponentName(getPackageName(), PrivilegedDisplayService.class.getName()))
                    .daemon(false)
                    .processNameSuffix("display")
                    .version(40);
            Shizuku.bindUserService(shizukuServiceArgs, shizukuServiceConnection);
            status("正在连接 Shizuku 主机服务…");
        } catch (RuntimeException e) {
            startPending = false;
            status("Shizuku 连接失败：" + e.getMessage());
        }
    }

    private void showExternalOutput() {
        if (outputOwner != null && outputOwner != this) return;
        if (presentation != null) {
            if (!isPhysicalOutput(presentation.getDisplay())) {
                beginExternalDisplayRecovery();
                return;
            }
            if (virtualDisplayId >= 0) {
                launchPendingApp();
                return;
            }
            if (outputSurface != null) {
                attachOutputSurface();
                return;
            }
            dismissOutputWindow();
        }
        Display externalDisplay = findExternalDisplay();
        if (externalDisplay == null) {
            pendingLaunchPackage = pendingLaunchActivity = null;
            status("未能确认实体外接显示器，已跳过输出");
            return;
        }
        startPresentation(externalDisplay);
    }

    private void startPresentation(Display externalDisplay) {
        reconnectOutputAfterDisplayChange = false;
        displayRecoveryHandler.removeCallbacks(recoverExternalDisplay);
        Display.Mode mode = externalDisplay.getMode();
        baseWidth = mode.getPhysicalWidth();
        baseHeight = mode.getPhysicalHeight();
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        externalDisplay.getRealMetrics(metrics);
        if (!densityInitialized) {
            densityDpi = Math.max(140, Math.min(600, Math.round(metrics.densityDpi / 10f) * 10));
            landscapeDensityDpi = densityDpi;
            portraitDensityDpi = densityDpi;
            densityInitialized = true;
            getPreferences(MODE_PRIVATE).edit()
                    .putInt("virtual_density", densityDpi)
                    .putInt("virtual_density_landscape", landscapeDensityDpi)
                    .putInt("virtual_density_portrait", portraitDensityDpi)
                    .apply();
            updateDensityLabel();
            if (densitySlider != null) densitySlider.setProgress((densityDpi - 140) / 10);
        }
        if (baseWidth < baseHeight) {
            int swap = baseWidth; baseWidth = baseHeight; baseHeight = swap;
        }

        try {
            presentation = new Presentation(this, externalDisplay);
            presentation.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_FULLSCREEN
                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
            FrameLayout frame = new FrameLayout(this);
            // Keep the opaque backing inside this verified monitor's Presentation.
            frame.setBackgroundColor(0xff000000);
            outputSurface = newOutputView();
            frame.addView(outputSurface);
            mousePointerView = new MousePointerView(this);
            frame.addView(mousePointerView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            presentation.setContentView(frame);
            updateOutputLayout();
            presentation.show();
            outputOwner = this;
            KeepAliveService.start(this);
            status("外接输出已启动：" + baseWidth + "×" + baseHeight + "，" + densityDpi + " dpi");
        } catch (RuntimeException e) {
            dismissOutputWindow();
            status("无法在外接显示器上显示：" + e.getMessage());
        }
    }

    private View newOutputView() {
        int bufferWidth = portraitMode ? baseHeight : baseWidth;
        int bufferHeight = portraitMode ? baseWidth : baseHeight;
        long pixels = (long) bufferWidth * bufferHeight;
        boolean useBuffered = pixels > BUFFERED_OUTPUT_MIN_PIXELS
                && (!portraitMode || Build.VERSION.SDK_INT >= 36);
        if (useBuffered) {
            BufferedOutputView buffered = new BufferedOutputView(this, portraitMode);
            if (portraitMode) watchPortraitSurfaceGeometry(buffered);
            Log.i(TAG, "output pipeline=buffered buffer=" + bufferWidth + "x" + bufferHeight
                    + " pixels=" + pixels);
            buffered.setListener(new BufferedOutputView.Listener() {
                @Override public void onOutputReady(BufferedOutputView view) {
                    if (outputSurface == view) attachOutputSurface();
                }

                @Override public void onOutputLost(BufferedOutputView view) {
                    if (outputSurface == view) detachOutputSurfaceForRecreation();
                }
            });
            buffered.setBackdropListener(frame -> {
                if (mousePointerView != null && outputSurface == buffered) {
                    mousePointerView.onGpuBackdropFrame(frame);
                } else {
                    frame.close();
                }
            });
            return buffered;
        }
        if (!portraitMode || Build.VERSION.SDK_INT >= 36) {
            boolean rotate = portraitMode;
            SurfaceView view = new SurfaceView(this) {
                @Override public boolean gatherTransparentRegion(Region region) {
                    // The rotated mouse/panel View draws above the surface hole. Do not
                    // report that hole as wholly transparent for compositor occlusion.
                    return !rotate && super.gatherTransparentRegion(region);
                }
            };
            view.getHolder().setFixedSize(rotate ? baseHeight : baseWidth,
                    rotate ? baseWidth : baseHeight);
            if (rotate) watchPortraitSurfaceGeometry(view);
            view.getHolder().addCallback(new SurfaceHolder.Callback() {
                @Override public void surfaceCreated(SurfaceHolder holder) {
                    if (outputSurface == view) attachOutputSurface();
                }

                @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

                @Override public void surfaceDestroyed(SurfaceHolder holder) {
                    if (outputSurface == view) detachOutputSurfaceForRecreation();
                }
            });
            return view;
        }

        // Older Android versions keep the established View rotation path for portrait.
        TextureView view = new TextureView(this);
        view.setOpaque(true);
        view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
                if (outputSurface == view) attachOutputSurface();
            }

            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {}

            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
                if (outputSurface == view) detachOutputSurfaceForRecreation();
                return true;
            }

            @Override public void onSurfaceTextureUpdated(SurfaceTexture texture) {
                if (outputSurface != view) return;
                if (mousePointerView != null) {
                    mousePointerView.onSplitOutputFrame();
                    mousePointerView.onTextureOutputFrame();
                }
                if (transitionFramesRemaining > 0 && --transitionFramesRemaining == 0
                        && mousePointerView != null) {
                    mousePointerView.invalidate();
                }
            }
        });
        return view;
    }

    private void watchPortraitSurfaceGeometry(SurfaceView view) {
        view.addOnLayoutChangeListener((v, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            if (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) {
                schedulePortraitSurfaceRotation(view);
            }
        });
        view.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(SurfaceHolder holder) {}

            @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                schedulePortraitSurfaceRotation(view);
            }

            @Override public void surfaceDestroyed(SurfaceHolder holder) {}
        });
    }

    private void schedulePortraitSurfaceRotation(SurfaceView view) {
        if (view != outputSurface || !view.getViewTreeObserver().isAlive()) return;
        // SurfaceView writes its default layer geometry during traversal. Rotate after
        // that frame is committed, with a delayed retry in case the first attempt lands
        // before the layer exists.
        view.getViewTreeObserver().registerFrameCommitCallback(
                () -> view.post(() -> rotatePortraitSurface(view)));
        view.invalidate();
        view.postDelayed(() -> rotatePortraitSurface(view), 400);
    }

    @SuppressWarnings("deprecation")
    private void rotatePortraitSurface(SurfaceView view) {
        if (view != outputSurface || !portraitMode) return;
        SurfaceControl layer = view.getSurfaceControl();
        if (layer == null || !layer.isValid()) return;
        Rect portrait = new Rect(0, 0, baseHeight, baseWidth);
        try (SurfaceControl.Transaction tx = new SurfaceControl.Transaction()) {
            // setGeometry transforms the container and its BLAST child. Its native
            // transform uses the inverse quarter-turn for the required View rotation.
            tx.setGeometry(layer, portrait, portrait, SurfaceControl.BUFFER_TRANSFORM_ROTATE_270)
                    .setPosition(layer, baseWidth, 0).apply();
        }
    }

    private void removePreviousOutput() {
        View previous = previousOutputSurface;
        previousOutputSurface = null;
        if (previous != null && previous.getParent() instanceof FrameLayout frame) {
            frame.removeView(previous);
        }
        releaseBufferedOutput(previous);
    }

    private boolean isOutputAvailable(View view) {
        if (view instanceof BufferedOutputView buffered) return buffered.isReady();
        if (view instanceof SurfaceView surfaceView) return surfaceView.getHolder().getSurface().isValid();
        return view instanceof TextureView textureView && textureView.isAvailable();
    }

    private void setOutputBufferSize(int width, int height) {
        if (outputSurface instanceof BufferedOutputView buffered) {
            buffered.setBufferSize(width, height);
        } else if (outputSurface instanceof SurfaceView surfaceView) {
            surfaceView.getHolder().setFixedSize(width, height);
        } else if (outputSurface instanceof TextureView textureView && textureView.isAvailable()) {
            textureView.getSurfaceTexture().setDefaultBufferSize(width, height);
        }
    }

    /**
     * Surface to read pixels from. The buffered path feeds the virtual display from an
     * off-screen texture, so captures have to come from the on-screen surface instead.
     */
    private Surface captureSurface(View view) {
        if (view instanceof BufferedOutputView buffered) return buffered.displaySurface();
        return acquireOutputSurface(view);
    }

    private Surface acquireOutputSurface(View view) {
        if (view instanceof BufferedOutputView buffered) return buffered.inputSurface();
        if (view instanceof SurfaceView surfaceView) return surfaceView.getHolder().getSurface();
        return new Surface(((TextureView) view).getSurfaceTexture());
    }

    private void releaseOutputSurface(View view, Surface surface) {
        if (view instanceof TextureView) surface.release();
    }

    private void releaseBufferedOutput(View view) {
        if (view instanceof BufferedOutputView buffered) buffered.release();
    }

    private boolean nativeStatusBar;
    private static final String ACTION_EXTERNAL_STATUS_BAR_VISIBLE =
            "com.armyja.boxscreen.ACTION_EXTERNAL_STATUS_BAR_VISIBLE";
    private int lastSentStatusBarDisplayId = -1;
    private boolean lastSentStatusBarVisible = true;

    private void syncExternalStatusBarVisibility() {
        if (!nativeStatusBar || virtualDisplayId < 0) {
            lastSentStatusBarDisplayId = -1;
            lastSentStatusBarVisible = true;
            return;
        }
        boolean shouldShow = !splitActive;
        if (lastSentStatusBarDisplayId == virtualDisplayId && lastSentStatusBarVisible == shouldShow) {
            return;
        }
        lastSentStatusBarDisplayId = virtualDisplayId;
        lastSentStatusBarVisible = shouldShow;
        Intent intent = new Intent(ACTION_EXTERNAL_STATUS_BAR_VISIBLE);
        intent.setPackage("com.android.systemui");
        intent.putExtra("display_id", virtualDisplayId);
        intent.putExtra("visible", shouldShow);
        sendBroadcast(intent);
    }

    private void createVirtualDisplay() {
        View view = outputSurface;
        if (presentation == null || displayService == null || !isOutputAvailable(view)) return;
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        try {
            setOutputBufferSize(width, height);
            Log.i(TAG, "create buffer=" + width + "x" + height + " dpi=" + densityDpi);
            Surface surface = acquireOutputSurface(view);
            try {
                boolean blockCapture = pendingLaunchPackage == null ? captureBlockedDisplay
                        : "com.netease.uuremote".equals(pendingLaunchPackage);
                virtualDisplayId = displayService.createDisplay("BoxScreen", width, height,
                        densityDpi, surface, blockCapture, nativeStatusBar);
                captureBlockedDisplay = blockCapture;
                removePreviousOutput();
            } finally {
                releaseOutputSurface(view, surface);
            }
            updateMouseRouteButton();
            syncExternalStatusBarVisibility();
            status("虚拟屏已创建，系统 display ID=" + virtualDisplayId);
            // Clear stale gamepad associations BEFORE enabling mouse routing: the
            // sweep must never race with or undo the mouse association added here.
            clearGamepadDisplayAssociations();
            if (mouseBound && boundMouseDescriptor != null) {
                rebindMouseToExternalDisplay();
            } else {
                autoEnableMouseIfAvailable();
            }
            launchPendingApp();
        } catch (Exception e) {
            Log.e(TAG, "create virtual display failed", e);
            status("创建虚拟屏失败：" + e.getMessage());
        }
    }

    private void attachOutputSurface() {
        View view = outputSurface;
        if (presentation == null || displayService == null || !isOutputAvailable(view)) return;
        if (!isPhysicalOutput(presentation.getDisplay())) {
            beginExternalDisplayRecovery();
            return;
        }
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        setOutputBufferSize(width, height);
        if (virtualDisplayId < 0) {
            // The display lives in the shell service and can outlive this activity (new
            // build installed, activity recreated). Re-attach to it instead of creating a
            // second virtual display and losing the running split.
            int existing = -1;
            try {
                existing = displayService.getVirtualDisplayId();
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "could not read the existing virtual display", e);
            }
            if (existing < 0) {
                createVirtualDisplay();
                return;
            }
            Surface surface = acquireOutputSurface(view);
            try {
                displayService.setDisplaySurface(surface);
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "could not re-attach the existing virtual display", e);
                status("无法接回运行中的虚拟屏：" + e.getMessage());
                return;
            } finally {
                releaseOutputSurface(view, surface);
            }
            virtualDisplayId = existing;
            updateMouseRouteButton();
            removePreviousOutput();
            Log.i(TAG, "re-attached existing virtual display id=" + existing);
            status("已接回运行中的虚拟屏 display ID=" + existing);
            syncSplitState();
            applyDensitySync();
            refreshVirtualDisplayLayout("re-attach virtual display");
            launchPendingApp();
            return;
        }

        Surface surface = acquireOutputSurface(view);
        try {
            displayService.setDisplaySurface(surface);
            removePreviousOutput();
            Log.i(TAG, "reattached output surface to virtual display=" + virtualDisplayId);
            updateOutputLayout();
            if (mouseBound && boundMouseDescriptor != null) rebindMouseToExternalDisplay();
            updateMouseRouteButton();
            status("外接屏已恢复，继续使用虚拟屏 ID=" + virtualDisplayId);
            launchPendingApp();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "failed to reattach surface; recreating virtual display", e);
            virtualDisplayId = -1;
            createVirtualDisplay();
        } finally {
            releaseOutputSurface(view, surface);
        }
    }

    private void captureVirtualScreen() {
        if (screenshotInProgress) return;
        View source = outputSurface;
        if (!isOutputAvailable(source) || virtualDisplayId < 0) {
            Toast.makeText(this, "虚拟屏当前没有可截图的画面", Toast.LENGTH_SHORT).show();
            return;
        }
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Surface surface = captureSurface(source);
        int captureDisplayId = virtualDisplayId;
        screenshotInProgress = true;
        Log.i(TAG, "screenshot requested display=" + captureDisplayId + " size=" + width + "x" + height);
        try {
            PixelCopy.request(surface, bitmap, result -> {
                releaseOutputSurface(source, surface);
                if (result != PixelCopy.SUCCESS) {
                    screenshotInProgress = false;
                    bitmap.recycle();
                    Log.e(TAG, "PixelCopy failed result=" + result);
                    if (!isDestroyed()) {
                        Toast.makeText(this, "读取虚拟屏画面失败（" + result + "）", Toast.LENGTH_LONG).show();
                    }
                    return;
                }
                new Thread(() -> saveVirtualScreenScreenshot(bitmap, captureDisplayId),
                        "boxscreen-save-screenshot").start();
            }, screenshotPreviewHandler);
        } catch (RuntimeException e) {
            releaseOutputSurface(source, surface);
            screenshotInProgress = false;
            bitmap.recycle();
            Log.w(TAG, "could not request screenshot", e);
            Toast.makeText(this, "读取虚拟屏画面失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveVirtualScreenScreenshot(Bitmap bitmap, int captureDisplayId) {
        Uri uri = null;
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(new Date());
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "BoxScreen-" + stamp + ".png");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Screenshots");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
            }
            uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IOException("无法创建图库图片");
            try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                if (stream == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw new IOException("图片写入失败");
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues ready = new ContentValues();
                ready.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, ready, null, null);
            }
            Log.i(TAG, "screenshot saved uri=" + uri);
        } catch (Exception e) {
            if (uri != null) {
                try {
                    getContentResolver().delete(uri, null, null);
                } catch (RuntimeException cleanupFailure) {
                    e.addSuppressed(cleanupFailure);
                }
            }
            bitmap.recycle();
            Log.e(TAG, "virtual display screenshot failed", e);
            runOnUiThread(() -> {
                screenshotInProgress = false;
                if (!isDestroyed()) {
                    Toast.makeText(this, "截图失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
            return;
        }
        Uri saved = uri;
        runOnUiThread(() -> {
            screenshotInProgress = false;
            if (isDestroyed() || isFinishing() || virtualDisplayId != captureDisplayId) {
                bitmap.recycle();
                return;
            }
            Toast.makeText(this, "截图已保存", Toast.LENGTH_SHORT).show();
            showScreenshotPreview(saved, bitmap);
        });
    }

    private void showScreenshotPreview(Uri uri, Bitmap bitmap) {
        dismissScreenshotPreview();
        screenshotPreviewUri = uri;
        screenshotPreviewBitmap = bitmap;
        screenshotPreviewExpanded = false;
        screenshotPreviewMessage = null;
        screenshotPreviewHandler.removeCallbacks(clearScreenshotPreviewMessage);
        screenshotPreviewHandler.removeCallbacks(hideScreenshotPreview);
        screenshotPreviewHandler.postDelayed(hideScreenshotPreview, 7000);
        Log.i(TAG, "screenshot thumbnail shown; auto-dismiss in 7 seconds");
        if (mousePointerView != null) mousePointerView.invalidate();
        Log.i(TAG, "external screenshot thumbnail displayed uri=" + uri);
    }

    private void dismissScreenshotPreview() {
        screenshotPreviewHandler.removeCallbacks(hideScreenshotPreview);
        screenshotPreviewHandler.removeCallbacks(clearScreenshotPreviewMessage);
        if (screenshotPreviewBitmap != null) Log.i(TAG, "screenshot preview dismissed");
        if (screenshotPreviewBitmap != null && !screenshotPreviewBitmap.isRecycled()) {
            screenshotPreviewBitmap.recycle();
        }
        screenshotPreviewBitmap = null;
        screenshotPreviewUri = null;
        screenshotPreviewExpanded = false;
        screenshotPreviewMessage = null;
        if (mousePointerView != null) {
            mousePointerView.screenshotPreviewPressedHit = MousePointerView.PREVIEW_HIT_NONE;
            mousePointerView.invalidate();
        }
    }

    private void openScreenshotInGallery() {
        Uri uri = screenshotPreviewUri;
        if (uri == null) return;
        Intent view = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/png")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            if (displayService == null || virtualDisplayId < 0) {
                throw new IllegalStateException("虚拟屏尚未运行");
            }
            ResolveInfo gallery = getPackageManager().resolveActivity(view, 0);
            if (gallery == null || gallery.activityInfo == null) {
                throw new IllegalStateException("没有可打开图片的图库应用");
            }
            displayService.launchViewOnVirtualDisplay(gallery.activityInfo.packageName,
                    gallery.activityInfo.name, uri.toString(), "image/png");
            Log.i(TAG, "opened screenshot in gallery " + gallery.activityInfo.packageName
                    + " on virtual display=" + virtualDisplayId + " uri=" + uri);
            if (splitActive) {
                splitActive = splitChoosing = false;
                splitFirstPackage = splitSecondPackage = null;
                splitCheckHandler.removeCallbacks(splitCheck);
                refreshVirtualDisplayLayout("launch gallery from split");
            }
            currentVirtualPackage = gallery.activityInfo.packageName;
            applyDensitySync();
            if (mousePointerView != null) mousePointerView.invalidateRecentTasks();
            dismissScreenshotPreview();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "failed to open screenshot in gallery", e);
            screenshotPreviewMessage = e instanceof SecurityException
                    ? "Android 不允许应用把系统图库启动到外接屏"
                    : "无法在外接屏打开系统图库";
            screenshotPreviewHandler.removeCallbacks(clearScreenshotPreviewMessage);
            screenshotPreviewHandler.postDelayed(clearScreenshotPreviewMessage, 6000);
            if (mousePointerView != null) mousePointerView.invalidate();
        }
    }

    private void detachOutputSurfaceForRecreation() {
        if (displayService == null || virtualDisplayId < 0) {
            releaseVirtualDisplay();
            return;
        }
        try {
            displayService.setDisplaySurface(null);
            Log.i(TAG, "detached output surface while preserving virtual display=" + virtualDisplayId);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "failed to detach output surface; releasing virtual display", e);
            releaseVirtualDisplay();
        }
    }

    private void beginExternalDisplayRecovery() {
        if (presentation == null && virtualDisplayId < 0) return;
        reconnectOutputAfterDisplayChange = true;
        displayRecoveryAttempts = 0;
        if (mousePointerView != null) mousePointerView.setForwarding(false);
        detachOutputSurfaceForRecreation();
        dismissOutputWindow();
        status("外接显示器正在重新连接，虚拟屏会保留");
        scheduleExternalDisplayRecovery(DISPLAY_RECOVERY_DELAY_MS);
    }

    private void dismissOutputWindow() {
        Presentation oldPresentation = presentation;
        presentation = null;
        outputSurface = previousOutputSurface = null;
        transitionFramesRemaining = 0;
        mousePointerView = null;
        if (oldPresentation != null) {
            try { oldPresentation.dismiss(); }
            catch (RuntimeException e) { Log.w(TAG, "failed to dismiss removed display presentation", e); }
        }
        blackoutWhenOnPrimary = false;
        restorePhoneScreen();
        updateMouseRouteButton();
    }

    private void scheduleExternalDisplayRecovery(long delayMs) {
        displayRecoveryHandler.removeCallbacks(recoverExternalDisplay);
        displayRecoveryHandler.postDelayed(recoverExternalDisplay, delayMs);
    }

    private void recoverExternalDisplay() {
        if (!reconnectOutputAfterDisplayChange || (outputOwner != null && outputOwner != this)) return;
        Display externalDisplay = findExternalDisplay();
        if (externalDisplay == null) {
            if (++displayRecoveryAttempts < MAX_DISPLAY_RECOVERY_ATTEMPTS) {
                scheduleExternalDisplayRecovery(DISPLAY_RECOVERY_DELAY_MS);
            } else {
                Log.w(TAG, "external display did not return after " + displayRecoveryAttempts
                        + " recovery attempts");
                status("外接显示器尚未恢复；虚拟屏仍保留，可重新连接显示器后再打开应用");
            }
            updateMonitorLabel();
            return;
        }

        Log.i(TAG, "recreating external presentation on display=" + externalDisplay.getDisplayId()
                + " while keeping virtual display=" + virtualDisplayId);
        startPresentation(externalDisplay);
        updateMonitorLabel();
    }

    private void clearGamepadDisplayAssociations() {
        final IDisplayService service = displayService;
        if (service == null || presentation == null || gamepadClearPending) return;
        gamepadClearPending = true;
        new Thread(() -> {
            try {
                int cleared = service.clearGamepadAssociations();
                if (cleared > 0) Log.i(TAG, "cleared gamepad display associations count=" + cleared);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "failed to clear gamepad display associations", e);
            } finally {
                gamepadClearPending = false;
            }
        }, "gamepad-association").start();
    }

    private void rebindMouseToExternalDisplay() {
        if (displayService == null || presentation == null || boundMouseDescriptor == null) return;
        try {
            displayService.setMouseDisplay(boundMouseDescriptor, presentation.getDisplay().getDisplayId());
            if (mousePointerView != null) mousePointerView.setForwarding(true);
            Log.i(TAG, "restored mouse association to external display="
                    + presentation.getDisplay().getDisplayId());
        } catch (RemoteException | RuntimeException e) {
            mouseBound = false;
            boundMouseDescriptor = null;
            updateMouseRouteButton();
            Log.e(TAG, "failed to restore mouse association after display reconnect", e);
        }
    }

    private void resizeVirtualDisplay() {
        resizeVirtualDisplay(true);
    }

    private void resizeVirtualDisplayForDensity() {
        syncPrimaryDensityForPackage(currentVirtualPackage);
        resizeVirtualDisplay(false);
    }

    private void resizeVirtualDisplay(boolean forceDensityOverride) {
        if (displayService == null || virtualDisplayId < 0) {
            Log.w(TAG, "skip display resize: service=" + (displayService != null)
                    + " displayId=" + virtualDisplayId + " dpi=" + densityDpi);
            return;
        }
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        try {
            Log.i(TAG, "resize=" + width + "x" + height + " dpi=" + densityDpi + " portrait=" + portraitMode);
            setOutputBufferSize(width, height);
            if (forceDensityOverride) {
                displayService.resizeDisplay(width, height, densityDpi);
            } else {
                displayService.resizeDisplaySize(width, height, densityDpi);
            }
            Log.i(TAG, "display resize request sent displayId=" + virtualDisplayId
                    + " dpi=" + densityDpi + " portrait=" + portraitMode
                    + " forceDensityOverride=" + forceDensityOverride);
            updateOutputLayout();
            updateDensityStatus();
        } catch (Exception e) {
            Log.e(TAG, "display resize failed displayId=" + virtualDisplayId
                    + " dpi=" + densityDpi, e);
            status("切换显示方向失败：" + e.getMessage());
        }
    }

    private void refreshVirtualDisplayAfterDensityCommit() {
        resizeVirtualDisplayForDensity();
        refreshVirtualDisplayLayout("density commit");
    }

    private void refreshVirtualDisplayLayout(String reason) {
        refreshVirtualDisplayLayout(reason, null);
    }

    private void refreshVirtualDisplayLayout(String reason, Runnable completion) {
        syncExternalStatusBarVisibility();
        if (displayService == null || virtualDisplayId < 0) {
            if (completion != null) completion.run();
            return;
        }

        final int expectedDisplayId = virtualDisplayId;
        final int expectedDensity = densityDpi;
        final boolean expectedPortrait = portraitMode;
        final int width = portraitMode ? baseHeight : baseWidth;
        final int height = portraitMode ? baseWidth : baseHeight;
        final int generation = ++densityRefreshGeneration;
        final int nudgePx = Math.max(1, Math.round(expectedDensity / 160f));
        final int nudgeWidth = width <= height ? Math.max(1, width - nudgePx) : width;
        final int nudgeHeight = width <= height ? height : Math.max(1, height - nudgePx);

        densityResizeHandler.postDelayed(() -> {
            if (!isDensityRefreshCurrent(generation, expectedDisplayId, expectedDensity,
                    expectedPortrait)) {
                if (completion != null) completion.run();
                return;
            }
            try {
                // Refresh app bounds without resizing the rotated SurfaceView.
                // A holder resize lets SurfaceView overwrite the compositor rotation.
                if (!expectedPortrait || !(outputSurface instanceof SurfaceView)) {
                    setOutputBufferSize(nudgeWidth, nudgeHeight);
                }
                displayService.resizeDisplaySize(nudgeWidth, nudgeHeight, expectedDensity);
                Log.i(TAG, "layout refresh (" + reason + ") nudge display=" + expectedDisplayId
                        + " size=" + nudgeWidth + "x" + nudgeHeight
                        + " dpi=" + expectedDensity);
            } catch (Exception e) {
                Log.w(TAG, "layout refresh (" + reason + ") nudge failed display=" + expectedDisplayId, e);
                // Restore the original buffer size even if the resize failed after changing it.
            }

            densityResizeHandler.postDelayed(() -> {
                if (!isDensityRefreshCurrent(generation, expectedDisplayId, expectedDensity,
                        expectedPortrait)) {
                    if (completion != null) completion.run();
                    return;
                }
                try {
                    setOutputBufferSize(width, height);
                    displayService.resizeDisplaySize(width, height, expectedDensity);
                    Log.i(TAG, "layout refresh (" + reason + ") restored display=" + expectedDisplayId
                            + " size=" + width + "x" + height
                            + " dpi=" + expectedDensity);
                } catch (Exception e) {
                    Log.e(TAG, "layout refresh (" + reason + ") restore failed display=" + expectedDisplayId, e);
                } finally {
                    if (completion != null) completion.run();
                }
            }, 80);
        }, 80);
    }

    private boolean isDensityRefreshCurrent(int generation, int expectedDisplayId,
                                            int expectedDensity, boolean expectedPortrait) {
        return densityRefreshGeneration == generation
                && virtualDisplayId == expectedDisplayId
                && densityDpi == expectedDensity
                && portraitMode == expectedPortrait
                && displayService != null;
    }

    private void updateDensityStatus() {
        if (statusView == null || baseWidth <= 0 || baseHeight <= 0) return;
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        int dpWidth = Math.round(width * 160f / densityDpi);
        int dpHeight = Math.round(height * 160f / densityDpi);
        status("虚拟屏：" + width + "×" + height + " px / " + dpWidth + "×" + dpHeight
                + " dp，DPI " + densityDpi);
    }

    private int normalizeDensity(int value) {
        int bounded = Math.max(140, Math.min(600, value));
        return 140 + Math.round((bounded - 140) / 10f) * 10;
    }

    private void updateDensitySetting(int value, boolean fromUser) {
        int previousDensity = densityDpi;
        densityDpi = normalizeDensity(value);
        if (portraitMode) portraitDensityDpi = densityDpi;
        else landscapeDensityDpi = densityDpi;
        if (densityDpi != previousDensity) {
            Log.i(TAG, "density setting changed " + previousDensity + "->" + densityDpi
                    + " orientation=" + (portraitMode ? "portrait" : "landscape")
                    + " fromUser=" + fromUser);
        }
        densityInitialized = true;
        int progress = (densityDpi - 140) / 10;
        getPreferences(MODE_PRIVATE).edit()
                .putInt("virtual_density", densityDpi)
                .putInt(portraitMode ? "virtual_density_portrait" : "virtual_density_landscape", densityDpi)
                .apply();
        updateDensityLabel();
        if (densitySlider != null && densitySlider.getProgress() != progress) {
            densitySlider.setProgress(progress);
        }
        updateDensityStatus();
        if (fromUser) {
            densityResizeHandler.removeCallbacks(applyPendingDensity);
            densityResizeHandler.postDelayed(applyPendingDensity, 220);
        }
    }

    private void updateOutputLayout() {
        if (outputSurface == null || presentation == null) return;
        int width = portraitMode ? baseHeight : baseWidth;
        int height = portraitMode ? baseWidth : baseHeight;
        // The direct portrait layer rotates inside a landscape-sized host.
        boolean rotatedLayer = portraitMode && outputSurface instanceof SurfaceView;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                rotatedLayer ? baseWidth : width, rotatedLayer ? baseHeight : height, Gravity.CENTER);
        outputSurface.setLayoutParams(params);
        setOutputBufferSize(width, height);
        if (outputSurface instanceof TextureView) outputSurface.setRotation(90f);
        if (mousePointerView != null) {
            FrameLayout.LayoutParams pointerParams = new FrameLayout.LayoutParams(width, height, Gravity.CENTER);
            mousePointerView.setLayoutParams(pointerParams);
            mousePointerView.setRotation(portraitMode ? 90f : 0f);
        }
        if (modeButton != null) {
            modeButton.setText(portraitMode ? "竖屏 · 切换横屏" : "横屏 · 切换竖屏");
            updateModeButtonStyle();
        }
    }

    private void setPortraitMode(boolean portrait) {
        if (portraitMode == portrait) return;
        densityRefreshGeneration++;
        int oldWidth = portraitMode ? baseHeight : baseWidth;
        int oldHeight = portraitMode ? baseWidth : baseHeight;
        int newWidth = portrait ? baseHeight : baseWidth;
        int newHeight = portrait ? baseWidth : baseHeight;
        if (mousePointerView != null) {
            mousePointerView.remapVirtualPointerPosition(oldWidth, oldHeight, newWidth, newHeight);
        }
        portraitMode = portrait;
        splitRatio = SplitGeometry.clamp(splitRatio, newWidth, newHeight);
        densityDpi = portraitMode ? portraitDensityDpi : landscapeDensityDpi;
        if (mousePointerView != null) mousePointerView.applyPanelDensity();
        syncPrimaryDensityForPackage(currentVirtualPackage);
        updateDensityLabel();
        if (densitySlider != null) densitySlider.setProgress((densityDpi - 140) / 10);
        updateDensityStatus();
        Log.i(TAG, "orientation=" + (portrait ? "portrait" : "landscape"));
        View oldOutput = outputSurface;
        if (oldOutput != null && oldOutput.getParent() instanceof FrameLayout frame) {
            View nextOutput = newOutputView();
            transitionFramesRemaining = 2;
            if (mousePointerView != null) mousePointerView.hidePointer();
            if (previousOutputSurface == null) {
                previousOutputSurface = oldOutput;
            } else {
                frame.removeView(oldOutput);
                releaseBufferedOutput(oldOutput);
            }
            outputSurface = nextOutput;
            frame.addView(nextOutput, 1);
            nextOutput.postDelayed(() -> {
                if (outputSurface != nextOutput || transitionFramesRemaining == 0) return;
                transitionFramesRemaining = 0;
                if (mousePointerView != null) mousePointerView.invalidate();
            }, 180);
        }
        if (virtualDisplayId >= 0) resizeVirtualDisplay();
        else updateOutputLayout();
        if (modeButton != null) {
            modeButton.setText(portraitMode ? "竖屏 · 切换横屏" : "横屏 · 切换竖屏");
            updateModeButtonStyle();
        }
    }

    private void stopOutput() {
        if (outputOwner != null && outputOwner != this) {
            outputOwner.stopOutput();
            return;
        }
        startPending = false;
        pendingLaunchPackage = pendingLaunchActivity = null;
        if (outputOwner == this) outputOwner = null;
        splitActive = splitChoosing = false;
        restorePrimaryDensity();
        Log.i(TAG, "stop displayId=" + virtualDisplayId);
        densityRefreshGeneration++;
        reconnectOutputAfterDisplayChange = false;
        displayRecoveryHandler.removeCallbacks(recoverExternalDisplay);
        densityResizeHandler.removeCallbacks(applyPendingDensity);
        mouseBound = false;
        boundMouseDescriptor = null;
        if (mousePointerView != null) mousePointerView.setForwarding(false);
        if (virtualDisplayId >= 0 && displayService != null) {
            try { displayService.releaseDisplay(); } catch (RemoteException ignored) { }
        }
        virtualDisplayId = -1;
        captureBlockedDisplay = false;
        dismissOutputWindow();
        KeepAliveService.stop(this);
        status("虚拟屏已停止");
    }

    private void toggleMouseRoute() {
        if (presentation == null || displayService == null || virtualDisplayId < 0) {
            status("请先创建虚拟屏");
            return;
        }
        try {
            if (mouseBound) {
                String descriptor = boundMouseDescriptor != null
                        ? boundMouseDescriptor : findExternalMouseDescriptor();
                if (descriptor == null) throw new IllegalStateException("未检测到已连接的外接鼠标");
                displayService.setMouseDisplay(descriptor, -1);
                mouseBound = false;
                boundMouseDescriptor = null;
                autoMouseSuppressed = true;
                if (mousePointerView != null) mousePointerView.setForwarding(false);
                restorePhoneScreen();
                status("鼠标已解绑，返回本机主屏");
            } else {
                String descriptor = findExternalMouseDescriptor();
                if (descriptor == null) {
                    status("未检测到已连接的外接鼠标");
                    return;
                }
                displayService.setMouseDisplay(descriptor, presentation.getDisplay().getDisplayId());
                boundMouseDescriptor = descriptor;
                mouseBound = true;
                autoMouseSuppressed = false;
                if (mousePointerView != null) mousePointerView.setForwarding(true);
                status(portraitMode
                        ? "鼠标已转发到竖屏虚拟画面，光标随画面旋转"
                        : "鼠标已转发到横屏虚拟画面");
            }
            updateMouseRouteButton();
        } catch (Exception e) {
            Log.e(TAG, "mouse display routing failed", e);
            status("鼠标转发失败：" + e.getMessage());
            updateMouseRouteButton();
        }
    }

    private void autoEnableMouseIfAvailable() {
        if (autoMouseSuppressed || mouseBound || virtualDisplayId < 0 || displayService == null
                || presentation == null) return;
        String descriptor = findExternalMouseDescriptor();
        if (descriptor == null) return;
        try {
            displayService.setMouseDisplay(descriptor, presentation.getDisplay().getDisplayId());
            boundMouseDescriptor = descriptor;
            mouseBound = true;
            if (mousePointerView != null) mousePointerView.setForwarding(true);
            updateMouseRouteButton();
            status("已检测到鼠标并自动启用虚拟屏操控");
            Log.i(TAG, "auto-enabled mouse routing descriptor=" + descriptor);
        } catch (Exception e) {
            Log.e(TAG, "automatic mouse routing failed", e);
            status("自动启用鼠标失败：" + e.getMessage());
        }
    }

    private boolean onPrimaryDisplay() {
        Display display = getWindow().getDecorView().getDisplay();
        return display == null || display.getDisplayId() == Display.DEFAULT_DISPLAY;
    }

    private void applyPendingPrimaryBlackout() {
        if (!blackoutWhenOnPrimary || !onPrimaryDisplay()) return;
        blackoutWhenOnPrimary = false;
        dimAndBlackoutPhoneScreen();
    }

    private void dimAndBlackoutPhoneScreen() {
        dismissGuideDialog();
        if (!onPrimaryDisplay()) {
            blackoutWhenOnPrimary = true;
            return;
        }
        if (phoneScreenDimmed || rootLayout == null) return;
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        previousWindowBrightness = attributes.screenBrightness;
        attributes.screenBrightness = 0f;
        getWindow().setAttributes(attributes);
        phoneScreenDimmed = true;
        View decor = getWindow().getDecorView();
        previousSystemUiVisibility = decor.getSystemUiVisibility();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        systemBarsHiddenForBlackout = true;

        blackScreenOverlay = new View(this);
        blackScreenOverlay.setBackgroundColor(0xff000000);
        blackScreenOverlay.setClickable(true);
        blackScreenOverlay.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                restorePhoneScreen();
            }
            return true;
        });
        rootLayout.addView(blackScreenOverlay, new FrameLayout.LayoutParams(-1, -1));
        blackScreenOverlay.bringToFront();
        Log.i(TAG, "phone screen dimmed and blacked out; previous window brightness="
                + previousWindowBrightness);
    }

    private void restorePhoneScreen() {
        if (blackScreenOverlay != null) {
            if (blackScreenOverlay.getParent() instanceof FrameLayout) {
                ((FrameLayout) blackScreenOverlay.getParent()).removeView(blackScreenOverlay);
            }
            blackScreenOverlay = null;
        }
        if (!phoneScreenDimmed) return;
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = previousWindowBrightness;
        getWindow().setAttributes(attributes);
        phoneScreenDimmed = false;
        if (systemBarsHiddenForBlackout) {
            getWindow().getDecorView().setSystemUiVisibility(previousSystemUiVisibility);
            systemBarsHiddenForBlackout = false;
        }
        applySystemBarTheme(getWindow(), theme);
        Log.i(TAG, "phone screen restored");
    }

    private String findExternalMouseDescriptor() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device == null || device.isVirtual() || !device.supportsSource(InputDevice.SOURCE_MOUSE)) continue;
            String descriptor = device.getDescriptor();
            if (descriptor != null && !descriptor.isEmpty()) return descriptor;
        }
        return null;
    }

    private void updateMouseRouteButton() {
        if (mouseRouteButton == null || theme == null) return;
        boolean available = presentation != null && displayService != null && virtualDisplayId >= 0;
        mouseRouteButton.setEnabled(available);
        mouseRouteButton.setText(available && mouseBound ? "鼠标已开 · 点击关闭" : "开启鼠标");
        if (!available) {
            styleFlatDisabledButton(mouseRouteButton, theme, 9);
        } else if (mouseBound) {
            styleAccentRedButton(mouseRouteButton, theme, 9);
        } else {
            styleNeutralBevelButton(mouseRouteButton, theme, 9);
        }
    }

    private final class SmartisanSliderView extends View {
        interface OnSliderChangeListener {
            void onProgressChanged(int progress, boolean fromUser);
            void onStopTrackingTouch();
        }

        private int max = 46;
        private int progress = 11;
        private boolean dragging;
        private OnSliderChangeListener listener;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final LiquidGlassEngine.DropletThumbRenderer dropletThumbRenderer =
                new LiquidGlassEngine.DropletThumbRenderer();

        SmartisanSliderView(Context context) {
            super(context);
            setClickable(true);
        }

        void setMax(int max) {
            this.max = Math.max(1, max);
            if (progress > this.max) progress = this.max;
            invalidate();
        }

        int getProgress() {
            return progress;
        }

        void setProgress(int value) {
            int clamped = Math.max(0, Math.min(max, value));
            if (clamped != progress) {
                progress = clamped;
                invalidate();
            }
        }

        void setListener(OnSliderChangeListener listener) {
            this.listener = listener;
        }

        void applyTheme() {
            invalidate();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int desiredH = dp(44);
            int w = MeasureSpec.getSize(widthMeasureSpec);
            int h = resolveSize(desiredH, heightMeasureSpec);
            setMeasuredDimension(w, h);
        }

        private float grooveLeft() {
            return dp(12);
        }

        private float grooveRight() {
            return Math.max(grooveLeft() + dp(20), getWidth() - dp(12));
        }

        private float thumbTravelLeft() {
            return grooveLeft() + dp(10);
        }

        private float thumbTravelRight() {
            return Math.max(thumbTravelLeft() + 1f, grooveRight() - dp(10));
        }

        private void drawGlassSliderTrackSegment(Canvas canvas, SmartisanPalette t,
                float gLeft, float gRight, float cy, float gHalfH, boolean hasFill,
                float thumbCx, float clipLeft, float clipRight) {
            if (clipRight <= clipLeft) return;
            canvas.save();
            canvas.clipRect(clipLeft, cy - gHalfH - dp(2), clipRight, cy + gHalfH + dp(2));
            rect.set(gLeft, cy - gHalfH, gRight, cy + gHalfH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffffffff);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    t.sliderTrackTop, t.sliderTrackBottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, gHalfH, gHalfH, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(0.75f)));
            paint.setColor(t.sliderTrackBorder);
            canvas.drawRoundRect(rect, gHalfH, gHalfH, paint);
            if (hasFill && thumbCx > gLeft) {
                rect.set(gLeft, cy - gHalfH, Math.min(gRight, thumbCx), cy + gHalfH);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xffffffff);
                paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                        t.isDark ? 0xff4c96ff : 0xff4088f5,
                        t.accentBlue, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(rect, gHalfH, gHalfH, paint);
                paint.setShader(null);
            }
            canvas.restore();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            SmartisanPalette t = theme != null ? theme : SmartisanPalette.of(false);
            float w = getWidth();
            float cy = getHeight() / 2f;
            if (w <= dp(32)) return;

            if (t.glass) {
                float gLeft = grooveLeft();
                float gRight = grooveRight();
                float gHalfH = dp(3.8f);
                float kHalfW = dp(16.5f);
                float kHalfH = dp(10.5f);
                float ratio = max <= 0 ? 0f : progress / (float) max;
                float minX = thumbTravelLeft();
                float maxX = thumbTravelRight();
                float thumbCx = minX + (maxX - minX) * ratio;
                float kLeft = thumbCx - kHalfW;
                float kRight = thumbCx + kHalfW;
                float tuck = Math.max(0.5f, kHalfH - (float) Math.sqrt(Math.max(0f, kHalfH * kHalfH - gHalfH * gHalfH)));
                boolean hasFill = progress > 0 && ratio > 0.001f && thumbCx > gLeft + dp(2);

                drawGlassSliderTrackSegment(canvas, t, gLeft, gRight, cy, gHalfH,
                        hasFill, thumbCx, gLeft - dp(2), kLeft + tuck);
                drawGlassSliderTrackSegment(canvas, t, gLeft, gRight, cy, gHalfH,
                        hasFill, thumbCx, kRight - tuck, gRight + dp(2));

                dropletThumbRenderer.draw(
                        canvas, thumbCx, cy, kHalfW, kHalfH,
                        gLeft, gRight, gHalfH,
                        hasFill, thumbCx, t.isDark, dragging, dp(1f));
                return;
            }

            // 1. Sculpted recessed outer housing tray (Smartisan Music bottom fader bezel)
            float trayHalfH = dp(14);
            rect.set(dp(1), cy - trayHalfH, w - dp(1), cy + trayHalfH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffffffff);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    t.isDark ? 0xff272a30 : 0xfffafafb,
                    t.isDark ? 0xff2e3238 : 0xffffffff,
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, dp(6), dp(6), paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(t.isDark ? 0xff1c1f24 : 0xffe4e6ea);
            canvas.drawRoundRect(rect, dp(6), dp(6), paint);

            // 2. Inner recessed groove
            float gLeft = grooveLeft();
            float gRight = grooveRight();
            float gHalfH = dp(3.5f);
            rect.set(gLeft, cy - gHalfH, gRight, cy + gHalfH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffffffff);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    t.isDark ? 0xff1b1e23 : 0xffeaedf0,
                    t.isDark ? 0xff24282e : 0xfff3f5f7,
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, dp(4), dp(4), paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1) * 0.8f));
            paint.setColor(t.isDark ? 0xff14161a : 0xffd9dce1);
            canvas.drawRoundRect(rect, dp(4), dp(4), paint);

            // 3. Neutral architectural brushed-grey filled track
            float ratio = max <= 0 ? 0f : progress / (float) max;
            float minX = thumbTravelLeft();
            float maxX = thumbTravelRight();
            float thumbCx = minX + (maxX - minX) * ratio;
            if (thumbCx > gLeft + dp(2)) {
                rect.set(gLeft, cy - gHalfH, Math.min(gRight, thumbCx), cy + gHalfH);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xffffffff);
                paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                        t.isDark ? 0xff868c97 : 0xff93969b,
                        t.isDark ? 0xff6d737e : 0xffa4a7ac,
                        Shader.TileMode.CLAMP));
                canvas.drawRoundRect(rect, dp(4), dp(4), paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1f, dp(1) * 0.8f));
                paint.setColor(t.isDark ? 0xff555a63 : 0xff808389);
                canvas.drawRoundRect(rect, dp(4), dp(4), paint);
            }

            // 4. Sculpted raised rectangular fader knob overhanging the housing tray
            float kHalfW = dp(12);
            float kHalfH = dp(18);
            float kRadius = dp(6);
            paint.setStyle(Paint.Style.FILL);
            // Multi-pass soft drop shadow under knob
            int[] shadowAlphas = t.isDark ? new int[]{0x22000000, 0x34000000, 0x48000000}
                    : new int[]{0x0c000000, 0x13000000, 0x1b000000};
            for (int i = 0; i < 3; i++) {
                float expand = (2 - i) * dp(1) * 0.6f;
                float dy = (3 - i) * dp(1);
                rect.set(thumbCx - kHalfW - expand, cy - kHalfH + dy,
                        thumbCx + kHalfW + expand, cy + kHalfH + dy);
                paint.setColor(shadowAlphas[i]);
                canvas.drawRoundRect(rect, kRadius, kRadius, paint);
            }

            // 100% solid opaque beveled knob body (reset Paint alpha before LinearGradient)
            rect.set(thumbCx - kHalfW, cy - kHalfH, thumbCx + kHalfW, cy + kHalfH);
            paint.setColor(0xffffffff);
            int kTop = t.isDark
                    ? (dragging ? 0xff4d535d : 0xff5b616c)
                    : (dragging ? 0xfff4f5f7 : 0xffffffff);
            int kBot = t.isDark
                    ? (dragging ? 0xff3d424b : 0xff474d57)
                    : (dragging ? 0xffeceef0 : 0xfffafafb);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom, kTop, kBot, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, kRadius, kRadius, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(t.isDark ? 0xff21242a : (dragging ? 0xffc7cbd1 : 0xffdfe1e6));
            canvas.drawRoundRect(rect, kRadius, kRadius, paint);

            if (t.isDark) {
                paint.setStrokeWidth(Math.max(1f, dp(1) * 0.8f));
                paint.setColor(0x20ffffff);
                canvas.drawLine(rect.left + dp(3), rect.top + dp(1), rect.right - dp(3), rect.top + dp(1), paint);
            }

            // Machined concave finger-indent well inside knob
            float wellHalfW = dp(5);
            float wellHalfH = dp(10);
            rect.set(thumbCx - wellHalfW, cy - wellHalfH, thumbCx + wellHalfW, cy + wellHalfH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffffffff);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    t.isDark ? 0xff3b4049 : 0xfff1f2f4,
                    t.isDark ? 0xff434952 : 0xfff7f8f9,
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, dp(3), dp(3), paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1) * 0.8f));
            paint.setColor(t.isDark ? 0xff31353d : 0xffe9ebee);
            canvas.drawRoundRect(rect, dp(3), dp(3), paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void updateFromTouchX(float x) {
            float minX = thumbTravelLeft();
            float maxX = thumbTravelRight();
            float ratio = Math.max(0f, Math.min(1f, (x - minX) / Math.max(1f, maxX - minX)));
            int next = Math.max(0, Math.min(max, Math.round(ratio * max)));
            if (next != progress) {
                progress = next;
                invalidate();
                if (listener != null) listener.onProgressChanged(progress, true);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                dragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                updateFromTouchX(event.getX());
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (dragging) updateFromTouchX(event.getX());
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (dragging) {
                    dragging = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                    if (action == MotionEvent.ACTION_UP) updateFromTouchX(event.getX());
                    invalidate();
                    if (listener != null) listener.onStopTrackingTouch();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }
    }

    private final class MousePointerView extends View {
        private final Handler handler = new Handler();
        private final Runnable hidePointer = () -> {
            pointerVisible = false;
            lastHideRescheduleAt = 0;
            invalidate();
        };
        private final Paint pointerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint panelTextPaint = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint screenshotImagePaint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        private int panelDensityDpi = densityDpi;
        private final Path pointerShape = new Path();
        private float pointerX;
        private float pointerY;
        private float virtualPointerX;
        private float virtualPointerY;
        private float lastRawX;
        private float lastRawY;
        private boolean hasRawPosition;
        private boolean preservePointerPositionWhenRebasing;
        private boolean snapPointerToRawPositionWhenRebasing;
        private boolean touchGestureActive;
        private long touchGestureDownTime;
        private long lastHideRescheduleAt;
        private boolean pointerVisible;
        private boolean forwarding;
        private boolean statusBarVisible;
        private boolean quickPanelVisible;
        private boolean quickPanelEditMode;
        private boolean pointerOutside;
        private boolean panelPointerDown;
        private boolean panelDragFromBar;
        private boolean panelDragOpened;
        private boolean nativeBarPullTracking;
        private float nativeBarPullDownY;
        private float panelDownX;
        private float panelDownY;
        private int notifScrollRow;
        private int appsScrollRow;
        private int tilesScrollRow;
        private int panelPressedControl;
        private boolean panelLongPressed;
        private final Runnable panelLongPressRunnable = () -> {
            if (!panelPointerDown || panelDragOpened || quickPanelEditMode) return;
            if (panelPressedControl >= PANEL_TILE_BASE && panelPressedControl < PANEL_NOTIF_BASE) {
                int idx = panelPressedControl - PANEL_TILE_BASE;
                if (quickTileManager == null) return;
                List<QuickTileManager.TileSpec> enabled = quickTileManager.enabledTiles();
                if (idx < 0 || idx >= enabled.size()) return;
                QuickTileManager.TileSpec spec = enabled.get(idx);
                if (spec.settingsAction == null && spec.targetPackage == null) return;
                panelLongPressed = true;
                panelPressedControl = PANEL_NONE;
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                openQuickTileDetail(spec);
                invalidate();
            }
        };
        private PanelAppDrag panelAppDrag;
        private final java.util.HashMap<String, Drawable> notifIconCache = new java.util.HashMap<>();
        private static final int PREVIEW_HIT_NONE = 0;
        private static final int PREVIEW_HIT_THUMB_CARD = 1;
        private static final int PREVIEW_HIT_THUMB_CLOSE = 2;
        private static final int PREVIEW_HIT_MODAL_CLOSE = 3;
        private static final int PREVIEW_HIT_MODAL_DELETE = 4;
        private static final int PREVIEW_HIT_MODAL_GALLERY = 5;
        private static final int PREVIEW_HIT_MODAL_BACKDROP = 6;
        private int screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
        private final Path statusClipPath = new Path();
        private final RectF statusIconRect = new RectF();
        private final Rect savedIconBounds = new Rect();
        private final RectF panelRect = new RectF();
        private final RectF thumbRect = new RectF();
        private final Paint panelShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final LiquidGlassEngine.CanvasGlassNode panelGlassNode =
                new LiquidGlassEngine.CanvasGlassNode("boxscreen-panel");
        private final LiquidGlassEngine.CanvasGlassNode thumbGlassNode =
                new LiquidGlassEngine.CanvasGlassNode("boxscreen-thumb");
        private final LiquidGlassEngine.CanvasGlassNode previewGlassNode =
                new LiquidGlassEngine.CanvasGlassNode("boxscreen-shot-preview");
        private final RectF previewBackdropRect = new RectF();
        private final Drawable splitClearLight = new LiquidGlassEngine.ClearBackdropDrawable(false);
        private final Drawable splitClearDark = new LiquidGlassEngine.ClearBackdropDrawable(true);
        private final LiquidGlassEngine.LiquidAuroraBackdropDrawable splitAuroraLight =
                new LiquidGlassEngine.LiquidAuroraBackdropDrawable(false);
        private final LiquidGlassEngine.LiquidAuroraBackdropDrawable splitAuroraDark =
                new LiquidGlassEngine.LiquidAuroraBackdropDrawable(true);
        private final LiquidGlassEngine.DropletThumbRenderer dropletThumbRenderer =
                new LiquidGlassEngine.DropletThumbRenderer();
        private final SmartisanPalette ADAPTIVE_LIGHT_GLASS_PALETTE =
                new SmartisanPalette(false, ThemeStyle.FROSTED);
        private final SmartisanPalette ADAPTIVE_DARK_GLASS_PALETTE =
                new SmartisanPalette(true, ThemeStyle.FROSTED);
        private final SmartisanPalette adaptiveBlendedPalette =
                new SmartisanPalette(false, ThemeStyle.FROSTED);
        private static final long BACKDROP_COPY_MIN_INTERVAL_MS = 14L;
        private static final long BACKDROP_LUMA_SAMPLE_INTERVAL_MS = 140L;
        private static final float LUMA_EMA_TAU_MS = 360f;
        private static final float LUMA_ENTER_DARK_THRESHOLD = 0.41f;
        private static final float LUMA_EXIT_DARK_THRESHOLD = 0.54f;
        private static final long ADAPTIVE_ENTER_DARK_DWELL_MS = 160L;
        private static final long ADAPTIVE_EXIT_DARK_DWELL_MS = 280L;
        private static final long ADAPTIVE_SWITCH_COOLDOWN_MS = 1100L;
        private static final long ADAPTIVE_TRANSITION_MS = 280L;
        private static final long INITIAL_GLASS_WAIT_MAX_MS = 55L;
        private Bitmap glassBackdropBitmap;
        private BufferedOutputView.BackdropFrame activeBackdropFrame;
        private final java.util.ArrayDeque<BufferedOutputView.BackdropFrame> retiringBackdropFrames =
                new java.util.ArrayDeque<>(4);
        private Bitmap copyBackdropFront;
        private Bitmap copyBackdropBack;
        private boolean glassBackdropTargetDark;
        private boolean glassBackdropLumaReady;
        private float smoothedBackdropLuma = 0.6f;
        private long lastBackdropLumaUpdateAt;
        private boolean glassBackdropCandidateValid;
        private boolean glassBackdropCandidateDark;
        private long glassBackdropCandidateSince;
        private long lastAdaptiveSwitchCommittedAt;
        private float adaptiveDarkProgress;
        private float adaptiveDarkFrom;
        private float adaptiveDarkTo;
        private long adaptiveDarkAnimStartAt;
        private boolean adaptiveDarkAnimating;
        private boolean glassBackdropPrewarming;
        private long initialGlassWaitStartAt;
        private boolean initialGlassWaitExpired;
        private int lastLumaCaptureHeight;
        private final RectF glassBackdropRect = new RectF();
        private final Rect glassCopySrcRect = new Rect();
        private boolean glassBackdropCaptureInFlight;
        private long lastGlassBackdropCaptureAt;
        private long lastGlassBackdropLumaAt;
        private final Runnable forceInitialGlassReveal = () -> {
            initialGlassWaitExpired = true;
            if (statusBarVisible || quickPanelVisible) invalidate();
        };
        private final Runnable flushRetiringBackdropFrames = this::closeAllRetiringBackdropFrames;
        private final Runnable refreshGlassBackdrop = new Runnable() {
            @Override public void run() {
                if (!isQuickGlassEnabled() || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)) {
                    clearGlassBackdrop();
                    return;
                }
                if (outputSurface instanceof BufferedOutputView) {
                    syncBufferedBackdropSize();
                    return;
                }
                requestGlassBackdropCapture(false);
                handler.postDelayed(this, 16);
            }
        };

        private boolean isQuickGlassEnabled() {
            SmartisanPalette base = theme != null ? theme : SmartisanPalette.of(false);
            return base.glass;
        }

        private int desiredBackdropCaptureHeight() {
            float panelBottom = quickPanelVisible ? (statusBarHeight() + quickPanelHeight()) : statusBarHeight();
            return Math.min(getHeight(), Math.max(16, (int) Math.ceil(panelBottom + panelDp(18f))));
        }

        private void syncBufferedBackdropSize() {
            if (!(outputSurface instanceof BufferedOutputView buffered)) return;
            if (!LiquidGlassEngine.isOpticalSupported() || !isQuickGlassEnabled()
                    || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)
                    || captureBlockedDisplay || getWidth() <= 0 || getHeight() <= 0) {
                buffered.setBackdropCaptureSize(0, 0, false);
                return;
            }
            buffered.setBackdropCaptureSize(getWidth(), desiredBackdropCaptureHeight(),
                    themeStyle == ThemeStyle.FROSTED);
        }

        private void beginGlassBackdropPrewarm() {
            if (glassBackdropPrewarming || statusBarVisible || quickPanelVisible) return;
            if (!LiquidGlassEngine.isOpticalSupported() || !isQuickGlassEnabled() || captureBlockedDisplay) return;
            glassBackdropPrewarming = true;
            scheduleGlassBackdropRefresh(true);
        }

        private void cancelGlassBackdropPrewarm() {
            if (!glassBackdropPrewarming) return;
            glassBackdropPrewarming = false;
            if (!statusBarVisible && !quickPanelVisible) {
                clearGlassBackdrop();
            }
        }

        private void scheduleGlassBackdropRefresh(boolean immediate) {
            if (quickPanelVisible && !BoxScreenNotificationService.isConnected()) {
                ensureNotificationListenerPermissionAsync();
            }
            if (!isQuickGlassEnabled() || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)) {
                clearGlassBackdrop();
                return;
            }
            if (outputSurface instanceof BufferedOutputView) {
                handler.removeCallbacks(refreshGlassBackdrop);
                syncBufferedBackdropSize();
                return;
            }
            if (immediate) requestGlassBackdropCapture(true);
            handler.removeCallbacks(refreshGlassBackdrop);
            handler.postDelayed(refreshGlassBackdrop, 16);
        }

        private void onTextureOutputFrame() {
            if (!LiquidGlassEngine.isOpticalSupported()) return;
            if (!isQuickGlassEnabled() || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)
                    || captureBlockedDisplay) {
                return;
            }
            if (!(outputSurface instanceof BufferedOutputView)) {
                requestGlassBackdropCapture(false);
            }
        }

        private void onGpuBackdropFrame(BufferedOutputView.BackdropFrame frame) {
            if (mousePointerView != this || !LiquidGlassEngine.isOpticalSupported()
                    || !isQuickGlassEnabled()
                    || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)
                    || captureBlockedDisplay) {
                frame.close();
                return;
            }
            if (activeBackdropFrame != null) {
                retiringBackdropFrames.addLast(activeBackdropFrame);
                while (retiringBackdropFrames.size() > 1) {
                    BufferedOutputView.BackdropFrame old = retiringBackdropFrames.pollFirst();
                    if (old != null) old.close();
                }
            }
            activeBackdropFrame = frame;
            glassBackdropBitmap = frame.bitmap;
            glassBackdropRect.set(0f, 0f, frame.captureWidth, frame.captureHeight);
            if (themeStyle == ThemeStyle.FROSTED && frame.hasLuma) {
                applyGlassBackdropLuminance(frame.effectiveLuma, frame.captureHeight);
            }
            handler.removeCallbacks(flushRetiringBackdropFrames);
            handler.postDelayed(flushRetiringBackdropFrames, 120);
            if (statusBarVisible || quickPanelVisible) {
                invalidate();
            }
        }

        private void closeAllRetiringBackdropFrames() {
            while (!retiringBackdropFrames.isEmpty()) {
                BufferedOutputView.BackdropFrame old = retiringBackdropFrames.pollFirst();
                if (old != null) old.close();
            }
        }

        // A style change can happen while PixelCopy is using the backdrop bitmap.
        // Reset the sampler and transitions without recycling its destination.
        private void resetGlassContrast() {
            handler.removeCallbacks(forceInitialGlassReveal);
            glassBackdropLumaReady = false;
            glassBackdropTargetDark = false;
            glassBackdropCandidateValid = false;
            adaptiveDarkProgress = 0f;
            adaptiveDarkFrom = 0f;
            adaptiveDarkTo = 0f;
            adaptiveDarkAnimating = false;
            lastAdaptiveSwitchCommittedAt = 0L;
            lastBackdropLumaUpdateAt = 0L;
            lastGlassBackdropLumaAt = 0L;
            lastLumaCaptureHeight = 0;
            initialGlassWaitStartAt = 0L;
            initialGlassWaitExpired = false;
        }

        private void clearGlassBackdrop() {
            handler.removeCallbacks(refreshGlassBackdrop);
            glassBackdropPrewarming = false;
            resetGlassContrast();
            if (outputSurface instanceof BufferedOutputView buffered) {
                buffered.setBackdropCaptureSize(0, 0, false);
            }
            glassBackdropBitmap = null;
            if (activeBackdropFrame != null) {
                retiringBackdropFrames.addLast(activeBackdropFrame);
                activeBackdropFrame = null;
                handler.removeCallbacks(flushRetiringBackdropFrames);
                handler.postDelayed(flushRetiringBackdropFrames, 120);
            }
            if (copyBackdropFront != null) {
                copyBackdropFront.recycle();
                copyBackdropFront = null;
            }
            if (copyBackdropBack != null) {
                copyBackdropBack.recycle();
                copyBackdropBack = null;
            }
        }

        private float currentAdaptiveDarkProgress(long now) {
            if (!adaptiveDarkAnimating) return adaptiveDarkProgress;
            long elapsed = now - adaptiveDarkAnimStartAt;
            if (elapsed >= ADAPTIVE_TRANSITION_MS) {
                adaptiveDarkProgress = adaptiveDarkTo;
                adaptiveDarkAnimating = false;
                return adaptiveDarkProgress;
            }
            float u = Math.max(0f, Math.min(1f, elapsed / (float) ADAPTIVE_TRANSITION_MS));
            float eased = u < 0.5f
                    ? 4f * u * u * u
                    : 1f - (float) Math.pow(-2f * u + 2f, 3) / 2f;
            adaptiveDarkProgress = adaptiveDarkFrom + (adaptiveDarkTo - adaptiveDarkFrom) * eased;
            return adaptiveDarkProgress;
        }

        private void startAdaptiveDarkTransition(boolean targetDark, long now) {
            float cur = currentAdaptiveDarkProgress(now);
            adaptiveDarkFrom = cur;
            adaptiveDarkTo = targetDark ? 1f : 0f;
            if (Math.abs(adaptiveDarkTo - adaptiveDarkFrom) < 0.01f) {
                adaptiveDarkProgress = adaptiveDarkTo;
                adaptiveDarkAnimating = false;
                return;
            }
            adaptiveDarkAnimStartAt = now;
            adaptiveDarkAnimating = true;
            lastAdaptiveSwitchCommittedAt = now;
            if (statusBarVisible || quickPanelVisible) {
                postInvalidateOnAnimation();
            }
        }

        private void applyGlassBackdropLuminance(float effectiveLuma, int captureHeight) {
            long now = android.os.SystemClock.uptimeMillis();
            if (!glassBackdropLumaReady) {
                smoothedBackdropLuma = effectiveLuma;
                lastBackdropLumaUpdateAt = now;
                lastLumaCaptureHeight = captureHeight;
                glassBackdropTargetDark = effectiveLuma < 0.46f;
                glassBackdropCandidateValid = false;
                adaptiveDarkProgress = glassBackdropTargetDark ? 1f : 0f;
                adaptiveDarkFrom = adaptiveDarkProgress;
                adaptiveDarkTo = adaptiveDarkProgress;
                adaptiveDarkAnimating = false;
                lastAdaptiveSwitchCommittedAt = 0L;
                glassBackdropLumaReady = true;
                initialGlassWaitStartAt = 0L;
                initialGlassWaitExpired = false;
                handler.removeCallbacks(forceInitialGlassReveal);
                return;
            }

            boolean sizeExpanded = captureHeight > lastLumaCaptureHeight + (int) panelDp(24f);
            lastLumaCaptureHeight = captureHeight;
            if (sizeExpanded) {
                smoothedBackdropLuma = smoothedBackdropLuma * 0.35f + effectiveLuma * 0.65f;
            } else {
                long dt = Math.max(16L, Math.min(1000L, now - lastBackdropLumaUpdateAt));
                float alpha = 1f - (float) Math.exp(-dt / LUMA_EMA_TAU_MS);
                smoothedBackdropLuma += (effectiveLuma - smoothedBackdropLuma) * alpha;
            }
            lastBackdropLumaUpdateAt = now;

            boolean desiredDark = glassBackdropTargetDark
                    ? !(smoothedBackdropLuma > LUMA_EXIT_DARK_THRESHOLD)
                    : (smoothedBackdropLuma < LUMA_ENTER_DARK_THRESHOLD);

            if (desiredDark == glassBackdropTargetDark) {
                glassBackdropCandidateValid = false;
                return;
            }

            if (!glassBackdropCandidateValid || glassBackdropCandidateDark != desiredDark) {
                glassBackdropCandidateValid = true;
                glassBackdropCandidateDark = desiredDark;
                glassBackdropCandidateSince = now;
            }

            long requiredDwell = sizeExpanded
                    ? 0L
                    : (desiredDark ? ADAPTIVE_ENTER_DARK_DWELL_MS : ADAPTIVE_EXIT_DARK_DWELL_MS);
            boolean cooldownOk = lastAdaptiveSwitchCommittedAt == 0L
                    || sizeExpanded
                    || (now - lastAdaptiveSwitchCommittedAt >= ADAPTIVE_SWITCH_COOLDOWN_MS);
            if (cooldownOk && (now - glassBackdropCandidateSince >= requiredDwell)) {
                glassBackdropTargetDark = desiredDark;
                glassBackdropCandidateValid = false;
                startAdaptiveDarkTransition(desiredDark, now);
            }
        }

        private void updateGlassBackdropLuminance(Bitmap bmp, int captureHeight) {
            if (bmp == null || bmp.isRecycled()) return;
            long now = android.os.SystemClock.uptimeMillis();
            if (glassBackdropLumaReady && now - lastGlassBackdropLumaAt < BACKDROP_LUMA_SAMPLE_INTERVAL_MS) {
                return;
            }
            lastGlassBackdropLumaAt = now;
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();
            if (bw <= 0 || bh <= 0) return;
            int stepX = Math.max(1, bw / 24);
            int stepY = Math.max(1, bh / 8);
            float leftLimit = bw * 0.38f;
            double totalSum = 0d;
            int totalCount = 0;
            double leftSum = 0d;
            int leftCount = 0;
            for (int y = stepY / 2; y < bh; y += stepY) {
                for (int x = stepX / 2; x < bw; x += stepX) {
                    int px = bmp.getPixel(x, y);
                    int r = (px >> 16) & 0xff;
                    int g = (px >> 8) & 0xff;
                    int b = px & 0xff;
                    double luma = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
                    totalSum += luma;
                    totalCount++;
                    if (x < leftLimit) {
                        leftSum += luma;
                        leftCount++;
                    }
                }
            }
            if (totalCount == 0) return;
            float avgLuma = (float) (totalSum / totalCount);
            float leftLuma = leftCount > 0 ? (float) (leftSum / leftCount) : avgLuma;
            applyGlassBackdropLuminance(avgLuma * 0.55f + leftLuma * 0.45f, captureHeight);
        }

        private Bitmap obtainReusableCopyBitmap(int dstW, int dstH) {
            Bitmap target = (copyBackdropBack != null && copyBackdropBack != glassBackdropBitmap)
                    ? copyBackdropBack : copyBackdropFront;
            if (target == glassBackdropBitmap) target = copyBackdropBack;
            if (target == null || target.isRecycled()
                    || target.getWidth() != dstW || target.getHeight() != dstH) {
                if (target != null && target != glassBackdropBitmap) target.recycle();
                target = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888);
            }
            if (copyBackdropFront == null || copyBackdropFront == glassBackdropBitmap) {
                if (copyBackdropBack != target) copyBackdropBack = target;
            } else {
                copyBackdropFront = target;
            }
            return target;
        }

        private void requestGlassBackdropCapture(boolean force) {
            if (!LiquidGlassEngine.isOpticalSupported()) return;
            if (!isQuickGlassEnabled() || (!statusBarVisible && !quickPanelVisible && !glassBackdropPrewarming)
                    || captureBlockedDisplay) {
                return;
            }
            View output = outputSurface;
            if (output instanceof BufferedOutputView) {
                syncBufferedBackdropSize();
                return;
            }
            if (glassBackdropCaptureInFlight || !isOutputAvailable(output) || getWidth() <= 0 || getHeight() <= 0) return;
            long now = android.os.SystemClock.uptimeMillis();
            if (!force && now - lastGlassBackdropCaptureAt < BACKDROP_COPY_MIN_INTERVAL_MS) return;
            int captureW = getWidth();
            int captureH = desiredBackdropCaptureHeight();
            int dstW = Math.max(64, captureW / 3);
            int dstH = Math.max(16, captureH / 3);
            Bitmap dst = obtainReusableCopyBitmap(dstW, dstH);
            glassCopySrcRect.set(0, 0, captureW, captureH);
            RectF fullBounds = new RectF(0f, 0f, captureW, captureH);
            Surface source = captureSurface(output);
            glassBackdropCaptureInFlight = true;
            lastGlassBackdropCaptureAt = now;
            try {
                PixelCopy.request(source, glassCopySrcRect, dst, result -> {
                    releaseOutputSurface(output, source);
                    glassBackdropCaptureInFlight = false;
                    if (result == PixelCopy.SUCCESS && mousePointerView == this
                            && outputSurface == output && isQuickGlassEnabled()
                            && (statusBarVisible || quickPanelVisible || glassBackdropPrewarming)) {
                        if (glassBackdropBitmap == copyBackdropBack) {
                            copyBackdropFront = dst;
                        } else {
                            copyBackdropBack = dst;
                        }
                        glassBackdropBitmap = dst;
                        glassBackdropRect.set(fullBounds);
                        if (themeStyle == ThemeStyle.FROSTED) {
                            updateGlassBackdropLuminance(dst, captureH);
                        }
                        if (statusBarVisible || quickPanelVisible) {
                            invalidate();
                        }
                    }
                }, handler);
            } catch (RuntimeException e) {
                releaseOutputSurface(output, source);
                glassBackdropCaptureInFlight = false;
            }
        }

        private boolean isDraggingQuickUiControl() {
            return panelPointerDown && (panelPressedControl == PANEL_VOLUME_SLIDER
                    || panelPressedControl == PANEL_DPI_SLIDER
                    || panelTileDragId != null || panelDragFromBar || (panelAppDrag != null && panelAppDrag.fromStatusBar));
        }

        private final Runnable revealStatusBar = () -> {
            if (forwarding && inQuickBarRevealZone()) {
                glassBackdropPrewarming = false;
                statusBarVisible = true;
                scheduleGlassBackdropRefresh(true);
                invalidate();
            }
        };
        private final Runnable hideStatusBar = () -> {
            if (isDraggingQuickUiControl()) return;
            if (pointerOutside || (pointerY > statusBarHeight()
                    && (!quickPanelVisible || pointerY > statusBarHeight() + quickPanelHeight()))) {
                statusBarVisible = false;
                quickPanelVisible = false;
                quickPanelEditMode = false;
                pointerOutside = false;
                clearGlassBackdrop();
                invalidate();
            }
        };

        private static final int PANEL_NONE = 0;
        private static final int PANEL_SPLIT = 1;
        private long splitInputDownTime = Long.MIN_VALUE;
        private boolean splitInputTouchMode;
        private boolean splitKillMenuVisible;
        private int splitKillMenuPressed = -1;
        private boolean splitKillLongPressTriggered;
        private boolean splitKillAwaitRelease;
        private final Runnable splitKillLongPress = () -> {
            if (!splitActive || splitChoosing) return;
            // A real drag cancels the menu: once the divider has been moved, the press means
            // "resize", not "open the close-app menu".
            float axisNow = portraitMode ? virtualPointerY : virtualPointerX;
            if (Math.abs(axisNow - this.splitDownAxis) > panelDp(6)) return;
            // The menu replaces the drag: the handle goes back to the current split ratio and
            // the rest of this press is ignored until the button is released.
            splitDrag = false;
            splitKillLongPressTriggered = true;
            splitKillAwaitRelease = true;
            splitKillMenuVisible = true;
            splitKillMenuPressed = -1;
            invalidate();
        };

        private boolean splitDrag;
        /**
         * Very light by design: the handle only hints at the split. The dark rim stays dimmer
         * than the white core so it does not read as a grey smudge over light content.
         */
        private static final float SPLIT_HANDLE_RIM_OPACITY = 0.32f;
        private static final float SPLIT_HANDLE_CORE_OPACITY = 0.62f;
        private boolean splitLayoutChanging;

        /** The handle sits high on the divider so dialogs and floating IMEs rarely reach it. */
        private float splitHandleAlong() {
            return (portraitMode ? getWidth() : getHeight()) * 0.18f;
        }

        private RectF splitHandleBounds(float axis) {
            float along = splitHandleAlong();
            float halfWidth = portraitMode ? 32f : 6f;
            float halfHeight = portraitMode ? 6f : 32f;
            float centerX = portraitMode ? along : axis;
            float centerY = portraitMode ? axis : along;
            return new RectF(centerX - halfWidth, centerY - halfHeight,
                    centerX + halfWidth, centerY + halfHeight);
        }

        private boolean isInsideSplitHandle(float x, float y, float axis) {
            RectF bounds = splitHandleBounds(axis);
            if (!bounds.contains(x, y)) return false;
            float radius = Math.min(bounds.width(), bounds.height()) / 2f;
            float closestX = Math.max(bounds.left + radius, Math.min(x, bounds.right - radius));
            float closestY = Math.max(bounds.top + radius, Math.min(y, bounds.bottom - radius));
            float dx = x - closestX;
            float dy = y - closestY;
            return dx * dx + dy * dy <= radius * radius;
        }

        private boolean isNearSplitHandle(float x, float y, float axis) {
            float pointerAxis = portraitMode ? y : x;
            float pointerAlong = portraitMode ? x : y;
            return Math.abs(pointerAxis - axis) <= panelDp(16)
                    && Math.abs(pointerAlong - splitHandleAlong()) <= panelDp(56);
        }

        private Bitmap splitPreviousFrame;
        private int splitFreshFrames;
        private final Runnable splitFrameTimeout = this::finishSplitLayoutChange;
        private final Runnable splitLayoutWatchdog = () -> {
            if (!splitLayoutChanging) return;
            Log.w(TAG, "split layout watchdog cleared a stuck change");
            finishSplitLayoutChange();
        };
        private float splitDownAxis;
        private int splitPickerOffset;
        private ArrayList<ResolveInfo> splitPickerCache;
        private boolean splitPickerPressed;
        private static final int PANEL_VOLUME_SLIDER = 3;
        private static final int PANEL_APPS = 4;
        private static final int PANEL_CLOSE_APP = 5;
        private static final int PANEL_APP_BASE = 10;
        private static final int PANEL_RECENT_APP_BASE = 100;
        private static final int PANEL_DPI_SLIDER = 6;
        private static final int PANEL_ORIENTATION = 7;
        private static final int PANEL_INPUT_MODE = 8;
        private static final int PANEL_DENSITY_COMPAT = 9;
        private static final int PANEL_TILE_EDIT = 40;
        private static final int PANEL_TILE_RESET = 41;
        private static final int PANEL_NOTIF_CLEAR_ALL = 42;
        private static final int PANEL_NOTIF_GRANT = 43;
        private static final int PANEL_TILE_BASE = 200;
        private String panelTileDragId;
        private boolean panelTileDragging;
        private static final long TILE_SWAP_ANIMATION_MS = 220L;
        private String returningTileId;
        private String landedTileId;
        private long tileSwapStart;
        private float tileSwapOffsetX;
        private float tileSwapOffsetY;
        private static final int PANEL_NOTIF_BASE = 500;
        private static final int PANEL_NOTIF_CLEAR_BASE = 700;

        MousePointerView(Context context) {
            super(context);
            setClickable(true);
            setFocusable(false);
            pointerPaint.setColor(0xffffffff);
            pointerPaint.setStyle(Paint.Style.FILL);
            outlinePaint.setColor(0xff111111);
            outlinePaint.setStyle(Paint.Style.STROKE);
            outlinePaint.setStrokeWidth(3f);
            outlinePaint.setStrokeJoin(Paint.Join.ROUND);
            panelPaint.setStyle(Paint.Style.FILL);
            panelTextPaint.setColor(0xffffffff);
            panelTextPaint.setTextAlign(Paint.Align.CENTER);
            panelTextPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
            pointerShape.moveTo(1f, 1f);
            pointerShape.lineTo(1f, 27f);
            pointerShape.lineTo(8f, 20f);
            pointerShape.lineTo(13f, 31f);
            pointerShape.lineTo(18f, 29f);
            pointerShape.lineTo(13f, 18f);
            pointerShape.lineTo(24f, 18f);
            pointerShape.close();
            setForwarding(false);
        }

        void setForwarding(boolean enabled) {
            if (!enabled) cancelTouchGesture();
            forwarding = enabled;
            pointerVisible = false;
            lastHideRescheduleAt = 0;
            statusBarVisible = false;
            quickPanelVisible = false;
            quickPanelEditMode = false;
            nativeBarPullTracking = false;
            pointerOutside = false;
            clearGlassBackdrop();
            panelPointerDown = false;
            panelTileDragId = null;
            panelTileDragging = false;
            hasRawPosition = false;
            preservePointerPositionWhenRebasing = false;
            snapPointerToRawPositionWhenRebasing = false;
            handler.removeCallbacks(hidePointer);
            handler.removeCallbacks(revealStatusBar);
            handler.removeCallbacks(hideStatusBar);
            handler.removeCallbacks(delayedRecentTaskRefresh);
            setPointerIcon(PointerIcon.getSystemIcon(getContext(), enabled
                    ? PointerIcon.TYPE_NULL : PointerIcon.TYPE_ARROW));
            if (presentation != null && presentation.getWindow() != null) {
                presentation.getWindow().getDecorView().setPointerIcon(PointerIcon.getSystemIcon(
                        getContext(), enabled ? PointerIcon.TYPE_NULL : PointerIcon.TYPE_ARROW));
            }
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if ((!forwarding && screenshotPreviewBitmap == null)
                    || !event.isFromSource(InputDevice.SOURCE_MOUSE)) return false;
            if (transitionFramesRemaining > 0) return true;
            updateVirtualPointer(event.getRawX(), event.getRawY());
            showPointer();
            if (splitActive && splitLayoutChanging) return true;
            updateStatusBarDwell();
            if (handleScreenshotPreviewTouch(event)) return true;
            if (handleQuickPanelTouch(event)) return true;
            if (handleNativeStatusBarPull(event)) return true;
            if (handleSplitKillMenuTouch(event)) return true;
            if (handleSplitTouch(event)) return true;
            if (splitActive && event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                splitLastFirst = isPointerInFirstSplitPane();
            }
            if (usesTouchMode(event)) forwardTouchModeEvent(event);
            else forwardMouseEvent(event);
            return true;
        }

        @Override
        public boolean onGenericMotionEvent(MotionEvent event) {
            if ((!forwarding && screenshotPreviewBitmap == null)
                    || !event.isFromSource(InputDevice.SOURCE_MOUSE)) return false;
            int action = event.getActionMasked();
            if (action != MotionEvent.ACTION_HOVER_ENTER
                    && action != MotionEvent.ACTION_HOVER_MOVE
                    && action != MotionEvent.ACTION_HOVER_EXIT
                    && action != MotionEvent.ACTION_SCROLL
                    && action != MotionEvent.ACTION_BUTTON_PRESS
                    && action != MotionEvent.ACTION_BUTTON_RELEASE) return false;
            if (transitionFramesRemaining > 0) return true;
            updateVirtualPointer(event.getRawX(), event.getRawY());
            showPointer();
            if (splitActive && splitLayoutChanging) return true;
            updateStatusBarDwell();
            if (screenshotPreviewBitmap != null && handleScreenshotPreviewTouch(event)) return true;
            if (action == MotionEvent.ACTION_HOVER_EXIT) {
                pointerOutside = true;
                handler.removeCallbacks(revealStatusBar);
                if (statusBarVisible || quickPanelVisible) {
                    if (!handler.hasCallbacks(hideStatusBar)) {
                        handler.postDelayed(hideStatusBar, STATUS_BAR_DWELL_MS);
                    }
                }
            }
            if (splitKillMenuVisible) return true;
            if ((quickPanelVisible || statusBarVisible) && isOverQuickUi(virtualPointerX, virtualPointerY)) {
                if (action == MotionEvent.ACTION_SCROLL) {
                    handleQuickUiScroll(virtualPointerX, virtualPointerY,
                            event.getAxisValue(MotionEvent.AXIS_VSCROLL));
                }
                return true;
            }
            float splitHandleAxis = splitRatio * (portraitMode ? getHeight() : getWidth());
            if (splitActive && !splitChoosing && (splitDrag
                    || isInsideSplitHandle(virtualPointerX, virtualPointerY, splitHandleAxis))) {
                return true;
            }
            if (splitChoosing && overSplitPicker()) {
                if (action == MotionEvent.ACTION_SCROLL) {
                    int direction = event.getAxisValue(MotionEvent.AXIS_VSCROLL) < 0 ? 1 : -1;
                    splitPickerOffset = Math.max(0, Math.min(Math.max(0, (splitPickerApps().size() - 1)
                                    / splitPickerColumns() * splitPickerColumns()),
                            splitPickerOffset + direction * splitPickerColumns()));
                    invalidate();
                }
                return true;
            }
            if (action == MotionEvent.ACTION_HOVER_EXIT) {
                if (!usesTouchMode(event)) forwardMouseEvent(event);
                if (portraitMode && event.getRawX() <= 2f) {
                    pointerOutside = false;
                    handler.removeCallbacks(hidePointer);
                    pointerVisible = true;
                    lastHideRescheduleAt = 0;
                    Log.i(TAG, "preserving pointer at portrait left edge rawX=" + event.getRawX());
                    invalidate();
                } else {
                    handler.removeCallbacks(hidePointer);
                    pointerVisible = false;
                    lastHideRescheduleAt = 0;
                    invalidate();
                }
            } else if (usesTouchMode(event)) {
                if (action == MotionEvent.ACTION_SCROLL) forwardMouseEvent(event);
                else forwardTouchModeEvent(event);
            } else {
                forwardMouseEvent(event);
            }
            return true;
        }

        boolean isPointerInFirstPane() {
            return isPointerInFirstSplitPane();
        }

        private boolean isPointerInFirstSplitPane() {
            float axis = portraitMode ? virtualPointerY : virtualPointerX;
            int extent = portraitMode ? getHeight() : getWidth();
            return axis < splitRatio * extent;
        }

        private boolean usesTouchMode(MotionEvent event) {
            if (!splitActive) return isTouchMode(currentVirtualPackage);
            String pkg = isPointerInFirstSplitPane() ? splitFirstPackage : splitSecondPackage;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_HOVER_ENTER || action == MotionEvent.ACTION_HOVER_MOVE
                    || action == MotionEvent.ACTION_HOVER_EXIT || action == MotionEvent.ACTION_SCROLL) {
                return isTouchMode(pkg);
            }
            // Generic button events and touch dispatch can belong to the same mouse gesture.
            if (splitInputDownTime != event.getDownTime()) {
                splitInputDownTime = event.getDownTime();
                splitInputTouchMode = isTouchMode(pkg);
            }
            return splitInputTouchMode;
        }

        private void forwardTouchModeEvent(MotionEvent source) {
            int action = source.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    // Only the primary button starts a touch gesture. Any other first
                    // button also arrives as ACTION_DOWN, so without this guard right
                    // and middle clicks would behave exactly like left clicks.
                    if ((source.getButtonState() & MotionEvent.BUTTON_PRIMARY) != 0) {
                        beginTouchGesture(source);
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (touchGestureActive) injectTouchAction(source, MotionEvent.ACTION_MOVE);
                    break;
                case MotionEvent.ACTION_UP:
                    finishTouchGesture(source, MotionEvent.ACTION_UP);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    finishTouchGesture(source, MotionEvent.ACTION_CANCEL);
                    break;
                case MotionEvent.ACTION_BUTTON_PRESS:
                    if (source.getActionButton() == MotionEvent.BUTTON_PRIMARY
                            || (source.getButtonState() & MotionEvent.BUTTON_PRIMARY) != 0) {
                        beginTouchGesture(source);
                    }
                    break;
                case MotionEvent.ACTION_BUTTON_RELEASE:
                    int button = source.getActionButton();
                    if (button == MotionEvent.BUTTON_SECONDARY && !touchGestureActive) {
                        sendVirtualKey("BACK");
                    } else if (button == MotionEvent.BUTTON_TERTIARY && !touchGestureActive) {
                        sendVirtualKey("MENU");
                    } else if (touchGestureActive
                            && (button == MotionEvent.BUTTON_PRIMARY
                            || (source.getButtonState() & MotionEvent.BUTTON_PRIMARY) == 0)) {
                        finishTouchGesture(source, MotionEvent.ACTION_UP);
                    }
                    break;
                default:
                    break;
            }
        }

        private final java.util.concurrent.ExecutorService virtualInputExecutor =
                java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "virtual-input");
                    t.setDaemon(true);
                    return t;
                });
        private long lastKeyInjectAt;
        private boolean keyInjectionPending;
        // OPPO's key interceptor moves the target display to top and waits for its
        // animation on every injected key, so rapid right-clicks used to starve the
        // main screen's focus for seconds (pointer frozen). Throttle keys hard.
        private static final long KEY_INJECT_MIN_INTERVAL_MS = 250;

        private void sendVirtualKey(String keyCode) {
            final IDisplayService service = displayService;
            final int virtualId = virtualDisplayId;
            if (service == null || virtualId < 0) return;
            int code = "BACK".equals(keyCode) ? android.view.KeyEvent.KEYCODE_BACK
                    : "MENU".equals(keyCode) ? android.view.KeyEvent.KEYCODE_MENU : 0;
            if (code == 0) return;
            long now = android.os.SystemClock.uptimeMillis();
            if (keyInjectionPending || now - lastKeyInjectAt < KEY_INJECT_MIN_INTERVAL_MS) return;
            lastKeyInjectAt = now;
            keyInjectionPending = true;
            // A live task probe can run dumpsys, and key injection can wait on a window
            // transition. Keep both off the UI and motion queues.
            new Thread(() -> {
                try {
                    if (displayService != service || virtualDisplayId != virtualId
                            || !service.hasVirtualDisplayTask()
                            || displayService != service || virtualDisplayId != virtualId) return;
                    if (service.injectKey(code, true)) service.injectKey(code, false);
                } catch (RemoteException | RuntimeException e) {
                    Log.w(TAG, "failed to inject " + keyCode + " to virtual display", e);
                } finally {
                    handler.post(() -> keyInjectionPending = false);
                }
            }, "boxscreen-virtual-key").start();
        }

        private void beginTouchGesture(MotionEvent source) {
            if (touchGestureActive) return;
            touchGestureDownTime = source.getEventTime();
            touchGestureActive = true;
            injectTouchAction(source, MotionEvent.ACTION_DOWN);
        }

        private void finishTouchGesture(MotionEvent source, int action) {
            if (!touchGestureActive) return;
            injectTouchAction(source, action);
            touchGestureActive = false;
        }

        void cancelTouchGesture() {
            splitInputDownTime = Long.MIN_VALUE;
            if (!touchGestureActive) return;
            injectTouchAction(null, MotionEvent.ACTION_CANCEL);
            touchGestureActive = false;
        }

        private void injectTouchAction(MotionEvent source, int action) {
            if (displayService == null || virtualDisplayId < 0 || transitionFramesRemaining > 0) return;
            if (baseWidth <= 0 || baseHeight <= 0) return;
            long eventTime = source == null ? android.os.SystemClock.uptimeMillis() : source.getEventTime();
            MotionEvent.PointerProperties properties = new MotionEvent.PointerProperties();
            properties.id = 0;
            properties.toolType = MotionEvent.TOOL_TYPE_FINGER;
            MotionEvent.PointerCoords coordinates = new MotionEvent.PointerCoords();
            coordinates.x = virtualPointerX;
            coordinates.y = virtualPointerY;
            coordinates.pressure = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL ? 0f : 1f;
            coordinates.size = 1f;
            MotionEvent touch = MotionEvent.obtain(touchGestureDownTime, eventTime, action,
                    1, new MotionEvent.PointerProperties[]{properties},
                    new MotionEvent.PointerCoords[]{coordinates},
                    source == null ? 0 : source.getMetaState(), 0, 1f, 1f, 0, 0,
                    InputDevice.SOURCE_TOUCHSCREEN, 0);
            final MotionEvent touchEvent = touch;
            final IDisplayService service = displayService;
            final int displayId = virtualDisplayId;
            virtualInputExecutor.execute(() -> {
                try {
                    if (!service.injectInputEvent(touchEvent, displayId)) {
                        Log.w(TAG, "InputManager rejected synthetic touch display=" + displayId
                                + " action=" + action + " x=" + virtualPointerX + " y=" + virtualPointerY);
                    }
                } catch (RemoteException | RuntimeException e) {
                    Log.e(TAG, "Unable to inject synthetic touch to virtual display", e);
                } finally {
                    touchEvent.recycle();
                }
            });
        }

        private void updateVirtualPointer(float x, float y) {
            pointerOutside = false;
            int virtualWidth = portraitMode ? baseHeight : baseWidth;
            int virtualHeight = portraitMode ? baseWidth : baseHeight;
            float scale = Math.max(virtualWidth / (float) Math.max(1, baseWidth),
                    virtualHeight / (float) Math.max(1, baseHeight));
            if (hasRawPosition) {
                virtualPointerX += (x - lastRawX) * scale;
                virtualPointerY += (y - lastRawY) * scale;
            } else if (snapPointerToRawPositionWhenRebasing) {
                // Returning from portrait to landscape also returns to the host's raw
                // coordinate frame. Start from the mouse's current absolute position so
                // the remaining travel to either edge is not shortened by the old frame.
                virtualPointerX = x * scale;
                virtualPointerY = y * scale;
                snapPointerToRawPositionWhenRebasing = false;
                preservePointerPositionWhenRebasing = false;
                Log.i(TAG, "pointer raw baseline restored at " + x + "," + y
                        + " -> virtual=" + virtualPointerX + "," + virtualPointerY);
            } else if (!preservePointerPositionWhenRebasing) {
                virtualPointerX = x * scale;
                virtualPointerY = y * scale;
            } else {
                // The virtual coordinates were already remapped for the new orientation.
                // Seed the raw input baseline without replacing that remapped position.
                preservePointerPositionWhenRebasing = false;
            }
            lastRawX = x;
            lastRawY = y;
            hasRawPosition = true;
            virtualPointerX = Math.max(0f, Math.min(virtualWidth - 1f, virtualPointerX));
            virtualPointerY = Math.max(0f, Math.min(virtualHeight - 1f, virtualPointerY));
        }

        void remapVirtualPointerPosition(int oldWidth, int oldHeight, int newWidth, int newHeight) {
            if (oldWidth <= 0 || oldHeight <= 0 || newWidth <= 0 || newHeight <= 0) return;
            virtualPointerX = Math.max(0f, Math.min(newWidth - 1f,
                    virtualPointerX / oldWidth * newWidth));
            virtualPointerY = Math.max(0f, Math.min(newHeight - 1f,
                    virtualPointerY / oldHeight * newHeight));
            pointerX = virtualPointerX;
            pointerY = virtualPointerY;
            hasRawPosition = false;
            snapPointerToRawPositionWhenRebasing = oldWidth < oldHeight && newWidth > newHeight;
            preservePointerPositionWhenRebasing = !snapPointerToRawPositionWhenRebasing;
            Log.i(TAG, "pointer position remapped " + oldWidth + "x" + oldHeight + " -> "
                    + newWidth + "x" + newHeight + "; snapToRaw="
                    + snapPointerToRawPositionWhenRebasing);
        }

        private int panelDp(int value) {
            return Math.round(panelDp((float) value));
        }

        private float panelDp(float value) {
            float scale = panelDensityDpi / 160f;
            if (getWidth() > 0 && getHeight() > 0) {
                scale = Math.min(scale, Math.min(getWidth() / 320f, getHeight() / 400f));
            }
            return value * scale;
        }

        void applyPanelDensity() {
            if (panelDensityDpi == densityDpi) return;
            panelDensityDpi = densityDpi;
            panelDisplayLabelCache.clear();
            invalidate();
        }

        private static final long STATUS_BAR_DWELL_MS = 100;
        private static final float PANEL_EDGE_MARGIN_DP = 12f;
        private static final float STATUS_ITEM_SIZE_DP = 32f;
        private static final float STATUS_ITEM_GAP_DP = PANEL_EDGE_MARGIN_DP;
        private static final float STATUS_ITEM_PITCH_DP = STATUS_ITEM_SIZE_DP + STATUS_ITEM_GAP_DP; // 44dp
        private static final float POWER_ICON_GAP_DP = 3.5f;
        private static final float POWER_ICON_WIDTH_DP = 9.5f;
        private static final float POWER_ICON_HEIGHT_DP = 14f;
        private static final float STATUS_LEFT_GROUP_GAP_DP = PANEL_EDGE_MARGIN_DP;

        private float panelEdgeMargin() { return panelDp(PANEL_EDGE_MARGIN_DP); }
        private float statusBarHeight() { return panelDp(48); }
        private float statusBarRevealZone() { return panelDp(3); }

        private final class QuickPanelLayout {
            final float width;
            final float barHeight;
            final float panelHeight;
            final boolean twoColumn;
            final RectF notifArea = new RectF();
            final RectF notifHeaderAction = new RectF();
            final RectF notifListArea = new RectF();
            final RectF dpiBadgeRect = new RectF();
            final float dpiLabelX;
            final float dpiRowCenterY;
            final float dpiSliderLeft;
            final float dpiSliderRight;
            final RectF editBtnRect = new RectF();
            final RectF resetBtnRect = new RectF();
            final ArrayList<QuickTileManager.TileSpec> tiles = new ArrayList<>();
            final ArrayList<RectF> tileRects = new ArrayList<>();
            final float tilesDividerY;
            final RectF appsArea = new RectF();
            final ArrayList<ResolveInfo> apps = new ArrayList<>();
            final ArrayList<RectF> appRects = new ArrayList<>();
            final List<BoxScreenNotificationService.NotificationItem> notifications;
            final ArrayList<RectF> notifCardRects = new ArrayList<>();
            final ArrayList<RectF> notifCloseRects = new ArrayList<>();
            final RectF tilesArea = new RectF();
            final int maxTileScrollRow;
            final int maxNotifScrollRow;
            final int maxAppsScrollRow;

            QuickPanelLayout() {
                width = getWidth();
                barHeight = statusBarHeight();
                float margin = panelEdgeMargin();
                float gap = panelDp(8);
                twoColumn = !portraitMode && width >= panelDp(680);
                notifications = BoxScreenNotificationService.getSnapshot();
                if (quickTileManager != null) {
                    tiles.addAll(quickPanelEditMode
                            ? quickTileManager.allTilesOrdered()
                            : quickTileManager.enabledTiles());
                }
                apps.addAll(quickPanelApps());

                float rightLeft;
                float rightWidth;
                if (twoColumn) {
                    float availableWidth = width - 2 * margin;
                    float leftWidth = Math.max(availableWidth * 0.28f,
                            Math.max(panelDp(240), Math.min(panelDp(440), availableWidth * 0.40f)));
                    notifArea.set(margin, barHeight + gap, margin + leftWidth, barHeight + gap);
                    rightLeft = notifArea.right + panelDp(16);
                    rightWidth = width - margin - rightLeft;
                } else {
                    rightLeft = margin;
                    rightWidth = width - margin * 2f;
                }

                // Controls top row: DPI + Edit (+ Reset in edit mode)
                dpiLabelX = rightLeft;
                dpiRowCenterY = barHeight + panelDp(28);
                float editW = panelDp(58);
                float editRight = rightLeft + rightWidth;
                editBtnRect.set(editRight - editW, dpiRowCenterY - panelDp(14),
                        editRight, dpiRowCenterY + panelDp(14));
                if (quickPanelEditMode) {
                    float resetW = panelDp(68);
                    resetBtnRect.set(editBtnRect.left - gap - resetW, dpiRowCenterY - panelDp(14),
                            editBtnRect.left - gap, dpiRowCenterY + panelDp(14));
                }
                float badgeLeft = dpiLabelX + panelDp(30);
                float badgeRight = badgeLeft + panelDp(54);
                dpiBadgeRect.set(badgeLeft, dpiRowCenterY - panelDp(12),
                        badgeRight, dpiRowCenterY + panelDp(12));
                float controlsRightBound = quickPanelEditMode ? resetBtnRect.left : editBtnRect.left;
                dpiSliderLeft = badgeRight + panelDp(12);
                dpiSliderRight = Math.max(dpiSliderLeft + 1f, controlsRightBound - panelDp(12));

                int fittingAppCols = fittingRows(rightWidth, panelDp(twoColumn ? 126 : 118), gap);
                int appCols = Math.max(1, Math.min(6, fittingAppCols));
                if (apps.size() > appCols) {
                    int rows = (apps.size() + appCols - 1) / appCols;
                    appCols = (apps.size() + rows - 1) / rows;
                }
                int desiredCols = quickTileManager != null ? quickTileManager.getColumns() : QuickTileManager.DEFAULT_COLUMNS;
                int minWidthCols = Math.max(1, (int) ((rightWidth + gap) / (panelDp(84) + gap)));
                int tileCols = desiredCols == QuickTileManager.COLUMNS_AUTO
                        ? appCols : Math.min(desiredCols, minWidthCols);
                float tilesTop = barHeight + panelDp(56);
                float contentBottom = getHeight() - margin - panelDp(16);
                float tileH = panelDp(54);
                float cardH = panelDp(62);
                float appH = panelDp(54);
                float headerH = panelDp(36);
                float sectionGap = panelDp(10);
                int appRows = (apps.size() + appCols - 1) / appCols;
                int tileRows = (tiles.size() + tileCols - 1) / tileCols;
                float appsReserve = appRows == 0 ? 0f : 2 * sectionGap + appH;
                float notifReserve = twoColumn ? 0f : sectionGap + headerH
                        + (notifications.isEmpty() ? panelDp(28) : cardH);
                // Keep a second notification visible in tall panels with dense tile grids.
                if (!twoColumn && notifications.size() > 1
                        && contentBottom - tilesTop - appsReserve - notifReserve - cardH - gap
                        >= rowsHeight(Math.min(3, tileRows), tileH, gap)) {
                    notifReserve += cardH + gap;
                }
                int visibleTileRows = Math.min(tileRows, fittingRows(
                        contentBottom - tilesTop - appsReserve - notifReserve, tileH, gap));
                float tilesBottom = tilesTop + rowsHeight(visibleTileRows, tileH, gap);
                tilesArea.set(rightLeft, tilesTop, rightLeft + rightWidth, tilesBottom);
                maxTileScrollRow = tileRows - visibleTileRows;
                tilesScrollRow = Math.min(tilesScrollRow, maxTileScrollRow);

                float tileW = (rightWidth - gap * (tileCols - 1)) / tileCols;
                for (int i = 0; i < tiles.size(); i++) {
                    float left = rightLeft + (i % tileCols) * (tileW + gap);
                    float top = tilesTop + (i / tileCols - tilesScrollRow) * (tileH + gap);
                    tileRects.add(new RectF(left, top, left + tileW, top + tileH));
                }

                float notifHeaderTop = twoColumn ? barHeight + gap : tilesBottom + sectionGap;
                float notifTop = notifHeaderTop + headerH;
                float appsTop;
                int visibleNotifRows;
                int visibleAppRows;
                if (twoColumn) {
                    tilesDividerY = tilesBottom + sectionGap;
                    appsTop = tilesDividerY + sectionGap;
                    visibleAppRows = Math.min(Math.min(3, appRows),
                            fittingRows(contentBottom - appsTop, appH, gap));
                    float rightBottom = visibleAppRows == 0 ? tilesBottom
                            : appsTop + rowsHeight(visibleAppRows, appH, gap);
                    float notifBudget = Math.max(cardH, rightBottom - notifTop);
                    visibleNotifRows = Math.min(notifications.size(), Math.max(1,
                            Math.round((notifBudget + gap) / (cardH + gap))));
                    if (visibleNotifRows > 0) {
                        float fittedCardH = (notifBudget + gap) / visibleNotifRows - gap;
                        cardH = Math.max(panelDp(58), Math.min(panelDp(68), fittedCardH));
                        visibleNotifRows = Math.min(visibleNotifRows,
                                fittingRows(contentBottom - notifTop, cardH, gap));
                    }
                } else {
                    float notifBudget = contentBottom - notifTop - appsReserve;
                    visibleNotifRows = Math.min(Math.min(3, notifications.size()),
                            fittingRows(notifBudget, cardH, gap));
                    float notifBottom = notifTop + (visibleNotifRows == 0 ? panelDp(28)
                            : rowsHeight(visibleNotifRows, cardH, gap));
                    tilesDividerY = notifBottom + sectionGap;
                    appsTop = tilesDividerY + sectionGap;
                    visibleAppRows = Math.min(appRows, fittingRows(contentBottom - appsTop, appH, gap));
                }

                float notifBottom = notifTop + (visibleNotifRows == 0 ? panelDp(28)
                        : rowsHeight(visibleNotifRows, cardH, gap));
                if (!twoColumn) notifArea.left = margin;
                notifArea.top = notifHeaderTop;
                if (!twoColumn) notifArea.right = width - margin;
                notifArea.bottom = notifBottom;
                notifHeaderAction.set(notifArea.right - panelDp(76), notifHeaderTop,
                        notifArea.right, notifHeaderTop + panelDp(30));
                notifListArea.set(notifArea.left, notifTop, notifArea.right, notifBottom);

                float appsBottom = appsTop + rowsHeight(visibleAppRows, appH, gap);
                appsArea.set(rightLeft, appsTop, rightLeft + rightWidth, appsBottom);
                float rightBottom = visibleAppRows > 0 ? appsBottom : tilesBottom;
                panelHeight = Math.max(notifBottom, rightBottom) + margin - barHeight;
                maxAppsScrollRow = appRows - visibleAppRows;
                appsScrollRow = Math.min(appsScrollRow, maxAppsScrollRow);
                buildAppRects(rightLeft, rightWidth, appCols, appH, gap,
                        appsTop - appsScrollRow * (appH + gap));
                maxNotifScrollRow = notifications.size() - visibleNotifRows;
                notifScrollRow = Math.min(notifScrollRow, maxNotifScrollRow);
                for (int i = 0; i < notifications.size(); i++) {
                    float top = notifTop + (i - notifScrollRow) * (cardH + gap);
                    RectF card = new RectF(notifListArea.left, top, notifListArea.right, top + cardH);
                    notifCardRects.add(card);
                    if (notifications.get(i).clearable) {
                        float cSize = panelDp(22);
                        notifCloseRects.add(new RectF(card.right - cSize - panelDp(6),
                                card.top + panelDp(6),
                                card.right - panelDp(6),
                                card.top + panelDp(6) + cSize));
                    } else {
                        notifCloseRects.add(new RectF());
                    }
                }
            }

            private int fittingRows(float height, float rowHeight, float gap) {
                return Math.max(0, (int) Math.floor((height + gap) / (rowHeight + gap)));
            }

            private float rowsHeight(int rows, float rowHeight, float gap) {
                return rows == 0 ? 0f : rows * rowHeight + (rows - 1) * gap;
            }

            private void buildAppRects(float leftEdge, float areaW, int cols, float appH, float gap, float startTop) {
                float tileW = (areaW - gap * (cols - 1)) / cols;
                for (int i = 0; i < apps.size(); i++) {
                    int r = i / cols;
                    int c = i % cols;
                    float l = leftEdge + c * (tileW + gap);
                    float t = startTop + r * (appH + gap);
                    appRects.add(new RectF(l, t, l + tileW, t + appH));
                }
            }
        }

        private float quickPanelHeight() {
            return new QuickPanelLayout().panelHeight;
        }

        private float dpiSliderLeft() { return new QuickPanelLayout().dpiSliderLeft; }

        private float dpiSliderRight() { return new QuickPanelLayout().dpiSliderRight; }

        private boolean inQuickBarRevealZone() {
            return virtualPointerY <= statusBarRevealZone();
        }

        private void updateStatusBarDwell() {
            if (!forwarding) return;
            if (isDraggingQuickUiControl()) {
                handler.removeCallbacks(revealStatusBar);
                handler.removeCallbacks(hideStatusBar);
                return;
            }
            if (inQuickBarRevealZone()) {
                handler.removeCallbacks(hideStatusBar);
                if (!statusBarVisible) {
                    beginGlassBackdropPrewarm();
                    if (!handler.hasCallbacks(revealStatusBar)) {
                        handler.postDelayed(revealStatusBar, STATUS_BAR_DWELL_MS);
                    }
                }
            } else {
                handler.removeCallbacks(revealStatusBar);
                cancelGlassBackdropPrewarm();
                boolean insideVisiblePanel = quickPanelVisible
                        && virtualPointerY <= statusBarHeight() + quickPanelHeight();
                boolean insideVisibleBar = statusBarVisible && virtualPointerY <= statusBarHeight();
                if (statusBarVisible && !insideVisiblePanel && !insideVisibleBar) {
                    if (!handler.hasCallbacks(hideStatusBar)) {
                        handler.postDelayed(hideStatusBar, STATUS_BAR_DWELL_MS);
                    }
                } else if (insideVisiblePanel || insideVisibleBar) {
                    handler.removeCallbacks(hideStatusBar);
                }
            }
        }

        private boolean isOverQuickUi(float x, float y) {
            return (statusBarVisible && y <= statusBarHeight())
                    || (quickPanelVisible && y <= statusBarHeight() + quickPanelHeight());
        }

        private boolean handleQuickPanelTouch(MotionEvent event) {
            int action = event.getActionMasked();
            float x = virtualPointerX;
            float y = virtualPointerY;
            if (action == MotionEvent.ACTION_DOWN) {
                handler.removeCallbacks(panelLongPressRunnable);
                returningTileId = null;
                panelPointerDown = false;
                panelDragOpened = false;
                panelDragFromBar = false;
                panelLongPressed = false;
                panelAppDrag = null;
                panelTileDragId = null;
                panelTileDragging = false;
                if (quickPanelVisible && y <= statusBarHeight() + quickPanelHeight()) {
                    panelPointerDown = true;
                    panelDownX = x;
                    panelDownY = y;
                    panelPressedControl = hitQuickControl(x, y);
                    panelAppDrag = capturePanelAppDrag(panelPressedControl, x, y);
                    if (quickPanelEditMode && quickTileManager != null
                            && panelPressedControl >= PANEL_TILE_BASE
                            && panelPressedControl < PANEL_NOTIF_BASE) {
                        QuickTileManager.TileSpec tile = quickTileManager.allTilesOrdered()
                                .get(panelPressedControl - PANEL_TILE_BASE);
                        if (quickTileManager.isEnabled(tile.id)) panelTileDragId = tile.id;
                    }
                    if (!quickPanelEditMode
                            && panelPressedControl >= PANEL_TILE_BASE
                            && panelPressedControl < PANEL_NOTIF_BASE) {
                        handler.postDelayed(panelLongPressRunnable,
                                android.view.ViewConfiguration.getLongPressTimeout());
                    }
                    if (panelPressedControl == PANEL_DPI_SLIDER) {
                        Log.i(TAG, "DPI slider down x=" + x + " y=" + y
                                + " dpi=" + densityDpi + " portrait=" + portraitMode);
                    }
                    if (panelPressedControl == PANEL_VOLUME_SLIDER) setStatusVolumeFromPointer(x);
                    else if (panelPressedControl == PANEL_DPI_SLIDER) setDensityFromPointer(x, false);
                    return true;
                }
                if (statusBarVisible && y <= statusBarHeight()) {
                    panelPointerDown = true;
                    panelPressedControl = hitStatusBarControl(x);
                    panelAppDrag = capturePanelAppDrag(panelPressedControl, x, y);
                    panelDragFromBar = panelPressedControl == PANEL_APPS;
                    panelDownY = y;
                    if (panelPressedControl == PANEL_VOLUME_SLIDER) setStatusVolumeFromPointer(x);
                    return true;
                }
                if (quickPanelVisible) {
                    // Consume both DOWN and its matching UP when dismissing the panel.
                    // Otherwise the UP leaks through to the virtual display without a DOWN.
                    panelPointerDown = true;
                    panelPressedControl = PANEL_NONE;
                    quickPanelVisible = false;
                    statusBarVisible = false;
                    clearGlassBackdrop();
                    invalidate();
                    return true;
                }
                return false;
            }
            if (!panelPointerDown) return false;
            if (action == MotionEvent.ACTION_MOVE) {
                if (Math.hypot(x - panelDownX, y - panelDownY) > panelDp(10)) {
                    if (panelTileDragId != null) panelTileDragging = true;
                    handler.removeCallbacks(panelLongPressRunnable);
                }
                if (panelTileDragging && quickPanelVisible && quickPanelEditMode) {
                    previewTileSwap(x, y);
                }
                if (panelDragFromBar && y - panelDownY >= panelDp(56)) {
                    handler.removeCallbacks(panelLongPressRunnable);
                    boolean wasPanel = quickPanelVisible;
                    panelDragOpened = true;
                    quickPanelVisible = true;
                    statusBarVisible = true;
                    if (!wasPanel) scheduleGlassBackdropRefresh(true);
                }
                if (panelPressedControl == PANEL_VOLUME_SLIDER) setStatusVolumeFromPointer(x);
                else if (panelPressedControl == PANEL_DPI_SLIDER) setDensityFromPointer(x, false);
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                handler.removeCallbacks(panelLongPressRunnable);
                boolean wasQuickUiDrag = isDraggingQuickUiControl();
                boolean appDropped = performPanelAppDrop(x, y);
                if (panelTileDragging && quickPanelVisible && quickPanelEditMode) {
                    previewTileSwap(x, y);
                    if (returningTileId != null
                            && !quickTileManager.swapEnabledTiles(panelTileDragId, returningTileId)) {
                        returningTileId = null;
                    }
                }
                if (panelPressedControl == PANEL_VOLUME_SLIDER) {
                    setStatusVolumeFromPointer(x);
                } else if (panelPressedControl == PANEL_DPI_SLIDER) {
                    Log.i(TAG, "DPI slider up x=" + x + " y=" + y + " dpi=" + densityDpi);
                    setDensityFromPointer(x, true);
                }
                if (panelDragFromBar && y - panelDownY >= panelDp(56)) {
                    quickPanelVisible = true;
                    statusBarVisible = true;
                    scheduleGlassBackdropRefresh(true);
                } else if (!panelLongPressed && !panelTileDragging && !appDropped && !panelDragOpened
                        && panelPressedControl != PANEL_VOLUME_SLIDER
                        && panelPressedControl != PANEL_DPI_SLIDER) {
                    int releasedControl = hitQuickControl(x, y);
                    if (releasedControl == panelPressedControl) activateQuickControl(releasedControl, x);
                }
                panelPointerDown = false;
                panelDragFromBar = false;
                panelLongPressed = false;
                panelPressedControl = PANEL_NONE;
                panelAppDrag = null;
                panelTileDragId = null;
                panelTileDragging = false;
                if (wasQuickUiDrag && !appDropped) updateStatusBarDwell();
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(panelLongPressRunnable);
                returningTileId = null;
                boolean wasQuickUiDrag = isDraggingQuickUiControl();
                panelPointerDown = false;
                panelDragFromBar = false;
                panelLongPressed = false;
                panelPressedControl = PANEL_NONE;
                panelAppDrag = null;
                panelTileDragId = null;
                panelTileDragging = false;
                if (wasQuickUiDrag) updateStatusBarDwell();
                invalidate();
                return true;
            }
            return true;
        }

        private boolean handleNativeStatusBarPull(MotionEvent event) {
            if (!forwarding || statusBarVisible || quickPanelVisible) {
                nativeBarPullTracking = false;
                return false;
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                nativeBarPullTracking = (event.getButtonState() & MotionEvent.BUTTON_PRIMARY) != 0
                        && virtualPointerY <= statusBarHeight();
                nativeBarPullDownY = virtualPointerY;
                return false;
            }
            if (action == MotionEvent.ACTION_MOVE && nativeBarPullTracking) {
                if (virtualPointerY - nativeBarPullDownY >= panelDp(24)) {
                    nativeBarPullTracking = false;
                    cancelTouchGesture();
                    quickPanelVisible = true;
                    statusBarVisible = true;
                    panelPointerDown = false;
                    scheduleGlassBackdropRefresh(true);
                    invalidate();
                    return true;
                }
                return false;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                nativeBarPullTracking = false;
            }
            return false;
        }

        private void handleQuickUiScroll(float x, float y, float delta) {
            if (delta == 0f) return;
            if (quickPanelVisible && y > statusBarHeight()) {
                QuickPanelLayout layout = new QuickPanelLayout();
                int step = delta < 0 ? 1 : -1;
                if (layout.notifListArea.contains(x, y)) {
                    notifScrollRow = Math.max(0, Math.min(layout.maxNotifScrollRow, notifScrollRow + step));
                } else if (layout.appsArea.contains(x, y)) {
                    appsScrollRow = Math.max(0, Math.min(layout.maxAppsScrollRow, appsScrollRow + step));
                } else if (layout.tilesArea.contains(x, y)) {
                    tilesScrollRow = Math.max(0, Math.min(layout.maxTileScrollRow, tilesScrollRow + step));
                }
                invalidate();
                return;
            }
            adjustVolume(delta > 0 ? 1 : -1);
        }

        private int hitQuickControl(float x, float y) {
            float barHeight = statusBarHeight();
            if (y <= barHeight) return hitStatusBarControl(x);
            if (!quickPanelVisible) return PANEL_NONE;
            QuickPanelLayout layout = new QuickPanelLayout();
            if (y > barHeight + layout.panelHeight) return PANEL_NONE;

            if (layout.editBtnRect.contains(x, y)) return PANEL_TILE_EDIT;
            if (quickPanelEditMode && layout.resetBtnRect.contains(x, y)) return PANEL_TILE_RESET;
            if (x >= layout.dpiSliderLeft - panelDp(6) && x <= layout.dpiSliderRight + panelDp(6)
                    && Math.abs(y - layout.dpiRowCenterY) <= panelDp(18)) {
                return PANEL_DPI_SLIDER;
            }

            if (layout.notifHeaderAction.contains(x, y)) {
                if (!BoxScreenNotificationService.isPermissionGranted(getContext())) {
                    return PANEL_NOTIF_GRANT;
                }
                return PANEL_NOTIF_CLEAR_ALL;
            }
            if (layout.notifListArea.contains(x, y)) {
                for (int i = 0; i < layout.notifCardRects.size(); i++) {
                    if (layout.notifCloseRects.get(i).contains(x, y)) {
                        return PANEL_NOTIF_CLEAR_BASE + i;
                    }
                    if (layout.notifCardRects.get(i).contains(x, y)) {
                        return PANEL_NOTIF_BASE + i;
                    }
                }
            }

            if (layout.tilesArea.contains(x, y)) {
                for (int i = 0; i < layout.tileRects.size(); i++) {
                    if (layout.tileRects.get(i).contains(x, y)) return PANEL_TILE_BASE + i;
                }
            }

            if (layout.appsArea.contains(x, y)) {
                for (int i = 0; i < layout.appRects.size(); i++) {
                    if (layout.appRects.get(i).contains(x, y)) {
                        return PANEL_APP_BASE + i;
                    }
                }
            }
            return PANEL_NONE;
        }

        private void activateQuickControl(int control, float x) {
            if (control == PANEL_VOLUME_SLIDER) {
                setStatusVolumeFromPointer(x);
            } else if (control == PANEL_DPI_SLIDER) {
                setDensityFromPointer(x, true);
            } else if (control == PANEL_APPS) {
                quickPanelVisible = true;
                statusBarVisible = true;
                scheduleGlassBackdropRefresh(true);
            } else if (control == PANEL_CLOSE_APP) {
                closeCurrentVirtualApp();
            } else if (control == PANEL_TILE_EDIT) {
                quickPanelEditMode = !quickPanelEditMode;
                tilesScrollRow = 0;
            } else if (control == PANEL_TILE_RESET) {
                if (quickTileManager != null) quickTileManager.resetDefaults();
            } else if (control == PANEL_NOTIF_CLEAR_ALL) {
                BoxScreenNotificationService.clearAllClearable();
            } else if (control == PANEL_NOTIF_GRANT) {
                quickPanelVisible = false;
                statusBarVisible = false;
                clearGlassBackdrop();
                grantOrOpenNotificationAccess();
            } else if (control >= PANEL_NOTIF_CLEAR_BASE) {
                int idx = control - PANEL_NOTIF_CLEAR_BASE;
                List<BoxScreenNotificationService.NotificationItem> items =
                        BoxScreenNotificationService.getSnapshot();
                if (idx >= 0 && idx < items.size()) {
                    BoxScreenNotificationService.dismiss(items.get(idx).key);
                }
            } else if (control >= PANEL_NOTIF_BASE) {
                int idx = control - PANEL_NOTIF_BASE;
                List<BoxScreenNotificationService.NotificationItem> items =
                        BoxScreenNotificationService.getSnapshot();
                if (idx >= 0 && idx < items.size()) {
                    BoxScreenNotificationService.NotificationItem item = items.get(idx);
                    quickPanelVisible = false;
                    statusBarVisible = false;
                    quickPanelEditMode = false;
                    clearGlassBackdrop();
                    if (!BoxScreenNotificationService.openOnDisplay(getContext(), item, virtualDisplayId)) {
                        launchPackage(item.packageName, null);
                    }
                }
            } else if (control >= PANEL_TILE_BASE) {
                int idx = control - PANEL_TILE_BASE;
                if (quickTileManager != null) {
                    List<QuickTileManager.TileSpec> list = quickPanelEditMode
                            ? quickTileManager.allTilesOrdered()
                            : quickTileManager.enabledTiles();
                    if (idx >= 0 && idx < list.size()) {
                        QuickTileManager.TileSpec spec = list.get(idx);
                        if (quickPanelEditMode) {
                            quickTileManager.setEnabled(spec.id, !quickTileManager.isEnabled(spec.id));
                        } else {
                            activateQuickTile(spec);
                        }
                    }
                }
            } else if (control >= PANEL_RECENT_APP_BASE) {
                launchRecentApp(control - PANEL_RECENT_APP_BASE);
            } else if (control >= PANEL_APP_BASE && control < PANEL_TILE_EDIT) {
                launchQuickPanelApp(control - PANEL_APP_BASE);
            }
            invalidate();
        }

        private void closeQuickPanelOverlay() {
            quickPanelVisible = false;
            statusBarVisible = false;
            quickPanelEditMode = false;
            clearGlassBackdrop();
        }

        private void openQuickTileDetail(QuickTileManager.TileSpec spec) {
            if (spec == null) return;
            if (spec.targetPackage != null && spec.targetClass != null) {
                closeQuickPanelOverlay();
                launchPackage(spec.targetPackage, spec.targetClass);
                return;
            }
            if (spec.settingsAction == null || quickTileManager == null) return;
            closeQuickPanelOverlay();
            if (virtualDisplayId < 0 || displayService == null) {
                status("外接屏未就绪，无法跳转到 " + spec.label + " 设置");
                return;
            }
            quickTileManager.openTileSettings(spec, displayService,
                    () -> status("已在外接屏打开 " + spec.label));
        }

        private void activateQuickTile(QuickTileManager.TileSpec spec) {
            if (spec.systemToggle) {
                quickTileManager.toggleSystemTile(spec.id, displayService, this::invalidate);
                return;
            }
            if (spec.targetPackage != null || spec.settingsAction != null) {
                openQuickTileDetail(spec);
                return;
            }
            switch (spec.id) {
                case QuickTileManager.ID_INPUT_MODE:
                    toggleCurrentInputMode();
                    break;
                case QuickTileManager.ID_ORIENTATION:
                    setPortraitMode(!portraitMode);
                    break;
                case QuickTileManager.ID_SCREENSHOT:
                    quickPanelVisible = false;
                    statusBarVisible = false;
                    quickPanelEditMode = false;
                    clearGlassBackdrop();
                    captureVirtualScreen();
                    break;
                case QuickTileManager.ID_SPLIT:
                    quickPanelVisible = statusBarVisible = false;
                    quickPanelEditMode = false;
                    splitPickerOffset = 0;
                    splitPickerCache = null;
                    if (splitActive) expandCurrentSplit();
                    else updateSplit(null);
                    break;
                case QuickTileManager.ID_DENSITY_COMPAT:
                    toggleDensityCompat();
                    break;
                default:
                    break;
            }
        }

        private boolean isQuickTileActive(String id) {
            switch (id) {
                case QuickTileManager.ID_INPUT_MODE:
                    return inputSettingsPackage() == null || isTouchMode(inputSettingsPackage());
                case QuickTileManager.ID_ORIENTATION:
                    return portraitMode;
                case QuickTileManager.ID_SPLIT:
                    return splitActive;
                case QuickTileManager.ID_DENSITY_COMPAT:
                    return currentVirtualPackage != null && densityCompatPackages.contains(currentVirtualPackage);
                case QuickTileManager.ID_SCREENSHOT:
                    return false;
                default:
                    return quickTileManager != null && quickTileManager.isSystemTileActive(id);
            }
        }

        private Drawable cachedNotifIcon(String pkg) {
            if (pkg == null) return null;
            Drawable cached = notifIconCache.get(pkg);
            if (cached != null) return cached;
            Drawable loaded = BoxScreenNotificationService.loadPackageIcon(getContext(), pkg);
            if (loaded != null) notifIconCache.put(pkg, loaded);
            return loaded;
        }

        private String formatNotifTime(long postTimeMs) {
            long diffSec = Math.max(0L, (System.currentTimeMillis() - postTimeMs) / 1000L);
            if (diffSec < 60L) return "刚刚";
            if (diffSec < 3600L) return (diffSec / 60L) + "分钟前";
            return android.text.format.DateFormat.format("HH:mm", postTimeMs).toString();
        }

        private void setMusicVolume(AudioManager audio, int targetIndex) {
            if (audio == null) return;
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int clamped = Math.max(0, Math.min(max, targetIndex));
            if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == clamped) return;
            IDisplayService service = displayService;
            if (service != null) {
                try {
                    if (service.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)) return;
                } catch (RemoteException | RuntimeException e) {
                    Log.w(TAG, "privileged setStreamVolume failed", e);
                }
            }
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0);
        }

        private void adjustVolume(int direction) {
            AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (audio == null) return;
            int current = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            setMusicVolume(audio, current + direction);
            invalidate();
        }

        private void setStatusVolumeFromPointer(float x) {
            StatusBarLayout layout = statusBarLayout();
            AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (audio == null || layout.sliderRight <= layout.sliderLeft) return;
            float ratio = Math.max(0f, Math.min(1f, (x - layout.sliderLeft)
                    / (layout.sliderRight - layout.sliderLeft)));
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            setMusicVolume(audio, Math.round(max * ratio));
            invalidate();
        }

        private void setDensityFromPointer(float x, boolean finished) {
            float left = dpiSliderLeft();
            float right = dpiSliderRight();
            float ratio = Math.max(0f, Math.min(1f, (x - left) / (right - left)));
            int step = Math.round(ratio * 46f);
            int selectedDensity = 140 + step * 10;
            if (finished) {
                Log.i(TAG, "DPI slider commit x=" + x + " track=" + left + ".." + right
                        + " selected=" + selectedDensity + " current=" + densityDpi
                        + " portrait=" + portraitMode);
            }
            if (selectedDensity != densityDpi) updateDensitySetting(selectedDensity, true);
            if (finished) {
                densityResizeHandler.removeCallbacks(applyPendingDensity);
                applyPanelDensity();
                syncPrimaryDensityForPackage(currentVirtualPackage);
                refreshVirtualDisplayAfterDensityCommit();
            }
            invalidate();
        }

        private final class RecentVirtualTask {
            final int taskId;
            final String packageName;
            final String secondPackageName;

            RecentVirtualTask(int taskId, String packageName) {
                this(taskId, packageName, null);
            }

            RecentVirtualTask(int taskId, String packageName, String secondPackageName) {
                this.taskId = taskId;
                this.packageName = packageName;
                this.secondPackageName = secondPackageName;
            }

            boolean isSplitPair() {
                return secondPackageName != null;
            }
        }

        private final class PanelAppDrag {
            final String packageName;
            final String className;
            final int taskId;
            final boolean fromStatusBar;
            final boolean splitPair;
            final float left;
            final float top;
            final float right;
            final float bottom;

            PanelAppDrag(String packageName, String className, int taskId, boolean fromStatusBar,
                    boolean splitPair, float left, float top, float right, float bottom) {
                this.packageName = packageName;
                this.className = className;
                this.taskId = taskId;
                this.fromStatusBar = fromStatusBar;
                this.splitPair = splitPair;
                this.left = left;
                this.top = top;
                this.right = right;
                this.bottom = bottom;
            }
        }

        private final ArrayList<RecentVirtualTask> recentVirtualTasks = new ArrayList<>();
        private long lastRecentTaskRefreshAt;
        private boolean recentTaskRefreshInFlight;
        private final Runnable delayedRecentTaskRefresh = () -> {
            lastRecentTaskRefreshAt = 0;
            refreshRecentStatusTasks();
        };

        void invalidateRecentTasks() {
            lastRecentTaskRefreshAt = 0;
            refreshRecentStatusTasks();
            handler.removeCallbacks(delayedRecentTaskRefresh);
            handler.postDelayed(delayedRecentTaskRefresh, 350);
        }

        private final class StatusBarLayout {
            final String clockText;
            final String batteryText;
            final float clockX;
            final float batteryX;
            final float powerIconCenterX;
            final ArrayList<RecentVirtualTask> apps;
            final float sliderLeft;
            final float sliderRight;
            final float appsLeft;
            final float closeLeft;

            StatusBarLayout(String clockText, String batteryText, float clockX, float batteryX,
                            float powerIconCenterX, ArrayList<RecentVirtualTask> apps,
                            float sliderLeft, float sliderRight, float appsLeft, float closeLeft) {
                this.clockText = clockText;
                this.batteryText = batteryText;
                this.clockX = clockX;
                this.batteryX = batteryX;
                this.powerIconCenterX = powerIconCenterX;
                this.apps = apps;
                this.sliderLeft = sliderLeft;
                this.sliderRight = sliderRight;
                this.appsLeft = appsLeft;
                this.closeLeft = closeLeft;
            }
        }

        private StatusBarLayout statusBarLayout() {
            setStatusTextSize();
            if (statusClock == null) {
                statusClock = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()).toString();
            }
            String clockText = statusClock;
            String batteryText = batteryPercent < 0 ? null : batteryPercent + "%";
            float leftGap = panelDp(STATUS_LEFT_GROUP_GAP_DP);
            float clockX = panelEdgeMargin();
            float clockRight = clockX + panelTextPaint.measureText(clockText);
            float batteryX = clockRight + leftGap;
            float powerIconCenterX = -1f;
            float leftGroupRight = clockRight;
            if (batteryText != null) {
                leftGroupRight = batteryX + panelTextPaint.measureText(batteryText);
                if (hasPowerIndicator()) {
                    powerIconCenterX = leftGroupRight + panelDp(POWER_ICON_GAP_DP + POWER_ICON_WIDTH_DP / 2f);
                    leftGroupRight += panelDp(POWER_ICON_GAP_DP + POWER_ICON_WIDTH_DP);
                }
            }
            float sliderLeft = leftGroupRight + leftGap;
            ArrayList<RecentVirtualTask> apps = recentStatusTasks(sliderLeft);
            float width = getWidth();
            float closeLeft = width - panelEdgeMargin() - panelDp(STATUS_ITEM_SIZE_DP);
            float appsLeft = closeLeft - apps.size() * panelDp(STATUS_ITEM_PITCH_DP);
            float sliderRight = Math.min(sliderLeft + panelDp(150f), appsLeft - leftGap);
            return new StatusBarLayout(clockText, batteryText, clockX, batteryX, powerIconCenterX,
                    apps, sliderLeft, sliderRight, appsLeft, closeLeft);
        }

        private PanelAppDrag capturePanelAppDrag(int control, float x, float y) {
            if (control >= PANEL_RECENT_APP_BASE) {
                StatusBarLayout layout = statusBarLayout();
                int index = control - PANEL_RECENT_APP_BASE;
                if (index < 0 || index >= layout.apps.size()) return null;
                float itemSize = panelDp(STATUS_ITEM_SIZE_DP);
                float halfGap = panelDp(STATUS_ITEM_GAP_DP / 2f);
                float pillLeft = layout.appsLeft + index * panelDp(STATUS_ITEM_PITCH_DP);
                float pillTop = (statusBarHeight() - itemSize) / 2f;
                float pillRight = pillLeft + itemSize;
                float pillBottom = pillTop + itemSize;
                if (x < pillLeft - halfGap || x > pillRight + halfGap || y < 0 || y > statusBarHeight()) return null;
                RecentVirtualTask task = layout.apps.get(index);
                return new PanelAppDrag(task.packageName, null, task.taskId, true, task.isSplitPair(),
                        pillLeft, pillTop, pillRight, pillBottom);
            }
            if (control < PANEL_APP_BASE || control >= PANEL_TILE_EDIT) return null;
            QuickPanelLayout layout = new QuickPanelLayout();
            int index = control - PANEL_APP_BASE;
            if (index < 0 || index >= layout.appRects.size()) return null;
            RectF rect = layout.appRects.get(index);
            if (!rect.contains(x, y)) return null;
            ResolveInfo app = layout.apps.get(index);
            return new PanelAppDrag(app.activityInfo.packageName, app.activityInfo.name, -1, false, false,
                    rect.left, rect.top, rect.right, rect.bottom);
        }

        private boolean performPanelAppDrop(float x, float y) {
            PanelAppDrag drag = panelAppDrag;
            if (drag == null) return false;
            if (drag.splitPair) {
                if (drag.fromStatusBar && x >= drag.left && x <= drag.right && y < drag.top) {
                    ungroupSplitPairFromStatusBar();
                    return true;
                }
                if (drag.fromStatusBar && x >= drag.left && x <= drag.right && y > drag.bottom) {
                    closeSplitPairFromStatusBar();
                    return true;
                }
                return false;
            }
            if (drag.fromStatusBar && x < drag.left && y < drag.top) {
                restartDisplayedApp(drag.packageName);
                return true;
            }
            if (drag.fromStatusBar && x >= drag.left && x <= drag.right && y > drag.bottom) {
                closeDisplayedApp(drag.packageName);
                return true;
            }
            if (y < drag.top || y > drag.bottom) return false;
            boolean dropFirst = x < drag.left;
            if (!dropFirst && x <= drag.right) return false;
            dropAppIntoSplit(drag, dropFirst);
            return true;
        }

        private void dropAppIntoSplit(PanelAppDrag drag, boolean firstSide) {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            IDisplayService service = displayService;
            int targetDisplay = virtualDisplayId;
            boolean wasSplit = splitActive;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] result = null;
                Exception failure = null;
                try {
                    result = service.dropAppIntoSplit(drag.packageName, drag.className,
                            drag.taskId, firstSide, currentVirtualPackage);
                } catch (Exception error) {
                    failure = error;
                }
                String[] resultPair = result;
                Exception resultError = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (targetDisplay != virtualDisplayId || service != displayService) return;
                    if (resultError != null || resultPair == null || resultPair.length == 0) {
                        Log.e(TAG, "drop app into split failed package=" + drag.packageName, resultError);
                        status("分屏拖放失败：" + (resultError == null ? "无返回状态" : resultError.getMessage()));
                        return;
                    }
                    if (resultPair.length == 1) {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        currentVirtualPackage = resultPair[0];
                        splitCheckHandler.removeCallbacks(splitCheck);
                    } else {
                        splitActive = true;
                        splitChoosing = resultPair[0] == null || resultPair[1] == null;
                        splitFirstPackage = resultPair[0];
                        splitSecondPackage = resultPair[1];
                        currentVirtualPackage = resultPair[0] == null
                                ? resultPair[1] : resultPair[1] == null ? resultPair[0] : null;
                        splitLastFirst = firstSide;
                        splitPickerFirst = resultPair[0] == null;
                        if (!wasSplit) splitRatio = 0.5f;
                    }
                    applyDensitySync();
                    refreshVirtualDisplayLayout("drop app into split");
                    refreshSplitState();
                    scheduleSplitCheck();
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-split-drop").start();
        }

        private void restartDisplayedApp(String packageName) {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            IDisplayService service = displayService;
            int targetDisplay = virtualDisplayId;
            boolean wasSplit = splitActive;
            boolean restorePanel = quickPanelVisible;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] result = null;
                Exception failure = null;
                try {
                    result = service.restartDisplayedApp(packageName, currentVirtualPackage);
                } catch (Exception error) {
                    failure = error;
                }
                String[] resultState = result;
                Exception resultError = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (targetDisplay != virtualDisplayId || service != displayService) return;
                    if (resultError != null) {
                        quickPanelVisible = restorePanel;
                        statusBarVisible = true;
                        Log.e(TAG, "restart displayed app failed package=" + packageName, resultError);
                        status("重启前台应用失败：" + resultError.getMessage());
                        invalidate();
                        return;
                    }
                    if (resultState == null || resultState.length == 0) {
                        quickPanelVisible = restorePanel;
                        statusBarVisible = true;
                        status("该应用当前未显示在虚拟屏前台");
                        invalidate();
                        return;
                    }
                    if (resultState.length == 2) {
                        splitActive = true;
                        splitChoosing = resultState[0] == null || resultState[1] == null;
                        splitFirstPackage = resultState[0];
                        splitSecondPackage = resultState[1];
                        currentVirtualPackage = null;
                        if (!wasSplit) splitRatio = 0.5f;
                    } else {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        currentVirtualPackage = resultState[0];
                        splitCheckHandler.removeCallbacks(splitCheck);
                    }
                    applyDensitySync();
                    refreshVirtualDisplayLayout("restart displayed app");
                    refreshSplitState();
                    scheduleSplitCheck();
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-restart-displayed-app").start();
        }

        private void closeDisplayedApp(String packageName) {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            IDisplayService service = displayService;
            int targetDisplay = virtualDisplayId;
            boolean restorePanel = quickPanelVisible;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] result = null;
                Exception failure = null;
                try {
                    result = service.closeDisplayedApp(packageName, currentVirtualPackage);
                } catch (Exception error) {
                    failure = error;
                }
                String[] resultState = result;
                Exception resultError = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (targetDisplay != virtualDisplayId || service != displayService) return;
                    if (resultError != null || resultState == null) {
                        quickPanelVisible = restorePanel;
                        statusBarVisible = true;
                        Log.e(TAG, "close displayed app failed package=" + packageName, resultError);
                        status(resultError == null ? "未找到可关闭的应用任务"
                                : "关闭应用失败：" + resultError.getMessage());
                        invalidate();
                        return;
                    }
                    if (resultState.length == 1 && "background".equals(resultState[0])) {
                        invalidateRecentTasks();
                        status("已关闭后台应用");
                        invalidate();
                        return;
                    }
                    if (resultState.length == 2) {
                        splitActive = true;
                        splitChoosing = resultState[0] == null || resultState[1] == null;
                        splitFirstPackage = resultState[0];
                        splitSecondPackage = resultState[1];
                        splitPickerFirst = resultState[0] == null;
                        currentVirtualPackage = null;
                    } else {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        currentVirtualPackage = resultState.length == 0 ? null : resultState[0];
                        splitCheckHandler.removeCallbacks(splitCheck);
                        if (currentVirtualPackage == null) restorePrimaryDensity();
                    }
                    applyDensitySync();
                    refreshVirtualDisplayLayout("close displayed app");
                    refreshSplitState();
                    invalidateRecentTasks();
                    scheduleSplitCheck();
                    invalidate();
                });
            }, "boxscreen-close-displayed-app").start();
        }

        private void setStatusTextSize() {
            panelTextPaint.setTextSize(panelDp(14.5f));
        }

        private boolean hasPowerIndicator() {
            return batteryPercent >= 0
                    && (batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING || batteryPlugged);
        }

        private float statusBarSliderLeft() {
            setStatusTextSize();
            if (statusClock == null) {
                statusClock = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()).toString();
            }
            float leftGap = panelDp(STATUS_LEFT_GROUP_GAP_DP);
            float leftEnd = panelEdgeMargin() + panelTextPaint.measureText(statusClock);
            if (batteryPercent >= 0) {
                leftEnd += leftGap + panelTextPaint.measureText(batteryPercent + "%");
                if (hasPowerIndicator()) {
                    leftEnd += panelDp(POWER_ICON_GAP_DP + POWER_ICON_WIDTH_DP);
                }
            }
            return leftEnd + leftGap;
        }

        private ArrayList<RecentVirtualTask> recentStatusTasks() {
            return recentStatusTasks(statusBarSliderLeft());
        }

        private ArrayList<RecentVirtualTask> recentStatusTasks(float sliderLeft) {
            refreshRecentStatusTasks();
            if (recentVirtualTasks.isEmpty()) return new ArrayList<>();
            float closeLeft = getWidth() - panelEdgeMargin() - panelDp(STATUS_ITEM_SIZE_DP);
            float roomForIcons = closeLeft - sliderLeft - panelDp(12f + 72f);
            int slots = Math.max(0, (int) (roomForIcons / panelDp(STATUS_ITEM_PITCH_DP)));
            slots = Math.min(16, slots);
            return new ArrayList<>(recentVirtualTasks.subList(
                    0, Math.min(slots, recentVirtualTasks.size())));
        }

        private void refreshRecentStatusTasks() {
            IDisplayService service = displayService;
            int display = virtualDisplayId;
            long now = android.os.SystemClock.uptimeMillis();
            if (service == null || display < 0 || recentTaskRefreshInFlight
                    || now - lastRecentTaskRefreshAt < 750) return;
            recentTaskRefreshInFlight = true;
            lastRecentTaskRefreshAt = now;
            new Thread(() -> {
                ArrayList<RecentVirtualTask> tasks = new ArrayList<>();
                HashSet<String> seenPackages = new HashSet<>();
                boolean seenSplitPair = false;
                try {
                    String[] rows = service.getVirtualDisplayRecentTasks();
                    if (rows != null) {
                        for (String row : rows) {
                            if (row == null) continue;
                            if (row.startsWith("split\t")) {
                                String[] parts = row.split("\t", -1);
                                if (!seenSplitPair && parts.length == 3
                                        && !parts[1].isEmpty() && !parts[2].isEmpty()) {
                                    seenSplitPair = true;
                                    tasks.add(new RecentVirtualTask(-1, parts[1], parts[2]));
                                }
                                continue;
                            }
                            int separator = row.indexOf('\t');
                            if (separator <= 0 || separator == row.length() - 1) continue;
                            try {
                                int taskId = Integer.parseInt(row.substring(0, separator));
                                String packageName = row.substring(separator + 1);
                                if (!packageName.equals(getPackageName())
                                        && seenPackages.add(packageName)) {
                                    tasks.add(new RecentVirtualTask(taskId, packageName));
                                }
                            } catch (NumberFormatException ignored) { }
                        }
                    }
                } catch (Exception e) {
                    Log.w(TAG, "could not read virtual display recent tasks", e);
                }
                runOnUiThread(() -> {
                    recentTaskRefreshInFlight = false;
                    if (display != virtualDisplayId || service != displayService) return;
                    boolean changed = tasks.size() != recentVirtualTasks.size();
                    if (!changed) {
                        for (int i = 0; i < tasks.size(); i++) {
                            RecentVirtualTask old = recentVirtualTasks.get(i);
                            RecentVirtualTask next = tasks.get(i);
                            if (old.taskId != next.taskId
                                    || !old.packageName.equals(next.packageName)
                                    || !java.util.Objects.equals(old.secondPackageName, next.secondPackageName)) {
                                changed = true;
                                break;
                            }
                        }
                    }
                    if (changed) {
                        recentVirtualTasks.clear();
                        recentVirtualTasks.addAll(tasks);
                        invalidate();
                    }
                });
            }, "boxscreen-recent-tasks").start();
        }

        private int hitStatusBarControl(float x) {
            StatusBarLayout layout = statusBarLayout();
            float halfGap = panelDp(STATUS_ITEM_GAP_DP / 2f);
            if (x >= layout.closeLeft - halfGap) return PANEL_CLOSE_APP;
            if (!layout.apps.isEmpty() && x >= layout.appsLeft - halfGap && x < layout.closeLeft - halfGap) {
                int index = (int) Math.floor((x - layout.appsLeft + halfGap) / panelDp(STATUS_ITEM_PITCH_DP));
                if (index >= 0 && index < layout.apps.size()) return PANEL_RECENT_APP_BASE + index;
            }
            float sliderHitLeft = layout.sliderLeft - panelDp(4f);
            float sliderHitRight = Math.min(layout.sliderRight + panelDp(4f), layout.appsLeft - halfGap - 1f);
            if (x >= sliderHitLeft && x <= sliderHitRight) return PANEL_VOLUME_SLIDER;
            return PANEL_APPS;
        }

        private void launchRecentApp(int index) {
            ArrayList<RecentVirtualTask> apps = recentStatusTasks();
            if (index < 0 || index >= apps.size() || splitOpening) return;
            RecentVirtualTask task = apps.get(index);
            if (task.isSplitPair()) {
                activateSplitPairFromStatusBar();
                return;
            }
            IDisplayService service = displayService;
            int display = virtualDisplayId;
            if (service == null || display < 0) return;
            if (!syncPrimaryDensityForPackage(task.packageName)) return;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            new Thread(() -> {
                String packageName = null;
                Exception failure = null;
                try {
                    packageName = service.activateVirtualDisplayTask(task.taskId);
                } catch (Exception e) {
                    failure = e;
                }
                String activatedPackage = packageName;
                Exception result = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (display != virtualDisplayId || service != displayService) return;
                    if (result != null || activatedPackage == null) {
                        Log.w(TAG, "could not activate virtual task=" + task.taskId, result);
                        status("无法切换到该最近任务");
                        return;
                    }
                    boolean wasSplit = splitActive;
                    splitActive = splitChoosing = false;
                    currentVirtualPackage = activatedPackage;
                    splitFirstPackage = splitSecondPackage = null;
                    splitCheckHandler.removeCallbacks(splitCheck);
                    syncPrimaryDensityForPackage(activatedPackage);
                    if (wasSplit) refreshVirtualDisplayLayout("activate recent virtual task");
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-activate-recent-task").start();
        }

        private void activateSplitPairFromStatusBar() {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            quickPanelVisible = false;
            statusBarVisible = false;
            if (splitActive && !splitChoosing) {
                invalidate();
                return;
            }
            IDisplayService service = displayService;
            int display = virtualDisplayId;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] pair = null;
                Exception failure = null;
                try {
                    pair = service.activateSplitPair();
                } catch (Exception e) {
                    failure = e;
                }
                String[] restored = pair;
                Exception result = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (display != virtualDisplayId || service != displayService) return;
                    if (result != null || restored == null || restored.length != 2
                            || restored[0] == null || restored[1] == null) {
                        Log.w(TAG, "could not activate split pair", result);
                        status(result == null ? "分屏组合已失效" : "无法恢复分屏组合：" + result.getMessage());
                        invalidateRecentTasks();
                        invalidate();
                        return;
                    }
                    splitActive = true;
                    splitChoosing = false;
                    splitFirstPackage = restored[0];
                    splitSecondPackage = restored[1];
                    currentVirtualPackage = null;
                    splitPickerFirst = false;
                    applyDensitySync();
                    refreshVirtualDisplayLayout("activate split pair");
                    scheduleSplitCheck();
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-activate-split-pair").start();
        }

        private void closeSplitPairFromStatusBar() {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            IDisplayService service = displayService;
            int display = virtualDisplayId;
            boolean restorePanel = quickPanelVisible;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] outcome = null;
                Exception failure = null;
                try {
                    outcome = service.closeSplitPair();
                } catch (Exception e) {
                    failure = e;
                }
                String[] resultState = outcome;
                Exception resultError = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (display != virtualDisplayId || service != displayService) return;
                    if (resultError != null || resultState == null || resultState.length == 0) {
                        quickPanelVisible = restorePanel;
                        statusBarVisible = true;
                        Log.e(TAG, "close split pair failed", resultError);
                        status(resultError == null ? "当前没有可关闭的分屏组合"
                                : "关闭分屏组合失败：" + resultError.getMessage());
                        invalidateRecentTasks();
                        invalidate();
                        return;
                    }
                    if ("foreground".equals(resultState[0])) {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        currentVirtualPackage = resultState.length > 1 ? resultState[1] : null;
                        splitCheckHandler.removeCallbacks(splitCheck);
                        if (currentVirtualPackage == null) restorePrimaryDensity();
                        else syncPrimaryDensityForPackage(currentVirtualPackage);
                        refreshVirtualDisplayLayout("close split pair");
                        status("已关闭分屏组合");
                    } else {
                        status("已关闭后台分屏组合");
                    }
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-close-split-pair").start();
        }

        private void ungroupSplitPairFromStatusBar() {
            if (splitOpening || displayService == null || virtualDisplayId < 0) return;
            IDisplayService service = displayService;
            int display = virtualDisplayId;
            boolean preferFirst = splitLastFirst;
            boolean restorePanel = quickPanelVisible;
            quickPanelVisible = false;
            statusBarVisible = false;
            splitOpening = true;
            invalidate();
            new Thread(() -> {
                String[] outcome = null;
                Exception failure = null;
                try {
                    outcome = service.ungroupSplitPair(preferFirst);
                } catch (Exception e) {
                    failure = e;
                }
                String[] resultState = outcome;
                Exception resultError = failure;
                runOnUiThread(() -> {
                    splitOpening = false;
                    if (display != virtualDisplayId || service != displayService) return;
                    if (resultError != null || resultState == null || resultState.length == 0) {
                        quickPanelVisible = restorePanel;
                        statusBarVisible = true;
                        Log.e(TAG, "ungroup split pair failed", resultError);
                        status(resultError == null ? "当前没有可拆散的分屏组合"
                                : "拆散分屏组合失败：" + resultError.getMessage());
                        invalidateRecentTasks();
                        invalidate();
                        return;
                    }
                    if ("foreground".equals(resultState[0])) {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        currentVirtualPackage = resultState.length > 1 ? resultState[1] : null;
                        splitCheckHandler.removeCallbacks(splitCheck);
                        applyDensitySync();
                        refreshVirtualDisplayLayout("ungroup split pair");
                        status("已拆散分屏组合");
                    } else {
                        status("已拆散后台分屏组合");
                    }
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-ungroup-split-pair").start();
        }

        private void closeCurrentVirtualApp() {
            if (splitOpening) return;
            if (displayService == null || virtualDisplayId < 0) return;
            if (mousePointerView != null) mousePointerView.cancelTouchGesture();
            try {
                MainActivity entry = findForegroundControlsOnOutput();
                if (entry != null) {
                    returnControlsToPrimary(entry, null);
                    return;
                }
                boolean removed = displayService.closeTopTaskOnVirtualDisplay();
                Log.i(TAG, "close foreground virtual display task result=" + removed
                        + " package=" + currentVirtualPackage);
                if (removed) {
                    String[] pair = displayService.getSplitPackages();
                    if (pair != null && pair.length == 2
                            && (pair[0] != null || pair[1] != null)) {
                        splitActive = true;
                        splitChoosing = pair[0] == null || pair[1] == null;
                        splitFirstPackage = pair[0];
                        splitSecondPackage = pair[1];
                        splitPickerFirst = pair[0] == null;
                        currentVirtualPackage = null;
                        applyDensitySync();
                        refreshVirtualDisplayLayout("restore split pair after close");
                        scheduleSplitCheck();
                        invalidateRecentTasks();
                        quickPanelVisible = false;
                        statusBarVisible = true;
                    } else {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        splitCheckHandler.removeCallbacks(splitCheck);
                        currentVirtualPackage = displayService.getVirtualDisplayForegroundPackage();
                        if (currentVirtualPackage == null) restorePrimaryDensity();
                        else syncPrimaryDensityForPackage(currentVirtualPackage);
                        invalidateRecentTasks();
                        // Keep the next foreground task as current, so it retains the split action.
                        // If the virtual display is empty, the panel is the next affordance.
                        // The regular dwell logic hides them again once the pointer leaves
                        // their area, so mouse behaviour stays unchanged.
                        quickPanelVisible = true;
                        statusBarVisible = true;
                        scheduleGlassBackdropRefresh(true);
                    }
                } else {
                    status("虚拟屏上没有可关闭的应用任务");
                }
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "unable to close foreground app on virtual display", e);
                status("关闭虚拟屏应用失败：" + e.getMessage());
            }
            invalidate();
        }

        private ArrayList<ResolveInfo> quickPanelApps() {
            if (quickPanelAppCache != null) return quickPanelAppCache;
            ArrayList<ResolveInfo> candidates = new ArrayList<>();
            for (ResolveInfo app : launcherByPackage.values()) {
                String packageName = app.activityInfo.packageName;
                if (packageName.equals(getPackageName())) continue;
                int flags = app.activityInfo.applicationInfo.flags;
                boolean system = (flags & (android.content.pm.ApplicationInfo.FLAG_SYSTEM
                        | android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
                if (system && !showSystemApps) continue;
                candidates.add(app);
            }
            java.util.Comparator<ResolveInfo> byLabel = (a, b) ->
                    launcherLabel(a).compareToIgnoreCase(launcherLabel(b));
            ArrayList<ResolveInfo> ordered = new ArrayList<>();
            HashSet<String> added = new HashSet<>();
            ArrayList<ResolveInfo> favorites = new ArrayList<>();
            for (ResolveInfo app : candidates) {
                if (favoritePackages.contains(app.activityInfo.packageName)) favorites.add(app);
            }
            Collections.sort(favorites, byLabel);
            for (ResolveInfo app : favorites) {
                ordered.add(app);
                added.add(app.activityInfo.packageName);
            }
            for (String packageName : recentAppPackages) {
                ResolveInfo app = launcherByPackage.get(packageName);
                if (app != null && !showSystemApps) {
                    int flags = app.activityInfo.applicationInfo.flags;
                    if ((flags & (android.content.pm.ApplicationInfo.FLAG_SYSTEM
                            | android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) app = null;
                }
                if (app != null && added.add(packageName)) ordered.add(app);
            }
            Collections.sort(candidates, byLabel);
            for (ResolveInfo app : candidates) {
                if (added.add(app.activityInfo.packageName)) ordered.add(app);
            }
            quickPanelAppCache = ordered.size() > 12
                    ? new ArrayList<>(ordered.subList(0, 12)) : ordered;
            return quickPanelAppCache;
        }

        private String launcherLabel(ResolveInfo app) {
            return getLauncherLabel(app);
        }

        private android.graphics.drawable.Drawable recentTaskIcon(String packageName) {
            android.graphics.drawable.Drawable cached = recentIconCache.get(packageName);
            if (cached != null) return cached;
            try {
                ResolveInfo launcher = launcherByPackage.get(packageName);
                android.graphics.drawable.Drawable icon = iconPackManager != null && launcher != null
                        ? iconPackManager.loadIcon(packageName, launcher.activityInfo.name) : null;
                if (icon == null) icon = getPackageManager().getApplicationIcon(packageName);
                if (icon != null) recentIconCache.put(packageName, icon);
                return icon;
            } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException e) {
                Log.w(TAG, "could not load recent task icon for " + packageName, e);
                return null;
            }
        }

        private android.graphics.drawable.Drawable launcherIcon(ResolveInfo app) {
            if (app == null || app.activityInfo == null) return null;
            String packageName = app.activityInfo.packageName;
            Drawable icon = panelLauncherIconCache.get(packageName);
            if (icon == null) {
                Drawable base = getLauncherIcon(app);
                Drawable.ConstantState state = base != null ? base.getConstantState() : null;
                icon = state != null ? state.newDrawable(getResources()).mutate()
                        : app.loadIcon(getPackageManager());
                if (icon != null) panelLauncherIconCache.put(packageName, icon);
            }
            return icon;
        }

        private void drawIconOriginal(Canvas canvas, Drawable icon,
                float left, float top, float right, float bottom) {
            if (icon == null) return;
            icon.copyBounds(savedIconBounds);
            canvas.save();
            try {
                icon.setBounds(Math.round(left), Math.round(top),
                        Math.round(right), Math.round(bottom));
                icon.draw(canvas);
            } finally {
                canvas.restore();
                icon.setBounds(savedIconBounds);
            }
        }

        private String panelDisplayLabel(ResolveInfo app, float width) {
            String key = app.activityInfo.packageName + ":" + Math.round(width);
            String label = panelDisplayLabelCache.get(key);
            if (label == null) {
                label = android.text.TextUtils.ellipsize(launcherLabel(app),
                        new android.text.TextPaint(panelTextPaint), width - panelDp(16),
                        android.text.TextUtils.TruncateAt.END).toString();
                panelDisplayLabelCache.put(key, label);
            }
            return label;
        }

        private void launchQuickPanelApp(int index) {
            ArrayList<ResolveInfo> apps = quickPanelApps();
            if (index < 0 || index >= apps.size()) return;
            ResolveInfo app = apps.get(index);
            quickPanelVisible = false;
            statusBarVisible = false;
            launchPackage(app.activityInfo.packageName, app.activityInfo.name);
        }

        private SmartisanPalette activePanelTheme() {
            SmartisanPalette base = theme != null ? theme : SmartisanPalette.of(false);
            if (base.style != ThemeStyle.FROSTED || base.isDark) {
                return base;
            }
            float progress = currentAdaptiveDarkProgress(android.os.SystemClock.uptimeMillis());
            if (progress <= 0.001f) {
                return base;
            }
            if (progress >= 0.999f) {
                return ADAPTIVE_DARK_GLASS_PALETTE;
            }
            adaptiveBlendedPalette.setInterpolated(ADAPTIVE_LIGHT_GLASS_PALETTE, ADAPTIVE_DARK_GLASS_PALETTE, progress);
            return adaptiveBlendedPalette;
        }

        private boolean isRegionDark(Bitmap bmp, RectF regionOnScreen) {
            if (bmp == null || bmp.isRecycled() || regionOnScreen == null) return false;
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();
            if (bw <= 0 || bh <= 0) return false;
            float leftRatio = Math.max(0f, Math.min(1f, regionOnScreen.left / w));
            float topRatio = Math.max(0f, Math.min(1f, regionOnScreen.top / h));
            float rightRatio = Math.max(leftRatio, Math.min(1f, regionOnScreen.right / w));
            float bottomRatio = Math.max(topRatio, Math.min(1f, regionOnScreen.bottom / h));
            int sx0 = Math.max(0, Math.min(bw - 1, Math.round(leftRatio * (bw - 1))));
            int sy0 = Math.max(0, Math.min(bh - 1, Math.round(topRatio * (bh - 1))));
            int sx1 = Math.max(sx0 + 1, Math.min(bw, Math.round(rightRatio * bw)));
            int sy1 = Math.max(sy0 + 1, Math.min(bh, Math.round(bottomRatio * bh)));
            int stepX = Math.max(1, (sx1 - sx0) / 8);
            int stepY = Math.max(1, (sy1 - sy0) / 6);
            double sum = 0d;
            int count = 0;
            for (int y = sy0 + stepY / 2; y < sy1; y += stepY) {
                for (int x = sx0 + stepX / 2; x < sx1; x += stepX) {
                    int px = bmp.getPixel(x, y);
                    int r = (px >> 16) & 0xff;
                    int g = (px >> 8) & 0xff;
                    int b = px & 0xff;
                    sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
                    count++;
                }
            }
            return count > 0 && (sum / count) < 0.45d;
        }

        private SmartisanPalette previewThemeForRegion(Bitmap backdrop, RectF regionOnScreen) {
            SmartisanPalette base = theme != null ? theme : SmartisanPalette.of(false);
            if (base.style != ThemeStyle.FROSTED || base.isDark) return base;
            return isRegionDark(backdrop, regionOnScreen) ? ADAPTIVE_DARK_GLASS_PALETTE : base;
        }

        private void drawSoftCardShadow(Canvas canvas, RectF bounds, float rx, boolean dark) {
            drawSoftCardShadow(canvas, bounds, rx, dark ? 1f : 0f);
        }

        private void drawSoftCardShadow(Canvas canvas, RectF bounds, float rx, float darkFactor) {
            panelShadowPaint.setShader(null);
            panelShadowPaint.setStyle(Paint.Style.FILL);
            panelShadowPaint.setColor(LiquidGlassEngine.LiquidGlassParams.lerpColor(0x10081426, 0x26000000, darkFactor));
            panelRect.set(bounds.left - panelDp(2.5f), bounds.top + panelDp(3f),
                    bounds.right + panelDp(2.5f), bounds.bottom + panelDp(6.5f));
            canvas.drawRoundRect(panelRect, rx + panelDp(2f), rx + panelDp(2f), panelShadowPaint);
            panelShadowPaint.setColor(LiquidGlassEngine.LiquidGlassParams.lerpColor(0x1a081426, 0x3e000000, darkFactor));
            panelRect.set(bounds.left - panelDp(0.5f), bounds.top + panelDp(1f),
                    bounds.right + panelDp(0.5f), bounds.bottom + panelDp(2.5f));
            canvas.drawRoundRect(panelRect, rx + panelDp(0.5f), rx + panelDp(0.5f), panelShadowPaint);
        }

        private void applyGlassTextHalo(boolean glass, boolean dark) {
            applyGlassTextHalo(glass, dark ? 1f : 0f);
        }

        private void applyGlassTextHalo(boolean glass, float darkFactor) {
            if (!glass) {
                panelTextPaint.clearShadowLayer();
                return;
            }
            panelTextPaint.setShadowLayer(
                    panelDp(1.6f + 0.4f * darkFactor),
                    0f,
                    panelDp(0.4f + 0.1f * darkFactor),
                    LiquidGlassEngine.LiquidGlassParams.lerpColor(0x44ffffff, 0x44000000, darkFactor));
        }

        private void drawSmartisanRect(Canvas canvas, float left, float top, float right, float bottom,
                float rx, int topColor, int bottomColor, int borderColor, int shadowColor) {
            if ((shadowColor >>> 24) != 0) {
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.FILL);
                panelPaint.setColor(shadowColor);
                float lip = Math.max(1f, panelDp(1));
                panelRect.set(left, top + lip, right, bottom + lip);
                canvas.drawRoundRect(panelRect, rx, rx, panelPaint);
            }
            panelRect.set(left, top, right, bottom);
            panelPaint.setStyle(Paint.Style.FILL);
            if (topColor == bottomColor) {
                panelPaint.setShader(null);
                panelPaint.setColor(topColor);
            } else {
                panelPaint.setColor(0xffffffff);
                panelPaint.setShader(new LinearGradient(0, top, 0, bottom,
                        topColor, bottomColor, Shader.TileMode.CLAMP));
            }
            canvas.drawRoundRect(panelRect, rx, rx, panelPaint);
            panelPaint.setShader(null);
            if ((borderColor >>> 24) != 0) {
                panelPaint.setStyle(Paint.Style.STROKE);
                panelPaint.setStrokeWidth(Math.max(1f, panelDp(1)));
                panelPaint.setColor(borderColor);
                canvas.drawRoundRect(panelRect, rx, rx, panelPaint);
                panelPaint.setStyle(Paint.Style.FILL);
            }
        }

        private static final int[] SHADOW_LIGHT_GLASS = new int[]{0x22081426, 0x16081426, 0x0c081426, 0x05081426, 0x01081426, 0x00081426};
        private static final int[] SHADOW_DARK_GLASS = new int[]{0x4e000000, 0x34000000, 0x1d000000, 0x0b000000, 0x03000000, 0x00000000};
        private static final int[] SHADOW_LIGHT_FLAT = new int[]{0x24000000, 0x18000000, 0x0d000000, 0x06000000, 0x02000000, 0x00000000};
        private static final int[] SHADOW_DARK_FLAT = new int[]{0x54000000, 0x38000000, 0x20000000, 0x0d000000, 0x03000000, 0x00000000};

        private void drawPanelElevationShadow(Canvas canvas, float width, float bottom,
                SmartisanPalette t, boolean expandedPanel) {
            float shadowH = panelDp(expandedPanel ? 10.5f : 6.5f);
            float[] stops = new float[]{0.0f, 0.10f, 0.24f, 0.45f, 0.72f, 1.0f};
            int[] lightArr = t.glass ? SHADOW_LIGHT_GLASS : SHADOW_LIGHT_FLAT;
            int[] darkArr = t.glass ? SHADOW_DARK_GLASS : SHADOW_DARK_FLAT;
            int[] colors;
            if (t.darkFactor <= 0.001f) {
                colors = lightArr;
            } else if (t.darkFactor >= 0.999f) {
                colors = darkArr;
            } else {
                colors = new int[lightArr.length];
                for (int i = 0; i < colors.length; i++) {
                    colors[i] = LiquidGlassEngine.LiquidGlassParams.lerpColor(lightArr[i], darkArr[i], t.darkFactor);
                }
            }
            panelShadowPaint.setStyle(Paint.Style.FILL);
            panelShadowPaint.setColor(0xffffffff);
            panelShadowPaint.setShader(new LinearGradient(0f, bottom, 0f, bottom + shadowH,
                    colors, stops, Shader.TileMode.CLAMP));
            canvas.drawRect(0f, bottom, width, bottom + shadowH, panelShadowPaint);
            panelShadowPaint.setShader(null);
        }

        private void drawGlassControlRect(Canvas canvas, SmartisanPalette t, float left, float top,
                float right, float bottom, float rx, int topColor, int bottomColor, int borderColor) {
            panelShadowPaint.setShader(null);
            panelShadowPaint.setStyle(Paint.Style.FILL);
            panelShadowPaint.setColor(LiquidGlassEngine.LiquidGlassParams.lerpColor(0x0a081426, 0x1a000000, t.darkFactor));
            panelRect.set(left, top + panelDp(0.9f), right, bottom + panelDp(0.9f));
            canvas.drawRoundRect(panelRect, rx, rx, panelShadowPaint);

            drawSmartisanRect(canvas, left, top, right, bottom, rx, topColor, bottomColor, 0, 0);
            LiquidGlassEngine.drawCanvasSpecularOverlay(
                    thumbGlassNode, canvas, left, top, right, bottom, rx,
                    LiquidGlassEngine.LiquidGlassParams.lerpColor(0xb8ffffff, 0x62ffffff, t.darkFactor),
                    borderColor, panelDp(1f));
        }

        private void drawGlassCanvasTrackSegment(Canvas canvas, SmartisanPalette t,
                float gLeft, float gRight, float centerY, float gHalfH, boolean hasFill,
                float thumbCx, float clipLeft, float clipRight) {
            if (clipRight <= clipLeft) return;
            canvas.save();
            canvas.clipRect(clipLeft, centerY - gHalfH - panelDp(2), clipRight, centerY + gHalfH + panelDp(2));
            drawSmartisanRect(canvas, gLeft, centerY - gHalfH, gRight, centerY + gHalfH, gHalfH,
                    t.sliderTrackTop, t.sliderTrackBottom, t.sliderTrackBorder, 0);
            if (hasFill && thumbCx > gLeft) {
                drawSmartisanRect(canvas, gLeft, centerY - gHalfH,
                        Math.min(gRight, thumbCx), centerY + gHalfH, gHalfH,
                        LiquidGlassEngine.LiquidGlassParams.lerpColor(0xff4088f5, 0xff4c96ff, t.darkFactor),
                        t.accentBlue, 0, 0);
            }
            canvas.restore();
        }

        private void drawSmartisanCanvasSlider(Canvas canvas, SmartisanPalette t,
                float left, float right, float centerY, float ratio, boolean compact, boolean active) {
            float clampedRatio = Math.max(0f, Math.min(1f, ratio));
            if (t.glass) {
                float gLeft = left;
                float gRight = Math.max(gLeft + panelDp(12), right);
                float gHalfH = compact ? panelDp(3.0f) : panelDp(3.6f);
                float kHalfW = compact ? panelDp(11.5f) : panelDp(15.0f);
                float kHalfH = compact ? panelDp(7.5f) : panelDp(9.5f);
                float travelLeft = gLeft + kHalfW * 0.72f;
                float travelRight = Math.max(travelLeft + 1f, gRight - kHalfW * 0.72f);
                float thumbCx = travelLeft + (travelRight - travelLeft) * clampedRatio;
                float kLeft = thumbCx - kHalfW;
                float kRight = thumbCx + kHalfW;
                float tuck = Math.max(0.5f, kHalfH - (float) Math.sqrt(Math.max(0f, kHalfH * kHalfH - gHalfH * gHalfH)));
                boolean hasFill = clampedRatio > 0.001f && thumbCx > gLeft + panelDp(2);

                drawGlassCanvasTrackSegment(canvas, t, gLeft, gRight, centerY, gHalfH,
                        hasFill, thumbCx, gLeft - panelDp(2), kLeft + tuck);
                drawGlassCanvasTrackSegment(canvas, t, gLeft, gRight, centerY, gHalfH,
                        hasFill, thumbCx, kRight - tuck, gRight + panelDp(2));

                dropletThumbRenderer.draw(
                        canvas, thumbCx, centerY, kHalfW, kHalfH,
                        gLeft, gRight, gHalfH,
                        hasFill, thumbCx, t.darkFactor, active, panelDp(1f));
                return;
            }

            float trayHalfH = compact ? panelDp(10) : panelDp(13);
            float trayRx = panelDp(5);
            drawSmartisanRect(canvas, left, centerY - trayHalfH, right, centerY + trayHalfH, trayRx,
                    t.isDark ? 0xff272a30 : 0xfffafafb,
                    t.isDark ? 0xff2e3238 : 0xffffffff,
                    t.isDark ? 0xff1c1f24 : 0xffe4e6ea, 0);

            float inset = compact ? panelDp(7) : panelDp(9);
            float gLeft = left + inset;
            float gRight = Math.max(gLeft + panelDp(10), right - inset);
            float gHalfH = compact ? panelDp(2.5f) : panelDp(3f);
            float gRx = panelDp(3);
            drawSmartisanRect(canvas, gLeft, centerY - gHalfH, gRight, centerY + gHalfH, gRx,
                    t.isDark ? 0xff1b1e23 : 0xffeaedf0,
                    t.isDark ? 0xff24282e : 0xfff3f5f7,
                    t.isDark ? 0xff14161a : 0xffd9dce1, 0);

            float kHalfW = compact ? panelDp(7) : panelDp(9);
            float kHalfH = compact ? panelDp(12) : panelDp(16);
            float kRadius = panelDp(5);
            float travelLeft = gLeft + kHalfW * 0.7f;
            float travelRight = Math.max(travelLeft + 1f, gRight - kHalfW * 0.7f);
            float thumbCx = travelLeft + (travelRight - travelLeft) * clampedRatio;

            if (thumbCx > gLeft + panelDp(2)) {
                drawSmartisanRect(canvas, gLeft, centerY - gHalfH,
                        Math.min(gRight, thumbCx), centerY + gHalfH, gRx,
                        t.isDark ? 0xff868c97 : 0xff93969b,
                        t.isDark ? 0xff6d737e : 0xffa4a7ac,
                        t.isDark ? 0xff555a63 : 0xff808389, 0);
            }

            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            float shadowDy = Math.max(1f, panelDp(2));
            thumbRect.set(thumbCx - kHalfW - panelDp(1) * 0.5f, centerY - kHalfH + shadowDy,
                    thumbCx + kHalfW + panelDp(1) * 0.5f, centerY + kHalfH + shadowDy);
            panelPaint.setColor(t.isDark ? 0x44000000 : 0x1b000000);
            canvas.drawRoundRect(thumbRect, kRadius, kRadius, panelPaint);

            drawSmartisanRect(canvas, thumbCx - kHalfW, centerY - kHalfH,
                    thumbCx + kHalfW, centerY + kHalfH, kRadius,
                    t.isDark ? 0xff5b616c : 0xffffffff,
                    t.isDark ? 0xff474d57 : 0xfffafafb,
                    t.isDark ? 0xff21242a : 0xffdfe1e6, 0);

            float wellHalfW = compact ? panelDp(2.5f) : panelDp(3.5f);
            float wellHalfH = compact ? panelDp(6) : panelDp(8.5f);
            drawSmartisanRect(canvas, thumbCx - wellHalfW, centerY - wellHalfH,
                    thumbCx + wellHalfW, centerY + wellHalfH, panelDp(2),
                    t.isDark ? 0xff3b4049 : 0xfff1f2f4,
                    t.isDark ? 0xff434952 : 0xfff7f8f9,
                    t.isDark ? 0xff31353d : 0xffe9ebee, 0);
        }

        private void drawSmartisanCanvasSwitch(Canvas canvas, SmartisanPalette t,
                float left, float right, float centerY, boolean checked) {
            float halfH = panelDp(11);
            if (t.glass) {
                int trackColor = checked ? t.switchOnTrack : t.switchOffTrack;
                int borderColor = checked ? t.switchOnBorder : t.switchOffBorder;
                drawSmartisanRect(canvas, left, centerY - halfH, right, centerY + halfH, halfH,
                        trackColor, trackColor, borderColor, 0);
                float knobR = panelDp(8.5f);
                float cx = checked ? right - panelDp(11) : left + panelDp(11);
                panelShadowPaint.setShader(null);
                panelShadowPaint.setStyle(Paint.Style.FILL);
                panelShadowPaint.setColor(LiquidGlassEngine.LiquidGlassParams.lerpColor(0x0e081426, 0x20000000, t.darkFactor));
                canvas.drawCircle(cx, centerY + panelDp(1.2f), knobR + panelDp(0.8f), panelShadowPaint);
                panelShadowPaint.setColor(LiquidGlassEngine.LiquidGlassParams.lerpColor(0x18081426, 0x34000000, t.darkFactor));
                canvas.drawCircle(cx, centerY + panelDp(0.6f), knobR + panelDp(0.2f), panelShadowPaint);

                panelPaint.setColor(0xffffffff);
                panelPaint.setShader(new LinearGradient(0, centerY - knobR, 0, centerY + knobR,
                        t.sliderThumbTop, t.sliderThumbBottom, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, centerY, knobR, panelPaint);
                panelPaint.setShader(null);
                LiquidGlassEngine.drawCanvasSpecularOverlay(
                        thumbGlassNode, canvas, cx - knobR, centerY - knobR, cx + knobR, centerY + knobR,
                        knobR, LiquidGlassEngine.LiquidGlassParams.lerpColor(0xf0ffffff, 0x90ffffff, t.darkFactor),
                        t.sliderThumbBorder, panelDp(1f));
                return;
            }
            drawSmartisanRect(canvas, left, centerY - halfH, right, centerY + halfH, halfH,
                    checked ? t.switchOnTrack : t.switchOffTrack,
                    checked ? t.switchOnTrack : t.switchOffTrack,
                    checked ? t.switchOnBorder : t.switchOffBorder, 0);
            float knobR = panelDp(8.5f);
            float cx = checked ? right - panelDp(11) : left + panelDp(11);
            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            panelPaint.setColor(t.isDark ? 0x44000000 : 0x22000000);
            canvas.drawCircle(cx, centerY + Math.max(1f, panelDp(1)), knobR, panelPaint);
            panelPaint.setColor(0xffffffff);
            panelPaint.setShader(new LinearGradient(0, centerY - knobR, 0, centerY + knobR,
                    t.sliderThumbTop, t.sliderThumbBottom, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, centerY, knobR, panelPaint);
            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.STROKE);
            panelPaint.setStrokeWidth(Math.max(1f, panelDp(1)));
            panelPaint.setColor(t.sliderThumbBorder);
            canvas.drawCircle(cx, centerY, knobR, panelPaint);
            panelPaint.setStyle(Paint.Style.FILL);
        }

        private void drawQuickUi(Canvas canvas) {
            SmartisanPalette base = theme != null ? theme : SmartisanPalette.of(false);
            // Only the frosted style waits for a brightness sample. Clear glass
            // uses the selected theme and handles contrast inside the shader.
            boolean waiting = base.clearGlass
                    ? LiquidGlassEngine.isOpticalSupported() && glassBackdropBitmap == null
                    : base.glass && !base.isDark && (!glassBackdropLumaReady || glassBackdropBitmap == null);
            if (waiting && !captureBlockedDisplay && !initialGlassWaitExpired) {
                if (initialGlassWaitStartAt == 0L) {
                    initialGlassWaitStartAt = android.os.SystemClock.uptimeMillis();
                    handler.removeCallbacks(forceInitialGlassReveal);
                    handler.postDelayed(forceInitialGlassReveal, INITIAL_GLASS_WAIT_MAX_MS);
                }
                scheduleGlassBackdropRefresh(true);
                return;
            }
            if (base.clearGlass && initialGlassWaitStartAt != 0L && glassBackdropBitmap != null) {
                handler.removeCallbacks(forceInitialGlassReveal);
                initialGlassWaitStartAt = 0L;
                initialGlassWaitExpired = false;
            }
            SmartisanPalette t = activePanelTheme();
            if (adaptiveDarkAnimating) {
                postInvalidateOnAnimation();
            }
            float width = getWidth();
            float barHeight = statusBarHeight();
            float oneDp = Math.max(1f, panelDp(1));

            if (t.glass && (glassBackdropBitmap == null
                    || glassBackdropRect.height() + 1f < desiredBackdropCaptureHeight())) {
                scheduleGlassBackdropRefresh(true);
            }

            if (quickPanelVisible) {
                QuickPanelLayout layout = new QuickPanelLayout();
                float bottom = barHeight + layout.panelHeight;
                drawPanelElevationShadow(canvas, width, bottom, t, true);

                if (t.glass) {
                    panelGlassNode.draw(
                            canvas, glassBackdropBitmap, glassBackdropRect,
                            0f, 0f, width, bottom,
                            LiquidGlassEngine.sheetBottomRadii(0f),
                            LiquidGlassEngine.LiquidGlassParams.externalPanel(t.darkFactor, t.clearGlass),
                            panelDp(1f), pointerX, pointerY, pointerVisible && forwarding);
                    panelPaint.setShader(null);
                    panelPaint.setStyle(Paint.Style.FILL);
                    panelPaint.setColor(t.titleBarBorder);
                    canvas.drawRect(0f, bottom - oneDp, width, bottom, panelPaint);
                } else {
                    int panelColor = t.isDark ? 0xf525282d : 0xf7f5f5f5;
                    drawSmartisanRect(canvas, 0f, 0f, width, bottom, 0f,
                            panelColor, panelColor, 0, 0);
                    panelPaint.setShader(null);
                    panelPaint.setStyle(Paint.Style.FILL);
                    panelPaint.setColor(t.cardBorder);
                    canvas.drawRect(0f, bottom - oneDp, width, bottom, panelPaint);
                }
                drawQuickPanelContent(canvas, t, layout, oneDp);
            }

            if (statusBarVisible) {
                if (!quickPanelVisible) {
                    drawPanelElevationShadow(canvas, width, barHeight, t, false);
                    if (t.glass) {
                        panelGlassNode.draw(
                                canvas, glassBackdropBitmap, glassBackdropRect,
                                0f, 0f, width, barHeight,
                                LiquidGlassEngine.sheetBottomRadii(0f),
                                LiquidGlassEngine.LiquidGlassParams.externalPanel(t.darkFactor, t.clearGlass),
                                panelDp(1f), pointerX, pointerY, pointerVisible && forwarding);
                    } else {
                        drawSmartisanRect(canvas, 0, 0, width, barHeight, 0f,
                                t.titleBarTop, t.titleBarBottom, 0, 0);
                    }
                    panelPaint.setShader(null);
                    panelPaint.setColor(t.titleBarBorder);
                    canvas.drawRect(0, barHeight - oneDp, width, barHeight, panelPaint);
                } else {
                    panelPaint.setShader(null);
                    panelPaint.setColor(t.divider);
                    canvas.drawRect(t.glass ? panelEdgeMargin() : 0f, barHeight - oneDp,
                            t.glass ? width - panelEdgeMargin() : width, barHeight, panelPaint);
                }

                StatusBarLayout layout = statusBarLayout();
                panelTextPaint.setColor(t.textPrimary);
                panelTextPaint.setTextAlign(Paint.Align.LEFT);
                setStatusTextSize();
                Paint.FontMetrics metrics = panelTextPaint.getFontMetrics();
                float infoCenter = barHeight / 2f;
                float baseline = infoCenter - (metrics.ascent + metrics.descent) / 2f;
                applyGlassTextHalo(t.glass, t.darkFactor);
                canvas.drawText(layout.clockText, layout.clockX, baseline, panelTextPaint);
                if (layout.batteryText != null) {
                    canvas.drawText(layout.batteryText, layout.batteryX, baseline, panelTextPaint);
                }
                panelTextPaint.clearShadowLayer();
                if (layout.powerIconCenterX >= 0f) {
                    boolean charging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING;
                    int iconRes = charging ? R.drawable.ic_status_charging : R.drawable.ic_status_plugged;
                    int iconTint = charging
                            ? LiquidGlassEngine.LiquidGlassParams.lerpColor(t.clearGlass ? 0xff0b532c : 0xff1f9d55, 0xff4ade80, t.darkFactor)
                            : t.textSecondary;
                    drawPanelVectorIcon(canvas, iconRes, layout.powerIconCenterX, infoCenter,
                            panelDp(POWER_ICON_WIDTH_DP), panelDp(POWER_ICON_HEIGHT_DP), iconTint);
                }

                AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
                if (audio != null && layout.sliderRight > layout.sliderLeft) {
                    float center = barHeight / 2f;
                    float ratio = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                            / (float) Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                    drawSmartisanCanvasSlider(canvas, t, layout.sliderLeft, layout.sliderRight,
                            center, ratio, true,
                            panelPointerDown && panelPressedControl == PANEL_VOLUME_SLIDER);
                }

                float itemSize = panelDp(STATUS_ITEM_SIZE_DP);
                float pitch = panelDp(STATUS_ITEM_PITCH_DP);
                int pillTopColor = t.glass
                        ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0xa4ffffff, 0x2effffff, t.darkFactor)
                        : t.cardBg;
                int pillBotColor = t.glass
                        ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0x7cf0f5fc, 0x1affffff, t.darkFactor)
                        : (t.isDark ? 0xff2d3035 : 0xfff5f6f8);
                for (int i = 0; i < layout.apps.size(); i++) {
                    RecentVirtualTask task = layout.apps.get(i);
                    float pillLeft = layout.appsLeft + i * pitch;
                    float pillTop = (barHeight - itemSize) / 2f;
                    float pillRight = pillLeft + itemSize;
                    float pillBottom = pillTop + itemSize;
                    if (t.clearGlass) {
                        panelRect.set(pillLeft, pillTop, pillRight, pillBottom);
                        drawSheetMark(canvas, t, panelRect, panelDp(9), task.isSplitPair(), false);
                    } else if (t.glass) {
                        drawGlassControlRect(canvas, t, pillLeft, pillTop, pillRight, pillBottom, panelDp(9),
                                pillTopColor, pillBotColor, task.isSplitPair() ? t.accentBlue : t.cardBorder);
                    } else {
                        drawSmartisanRect(canvas, pillLeft, pillTop, pillRight, pillBottom, panelDp(8),
                                pillTopColor, pillBotColor,
                                task.isSplitPair() ? t.accentBlue : t.cardBorder, t.cardShadow);
                    }
                    float iconLeft = pillLeft + panelDp(2);
                    float iconTop = pillTop + panelDp(2);
                    float iconRight = pillRight - panelDp(2);
                    float iconBottom = pillBottom - panelDp(2);
                    if (task.isSplitPair()) {
                        drawSplitPairStatusIcon(canvas, task,
                                iconLeft, iconTop, iconRight, iconBottom);
                    } else {
                        try {
                            drawIconOriginal(canvas, recentTaskIcon(task.packageName),
                                    iconLeft, iconTop, iconRight, iconBottom);
                        } catch (RuntimeException ignored) { }
                    }
                }

                float closeR = panelDp(STATUS_ITEM_SIZE_DP / 2f);
                float closeCenterX = layout.closeLeft + closeR;
                float closeCenterY = barHeight / 2f;
                boolean pressClose = panelPointerDown && panelPressedControl == PANEL_CLOSE_APP;
                if (t.clearGlass) {
                    panelRect.set(closeCenterX - closeR, closeCenterY - closeR,
                            closeCenterX + closeR, closeCenterY + closeR);
                    drawSheetMark(canvas, t, panelRect, closeR, false, pressClose);
                } else if (t.glass) {
                    drawGlassControlRect(canvas, t, closeCenterX - closeR, closeCenterY - closeR,
                            closeCenterX + closeR, closeCenterY + closeR, closeR,
                            pressClose ? t.softRedPressedTop : t.softRedTop,
                            pressClose ? t.softRedPressedBottom : t.softRedBottom,
                            t.softRedBorder);
                } else {
                    drawSmartisanRect(canvas, closeCenterX - closeR, closeCenterY - closeR,
                            closeCenterX + closeR, closeCenterY + closeR, closeR,
                            pressClose ? t.softRedPressedTop : t.softRedTop,
                            pressClose ? t.softRedPressedBottom : t.softRedBottom,
                            t.softRedBorder, t.btnShadow);
                }
                float arm = panelDp(5.2f);
                panelPaint.setStyle(Paint.Style.STROKE);
                panelPaint.setStrokeCap(Paint.Cap.ROUND);
                panelPaint.setStrokeWidth(Math.max(1.5f, panelDp(1.7f)));
                panelPaint.setColor(t.softRedText);
                canvas.drawLine(closeCenterX - arm, closeCenterY - arm,
                        closeCenterX + arm, closeCenterY + arm, panelPaint);
                canvas.drawLine(closeCenterX + arm, closeCenterY - arm,
                        closeCenterX - arm, closeCenterY + arm, panelPaint);
                panelPaint.setStyle(Paint.Style.FILL);
            }
        }

        private void drawSplitPairStatusIcon(Canvas canvas, RecentVirtualTask task,
                float iconLeft, float iconTop, float iconRight, float iconBottom) {
            float subSize = panelDp(18);
            try {
                android.graphics.drawable.Drawable firstIcon = recentTaskIcon(task.packageName);
                drawIconOriginal(canvas, firstIcon,
                        iconLeft, iconTop, iconLeft + subSize, iconTop + subSize);
            } catch (RuntimeException ignored) { }

            try {
                android.graphics.drawable.Drawable secondIcon = recentTaskIcon(task.secondPackageName);
                drawIconOriginal(canvas, secondIcon,
                        iconRight - subSize, iconBottom - subSize, iconRight, iconBottom);
            } catch (RuntimeException ignored) { }
        }

        private void drawQuickPanelContent(Canvas canvas, SmartisanPalette t,
                QuickPanelLayout layout, float oneDp) {
            drawNotificationsSection(canvas, t, layout);

            if (layout.twoColumn) {
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.FILL);
                panelPaint.setColor(t.divider);
                float divX = layout.notifArea.right + panelDp(8);
                canvas.drawRect(divX, layout.barHeight + panelDp(10), divX + oneDp,
                        layout.barHeight + layout.panelHeight - panelEdgeMargin(), panelPaint);
            }

            // DPI label + badge + slider + Edit/Reset buttons
            panelTextPaint.setColor(t.clearGlass ? t.textPrimary : t.textSecondary);
            panelTextPaint.setTextSize(panelDp(12.5f));
            panelTextPaint.setTextAlign(Paint.Align.LEFT);
            applyGlassTextHalo(t.glass, t.darkFactor);
            canvas.drawText("DPI", layout.dpiLabelX, layout.dpiRowCenterY + panelDp(4.5f), panelTextPaint);
            panelTextPaint.clearShadowLayer();

            drawPanelCard(canvas, t, layout.dpiBadgeRect, panelDp(7),
                    t.accentBlueSoftBg, t.accentBlueSoftBg, t.accentBlueSoftBorder, 0, true, false);
            panelTextPaint.setColor(t.accentBlueText);
            panelTextPaint.setTextSize(panelDp(11.5f));
            panelTextPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(String.valueOf(densityDpi), layout.dpiBadgeRect.centerX(),
                    layout.dpiRowCenterY + panelDp(4f), panelTextPaint);

            float densityRatio = (densityDpi - 140) / 460f;
            drawSmartisanCanvasSlider(canvas, t, layout.dpiSliderLeft, layout.dpiSliderRight,
                    layout.dpiRowCenterY, densityRatio, false,
                    panelPointerDown && panelPressedControl == PANEL_DPI_SLIDER);

            if (quickPanelEditMode) {
                drawPanelPillButton(canvas, t, layout.resetBtnRect, "恢复默认",
                        false, panelPointerDown && panelPressedControl == PANEL_TILE_RESET);
            }
            drawPanelPillButton(canvas, t, layout.editBtnRect, quickPanelEditMode ? "完成" : "定制",
                    quickPanelEditMode, panelPointerDown && panelPressedControl == PANEL_TILE_EDIT);

            drawQuickTilesGrid(canvas, t, layout);

            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            panelPaint.setColor(t.divider);
            float divLeft = layout.twoColumn ? layout.dpiLabelX : panelEdgeMargin();
            float divRight = layout.width - panelEdgeMargin();
            canvas.drawRect(divLeft, layout.tilesDividerY, divRight, layout.tilesDividerY + oneDp, panelPaint);

            drawQuickAppsGrid(canvas, t, layout);
            drawPanelScrollThumb(canvas, t, layout.notifListArea, notifScrollRow, layout.maxNotifScrollRow);
            drawPanelScrollThumb(canvas, t, layout.tilesArea, tilesScrollRow, layout.maxTileScrollRow);
            drawPanelScrollThumb(canvas, t, layout.appsArea, appsScrollRow, layout.maxAppsScrollRow);
            drawDraggedQuickTile(canvas, t, layout);
        }

        private void drawPanelScrollThumb(Canvas canvas, SmartisanPalette t, RectF area,
                int row, int maxRow) {
            if (maxRow == 0 || area.isEmpty()) return;
            float thumbHeight = Math.min(area.height() / 2f,
                    Math.max(panelDp(16), area.height() / (maxRow + 1f)));
            float top = area.top + (area.height() - thumbHeight) * row / maxRow;
            float left = area.right + panelDp(3);
            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            panelPaint.setColor(t.textMuted);
            canvas.drawRoundRect(left, top, left + panelDp(2), top + thumbHeight,
                    panelDp(1), panelDp(1), panelPaint);
        }

        // Transient messages and split controls have no sampled backdrop.
        private void drawClearPopup(Canvas canvas, SmartisanPalette t, RectF bounds, float radius) {
            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            panelPaint.setColor(t.isDark ? 0xd010151d : 0xc6f2f7fd);
            canvas.drawRoundRect(bounds, radius, radius, panelPaint);
            drawSheetMark(canvas, t, bounds, radius, false, false);
        }

        // Keep the same neutral hairline in every state. Hover changes the fill
        // only, so it stays distinct from the blue tint of an enabled switch.
        private void drawSheetMark(Canvas canvas, SmartisanPalette t, RectF rect, float radius,
                boolean active, boolean pressed) {
            boolean hover = pointerVisible && forwarding && rect.contains(pointerX, pointerY);
            int wash;
            if (pressed) {
                wash = t.isDark ? 0x96030812 : 0x64b7bfcb;
            } else if (hover) {
                wash = active ? (t.isDark ? 0x90355f88 : 0xa8d7edff)
                        : (t.isDark ? 0x22ffffff : 0x68f4f4f4);
            } else {
                wash = active ? (t.isDark ? 0x66245387 : 0x5cafd9ff)
                        : (t.isDark ? 0x16030812 : 0x16ffffff);
            }

            panelPaint.setShader(null);
            panelPaint.setStyle(Paint.Style.FILL);
            panelPaint.setColor(wash);
            canvas.drawRoundRect(rect, radius, radius, panelPaint);
            panelPaint.setStyle(Paint.Style.STROKE);
            panelPaint.setStrokeWidth(Math.max(1f, panelDp(0.5f)));
            panelPaint.setColor(t.isDark ? 0x2cffffff : 0x1c000000);
            canvas.drawRoundRect(rect, radius, radius, panelPaint);
            panelPaint.setStyle(Paint.Style.FILL);
        }

        private void drawPanelCard(Canvas canvas, SmartisanPalette t, RectF rect, float radius,
                int topColor, int botColor, int borderColor, int shadowColor,
                boolean active, boolean pressed) {
            if (t.clearGlass) {
                drawSheetMark(canvas, t, rect, radius, active, pressed);
            } else if (t.glass) {
                drawGlassControlRect(canvas, t, rect.left, rect.top, rect.right, rect.bottom,
                        radius, topColor, botColor, borderColor);
            } else {
                drawSmartisanRect(canvas, rect.left, rect.top, rect.right, rect.bottom,
                        radius, topColor, botColor, borderColor, shadowColor);
            }
        }

        private void drawPanelPillButton(Canvas canvas, SmartisanPalette t, RectF rect,
                String label, boolean active, boolean pressed) {
            int topC = active ? t.accentBlueSoftBg : (pressed ? t.btnPressedTop : t.btnTop);
            int botC = active ? t.accentBlueSoftBg : (pressed ? t.btnPressedBottom : t.btnBottom);
            int borderC = active ? t.accentBlueSoftBorder : (pressed ? t.btnPressedBorder : t.btnBorder);
            drawPanelCard(canvas, t, rect, panelDp(8), topC, botC, borderC, t.btnShadow, active, pressed);
            panelTextPaint.setColor(active ? t.accentBlueText : t.textPrimary);
            panelTextPaint.setTextSize(panelDp(11.5f));
            panelTextPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(label, rect.centerX(), rect.centerY() + panelDp(4f), panelTextPaint);
        }

        private void drawNotificationsSection(Canvas canvas, SmartisanPalette t, QuickPanelLayout layout) {
            int metaColor = t.clearGlass ? t.textSecondary : t.textMuted;
            boolean granted = BoxScreenNotificationService.isPermissionGranted(getContext());
            panelTextPaint.setColor(t.textPrimary);
            panelTextPaint.setTextSize(panelDp(13));
            panelTextPaint.setTextAlign(Paint.Align.LEFT);
            applyGlassTextHalo(t.glass, t.darkFactor);
            String title = granted && !layout.notifications.isEmpty()
                    ? "通知 (" + layout.notifications.size() + ")" : "通知";
            canvas.drawText(title, layout.notifArea.left, layout.notifHeaderAction.centerY() + panelDp(4.5f),
                    panelTextPaint);
            panelTextPaint.clearShadowLayer();

            if (!granted) {
                drawPanelPillButton(canvas, t, layout.notifHeaderAction, "授权读取",
                        true, panelPointerDown && panelPressedControl == PANEL_NOTIF_GRANT);
            } else if (!layout.notifications.isEmpty()) {
                drawPanelPillButton(canvas, t, layout.notifHeaderAction, "全部清除",
                        false, panelPointerDown && panelPressedControl == PANEL_NOTIF_CLEAR_ALL);
            }

            if (layout.notifications.isEmpty()) {
                panelTextPaint.setColor(metaColor);
                panelTextPaint.setTextSize(panelDp(12));
                panelTextPaint.setTextAlign(Paint.Align.CENTER);
                String emptyMsg = granted ? "暂无通知" : "点击右上角「授权读取」即可查看与清除通知";
                canvas.drawText(emptyMsg, layout.notifListArea.centerX(),
                        layout.notifListArea.centerY() + panelDp(4f), panelTextPaint);
                return;
            }

            int save = canvas.save();
            canvas.clipRect(layout.notifListArea);
            float iconSize = panelDp(26);
            for (int i = 0; i < layout.notifications.size(); i++) {
                RectF card = layout.notifCardRects.get(i);
                if (card.bottom < layout.notifListArea.top || card.top > layout.notifListArea.bottom) continue;
                BoxScreenNotificationService.NotificationItem item = layout.notifications.get(i);
                boolean pressed = panelPointerDown && panelPressedControl == PANEL_NOTIF_BASE + i;
                int topC = pressed ? t.btnPressedTop
                        : (t.glass ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0xa8ffffff, 0x26ffffff, t.darkFactor)
                                : (t.isDark ? t.cardBg : 0xfffafafb));
                int botC = pressed ? t.btnPressedBottom
                        : (t.glass ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0x80f0f5fc, 0x16ffffff, t.darkFactor)
                                : (t.isDark ? 0xff2f3237 : 0xfff4f5f7));
                drawPanelCard(canvas, t, card, panelDp(10), topC, botC, t.cardBorder, t.cardShadow, false, pressed);

                Drawable icon = cachedNotifIcon(item.packageName);
                float iLeft = card.left + panelDp(10);
                float iTop = card.top + (card.height() - iconSize) / 2f;
                if (icon != null) {
                    try {
                        drawIconOriginal(canvas, icon, iLeft, iTop, iLeft + iconSize, iTop + iconSize);
                    } catch (RuntimeException ignored) {}
                }

                float textLeft = iLeft + iconSize + panelDp(10);
                float rightPad = item.clearable ? panelDp(32) : panelDp(10);
                float maxTextW = Math.max(panelDp(40), card.right - rightPad - textLeft);

                panelTextPaint.setColor(metaColor);
                panelTextPaint.setTextSize(panelDp(10.5f));
                panelTextPaint.setTextAlign(Paint.Align.LEFT);
                String meta = item.appName + " · " + formatNotifTime(item.postTime);
                canvas.drawText(TextUtils.ellipsize(meta, panelTextPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
                        textLeft, card.top + panelDp(17), panelTextPaint);

                panelTextPaint.setColor(t.textPrimary);
                panelTextPaint.setTextSize(panelDp(12.5f));
                canvas.drawText(TextUtils.ellipsize(item.title, panelTextPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
                        textLeft, card.top + panelDp(34), panelTextPaint);

                if (!item.text.isEmpty()) {
                    panelTextPaint.setColor(t.textSecondary);
                    panelTextPaint.setTextSize(panelDp(11f));
                    canvas.drawText(TextUtils.ellipsize(item.text, panelTextPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
                            textLeft, card.top + panelDp(51), panelTextPaint);
                }

                if (item.clearable) {
                    RectF closeRect = layout.notifCloseRects.get(i);
                    boolean pressClose = panelPointerDown && panelPressedControl == PANEL_NOTIF_CLEAR_BASE + i;
                    panelTextPaint.setColor(pressClose ? t.softRedText : metaColor);
                    panelTextPaint.setTextSize(panelDp(14f));
                    panelTextPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("×", closeRect.centerX(), closeRect.centerY() + panelDp(4.5f), panelTextPaint);
                }
            }
            canvas.restoreToCount(save);
        }

        private void previewTileSwap(float x, float y) {
            QuickPanelLayout layout = new QuickPanelLayout();
            if (!layout.tilesArea.contains(x, y)) {
                returningTileId = null;
                return;
            }
            int targetIndex = -1;
            int sourceIndex = -1;
            for (int i = 0; i < layout.tiles.size(); i++) {
                String id = layout.tiles.get(i).id;
                if (id.equals(panelTileDragId)) sourceIndex = i;
                else if (layout.tileRects.get(i).contains(x, y) && quickTileManager.isEnabled(id)) {
                    targetIndex = i;
                }
            }
            if (sourceIndex < 0 || targetIndex < 0) {
                returningTileId = null;
                return;
            }
            String targetId = layout.tiles.get(targetIndex).id;
            if (targetId.equals(returningTileId)) return;
            RectF from = layout.tileRects.get(targetIndex);
            RectF to = layout.tileRects.get(sourceIndex);
            returningTileId = targetId;
            landedTileId = panelTileDragId;
            tileSwapStart = android.os.SystemClock.uptimeMillis();
            tileSwapOffsetX = from.left - to.left;
            tileSwapOffsetY = from.top - to.top;
        }

        private void drawQuickTilesGrid(Canvas canvas, SmartisanPalette t, QuickPanelLayout layout) {
            int save = canvas.save();
            canvas.clipRect(layout.tilesArea);
            float progress = (android.os.SystemClock.uptimeMillis() - tileSwapStart)
                    / (float) TILE_SWAP_ANIMATION_MS;
            if (!quickPanelEditMode || (!panelTileDragging && progress >= 1f)) returningTileId = null;
            int returningIndex = -1;
            RectF landedRect = null;
            for (int i = 0; i < layout.tiles.size(); i++) {
                RectF rect = layout.tileRects.get(i);
                QuickTileManager.TileSpec spec = layout.tiles.get(i);
                if (spec.id.equals(returningTileId)) {
                    returningIndex = i;
                    continue;
                }
                if (returningTileId != null && spec.id.equals(landedTileId)) landedRect = rect;
                if (!RectF.intersects(rect, layout.tilesArea)) continue;
                if (quickPanelEditMode && panelTileDragging && spec.id.equals(panelTileDragId)) continue;
                boolean pressed = panelPointerDown && panelPressedControl == PANEL_TILE_BASE + i;
                drawQuickTile(canvas, t, spec, rect, pressed);
            }
            if (returningIndex >= 0) {
                float remaining = Math.max(0f, 1f - progress);
                float offset = remaining * remaining * remaining;
                RectF rect = new RectF(panelTileDragging && landedRect != null
                        ? landedRect : layout.tileRects.get(returningIndex));
                rect.offset(tileSwapOffsetX * offset, tileSwapOffsetY * offset);
                // Keep the glass tile under the pointer readable as the displaced tile leaves.
                if (!panelTileDragging && landedRect != null) canvas.clipOutRect(landedRect);
                drawQuickTile(canvas, t, layout.tiles.get(returningIndex), rect, false);
                if (remaining > 0f) postInvalidateOnAnimation();
            }
            canvas.restoreToCount(save);
        }

        private void drawDraggedQuickTile(Canvas canvas, SmartisanPalette t, QuickPanelLayout layout) {
            if (!panelTileDragging || !quickPanelEditMode) return;
            for (int i = 0; i < layout.tiles.size(); i++) {
                QuickTileManager.TileSpec spec = layout.tiles.get(i);
                if (!spec.id.equals(panelTileDragId)) continue;
                RectF rect = new RectF(layout.tileRects.get(i));
                rect.offset(virtualPointerX - panelDownX, virtualPointerY - panelDownY);
                drawQuickTile(canvas, t, spec, rect, true);
                return;
            }
        }

        private void drawQuickTile(Canvas canvas, SmartisanPalette t, QuickTileManager.TileSpec spec,
                RectF rect, boolean pressed) {
            float radius = panelDp(t.glass ? 11 : 9);
            float iconSize = panelDp(18);
            boolean enabled = quickTileManager != null && quickTileManager.isEnabled(spec.id);
            boolean active = quickPanelEditMode ? enabled : isQuickTileActive(spec.id);
            int topC;
            int botC;
            int borderC;
            int fgColor;
            if (active) {
                topC = pressed ? t.btnPressedTop : t.accentBlueSoftBg;
                botC = pressed ? t.btnPressedBottom : t.accentBlueSoftBg;
                borderC = t.accentBlueSoftBorder;
                fgColor = t.accentBlueText;
            } else {
                topC = pressed ? t.btnPressedTop : t.btnTop;
                botC = pressed ? t.btnPressedBottom : t.btnBottom;
                borderC = pressed ? t.btnPressedBorder : t.btnBorder;
                fgColor = quickPanelEditMode ? t.textSecondary : t.textPrimary;
            }
            drawPanelCard(canvas, t, rect, radius, topC, botC, borderC, t.btnShadow, active, pressed);

            int iconRes = spec.iconRes;
            String labelText = quickPanelEditMode && !enabled ? "+ " + spec.label : spec.label;
            if (!quickPanelEditMode && QuickTileManager.ID_MUTE.equals(spec.id)) {
                switch (quickTileManager.ringerMode()) {
                    case AudioManager.RINGER_MODE_NORMAL:
                        labelText = "响铃";
                        iconRes = R.drawable.ic_qs_ring;
                        break;
                    case AudioManager.RINGER_MODE_VIBRATE:
                        labelText = "振动";
                        iconRes = R.drawable.ic_qs_vibrate;
                        break;
                    case AudioManager.RINGER_MODE_SILENT:
                        labelText = "静音";
                        break;
                    default:
                        break;
                }
            } else if (QuickTileManager.ID_INPUT_MODE.equals(spec.id)) {
                boolean touchMode = inputSettingsPackage() == null || isTouchMode(inputSettingsPackage());
                iconRes = touchMode ? R.drawable.ic_touch_app : R.drawable.ic_input_mouse;
            }
            float iconCenterY = rect.top + panelDp(18);
            drawPanelVectorIcon(canvas, iconRes, rect.centerX(), iconCenterY, iconSize, fgColor);

            panelTextPaint.setColor(fgColor);
            panelTextPaint.setTextSize(panelDp(10.5f));
            panelTextPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(TextUtils.ellipsize(labelText, panelTextPaint,
                            Math.max(panelDp(24), rect.width() - panelDp(8)), TextUtils.TruncateAt.END).toString(),
                    rect.centerX(), iconCenterY + panelDp(19), panelTextPaint);

        }

        private void drawQuickAppsGrid(Canvas canvas, SmartisanPalette t, QuickPanelLayout layout) {
            int save = canvas.save();
            canvas.clipRect(layout.appsArea);
            float iconSize = panelDp(28);
            for (int i = 0; i < layout.apps.size(); i++) {
                RectF rect = layout.appRects.get(i);
                if (rect.bottom < layout.appsArea.top || rect.top > layout.appsArea.bottom) continue;
                boolean pressedTile = panelPointerDown && panelPressedControl == PANEL_APP_BASE + i;
                int tileTopColor = pressedTile ? t.btnPressedTop
                        : (t.glass ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0xa8ffffff, 0x2affffff, t.darkFactor)
                                : (t.isDark ? t.cardBg : 0xfffafafb));
                int tileBotColor = pressedTile ? t.btnPressedBottom
                        : (t.glass ? LiquidGlassEngine.LiquidGlassParams.lerpColor(0x80f0f5fc, 0x18ffffff, t.darkFactor)
                                : (t.isDark ? 0xff2f3237 : 0xfff4f5f7));
                drawPanelCard(canvas, t, rect, panelDp(t.glass ? 11 : 8),
                        tileTopColor, tileBotColor, t.cardBorder, t.cardShadow, false, pressedTile);

                ResolveInfo app = layout.apps.get(i);
                float iLeft = rect.left + panelDp(10);
                float iTop = rect.top + (rect.height() - iconSize) / 2f;
                try {
                    drawIconOriginal(canvas, launcherIcon(app),
                            iLeft, iTop, iLeft + iconSize, iTop + iconSize);
                } catch (RuntimeException ignored) {}

                panelTextPaint.setColor(t.textPrimary);
                panelTextPaint.setTextSize(panelDp(12.5f));
                panelTextPaint.setTextAlign(Paint.Align.LEFT);
                String label = panelDisplayLabel(app, rect.width() - panelDp(44));
                canvas.drawText(label, rect.left + panelDp(46),
                        rect.centerY() + panelDp(4.5f), panelTextPaint);

                if (favoritePackages.contains(app.activityInfo.packageName)) {
                    panelPaint.setShader(null);
                    panelPaint.setColor(t.accentRedTop);
                    canvas.drawCircle(rect.right - panelDp(9), rect.top + panelDp(9),
                            panelDp(3), panelPaint);
                }
            }
            canvas.restoreToCount(save);
        }

        private void drawPanelVectorIcon(Canvas canvas, int resourceId, float cx, float cy,
                float size, int tintColor) {
            drawPanelVectorIcon(canvas, resourceId, cx, cy, size, size, tintColor);
        }

        private void drawPanelVectorIcon(Canvas canvas, int resourceId, float cx, float cy,
                float width, float height, int tintColor) {
            android.graphics.drawable.Drawable icon = getContext().getDrawable(resourceId);
            if (icon == null) return;
            Drawable tinted = icon.mutate();
            int save = canvas.save();
            int left = Math.round(cx - width / 2f);
            int top = Math.round(cy - height / 2f);
            tinted.setBounds(left, top, Math.round(cx + width / 2f), Math.round(cy + height / 2f));
            tinted.setTint(tintColor);
            tinted.draw(canvas);
            canvas.restoreToCount(save);
        }

        private void showPointer() {
            boolean wasVisible = pointerVisible;
            pointerX = virtualPointerX;
            pointerY = virtualPointerY;
            pointerVisible = true;
            long now = android.os.SystemClock.uptimeMillis();
            if (!wasVisible || now - lastHideRescheduleAt >= 250) {
                handler.removeCallbacks(hidePointer);
                handler.postDelayed(hidePointer, 1800);
                lastHideRescheduleAt = now;
            }
            invalidate();
        }

        private void forwardMouseEvent(MotionEvent source) {
            if (displayService == null || virtualDisplayId < 0 || presentation == null) return;
            if (transitionFramesRemaining > 0) return;
            if (baseWidth <= 0 || baseHeight <= 0) return;
            final int virtualWidth = portraitMode ? baseHeight : baseWidth;
            final int virtualHeight = portraitMode ? baseWidth : baseHeight;
            final MotionEvent mapped = MotionEvent.obtain(source);
            final IDisplayService service = displayService;
            final int displayId = virtualDisplayId;
            virtualInputExecutor.execute(() -> {
                try {
                    if (portraitMode) {
                        float scaleX = virtualWidth / (float) baseWidth;
                        float scaleY = virtualHeight / (float) baseHeight;
                        Matrix transform = new Matrix();
                        transform.setValues(new float[]{
                                0f, -scaleX, baseWidth * scaleX,
                                scaleY, 0f, 0f,
                                0f, 0f, 1f
                        });
                        mapped.transform(transform);
                    }
                    mapped.setLocation(virtualPointerX, virtualPointerY);
                    if (!service.injectInputEvent(mapped, displayId)) {
                        Log.w(TAG, "InputManager rejected mouse event display=" + displayId
                                + " action=" + mapped.getActionMasked() + " x=" + mapped.getX()
                                + " y=" + mapped.getY());
                    }
                } catch (RemoteException | RuntimeException e) {
                    Log.e(TAG, "Unable to forward mouse event to virtual display", e);
                } finally {
                    mapped.recycle();
                }
            });
        }

        private RectF screenshotThumbnailBounds() {
            float width = Math.min(panelDp(264), Math.max(panelDp(180), getWidth() - panelDp(40)));
            float height = panelDp(178);
            float left = panelDp(20);
            float bottom = getHeight() - panelDp(20);
            return new RectF(left, bottom - height, left + width, bottom);
        }

        private RectF screenshotThumbnailCloseBounds(RectF card) {
            float size = panelDp(24);
            float cy = card.bottom - panelDp(19);
            float right = card.right - panelDp(8);
            return new RectF(right - size, cy - size / 2f, right, cy + size / 2f);
        }

        private RectF screenshotExpandedBounds() {
            float minW = Math.min(getWidth() - panelDp(24), panelDp(320));
            float minH = Math.min(getHeight() - panelDp(24), panelDp(320));
            float width = Math.max(minW, Math.min(getWidth() - panelDp(96), panelDp(1040)));
            float height = Math.max(minH, Math.min(getHeight() - panelDp(72), panelDp(740)));
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            return new RectF(cx - width / 2f, cy - height / 2f, cx + width / 2f, cy + height / 2f);
        }

        private RectF screenshotModalCloseBounds(RectF bounds) {
            float size = panelDp(30);
            float right = bounds.right - panelDp(12);
            float cy = bounds.top + panelDp(24);
            return new RectF(right - size, cy - size / 2f, right, cy + size / 2f);
        }

        private RectF screenshotModalDeleteBounds(RectF bounds) {
            float deleteW = panelDp(88);
            float galleryW = panelDp(112);
            float gap = panelDp(12);
            float totalW = deleteW + gap + galleryW;
            float clusterLeft = bounds.centerX() - totalW / 2f;
            float cy = bounds.bottom - panelDp(30);
            float halfH = panelDp(17);
            return new RectF(clusterLeft, cy - halfH, clusterLeft + deleteW, cy + halfH);
        }

        private RectF screenshotModalGalleryBounds(RectF bounds) {
            float deleteW = panelDp(88);
            float galleryW = panelDp(112);
            float gap = panelDp(12);
            float totalW = deleteW + gap + galleryW;
            float clusterLeft = bounds.centerX() - totalW / 2f;
            float cy = bounds.bottom - panelDp(30);
            float halfH = panelDp(17);
            float left = clusterLeft + deleteW + gap;
            return new RectF(left, cy - halfH, left + galleryW, cy + halfH);
        }

        private RectF fitBitmap(RectF bounds, Bitmap bitmap) {
            float scale = Math.min(bounds.width() / bitmap.getWidth(),
                    bounds.height() / bitmap.getHeight());
            float width = bitmap.getWidth() * scale;
            float height = bitmap.getHeight() * scale;
            float left = bounds.centerX() - width / 2f;
            float top = bounds.centerY() - height / 2f;
            return new RectF(left, top, left + width, top + height);
        }

        private int screenshotModalHitAt(float x, float y) {
            RectF bounds = screenshotExpandedBounds();
            if (screenshotModalCloseBounds(bounds).contains(x, y)) return PREVIEW_HIT_MODAL_CLOSE;
            if (screenshotModalDeleteBounds(bounds).contains(x, y)) return PREVIEW_HIT_MODAL_DELETE;
            if (screenshotModalGalleryBounds(bounds).contains(x, y)) return PREVIEW_HIT_MODAL_GALLERY;
            if (!bounds.contains(x, y)) return PREVIEW_HIT_MODAL_BACKDROP;
            return PREVIEW_HIT_NONE;
        }

        private boolean handleScreenshotPreviewTouch(MotionEvent event) {
            if (screenshotPreviewBitmap == null) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_BUTTON_PRESS) {
                if (event.getActionButton() != MotionEvent.BUTTON_PRIMARY) return true;
                action = MotionEvent.ACTION_DOWN;
            } else if (action == MotionEvent.ACTION_BUTTON_RELEASE) {
                if (event.getActionButton() != MotionEvent.BUTTON_PRIMARY) return true;
                action = MotionEvent.ACTION_UP;
            }
            float x = virtualPointerX;
            float y = virtualPointerY;
            if (!screenshotPreviewExpanded) {
                RectF card = screenshotThumbnailBounds();
                if (action == MotionEvent.ACTION_DOWN) {
                    if (!card.contains(x, y)) {
                        screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
                        return false;
                    }
                    screenshotPreviewPressedHit = screenshotThumbnailCloseBounds(card).contains(x, y)
                            ? PREVIEW_HIT_THUMB_CLOSE : PREVIEW_HIT_THUMB_CARD;
                    invalidate();
                    return true;
                }
                if (screenshotPreviewPressedHit == PREVIEW_HIT_NONE) return false;
                if (action == MotionEvent.ACTION_CANCEL) {
                    screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
                    invalidate();
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE) {
                    invalidate();
                    return true;
                }
                if (action == MotionEvent.ACTION_UP) {
                    int hit = screenshotThumbnailCloseBounds(card).contains(x, y)
                            ? PREVIEW_HIT_THUMB_CLOSE
                            : (card.contains(x, y) ? PREVIEW_HIT_THUMB_CARD : PREVIEW_HIT_NONE);
                    int pressed = screenshotPreviewPressedHit;
                    screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
                    if (pressed == PREVIEW_HIT_THUMB_CLOSE && hit == PREVIEW_HIT_THUMB_CLOSE) {
                        dismissScreenshotPreview();
                    } else if (pressed == PREVIEW_HIT_THUMB_CARD && hit == PREVIEW_HIT_THUMB_CARD) {
                        screenshotPreviewExpanded = true;
                        screenshotPreviewHandler.removeCallbacks(hideScreenshotPreview);
                        Log.i(TAG, "screenshot preview expanded");
                    }
                    invalidate();
                    return true;
                }
                return true;
            }

            if (action == MotionEvent.ACTION_DOWN) {
                screenshotPreviewPressedHit = screenshotModalHitAt(x, y);
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                int hit = screenshotModalHitAt(x, y);
                int pressed = screenshotPreviewPressedHit;
                screenshotPreviewPressedHit = PREVIEW_HIT_NONE;
                if (hit == pressed) {
                    if (hit == PREVIEW_HIT_MODAL_DELETE) {
                        Uri uri = screenshotPreviewUri;
                        if (uri != null) {
                            try { getContentResolver().delete(uri, null, null); } catch (RuntimeException ignored) { }
                        }
                        dismissScreenshotPreview();
                    } else if (hit == PREVIEW_HIT_MODAL_GALLERY) {
                        openScreenshotInGallery();
                    } else if (hit == PREVIEW_HIT_MODAL_CLOSE || hit == PREVIEW_HIT_MODAL_BACKDROP) {
                        dismissScreenshotPreview();
                    }
                }
                invalidate();
                return true;
            }
            return true;
        }

        private void drawCloseCross(Canvas canvas, float cx, float cy, float arm, float strokePx, int color) {
            panelPaint.setShader(null);
            panelPaint.setColor(color);
            panelPaint.setStyle(Paint.Style.STROKE);
            panelPaint.setStrokeCap(Paint.Cap.ROUND);
            panelPaint.setStrokeWidth(strokePx);
            canvas.drawLine(cx - arm, cy - arm, cx + arm, cy + arm, panelPaint);
            canvas.drawLine(cx + arm, cy - arm, cx - arm, cy + arm, panelPaint);
            panelPaint.setStyle(Paint.Style.FILL);
        }

        private void drawScreenshotPreview(Canvas canvas) {
            Bitmap bitmap = screenshotPreviewBitmap;
            if (bitmap == null || bitmap.isRecycled()) return;
            float oneDp = Math.max(1f, panelDp(1));
            previewBackdropRect.set(0f, 0f, getWidth(), getHeight());
            if (screenshotPreviewExpanded) {
                SmartisanPalette t = theme != null ? theme : SmartisanPalette.of(false);
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.FILL);
                panelPaint.setColor(t.glass
                        ? (t.isDark ? 0x88060910 : 0x480c1424)
                        : (t.isDark ? 0x990c0e12 : 0x6616181d));
                canvas.drawRect(0f, 0f, getWidth(), getHeight(), panelPaint);

                RectF bounds = screenshotExpandedBounds();
                float cardRx = panelDp(t.glass ? 16 : 12);
                float headerH = panelDp(48);
                float footerH = panelDp(60);
                drawSoftCardShadow(canvas, bounds, cardRx, t.isDark);

                if (t.glass) {
                    previewGlassNode.draw(
                            canvas, bitmap, previewBackdropRect,
                            bounds.left, bounds.top, bounds.right, bounds.bottom,
                            LiquidGlassEngine.uniformShaderRadii(cardRx),
                            LiquidGlassEngine.LiquidGlassParams.floatingCard(t.isDark, true, t.clearGlass),
                            oneDp, pointerX, pointerY, pointerVisible && forwarding);
                } else {
                    statusClipPath.reset();
                    statusClipPath.addRoundRect(bounds, cardRx, cardRx, Path.Direction.CW);
                    canvas.save();
                    canvas.clipPath(statusClipPath);
                    panelPaint.setShader(null);
                    panelPaint.setStyle(Paint.Style.FILL);
                    panelPaint.setColor(t.pageBg);
                    canvas.drawRect(bounds, panelPaint);
                    drawSmartisanRect(canvas, bounds.left, bounds.top, bounds.right, bounds.top + headerH, 0f,
                            t.titleBarTop, t.titleBarBottom, 0, 0);
                    drawSmartisanRect(canvas, bounds.left, bounds.bottom - footerH, bounds.right, bounds.bottom, 0f,
                            t.titleBarTop, t.titleBarBottom, 0, 0);
                    canvas.restore();
                    panelPaint.setShader(null);
                    panelPaint.setStyle(Paint.Style.STROKE);
                    panelPaint.setStrokeWidth(oneDp);
                    panelPaint.setColor(t.cardBorder);
                    canvas.drawRoundRect(bounds, cardRx, cardRx, panelPaint);
                    panelPaint.setStyle(Paint.Style.FILL);
                }

                // Modal header: title + resolution + close button
                float divInset = t.glass ? panelDp(14) : oneDp;
                panelPaint.setShader(null);
                panelPaint.setColor(t.divider);
                canvas.drawRect(bounds.left + divInset, bounds.top + headerH - oneDp,
                        bounds.right - divInset, bounds.top + headerH, panelPaint);
                canvas.drawRect(bounds.left + divInset, bounds.bottom - footerH,
                        bounds.right - divInset, bounds.bottom - footerH + oneDp, panelPaint);

                panelTextPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                panelTextPaint.setColor(t.textPrimary);
                panelTextPaint.setTextSize(panelDp(14.5f));
                panelTextPaint.setTextAlign(Paint.Align.LEFT);
                Paint.FontMetrics hm = panelTextPaint.getFontMetrics();
                float headerCy = bounds.top + headerH / 2f;
                float headerBase = headerCy - (hm.ascent + hm.descent) / 2f;
                String modalTitle = "截图预览";
                canvas.drawText(modalTitle, bounds.left + panelDp(16), headerBase, panelTextPaint);
                float titleW = panelTextPaint.measureText(modalTitle);

                panelTextPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                panelTextPaint.setColor(t.clearGlass ? t.textSecondary : t.textMuted);
                panelTextPaint.setTextSize(panelDp(11.5f));
                canvas.drawText(bitmap.getWidth() + " × " + bitmap.getHeight(),
                        bounds.left + panelDp(16) + titleW + panelDp(10), headerBase, panelTextPaint);

                RectF closeRect = screenshotModalCloseBounds(bounds);
                boolean pressClose = screenshotPreviewPressedHit == PREVIEW_HIT_MODAL_CLOSE
                        && closeRect.contains(virtualPointerX, virtualPointerY);
                if (t.glass) {
                    float cr = closeRect.width() / 2f;
                    if (t.clearGlass) {
                        drawSheetMark(canvas, t, closeRect, cr, false, pressClose);
                    } else {
                        drawGlassControlRect(canvas, t, closeRect.left, closeRect.top,
                                closeRect.right, closeRect.bottom, cr,
                                pressClose ? t.btnPressedTop : t.btnTop,
                                pressClose ? t.btnPressedBottom : t.btnBottom,
                                pressClose ? t.btnPressedBorder : t.btnBorder);
                    }
                    drawCloseCross(canvas, closeRect.centerX(), closeRect.centerY(),
                            panelDp(5.2f), Math.max(1.5f, panelDp(1.7f)), t.textPrimary);
                } else {
                    int iconColor = t.titleBarIcon;
                    if (pressClose) {
                        int normalA = (iconColor >>> 24) & 0xff;
                        iconColor = (iconColor & 0x00ffffff) | (Math.max(48, Math.round(normalA * 0.55f)) << 24);
                    }
                    drawCloseCross(canvas, closeRect.centerX(), closeRect.centerY(),
                            panelDp(5.6f), Math.max(1.6f, panelDp(1.8f)), iconColor);
                }

                // Image preview stage
                RectF stageBounds = new RectF(bounds.left + panelDp(16), bounds.top + headerH + panelDp(12),
                        bounds.right - panelDp(16), bounds.bottom - footerH - panelDp(12));
                RectF imageBounds = fitBitmap(stageBounds, bitmap);
                float imgRx = panelDp(8);
                drawSoftCardShadow(canvas, imageBounds, imgRx, t.isDark);
                canvas.save();
                statusClipPath.reset();
                statusClipPath.addRoundRect(imageBounds, imgRx, imgRx, Path.Direction.CW);
                canvas.clipPath(statusClipPath);
                canvas.drawBitmap(bitmap, null, imageBounds, screenshotImagePaint);
                canvas.restore();
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.STROKE);
                panelPaint.setStrokeWidth(oneDp);
                panelPaint.setColor(t.isDark ? 0x26ffffff : 0x1e000000);
                canvas.drawRoundRect(imageBounds, imgRx, imgRx, panelPaint);
                panelPaint.setStyle(Paint.Style.FILL);

                // Bottom footer centered compact button cluster
                RectF deleteRect = screenshotModalDeleteBounds(bounds);
                RectF galleryRect = screenshotModalGalleryBounds(bounds);
                boolean pressDelete = screenshotPreviewPressedHit == PREVIEW_HIT_MODAL_DELETE
                        && deleteRect.contains(virtualPointerX, virtualPointerY);
                boolean pressGallery = screenshotPreviewPressedHit == PREVIEW_HIT_MODAL_GALLERY
                        && galleryRect.contains(virtualPointerX, virtualPointerY);
                float actionRx = panelDp(t.glass ? 10 : 7);

                if (t.clearGlass) {
                    drawSheetMark(canvas, t, deleteRect, actionRx, false, pressDelete);
                    drawSheetMark(canvas, t, galleryRect, actionRx, true, pressGallery);
                } else if (t.glass) {
                    drawGlassControlRect(canvas, t, deleteRect.left, deleteRect.top,
                            deleteRect.right, deleteRect.bottom, actionRx,
                            pressDelete ? t.softRedPressedTop : t.softRedTop,
                            pressDelete ? t.softRedPressedBottom : t.softRedBottom,
                            t.softRedBorder);
                    drawGlassControlRect(canvas, t, galleryRect.left, galleryRect.top,
                            galleryRect.right, galleryRect.bottom, actionRx,
                            pressGallery ? t.btnPressedTop : t.accentBlueSoftBg,
                            pressGallery ? t.btnPressedBottom : t.accentBlueSoftBg,
                            t.accentBlueSoftBorder);
                } else {
                    drawSmartisanRect(canvas, deleteRect.left, deleteRect.top,
                            deleteRect.right, deleteRect.bottom, actionRx,
                            pressDelete ? t.softRedPressedTop : t.softRedTop,
                            pressDelete ? t.softRedPressedBottom : t.softRedBottom,
                            t.softRedBorder, t.btnShadow);
                    drawSmartisanRect(canvas, galleryRect.left, galleryRect.top,
                            galleryRect.right, galleryRect.bottom, actionRx,
                            pressGallery ? t.btnPressedTop : t.btnTop,
                            pressGallery ? t.btnPressedBottom : t.btnBottom,
                            pressGallery ? t.btnPressedBorder : t.btnBorder, t.btnShadow);
                }

                panelTextPaint.setTextSize(panelDp(13));
                panelTextPaint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics bm = panelTextPaint.getFontMetrics();
                float btnTextBase = deleteRect.centerY() - (bm.ascent + bm.descent) / 2f;
                panelTextPaint.setColor(t.softRedText);
                canvas.drawText("删除", deleteRect.centerX(), btnTextBase, panelTextPaint);
                panelTextPaint.setColor(t.glass ? t.accentBlueText : t.textPrimary);
                canvas.drawText("图库打开", galleryRect.centerX(), btnTextBase, panelTextPaint);

                if (screenshotPreviewMessage != null) {
                    panelTextPaint.setTextSize(panelDp(12.5f));
                    panelTextPaint.setTextAlign(Paint.Align.CENTER);
                    float msgW = Math.min(bounds.width() - panelDp(32),
                            panelTextPaint.measureText(screenshotPreviewMessage) + panelDp(32));
                    float msgH = panelDp(36);
                    float msgCy = bounds.bottom - footerH - panelDp(30);
                    RectF msgRect = new RectF(bounds.centerX() - msgW / 2f, msgCy - msgH / 2f,
                            bounds.centerX() + msgW / 2f, msgCy + msgH / 2f);
                    float msgRx = msgH / 2f;
                    drawSoftCardShadow(canvas, msgRect, msgRx, t.isDark);
                    if (t.clearGlass) {
                        drawClearPopup(canvas, t, msgRect, msgRx);
                    } else if (t.glass) {
                        drawGlassControlRect(canvas, t, msgRect.left, msgRect.top,
                                msgRect.right, msgRect.bottom, msgRx,
                                t.isDark ? 0xd818202c : 0xe8ffffff,
                                t.isDark ? 0xcc111722 : 0xdaf2f6fc,
                                t.cardBorder);
                    } else {
                        drawSmartisanRect(canvas, msgRect.left, msgRect.top,
                                msgRect.right, msgRect.bottom, msgRx,
                                t.cardBg, t.cardBg, t.cardBorder, t.cardShadow);
                    }
                    Paint.FontMetrics mm = panelTextPaint.getFontMetrics();
                    panelTextPaint.setColor(t.textPrimary);
                    canvas.drawText(screenshotPreviewMessage, msgRect.centerX(),
                            msgRect.centerY() - (mm.ascent + mm.descent) / 2f, panelTextPaint);
                }
            } else {
                RectF card = screenshotThumbnailBounds();
                SmartisanPalette ct = previewThemeForRegion(bitmap, card);
                float cardRx = panelDp(ct.glass ? 14 : 10);
                drawSoftCardShadow(canvas, card, cardRx, ct.isDark);
                if (ct.glass) {
                    previewGlassNode.draw(
                            canvas, bitmap, previewBackdropRect,
                            card.left, card.top, card.right, card.bottom,
                            LiquidGlassEngine.uniformShaderRadii(cardRx),
                            LiquidGlassEngine.LiquidGlassParams.floatingCard(ct.isDark, false, ct.clearGlass),
                            oneDp, pointerX, pointerY, pointerVisible && forwarding);
                } else {
                    drawSmartisanRect(canvas, card.left, card.top, card.right, card.bottom, cardRx,
                            ct.cardBg, ct.isDark ? 0xff2f3237 : 0xfffafafb, ct.cardBorder, ct.cardShadow);
                }

                RectF imageBounds = fitBitmap(new RectF(card.left + panelDp(8), card.top + panelDp(8),
                        card.right - panelDp(8), card.bottom - panelDp(38)), bitmap);
                float imgRx = panelDp(8);
                canvas.save();
                statusClipPath.reset();
                statusClipPath.addRoundRect(imageBounds, imgRx, imgRx, Path.Direction.CW);
                canvas.clipPath(statusClipPath);
                canvas.drawBitmap(bitmap, null, imageBounds, screenshotImagePaint);
                canvas.restore();
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.STROKE);
                panelPaint.setStrokeWidth(oneDp);
                panelPaint.setColor(ct.isDark ? 0x24ffffff : 0x1c000000);
                canvas.drawRoundRect(imageBounds, imgRx, imgRx, panelPaint);
                panelPaint.setStyle(Paint.Style.FILL);

                float barCy = card.bottom - panelDp(19);
                float dotX = card.left + panelDp(14);
                panelPaint.setColor(ct.isDark ? 0xff4ade80 : 0xff1f9d55);
                canvas.drawCircle(dotX, barCy, panelDp(3.5f), panelPaint);

                panelTextPaint.setColor(ct.textPrimary);
                panelTextPaint.setTextSize(panelDp(12));
                panelTextPaint.setTextAlign(Paint.Align.LEFT);
                Paint.FontMetrics tm = panelTextPaint.getFontMetrics();
                applyGlassTextHalo(ct.glass, ct.isDark);
                canvas.drawText("已保存 · 点击预览", dotX + panelDp(8),
                        barCy - (tm.ascent + tm.descent) / 2f, panelTextPaint);
                panelTextPaint.clearShadowLayer();

                RectF closeRect = screenshotThumbnailCloseBounds(card);
                boolean pressClose = screenshotPreviewPressedHit == PREVIEW_HIT_THUMB_CLOSE
                        && closeRect.contains(virtualPointerX, virtualPointerY);
                if (ct.glass) {
                    float cr = closeRect.width() / 2f;
                    if (ct.clearGlass) {
                        drawSheetMark(canvas, ct, closeRect, cr, false, pressClose);
                    } else {
                        drawGlassControlRect(canvas, ct, closeRect.left, closeRect.top,
                                closeRect.right, closeRect.bottom, cr,
                                pressClose ? ct.btnPressedTop : ct.btnTop,
                                pressClose ? ct.btnPressedBottom : ct.btnBottom,
                                pressClose ? ct.btnPressedBorder : ct.btnBorder);
                    }
                    drawCloseCross(canvas, closeRect.centerX(), closeRect.centerY(),
                            panelDp(4.2f), Math.max(1.3f, panelDp(1.5f)), ct.textSecondary);
                } else {
                    int iconColor = ct.textSecondary;
                    if (pressClose) {
                        int normalA = (iconColor >>> 24) & 0xff;
                        iconColor = (iconColor & 0x00ffffff) | (Math.max(48, Math.round(normalA * 0.55f)) << 24);
                    }
                    drawCloseCross(canvas, closeRect.centerX(), closeRect.centerY(),
                            panelDp(4.4f), Math.max(1.4f, panelDp(1.5f)), iconColor);
                }
            }
        }

        private RectF splitPickerBounds() {
            if (portraitMode) {
                float divider = getHeight() * splitRatio;
                return splitPickerFirst ? new RectF(0, 0, getWidth(), divider)
                        : new RectF(0, divider, getWidth(), getHeight());
            }
            float divider = getWidth() * splitRatio;
            return splitPickerFirst ? new RectF(0, 0, divider, getHeight())
                    : new RectF(divider, 0, getWidth(), getHeight());
        }

        private boolean overSplitPicker() {
            return splitPickerBounds().contains(virtualPointerX, virtualPointerY);
        }

        private ArrayList<ResolveInfo> splitPickerApps() {
            if (splitPickerCache != null) return splitPickerCache;
            java.util.LinkedHashMap<String, ResolveInfo> ordered = new java.util.LinkedHashMap<>();
            // Apps the user opened on BoxScreen belong at the top of this picker.
            for (String pkg : recentAppPackages) {
                ResolveInfo app = launcherByPackage.get(pkg);
                if (app != null) ordered.put(pkg, app);
            }
            for (ResolveInfo app : quickPanelApps()) ordered.putIfAbsent(app.activityInfo.packageName, app);
            ArrayList<ResolveInfo> others = new ArrayList<>(launcherByPackage.values());
            others.sort((a, b) -> launcherLabel(a).compareToIgnoreCase(launcherLabel(b)));
            for (ResolveInfo app : others) {
                int flags = app.activityInfo.applicationInfo.flags;
                if (!showSystemApps && (flags & (android.content.pm.ApplicationInfo.FLAG_SYSTEM
                        | android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) continue;
                ordered.putIfAbsent(app.activityInfo.packageName, app);
            }
            ordered.remove(getPackageName());
            ordered.remove(currentVirtualPackage);
            ordered.remove(splitFirstPackage);
            ordered.remove(splitSecondPackage);
            ordered.remove("com.netease.uuremote");
            splitPickerCache = new ArrayList<>(ordered.values());
            return splitPickerCache;
        }

        private int splitPickerColumns() {
            return Math.max(1, (int) (splitPickerBounds().width() / panelDp(88)));
        }

        private boolean handleSplitTouch(MotionEvent event) {
            if (!splitActive) return false;
            int action = event.getActionMasked();
            float axis = portraitMode ? virtualPointerY : virtualPointerX;
            float extent = portraitMode ? getHeight() : getWidth();
            if (splitChoosing) {
                if (action == MotionEvent.ACTION_DOWN) splitPickerPressed = overSplitPicker();
                if (!splitPickerPressed) return false;
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    splitPickerPressed = false;
                    if (action == MotionEvent.ACTION_UP && overSplitPicker()) {
                        RectF area = splitPickerBounds();
                        int columns = splitPickerColumns();
                        int col = (int) ((virtualPointerX - area.left) / (area.width() / columns));
                        int row = (int) Math.floor((virtualPointerY - area.top - panelDp(52)) / panelDp(74));
                        ArrayList<ResolveInfo> apps = splitPickerApps();
                        int index = splitPickerOffset + row * columns + col;
                        if (row >= 0 && col >= 0 && col < columns && index < apps.size()) updateSplit(apps.get(index));
                    }
                }
                return true;
            }
            // The visible handle is the only hit target; the rest of the divider keeps forwarding
            // input to the app. Once grabbed, splitDrag captures the gesture through release.
            if (action == MotionEvent.ACTION_DOWN) {
                // Only the press decides whether this gesture is a handle drag. Once the drag
                // is running the pointer is deliberately far from the old divider, so the
                // remaining MOVE/UP events must not be re-tested against it.
                boolean nearHandle = isInsideSplitHandle(virtualPointerX, virtualPointerY,
                        splitRatio * extent);
                splitDrag = nearHandle;
                splitDownAxis = axis;
                splitKillLongPressTriggered = false;
                if (nearHandle && !splitKillMenuVisible) {
                    handler.postDelayed(splitKillLongPress, 500);
                }
            }
            if (!splitDrag) return false;
            if (action == MotionEvent.ACTION_MOVE) {
                if (Math.abs(axis - splitDownAxis) > panelDp(6)) {
                    handler.removeCallbacks(splitKillLongPress);
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                splitDrag = false;
                handler.removeCallbacks(splitKillLongPress);
                if (splitKillLongPressTriggered) {
                    splitKillLongPressTriggered = false;
                    invalidate();
                    return true;
                }
                if (action == MotionEvent.ACTION_UP) {
                    boolean swap = Math.abs(axis - splitDownAxis) < panelDp(4);
                    float ratio = swap ? splitRatio : SplitGeometry.clamp(axis / extent, getWidth(), getHeight());
                    if (swap || Math.abs(ratio - splitRatio) * extent >= 1f) {
                        changeSplitLayout(ratio, swap);
                    }
                }
            }
            invalidate();
            return true;
        }

        private void changeSplitLayout(float ratio, boolean swap) {
            if (splitLayoutChanging || displayService == null) {
                return;
            }
            splitLayoutChanging = true;
            handler.removeCallbacks(splitLayoutWatchdog);
            handler.postDelayed(splitLayoutWatchdog, 1500);
            IDisplayService service = displayService;
            int targetDisplay = virtualDisplayId;
            Runnable apply = () -> applySplitLayout(service, targetDisplay, ratio, swap);
            View output = outputSurface;
            if (!swap || !isOutputAvailable(output) || getWidth() < 1 || getHeight() < 1) {
                apply.run();
                return;
            }
            Bitmap previous = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            Surface source = captureSurface(output);
            try {
                PixelCopy.request(source, previous, result -> {
                    releaseOutputSurface(output, source);
                    if (result == PixelCopy.SUCCESS && splitActive && mousePointerView == this
                            && outputSurface == output && virtualDisplayId == targetDisplay) {
                        splitPreviousFrame = previous;
                        invalidate();
                        postOnAnimation(apply);
                    } else {
                        previous.recycle();
                        apply.run();
                    }
                }, handler);
            } catch (RuntimeException e) {
                releaseOutputSurface(output, source);
                previous.recycle();
                apply.run();
            }
        }

        private void applySplitLayout(IDisplayService service, int targetDisplay, float ratio, boolean swap) {
            if (!splitActive || mousePointerView != this || virtualDisplayId != targetDisplay
                    || displayService != service) {
                finishSplitLayoutChange();
                return;
            }
            new Thread(() -> {
                Exception failure = null;
                try {
                    service.adjustSplit(ratio, swap);
                } catch (Exception e) {
                    failure = e;
                }
                Exception result = failure;
                if (result != null) Log.w(TAG, "adjustSplit failed", result);
                handler.post(() -> {
                    if (mousePointerView != this || virtualDisplayId != targetDisplay
                            || displayService != service || !splitActive || result != null) {
                        if (result != null) status("分屏调整失败：" + result.getMessage());
                        finishSplitLayoutChange();
                        return;
                    }
                    splitRatio = ratio;
                    if (swap) splitLastFirst = !splitLastFirst;
                    refreshSplitState();
                    if (swap) invalidateRecentTasks();
                    refreshVirtualDisplayLayout(swap ? "swap split panes" : "resize split panes", () -> {
                        if (splitPreviousFrame == null) {
                            finishSplitLayoutChange();
                        } else {
                            splitFreshFrames = 2;
                            handler.postDelayed(splitFrameTimeout, 220);
                        }
                    });
                    invalidate();
                });
            }, "boxscreen-split-layout").start();
        }

        private void onSplitOutputFrame() {
            if (splitFreshFrames > 0 && --splitFreshFrames == 0) finishSplitLayoutChange();
        }

        private void finishSplitLayoutChange() {
            handler.removeCallbacks(splitFrameTimeout);
            splitFreshFrames = 0;
            splitLayoutChanging = false;
            // Drop the reference; the renderer may still hold the bitmap from the last frame.
            splitPreviousFrame = null;
            invalidate();
        }

        @Override
        protected void onDetachedFromWindow() {
            handler.removeCallbacks(delayedRecentTaskRefresh);
            handler.removeCallbacks(flushRetiringBackdropFrames);
            clearGlassBackdrop();
            closeAllRetiringBackdropFrames();
            finishSplitLayoutChange();
            super.onDetachedFromWindow();
        }

        /**
         * One cluster of three actions per pane, placed on that pane's own side of the divider:
         * left/right of the vertical divider in landscape, above/below the horizontal divider in
         * portrait. Keeping each cluster clear of the divider stops the buttons from sitting on
         * the black split line.
         */
        private RectF[] splitKillClusters() {
            float gap = panelDp(18);
            float height = panelDp(46);
            float maxWidth = panelDp(204);
            float extent = portraitMode ? getHeight() : getWidth();
            float divider = Math.round(splitRatio * extent);
            RectF first;
            RectF second;
            if (portraitMode) {
                float width = Math.min(maxWidth, getWidth() - panelDp(16));
                float cx = splitHandleAlong();
                float topY = Math.max(panelDp(8), divider - gap - height);
                float bottomY = Math.min(getHeight() - height - panelDp(8), divider + gap);
                first = new RectF(cx - width / 2f, topY, cx + width / 2f, topY + height);
                second = new RectF(cx - width / 2f, bottomY, cx + width / 2f, bottomY + height);
            } else {
                float cy = splitHandleAlong();
                float available = Math.min(divider - gap - panelDp(8),
                        getWidth() - (divider + gap) - panelDp(8));
                float width = Math.min(maxWidth, Math.max(panelDp(120), available));
                float leftStart = Math.max(panelDp(8), divider - gap - width);
                float rightStart = divider + gap;
                first = new RectF(leftStart, cy - height / 2f, leftStart + width, cy + height / 2f);
                second = new RectF(rightStart, cy - height / 2f, rightStart + width, cy + height / 2f);
            }
            return new RectF[]{first, second};
        }

        private void drawSplitKillMenu(Canvas canvas) {
            SmartisanPalette t = activePanelTheme();
            RectF[] clusters = splitKillClusters();
            panelTextPaint.setTextAlign(Paint.Align.CENTER);
            float oneDp = Math.max(1f, panelDp(1));
            float clusterRx = panelDp(t.glass ? 13 : 10);
            for (int side = 0; side < 2; side++) {
                RectF cluster = clusters[side];
                // getSplitPackages() already returns visual order: 0 = left/top pane.
                String packageName = side == 0 ? splitFirstPackage : splitSecondPackage;
                drawSoftCardShadow(canvas, cluster, clusterRx, t.darkFactor);

                if (t.clearGlass) {
                    drawClearPopup(canvas, t, cluster, clusterRx);
                } else if (t.glass) {
                    drawGlassControlRect(canvas, t, cluster.left, cluster.top, cluster.right, cluster.bottom,
                            clusterRx,
                            LiquidGlassEngine.LiquidGlassParams.lerpColor(0xdcffffff, 0xbc18202c, t.darkFactor),
                            LiquidGlassEngine.LiquidGlassParams.lerpColor(0xc4f2f6fc, 0xaa111722, t.darkFactor),
                            LiquidGlassEngine.LiquidGlassParams.lerpColor(0x1e000000, 0x3c000000, t.darkFactor));
                } else {
                    drawSmartisanRect(canvas, cluster.left, cluster.top, cluster.right, cluster.bottom,
                            clusterRx, t.btnTop, t.btnBottom, t.btnBorder, 0);
                }
                float cellWidth = cluster.width() / 3f;
                for (int col = 1; col < 3; col++) {
                    float sepX = cluster.left + col * cellWidth;
                    panelPaint.setShader(null);
                    panelPaint.setColor(t.divider);
                    canvas.drawRect(sepX, cluster.top + panelDp(8),
                            sepX + oneDp, cluster.bottom - panelDp(8), panelPaint);
                }
                for (int col = 0; col < 3; col++) {
                    int index = side * 3 + col;
                    boolean enabled = packageName != null;
                    float cellLeft = cluster.left + col * cellWidth;
                    if (splitKillMenuPressed == index && enabled) {
                        if (t.clearGlass) {
                            panelRect.set(cellLeft + panelDp(3), cluster.top + panelDp(3),
                                    cellLeft + cellWidth - panelDp(3), cluster.bottom - panelDp(3));
                            drawSheetMark(canvas, t, panelRect, panelDp(10), false, true);
                        } else if (t.glass) {
                            drawGlassControlRect(canvas, t, cellLeft + panelDp(3), cluster.top + panelDp(3),
                                    cellLeft + cellWidth - panelDp(3), cluster.bottom - panelDp(3),
                                    panelDp(10), t.btnPressedTop, t.btnPressedBottom, t.btnPressedBorder);
                        } else {
                            drawSmartisanRect(canvas, cellLeft + panelDp(3), cluster.top + panelDp(3),
                                    cellLeft + cellWidth - panelDp(3), cluster.bottom - panelDp(3),
                                    panelDp(8), t.btnPressedTop, t.btnPressedBottom, t.btnPressedBorder, 0);
                        }
                    }
                    float cx = cellLeft + cellWidth / 2f;
                    float cy = cluster.centerY();
                    float half = panelDp(7.5f);
                    panelPaint.setStyle(Paint.Style.STROKE);
                    panelPaint.setStrokeCap(Paint.Cap.ROUND);
                    panelPaint.setStrokeWidth(panelDp(2));
                    int symColor = !enabled ? t.textDisabled
                            : (col == 2 ? t.softRedText : t.textPrimary);
                    panelPaint.setColor(symColor);
                    if (col == 0) {
                        canvas.drawLine(cx - half, cy, cx + half, cy, panelPaint);
                    } else if (col == 1) {
                        canvas.drawRoundRect(cx - half, cy - half, cx + half, cy + half,
                                panelDp(2), panelDp(2), panelPaint);
                    } else {
                        float d = half * 0.85f;
                        canvas.drawLine(cx - d, cy - d, cx + d, cy + d, panelPaint);
                        canvas.drawLine(cx + d, cy - d, cx - d, cy + d, panelPaint);
                    }
                    panelPaint.setStyle(Paint.Style.FILL);
                }
            }
        }

        private int splitKillMenuItemAt(float x, float y) {
            RectF[] clusters = splitKillClusters();
            for (int side = 0; side < 2; side++) {
                RectF cluster = clusters[side];
                if (x < cluster.left || x > cluster.right
                        || y < cluster.top || y > cluster.bottom) continue;
                int col = (int) ((x - cluster.left) / (cluster.width() / 3f));
                if (col < 0) col = 0;
                if (col > 2) col = 2;
                return side * 3 + col;
            }
            return -1;
        }

        /** Returns true when the touch belongs to the "close pane app" menu. */
        private boolean handleSplitKillMenuTouch(MotionEvent event) {
            if (!splitKillMenuVisible) return false;
            int action = event.getActionMasked();
            if (splitKillAwaitRelease) {
                // The press that opened the menu must not also pick an item: wait for the
                // button to be released, then the next click chooses.
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    splitKillAwaitRelease = false;
                }
                return true;
            }
            if (action == MotionEvent.ACTION_DOWN) {
                splitKillMenuPressed = splitKillMenuItemAt(virtualPointerX, virtualPointerY);
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                int item = splitKillMenuItemAt(virtualPointerX, virtualPointerY);
                if (item != splitKillMenuPressed) {
                    splitKillMenuPressed = item;
                    invalidate();
                }
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                int item = splitKillMenuItemAt(virtualPointerX, virtualPointerY);
                boolean confirmed = item >= 0 && item == splitKillMenuPressed;
                splitKillMenuVisible = false;
                splitKillMenuPressed = -1;
                invalidate();
                if (confirmed) runSplitKillAction(item / 3 == 0, item % 3);
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                splitKillMenuVisible = false;
                splitKillMenuPressed = -1;
                invalidate();
                return true;
            }
            return true;
        }

        private void runSplitKillAction(boolean firstSide, int action) {
            final IDisplayService service = displayService;
            final int targetDisplay = virtualDisplayId;
            if (service == null || targetDisplay < 0) return;
            new Thread(() -> {
                String name = null;
                String failure = null;
                try {
                    if (action == 0) {
                        name = service.hideSplitSide(firstSide) ? "" : null;
                    } else if (action == 1) {
                        name = service.expandSplit(firstSide);
                    } else {
                        name = service.killSplitSide(firstSide);
                    }
                } catch (RemoteException | RuntimeException e) {
                    Log.e(TAG, "split pane action failed", e);
                    failure = e.getMessage();
                }
                final String resultName = name;
                final String resultFailure = failure;
                runOnUiThread(() -> {
                    if (displayService != service) return;
                    refreshSplitState();
                    applyDensitySync();
                    refreshVirtualDisplayLayout("split pane action");
                    if (resultFailure != null) {
                        status("操作失败：" + resultFailure);
                    } else if (resultName == null) {
                        status(action == 0 ? "该栏没有运行中的应用" : "该栏没有运行中的应用");
                    } else if (action == 1) {
                        splitActive = splitChoosing = false;
                        splitFirstPackage = splitSecondPackage = null;
                        splitCheckHandler.removeCallbacks(splitCheck);
                        currentVirtualPackage = resultName;
                        status("已放大 " + resultName);
                    } else if (action == 0) {
                        status("已最小化，可选择其他应用");
                    } else {
                        status("已关闭 " + resultName);
                    }
                    invalidateRecentTasks();
                    invalidate();
                });
            }, "boxscreen-split-action").start();
        }

        private void drawSplitUi(Canvas canvas) {
            float divider = Math.round(splitRatio * (portraitMode ? getHeight() : getWidth()));
            // The panes are already separated by a system gap, so drawing our own full-height
            // black band here only covered system windows (share sheet, floating IME) that span
            // the split. Keep the gap as-is and draw just the handle below.
            if (splitChoosing) {
                SmartisanPalette t = theme != null ? theme : SmartisanPalette.of(false);
                RectF area = splitPickerBounds();
                float headerHeight = panelDp(46);
                float oneDp = Math.max(1f, panelDp(1));

                canvas.save();
                canvas.clipRect(area);
                if (t.glass) {
                    Drawable backdrop = t.clearGlass
                            ? (t.isDark ? splitClearDark : splitClearLight)
                            : (t.isDark ? splitAuroraDark : splitAuroraLight);
                    backdrop.setBounds(Math.round(area.left), Math.round(area.top),
                            Math.round(area.right), Math.round(area.bottom));
                    backdrop.draw(canvas);
                } else {
                    panelPaint.setShader(null);
                    panelPaint.setStyle(Paint.Style.FILL);
                    panelPaint.setColor(t.pageBg);
                    canvas.drawRect(area, panelPaint);
                }

                ArrayList<ResolveInfo> apps = splitPickerApps();
                int columns = splitPickerColumns();
                float cellWidth = area.width() / columns;
                float rowHeight = panelDp(74);
                float top = area.top + panelDp(52);
                int hoverIdx = -1;
                if (forwarding && pointerVisible && overSplitPicker()) {
                    int col = (int) ((virtualPointerX - area.left) / cellWidth);
                    int row = (int) Math.floor((virtualPointerY - top) / rowHeight);
                    if (row >= 0 && col >= 0 && col < columns) hoverIdx = splitPickerOffset + row * columns + col;
                }

                canvas.save();
                canvas.clipRect(area.left, area.top + headerHeight, area.right, area.bottom);
                float iconHalf = Math.round(panelDp(17));
                panelTextPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                panelTextPaint.setTextAlign(Paint.Align.CENTER);
                panelTextPaint.setTextSize(panelDp(11.5f));
                for (int i = splitPickerOffset; i < apps.size(); i++) {
                    int slot = i - splitPickerOffset;
                    float cellLeft = area.left + (slot % columns) * cellWidth;
                    float y = top + slot / columns * rowHeight;
                    if (y >= area.bottom) break;
                    float tileL = cellLeft + panelDp(4);
                    float tileT = y - panelDp(2);
                    float tileR = cellLeft + cellWidth - panelDp(4);
                    float tileB = y + rowHeight - panelDp(6);
                    boolean hovered = i == hoverIdx;
                    if (t.clearGlass) {
                        panelRect.set(tileL, tileT, tileR, tileB);
                        drawSheetMark(canvas, t, panelRect, panelDp(12), false, false);
                    } else if (t.glass) {
                        int tileTopC = t.isDark
                                ? (hovered ? 0x4cffffff : 0x34ffffff)
                                : (hovered ? 0xe4ffffff : 0xccffffff);
                        int tileBotC = t.isDark
                                ? (hovered ? 0x32ffffff : 0x1effffff)
                                : (hovered ? 0xc8e8f1fc : 0xa8f2f6fc);
                        drawGlassControlRect(canvas, t, tileL, tileT, tileR, tileB, panelDp(12),
                                tileTopC, tileBotC, hovered ? t.accentBlueSoftBorder : t.cardBorder);
                    } else {
                        int tileTopC = hovered ? t.tilePressedBg : t.cardBg;
                        int tileBotC = hovered ? t.tilePressedBg : (t.isDark ? 0xff2f3237 : 0xfff8f9fa);
                        drawSmartisanRect(canvas, tileL, tileT, tileR, tileB, panelDp(10),
                                tileTopC, tileBotC, t.cardBorder, t.cardShadow);
                    }
                    float x = cellLeft + cellWidth * 0.5f;
                    ResolveInfo app = apps.get(i);
                    try {
                        drawIconOriginal(canvas, launcherIcon(app),
                                x - iconHalf, y + panelDp(4),
                                x + iconHalf, y + panelDp(4) + 2 * iconHalf);
                    } catch (RuntimeException ignored) { }
                    panelTextPaint.setColor(t.textPrimary);
                    canvas.drawText(panelDisplayLabel(app, cellWidth - panelDp(8)),
                            x, y + panelDp(56), panelTextPaint);
                }
                canvas.restore();

                // Header bar + downward shadow + split boundary hairline
                if (t.glass) {
                    drawSmartisanRect(canvas, area.left, area.top, area.right, area.top + headerHeight, 0f,
                            t.isDark ? 0xb8141c28 : 0xdcffffff,
                            t.isDark ? 0xa40e141e : 0xc4f2f6fc, 0, 0);
                } else {
                    drawSmartisanRect(canvas, area.left, area.top, area.right, area.top + headerHeight, 0f,
                            t.titleBarTop, t.titleBarBottom, 0, 0);
                }
                panelPaint.setShader(null);
                panelPaint.setStyle(Paint.Style.FILL);
                panelPaint.setColor(t.titleBarBorder);
                canvas.drawRect(area.left, area.top + headerHeight - oneDp,
                        area.right, area.top + headerHeight, panelPaint);

                panelPaint.setShader(new LinearGradient(0f, area.top + headerHeight,
                        0f, area.top + headerHeight + panelDp(4),
                        t.titleBarShadowStart, 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawRect(area.left, area.top + headerHeight,
                        area.right, area.top + headerHeight + panelDp(4), panelPaint);
                panelPaint.setShader(null);

                panelPaint.setColor(t.titleBarBorder);
                if (splitPickerFirst) {
                    canvas.drawRect(area.right - oneDp, area.top, area.right, area.bottom, panelPaint);
                } else {
                    canvas.drawRect(area.left, area.top, area.left + oneDp, area.bottom, panelPaint);
                }

                panelTextPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                panelTextPaint.setColor(t.textPrimary);
                panelTextPaint.setTextAlign(Paint.Align.CENTER);
                panelTextPaint.setTextSize(panelDp(15));
                String side = portraitMode ? (splitPickerFirst ? "上方" : "下方")
                        : (splitPickerFirst ? "左侧" : "右侧");
                canvas.drawText("选择" + side + "应用", area.centerX(),
                        area.top + panelDp(29), panelTextPaint);
                panelTextPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                canvas.restore();
                return;
            }
            float extent = portraitMode ? getHeight() : getWidth();
            float axis = splitRatio * extent;
            if (splitDrag) {
                axis = extent * SplitGeometry.clamp(
                        (portraitMode ? virtualPointerY : virtualPointerX) / extent,
                        getWidth(), getHeight());
                // Landing line: a 3px white core with a 1px dark edge on each side, so it
                // stays readable over both bright and dark content.
                if (portraitMode) {
                    panelPaint.setColor(0xcc000000);
                    canvas.drawRect(0, axis - 2.5f, getWidth(), axis + 2.5f, panelPaint);
                    panelPaint.setColor(0xf2ffffff);
                    canvas.drawRect(0, axis - 1.5f, getWidth(), axis + 1.5f, panelPaint);
                } else {
                    panelPaint.setColor(0xcc000000);
                    canvas.drawRect(axis - 2.5f, 0, axis + 2.5f, getHeight(), panelPaint);
                    panelPaint.setColor(0xf2ffffff);
                    canvas.drawRect(axis - 1.5f, 0, axis + 1.5f, getHeight(), panelPaint);
                }
            }
            // Sausage handle: 12px across, 64px along, black rim with a white core, placed
            // high on the divider so floating IMEs and centred dialogs stay clear of it.
            // Only drawn while the pointer is near it (or while dragging): the rest of the
            // time the virtual display has no overlay at all.
            boolean handleHovered = forwarding && pointerVisible
                    && isNearSplitHandle(virtualPointerX, virtualPointerY, splitRatio * extent);
            if (!splitDrag && !handleHovered) return;
            RectF handleBounds = splitHandleBounds(axis);
            float radius = Math.min(handleBounds.width(), handleBounds.height()) / 2f;
            panelPaint.setColor(0xff000000);
            panelPaint.setAlpha(Math.round(255 * SPLIT_HANDLE_RIM_OPACITY));
            canvas.drawRoundRect(handleBounds, radius, radius, panelPaint);
            panelPaint.setColor(0xffffffff);
            panelPaint.setAlpha(Math.round(255 * SPLIT_HANDLE_CORE_OPACITY));
            RectF innerBounds = new RectF(handleBounds.left + 2, handleBounds.top + 2,
                    handleBounds.right - 2, handleBounds.bottom - 2);
            canvas.drawRoundRect(innerBounds, radius - 1, radius - 1, panelPaint);
            panelPaint.setAlpha(255);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (transitionFramesRemaining > 0) {
                canvas.drawColor(0xff000000);
                return;
            }
            if (splitActive && splitPreviousFrame != null) {
                canvas.drawBitmap(splitPreviousFrame, null, new RectF(0, 0, getWidth(), getHeight()),
                        screenshotImagePaint);
            }
            if (splitActive) drawSplitUi(canvas);
            if (splitKillMenuVisible) drawSplitKillMenu(canvas);
            if (statusBarVisible || quickPanelVisible) {
                drawQuickUi(canvas);
            } else if (!glassBackdropPrewarming && (glassBackdropBitmap != null || glassBackdropLumaReady)) {
                clearGlassBackdrop();
            }
            drawScreenshotPreview(canvas);
            if (!forwarding || !pointerVisible) return;
            canvas.save();
            canvas.translate(pointerX, pointerY);
            canvas.drawPath(pointerShape, outlinePaint);
            canvas.drawPath(pointerShape, pointerPaint);
            canvas.restore();
        }

        void hidePointer() {
            handler.removeCallbacks(hidePointer);
            pointerVisible = false;
            lastHideRescheduleAt = 0;
            invalidate();
        }
    }

    private void releaseVirtualDisplay() {
        splitActive = splitChoosing = false;
        if (displayService != null && virtualDisplayId >= 0) {
            try { displayService.releaseDisplay(); } catch (RemoteException ignored) { }
        }
        virtualDisplayId = -1;
        syncExternalStatusBarVisibility();
    }

    private void addLaunchableApps() {
        refreshLaunchableApps();
        appGrid = new GridLayout(this);
        appGrid.setColumnCount(1);
        appGrid.setMinimumHeight(dp(1));
        appGrid.setUseDefaultMargins(false);
        appGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        appsCard.addView(appGrid, fullWidth());
        appGrid.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            scheduleAppGridUpdate(right - left);
        });
        // An empty GridLayout can be measured to zero height and may not receive a
        // useful size-change callback on every Android build. Populate it after its
        // first layout as well, once the available width is known.
        appGrid.post(() -> updateAppGridColumns(appGrid.getWidth()));
        appGrid.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                int width = appGrid.getWidth();
                if (width <= 0) return;
                appGrid.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                scheduleAppGridUpdate(width);
            }
        });
    }

    private void refreshLaunchableApps() {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        appEntries = getPackageManager().queryIntentActivities(launcher, 0);
        launcherByPackage.clear();
        launcherLabelCache.clear();
        launcherIconCache.clear();
        panelLauncherIconCache.clear();
        recentIconCache.clear();
        panelDisplayLabelCache.clear();
        quickPanelAppCache = null;
        for (ResolveInfo app : appEntries) {
            if (app.activityInfo != null) {
                launcherByPackage.putIfAbsent(app.activityInfo.packageName, app);
            }
        }
        if (appGrid != null) rebuildAppsGrid();
        if (mousePointerView != null) mousePointerView.invalidate();
    }

    private String getLauncherLabel(ResolveInfo app) {
        String packageName = app.activityInfo.packageName;
        String label = launcherLabelCache.get(packageName);
        if (label == null) {
            label = String.valueOf(app.loadLabel(getPackageManager()));
            launcherLabelCache.put(packageName, label);
        }
        return label;
    }

    private android.graphics.drawable.Drawable getLauncherIcon(ResolveInfo app) {
        String packageName = app.activityInfo.packageName;
        android.graphics.drawable.Drawable icon = launcherIconCache.get(packageName);
        if (icon == null) {
            icon = iconPackManager != null
                    ? iconPackManager.loadIcon(packageName, app.activityInfo.name) : null;
            if (icon == null) icon = app.loadIcon(getPackageManager());
            launcherIconCache.put(packageName, icon);
        }
        return icon;
    }

    private void scheduleAppGridUpdate(int widthPx) {
        if (appGrid == null || widthPx <= 0) return;
        // Do not add or remove GridLayout children from a layout callback. Defer
        // population until that traversal finishes so the very first frame draws it.
        appGrid.postOnAnimation(() -> updateAppGridColumns(appGrid.getWidth()));
    }

    private void updateAppGridColumns(int widthPx) {
        if (appGrid == null || widthPx <= 0) {
            scheduleAppGridRetry();
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int availableDp = Math.max(1, Math.round(widthPx / density));
        int columns = Math.max(2, Math.min(8, availableDp / 80));
        boolean densityChanged = density != appGridDensity;
        boolean columnsChanged = columns != appColumns || appGrid.getColumnCount() != columns;
        if (columnsChanged || densityChanged) {
            // GridLayout validates the current children against the new column count.
            // During rotation, old children may still occupy columns beyond the new count.
            // A DPI sync also changes how every tile measures, so the children are rebuilt.
            appGrid.removeAllViews();
            appColumns = columns;
            appGridDensity = density;
            appGrid.setColumnCount(columns);
        }
        if (columnsChanged || densityChanged || appGrid.getChildCount() == 0) {
            rebuildAppsGrid();
            Log.i(TAG, "app grid populated width=" + widthPx + " columns=" + columns
                    + " entries=" + appEntries.size() + " children=" + appGrid.getChildCount());
        }
    }

    private void rebuildAppsGrid() {
        if (appGrid == null) return;
        if (appGrid.getWidth() <= 0 || appColumns <= 0) {
            // Between layouts (rotation, density change): keep whatever is on screen and
            // retry once the grid has a real size. Never clear children we cannot replace.
            scheduleAppGridRetry();
            return;
        }
        appGrid.removeAllViews();
        String query = appSearch == null ? "" : appSearch.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        ArrayList<ResolveInfo> visible = new ArrayList<>();
        for (ResolveInfo app : appEntries) {
            String packageName = app.activityInfo.packageName;
            if (packageName.equals(getPackageName())) continue;
            int flags = app.activityInfo.applicationInfo.flags;
            boolean system = (flags & (android.content.pm.ApplicationInfo.FLAG_SYSTEM
                    | android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
            if (system && !showSystemApps) continue;
            String label = String.valueOf(app.loadLabel(getPackageManager()));
            if (!query.isEmpty() && !label.toLowerCase(java.util.Locale.ROOT).contains(query)
                    && !packageName.toLowerCase(java.util.Locale.ROOT).contains(query)) continue;
            visible.add(app);
        }
        Collections.sort(visible, (a, b) -> {
            boolean af = favoritePackages.contains(a.activityInfo.packageName);
            boolean bf = favoritePackages.contains(b.activityInfo.packageName);
            if (!editFavorites && af != bf) return af ? -1 : 1;
            return getLauncherLabel(a).compareToIgnoreCase(getLauncherLabel(b));
        });
        if (appsCountView != null) appsCountView.setText(String.valueOf(visible.size()));
        if (appsEmptyView != null) appsEmptyView.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        int cellWidth = appGrid.getWidth() > 0 && appColumns > 0
                ? appGrid.getWidth() / appColumns : 0;
        appGrid.setClipChildren(false);
        appGrid.setClipToPadding(false);
        for (ResolveInfo app : visible) {
            String packageName = app.activityInfo.packageName;
            String appLabel = getLauncherLabel(app);
            boolean isFavorite = favoritePackages.contains(packageName);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
            tile.setMinimumHeight(dp(90));
            tile.setPadding(dp(4), dp(8), dp(4), dp(8));
            tile.setClipChildren(false);
            tile.setClipToPadding(false);
            tile.setBackground(buildTileBackground(theme, editFavorites && isFavorite));

            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setClipChildren(false);
            iconBox.setClipToPadding(false);

            FrameLayout iconPlate = new FrameLayout(this);
            iconPlate.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            iconPlate.setClipChildren(false);
            iconPlate.setClipToPadding(false);

            ImageView icon = new ImageView(this);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImageDrawable(getLauncherIcon(app));
            iconPlate.addView(icon, new FrameLayout.LayoutParams(-1, -1));
            iconBox.addView(iconPlate, new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.CENTER));

            TextView badgeView = null;
            if (editFavorites) {
                badgeView = createFavoriteBadgeView(true, isFavorite);
                badgeView.setElevation(dp(4));
                FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.TOP | Gravity.END);
                badgeParams.setMargins(0, 0, 0, 0);
                iconBox.addView(badgeView, badgeParams);
            } else if (isFavorite) {
                badgeView = createFavoriteBadgeView(false, true);
                badgeView.setElevation(dp(4));
                FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.TOP | Gravity.END);
                badgeParams.setMargins(0, 0, dp(1), 0);
                iconBox.addView(badgeView, badgeParams);
            }
            tile.addView(iconBox, new LinearLayout.LayoutParams(dp(58), dp(54)));

            TextView label = text(appLabel, 11.5f, false, theme.textPrimary);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
            labelParams.setMargins(0, dp(4), 0, 0);
            tile.addView(label, labelParams);

            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            if (cellWidth > 0) cell.width = cellWidth;
            cell.height = -2;
            cell.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            appGrid.addView(tile, cell);

            if (editFavorites) {
                TextView editBadge = badgeView;
                tile.setOnClickListener(v -> {
                    boolean nowChecked = !favoritePackages.contains(packageName);
                    if (nowChecked) favoritePackages.add(packageName);
                    else favoritePackages.remove(packageName);
                    getPreferences(MODE_PRIVATE).edit()
                            .putStringSet("favorite_apps", new HashSet<>(favoritePackages)).apply();
                    quickPanelAppCache = null;
                    if (mousePointerView != null) mousePointerView.invalidate();
                    tile.setBackground(buildTileBackground(theme, nowChecked));
                    if (editBadge != null) updateFavoriteBadgeView(editBadge, true, nowChecked);
                });
            } else {
                tile.setOnClickListener(v -> launchPackage(packageName, app.activityInfo.name));
            }
        }
        if (homeTopBarGlass != null) homeTopBarGlass.invalidateBackdrop();
    }

    private void updateSplit(ResolveInfo second) {
        if (splitOpening || virtualDisplayId < 0 || displayService == null) return;
        if (second == null && (currentVirtualPackage == null || captureBlockedDisplay || splitActive)) {
            status("请先打开支持分屏的应用");
            return;
        }
        IDisplayService service = displayService;
        int targetDisplay = virtualDisplayId;
        boolean targetFirst = splitPickerFirst;
        splitOpening = true;
        new Thread(() -> {
            Exception failure = null;
            String openedFirstPackage = null;
            try {
                if (second == null) openedFirstPackage = service.beginSplit();
                else service.fillSplit(second.activityInfo.packageName, second.activityInfo.name, targetFirst);
            } catch (Exception e) {
                failure = e;
            }
            Exception result = failure;
            String firstPackage = openedFirstPackage;
            runOnUiThread(() -> {
                splitOpening = false;
                if (virtualDisplayId != targetDisplay || displayService != service) return;
                if (result != null) {
                    Log.e(TAG, "split update failed", result);
                    status("分屏操作失败：" + result.getMessage());
                    return;
                }
                splitActive = true;
                splitChoosing = second == null;
                if (splitChoosing) {
                    splitRatio = 0.5f;
                    splitLastFirst = true;
                    splitPickerFirst = false;
                    currentVirtualPackage = firstPackage;
                    splitFirstPackage = firstPackage;
                    splitSecondPackage = null;
                } else {
                    currentVirtualPackage = null;
                    splitLastFirst = targetFirst;
                }
                refreshVirtualDisplayLayout(splitChoosing ? "begin split" : "fill split pane");
                refreshSplitState();
                applyDensitySync();
                scheduleSplitCheck();
                if (mousePointerView != null) mousePointerView.invalidateRecentTasks();
            });
        }, "boxscreen-split").start();
    }

    private final Handler splitCheckHandler = new Handler(android.os.Looper.getMainLooper());
    private final ExecutorService splitCheckExecutor = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "boxscreen-split-check"));
    private final Runnable splitCheck = this::pollSplitState;
    private int splitStateGeneration;
    private boolean splitCheckInFlight;

    private void scheduleSplitCheck() {
        splitCheckHandler.removeCallbacks(splitCheck);
        if (splitActive && virtualDisplayId >= 0 && displayService != null) {
            splitCheckHandler.postDelayed(splitCheck, 850);
        }
    }

    private void pollSplitState() {
        IDisplayService service = displayService;
        int displayId = virtualDisplayId;
        if (!splitActive || displayId < 0 || service == null || isDestroyed()) return;
        if (splitOpening || splitCheckInFlight
                || (mousePointerView != null && mousePointerView.splitLayoutChanging)) {
            scheduleSplitCheck();
            return;
        }
        int generation = splitStateGeneration;
        splitCheckInFlight = true;
        splitCheckExecutor.execute(() -> {
            try {
                String[] pair = service.getSplitPackages();
                splitCheckHandler.post(() -> {
                    if (!isDestroyed() && splitActive && !splitOpening
                            && displayService == service && virtualDisplayId == displayId
                            && generation == splitStateGeneration
                            && (mousePointerView == null || !mousePointerView.splitLayoutChanging)) {
                        applySplitState(pair);
                    }
                });
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "could not poll split state", e);
            } finally {
                splitCheckHandler.post(() -> {
                    splitCheckInFlight = false;
                    if (!isDestroyed()) scheduleSplitCheck();
                });
            }
        });
    }

    /**
     * The split itself lives in the shell service, so the pane state outlives this activity
     * (activity restart, new build install, low-memory kill). Adopt whatever the service
     * reports instead of trusting the in-memory flag only.
     */
    private void syncSplitState() {
        splitStateGeneration++;
        if (displayService == null || virtualDisplayId < 0) return;
        try {
            String[] pair = displayService.getSplitPackages();
            if (pair == null || pair.length != 2) {
                if (splitActive) {
                    splitActive = splitChoosing = false;
                    splitFirstPackage = splitSecondPackage = null;
                    splitCheckHandler.removeCallbacks(splitCheck);
                    if (mousePointerView != null) mousePointerView.invalidate();
                }
                if (currentVirtualPackage == null) {
                    currentVirtualPackage = displayService.getVirtualDisplayForegroundPackage();
                }
                if (mousePointerView != null) mousePointerView.invalidateRecentTasks();
                syncExternalStatusBarVisibility();
                return;
            }
            boolean changed = !java.util.Objects.equals(splitFirstPackage, pair[0])
                    || !java.util.Objects.equals(splitSecondPackage, pair[1]);
            splitFirstPackage = pair[0];
            splitSecondPackage = pair[1];
            splitActive = true;
            splitChoosing = pair[0] == null || pair[1] == null;
            splitPickerFirst = pair[0] == null;
            if (changed && mousePointerView != null) {
                mousePointerView.splitPickerOffset = 0;
                mousePointerView.splitPickerCache = null;
            }
            if (mousePointerView != null) {
                mousePointerView.invalidateRecentTasks();
                mousePointerView.invalidate();
            }
            syncExternalStatusBarVisibility();
            scheduleSplitCheck();
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "could not sync split state", e);
        }
    }

    private void refreshSplitState() {
        splitStateGeneration++;
        if (!splitActive || displayService == null) return;
        try {
            applySplitState(displayService.getSplitPackages());
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "could not read split state", e);
        }
    }

    private void applySplitState(String[] pair) {
        if (pair == null || pair.length != 2) {
            boolean wasActive = splitActive;
            splitActive = splitChoosing = false;
            splitFirstPackage = splitSecondPackage = null;
            splitCheckHandler.removeCallbacks(splitCheck);
            if (wasActive && mousePointerView != null) {
                mousePointerView.invalidateRecentTasks();
                mousePointerView.invalidate();
            }
            syncExternalStatusBarVisibility();
            return;
        }
        boolean changed = !java.util.Objects.equals(splitFirstPackage, pair[0])
                || !java.util.Objects.equals(splitSecondPackage, pair[1]);
        splitFirstPackage = pair[0];
        splitSecondPackage = pair[1];
        splitChoosing = pair[0] == null || pair[1] == null;
        splitPickerFirst = pair[0] == null;
        if (changed && mousePointerView != null) {
            mousePointerView.splitPickerOffset = 0;
            mousePointerView.splitPickerCache = null;
            mousePointerView.invalidateRecentTasks();
            mousePointerView.invalidate();
        }
        if (changed) applyDensitySync();
        syncExternalStatusBarVisibility();
    }

    /** Visual side under the mouse, falling back to the last active pane. */
    private boolean isPointerInFirstSplitPaneForPanel() {
        if (mousePointerView != null) return mousePointerView.isPointerInFirstPane();
        return splitLastFirst;
    }

    private void expandCurrentSplit() {
        if (!splitActive || splitOpening || displayService == null) return;
        try {
            // expandSplit() takes the visual side: true = left/top pane.
            currentVirtualPackage = displayService.expandSplit(isPointerInFirstSplitPaneForPanel());
            splitActive = splitChoosing = false;
            splitFirstPackage = splitSecondPackage = null;
            splitCheckHandler.removeCallbacks(splitCheck);
            applyDensitySync();
            refreshVirtualDisplayLayout("expand split");
            if (mousePointerView != null) {
                mousePointerView.invalidateRecentTasks();
                mousePointerView.invalidate();
            }
            status("已退出分屏，正在刷新全屏画面");
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "could not expand split", e);
            status("切换全屏失败：" + e.getMessage());
        }
    }

    private MainActivity findForegroundControlsOnOutput() throws RemoteException {
        for (MainActivity activity : controlActivities) {
            if (activity.onPrimaryDisplay() || activity.isFinishing()) continue;
            // Most close clicks target another app. Only inspect the task stack when a
            // BoxScreen window is actually attached to the output display.
            int foreground = displayService.getForegroundBoxScreenTaskId();
            for (MainActivity controls : controlActivities) {
                if (controls.getTaskId() == foreground && !controls.onPrimaryDisplay()
                        && !controls.isFinishing()) {
                    return controls;
                }
            }
            break;
        }
        return null;
    }

    private void launchPackage(String packageName, String activityName) {
        MainActivity owner = outputOwner;
        if (owner != null && owner.virtualDisplayId >= 0
                && (!onPrimaryDisplay() || (this != owner && getTaskId() == owner.getTaskId()))) {
            owner.returnControlsToPrimary(this,
                    () -> owner.launchPackageOnOutput(packageName, activityName));
            return;
        }
        launchPackageOnOutput(packageName, activityName);
    }

    private void returnControlsToPrimary(MainActivity entry, Runnable continuation) {
        if (returningControls || splitOpening || displayService == null || virtualDisplayId < 0) return;
        IDisplayService service = displayService;
        int display = virtualDisplayId;
        int task = getTaskId();
        boolean checkTaskOnOutput = !onPrimaryDisplay() || !entry.onPrimaryDisplay()
                || (entry != this && entry.getTaskId() == task);
        Runnable complete = () -> {
            if (displayService != service || virtualDisplayId != display || isFinishing()) return;
            for (MainActivity activity : new ArrayList<>(controlActivities)) {
                if (activity != this && (activity == entry || activity.getTaskId() == task)) {
                    activity.finish();
                }
            }
            if (continuation != null) continuation.run();
        };
        if (!checkTaskOnOutput) {
            complete.run();
            return;
        }
        returningControls = true;
        new Thread(() -> {
            try {
                service.returnBoxScreenTaskToPrimary(task);
                runOnUiThread(() -> {
                    returningControls = false;
                    complete.run();
                });
            } catch (RemoteException | RuntimeException e) {
                runOnUiThread(() -> {
                    returningControls = false;
                    Log.e(TAG, "could not return BoxScreen task to the primary display", e);
                    entry.status("无法把 BoxScreen 带回主屏：" + e.getMessage());
                });
            }
        }, "boxscreen-return-controls").start();
    }

    private void launchPackageOnOutput(String packageName, String activityName) {
        if (splitOpening) return;
        autoMouseSuppressed = false;
        if (displayService == null || virtualDisplayId < 0 || presentation == null) {
            pendingLaunchPackage = packageName;
            pendingLaunchActivity = activityName;
            requestShizukuAndStart();
            return;
        }
        if (!isPhysicalOutput(presentation.getDisplay())) {
            beginExternalDisplayRecovery();
            return;
        }
        boolean needsCaptureBlocked = "com.netease.uuremote".equals(packageName);
        if (captureBlockedDisplay != needsCaptureBlocked) {
            pendingLaunchPackage = packageName;
            pendingLaunchActivity = activityName;
            if (outputSurface == null || !isOutputAvailable(outputSurface)) {
                status("外接屏画面尚未准备好，无法切换虚拟屏");
                return;
            }
            try {
                if (mousePointerView != null) mousePointerView.cancelTouchGesture();
                displayService.releaseDisplay();
                virtualDisplayId = -1;
                createVirtualDisplay();
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "switch virtual display failed", e);
                status("切换虚拟屏失败：" + e.getMessage());
            }
            return;
        }
        try {
            if (mousePointerView != null) mousePointerView.cancelTouchGesture();
            if (!syncPrimaryDensityForPackage(packageName)) return;
            autoEnableMouseIfAvailable();
            Log.i(TAG, "launch=" + packageName + "/" + activityName + " display=" + virtualDisplayId);
            boolean leavingSplit = splitActive;
            displayService.launchActivity(packageName, activityName);
            splitActive = splitChoosing = false;
            splitFirstPackage = splitSecondPackage = null;
            splitCheckHandler.removeCallbacks(splitCheck);
            currentVirtualPackage = packageName;
            if (leavingSplit) refreshVirtualDisplayLayout("launch fullscreen from split");
            recentAppPackages.remove(packageName);
            recentAppPackages.add(0, packageName);
            while (recentAppPackages.size() > 8) recentAppPackages.remove(recentAppPackages.size() - 1);
            quickPanelAppCache = null;
            getPreferences(MODE_PRIVATE).edit()
                    .putString("recent_apps", android.text.TextUtils.join("\n", recentAppPackages))
                    .apply();
            if (mousePointerView != null) {
                mousePointerView.invalidateRecentTasks();
                mousePointerView.invalidate();
            }
            if (mouseBound) dimAndBlackoutPhoneScreen();
            status("已请求在虚拟屏中打开 " + packageName);
        } catch (Exception e) {
            Log.e(TAG, "launch failed=" + packageName + ": " + e.getMessage(), e);
            status("启动应用失败：" + e.getMessage());
        }
    }

    private String inputSettingsPackage() {
        if (!splitActive) return currentVirtualPackage;
        return splitLastFirst ? splitFirstPackage : splitSecondPackage;
    }

    private boolean isTouchMode(String packageName) {
        return packageName != null && !mouseModePackages.contains(packageName);
    }

    private boolean restorePrimaryDensity() {
        android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        if (!prefs.getBoolean("primary_density_restore_pending", false)) return true;
        if (displayService == null) return false;
        try {
            displayService.setPrimaryDensity(prefs.getInt("primary_density_original_override", 0));
            prefs.edit().remove("primary_density_restore_pending")
                    .remove("primary_density_original_override").remove("primary_density_applied").commit();
            Log.i(TAG, "restored primary display density");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "failed to restore primary display density", e);
            status("恢复主屏 DPI 失败，请确认 Shizuku 已连接");
            return false;
        }
    }

    /**
     * Package whose main-screen DPI sync should currently be in effect. Inside a split the
     * synced app can be either pane, and it must stay synced when the other pane's app does
     * not need it - otherwise a split that adds the sensitive app last renders incorrectly.
     */
    private String densitySyncTarget() {
        if (!splitActive) return currentVirtualPackage;
        if (splitFirstPackage != null && densityCompatPackages.contains(splitFirstPackage)) {
            return splitFirstPackage;
        }
        if (splitSecondPackage != null && densityCompatPackages.contains(splitSecondPackage)) {
            return splitSecondPackage;
        }
        return null;
    }

    private void applyDensitySync() {
        syncPrimaryDensityForPackage(densitySyncTarget());
    }

    private boolean syncPrimaryDensityForPackage(String packageName) {
        if (packageName == null || !densityCompatPackages.contains(packageName)) return restorePrimaryDensity();
        if (displayService == null) return false;
        android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        try {
            if (!prefs.getBoolean("primary_density_restore_pending", false)) {
                String output = displayService.getPrimaryDensity();
                if (!output.contains("Physical density:")) {
                    throw new IllegalStateException("无法读取主屏 DPI");
                }
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("Override density:\\s*(\\d+)").matcher(output);
                int originalOverride = matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
                if (!prefs.edit().putInt("primary_density_original_override", originalOverride)
                        .putBoolean("primary_density_restore_pending", true).commit()) {
                    throw new IllegalStateException("无法保存主屏 DPI 恢复信息");
                }
            }
            if (prefs.getInt("primary_density_applied", -1) != densityDpi) {
                displayService.setPrimaryDensity(densityDpi);
                prefs.edit().putInt("primary_density_applied", densityDpi).commit();
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "failed to synchronize primary display density", e);
            status("同步主屏 DPI 失败：" + e.getMessage());
            return false;
        }
    }

    private void toggleDensityCompat() {
        String target = inputSettingsPackage();
        if (target == null) {
            status("先打开应用，再设置主屏 DPI 同步");
            return;
        }
        boolean enabled = !densityCompatPackages.contains(target);
        if (enabled) densityCompatPackages.add(target);
        else densityCompatPackages.remove(target);
        getPreferences(MODE_PRIVATE).edit().putStringSet("density_compat_apps",
                new HashSet<>(densityCompatPackages)).apply();
        applyDensitySync();
        if (densityCompatPackages.contains(target) == enabled) {
            status(enabled ? "已为当前应用同步主屏 DPI，手机显示大小会变化" : "已关闭当前应用的主屏 DPI 同步");
        }
    }

    private void toggleCurrentInputMode() {
        String packageName = inputSettingsPackage();
        if (packageName == null) {
            status("先在虚拟屏启动应用，再切换输入模式");
            return;
        }
        if (mousePointerView != null) mousePointerView.cancelTouchGesture();
        boolean touchMode;
        if (isTouchMode(packageName)) {
            mouseModePackages.add(packageName);
            touchMode = false;
        } else {
            mouseModePackages.remove(packageName);
            touchMode = true;
        }
        getPreferences(MODE_PRIVATE).edit()
                .putStringSet("mouse_mode_apps", new HashSet<>(mouseModePackages))
                .apply();
        status((touchMode ? "触摸模式" : "鼠标模式") + "已为当前应用单独保存");
        if (mousePointerView != null) mousePointerView.invalidate();
    }

    private void launchPendingApp() {
        if (pendingLaunchPackage == null || pendingLaunchActivity == null
                || displayService == null || virtualDisplayId < 0) return;
        String packageName = pendingLaunchPackage;
        String activityName = pendingLaunchActivity;
        pendingLaunchPackage = null;
        pendingLaunchActivity = null;
        launchPackageOnOutput(packageName, activityName);
    }

    private boolean isPresentationCandidate(Display display) {
        return display != null && display.isValid() && ExternalDisplayPolicy.isCandidate(
                display.getDisplayId(), display.getFlags(), virtualDisplayId);
    }

    private boolean hasPresentationCandidate() {
        for (Display display : displayManager.getDisplays()) {
            if (isPresentationCandidate(display)) return true;
        }
        return false;
    }

    private boolean isPhysicalOutput(Display display) {
        IDisplayService service = displayService;
        if (service == null || !isPresentationCandidate(display)) return false;
        try {
            return service.isPhysicalExternalDisplay(display.getDisplayId());
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "Cannot verify physical display " + display.getDisplayId(), e);
            return false;
        }
    }

    private Display findExternalDisplay() {
        if (displayService == null) return null;
        Display best = null;
        for (Display display : displayManager.getDisplays()) {
            if (!isPhysicalOutput(display)) continue;
            if (best == null || display.getMode().getPhysicalWidth() * display.getMode().getPhysicalHeight()
                    > best.getMode().getPhysicalWidth() * best.getMode().getPhysicalHeight()) best = display;
        }
        return best;
    }

    private Display monitorForLabel() {
        if (presentation != null) return presentation.getDisplay();
        if (displayService != null) return findExternalDisplay();
        // Product information is a UI hint before Shizuku connects, never output authorization.
        if (Build.VERSION.SDK_INT >= 31) {
            for (Display display : displayManager.getDisplays()) {
                if (isPresentationCandidate(display) && display.getDeviceProductInfo() != null) return display;
            }
        }
        return null;
    }

    private boolean refreshExternalDisplayGeometry() {
        if (presentation == null) return false;
        Display externalDisplay = presentation.getDisplay();
        Display.Mode mode = externalDisplay.getMode();
        int width = mode.getPhysicalWidth();
        int height = mode.getPhysicalHeight();
        if (width < height) {
            int swap = width;
            width = height;
            height = swap;
        }
        if (width == baseWidth && height == baseHeight) return false;
        Log.i(TAG, "external display geometry changed " + baseWidth + "x" + baseHeight
                + " -> " + width + "x" + height);
        baseWidth = width;
        baseHeight = height;
        return true;
    }

    private Configuration currentSystemConfiguration() {
        android.content.Context app = getApplicationContext();
        return app != null ? app.getResources().getConfiguration() : getResources().getConfiguration();
    }

    private boolean isNightConfig(Configuration config) {
        return config != null
                && (config.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private boolean resolveDarkMode() {
        if (themeMode == THEME_MODE_LIGHT) return false;
        if (themeMode == THEME_MODE_DARK) return true;
        return systemNightMode;
    }

    private ArrayList<MainActivity> activeThemeTargets() {
        ArrayList<MainActivity> targets = new ArrayList<>(controlActivities);
        if (outputOwner != null && !targets.contains(outputOwner)) targets.add(outputOwner);
        return targets;
    }

    private void syncSystemNightAcrossInstances(boolean nextSysNight) {
        for (MainActivity activity : activeThemeTargets()) {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.syncSystemNightState(nextSysNight);
            }
        }
    }

    private void syncSystemNightState(boolean nextSysNight) {
        if (systemNightMode == nextSysNight) return;
        systemNightMode = nextSysNight;
        boolean nextDark = resolveDarkMode();
        if (nextDark != darkMode) {
            darkMode = nextDark;
            theme = new SmartisanPalette(darkMode, themeStyle);
            applySmartisanTheme();
        }
    }

    private void setThemeMode(int mode) {
        int normalized = (mode >= THEME_MODE_SYSTEM && mode <= THEME_MODE_DARK) ? mode : THEME_MODE_SYSTEM;
        getPreferences(MODE_PRIVATE).edit().putInt(PREF_THEME_MODE, normalized).apply();
        for (MainActivity activity : activeThemeTargets()) {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.applyThemeModeState(normalized);
            }
        }
    }

    private void applyThemeModeState(int mode) {
        this.themeMode = (mode >= THEME_MODE_SYSTEM && mode <= THEME_MODE_DARK) ? mode : THEME_MODE_SYSTEM;
        darkMode = resolveDarkMode();
        if (theme.style != themeStyle && mousePointerView != null) {
            mousePointerView.resetGlassContrast();
        }
        theme = new SmartisanPalette(darkMode, themeStyle);
        applySmartisanTheme();
    }

    private void applySystemBarTheme(Window window, SmartisanPalette t) {
        if (window == null || t == null) return;
        window.setStatusBarColor(t.titleBarBottom);
        window.setNavigationBarColor(t.pageBg);
        View decor = window.getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = decor.getWindowInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(t.isDark ? 0 : mask, mask);
            }
        } else {
            int flags = decor.getSystemUiVisibility();
            int lightMask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            decor.setSystemUiVisibility(t.isDark ? (flags & ~lightMask) : (flags | lightMask));
        }
    }

    private void applySmartisanTheme() {
        SmartisanPalette t = theme;
        if (t == null) return;
        applySystemBarTheme(getWindow(), t);
        if (applySettingsTheme != null) applySettingsTheme.run();
        if (homeBackdropSource != null) {
            homeBackdropSource.setBackground(pageBackground(t));
        } else if (rootLayout != null) {
            rootLayout.setBackground(pageBackground(t));
        }
        int innerColor = android.graphics.Color.TRANSPARENT;
        if (mainScroll != null) mainScroll.setBackgroundColor(innerColor);
        if (content != null) content.setBackgroundColor(innerColor);
        if (homeTopBarGlass != null) {
            homeTopBarGlass.setGlassStyle(t.style, t.isDark);
        }
        if (topBarContainer != null) {
            if (t.glass) {
                topBarContainer.setBackground(null);
            } else {
                topBarContainer.setBackground(new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{t.titleBarTop, t.titleBarBottom}));
            }
        }
        if (topBarTitle != null) topBarTitle.setTextColor(t.textPrimary);
        if (topBarDivider != null) {
            topBarDivider.setVisibility(t.glass ? View.GONE : View.VISIBLE);
            topBarDivider.setBackgroundColor(t.titleBarBorder);
        }
        if (topBarShadow != null) {
            topBarShadow.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{t.titleBarShadowStart, 0x00000000}));
        }
        if (settingsButton != null) {
            styleTitleBarIconButton(settingsButton, R.drawable.ic_settings, t);
        }
        if (statusView != null) {
            statusView.setTextColor(t.accentBlueText);
            statusView.setBackground(roundedCard(t.accentBlueSoftBg, t.accentBlueSoftBorder, 9));
        }
        if (sectionControlTitle != null) sectionControlTitle.setTextColor(t.textSection);
        if (controlCard != null) {
            styleCard(controlCard, t, t.cardBg);
        }
        if (cardDivider1 != null) cardDivider1.setBackgroundColor(t.divider);
        if (cardDivider2 != null) cardDivider2.setBackgroundColor(t.divider);
        if (monitorView != null) monitorView.setTextColor(t.textPrimary);
        if (monitorMetaView != null) monitorMetaView.setTextColor(t.textSecondary);
        updateMonitorLabel();
        updateShizukuBadge();
        updateMouseRouteButton();
        updateModeButtonStyle();
        if (blackoutButton != null) styleNeutralBevelButton(blackoutButton, t, 8);
        if (stopButton != null) styleSoftRedButton(stopButton, t, 8);
        if (densityTitleView != null) densityTitleView.setTextColor(t.textPrimary);
        if (densityView != null) {
            densityView.setTextColor(t.accentBlueText);
            densityView.setBackground(roundedCard(t.accentBlueSoftBg, t.accentBlueSoftBorder, 7));
        }
        if (densityRangeView != null) densityRangeView.setTextColor(t.textMuted);
        if (densitySlider != null) densitySlider.applyTheme();
        if (appsSectionTitle != null) appsSectionTitle.setTextColor(t.textSection);
        if (appsCountView != null) {
            appsCountView.setTextColor(t.textSecondary);
            appsCountView.setBackground(roundedCard(t.chipBg, t.chipBorder, 7));
        }
        updateEditFavoritesButtonStyle();
        if (searchContainer != null) {
            if (t.clearGlass) {
                searchContainer.setBackground(roundedCard(t.searchBgTop, t.searchBorder, 12));
            } else if (t.glass) {
                searchContainer.setBackground(new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                        t.isDark, dp(12), t.searchBgTop, t.searchBgBottom, t.searchBorder,
                        t.isDark ? 0x38ffffff : 0x90ffffff, Math.max(1f, dp(1))));
            } else {
                GradientDrawable searchBg = new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{t.searchBgTop, t.searchBgBottom});
                searchBg.setCornerRadius(dp(8));
                searchBg.setStroke(Math.max(1, dp(1)), t.searchBorder);
                searchContainer.setBackground(searchBg);
            }
        }
        if (searchIconView != null) {
            Drawable searchDrawable = getDrawable(R.drawable.ic_search);
            if (searchDrawable != null) {
                Drawable tintedSearch = searchDrawable.mutate();
                tintedSearch.setTint(t.textMuted);
                searchIconView.setImageDrawable(tintedSearch);
            }
        }
        if (appSearch != null) {
            appSearch.setTextColor(t.textPrimary);
            appSearch.setHintTextColor(t.textMuted);
        }
        if (searchClearButton != null) {
            searchClearButton.setTextColor(t.textSecondary);
            searchClearButton.setBackground(buildTileBackground(t, false));
        }
        if (appsCard != null) {
            styleCard(appsCard, t, t.appsCardBg);
        }
        if (appsEmptyView != null) appsEmptyView.setTextColor(t.textMuted);
        if (appGrid != null && appGrid.getWidth() > 0 && appColumns > 0) rebuildAppsGrid();
        if (homeTopBarGlass != null) homeTopBarGlass.invalidateBackdrop();
        if (mousePointerView != null) {
            if (!t.glass) mousePointerView.clearGlassBackdrop();
            else mousePointerView.scheduleGlassBackdropRefresh(true);
            mousePointerView.invalidate();
        }
        applyGuideDialogTheme();
    }

    private void applyGuideDialogTheme() {
        SmartisanPalette t = theme;
        if (guideDialog == null || t == null) return;
        applySystemBarTheme(guideDialog.getWindow(), t);
        if (guideContainer != null) {
            guideContainer.setBackground(pageBackground(t));
        }
        if (guideTopBar != null) {
            guideTopBar.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{t.titleBarTop, t.titleBarBottom}));
        }
        if (guideTitleView != null) guideTitleView.setTextColor(t.textPrimary);
        if (guideCloseButton != null) styleTitleBarIconButton(guideCloseButton, R.drawable.ic_smartisan_back, t);
        if (guideTopDivider != null) guideTopDivider.setBackgroundColor(t.titleBarBorder);
        if (guideTopShadow != null) {
            guideTopShadow.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{t.titleBarShadowStart, 0x00000000}));
        }
        if (guideWebView != null) {
            guideWebView.setBackgroundColor(t.webBg);
            guideWebView.evaluateJavascript(
                    "document.documentElement.classList.toggle('dark'," + t.isDark
                            + ");document.documentElement.classList.toggle('light'," + (!t.isDark) + ");", null);
        }
    }

    private void updateMonitorLabel() {
        if (monitorView == null || theme == null) return;
        Display externalDisplay = monitorForLabel();
        if (monitorStatusDot != null) {
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            if (externalDisplay != null) {
                dot.setColor(0xff38b26f);
                dot.setStroke(Math.max(1, dp(1)), 0xff227a48);
            } else {
                dot.setColor(0xffe0922b);
                dot.setStroke(Math.max(1, dp(1)), 0xffa86716);
            }
            monitorStatusDot.setBackground(dot);
        }
        if (externalDisplay == null) {
            boolean pending = displayService == null && hasPresentationCandidate();
            monitorView.setText(pending ? "外接显示器待确认" : "未检测到外接显示器");
            if (monitorMetaView != null) {
                monitorMetaView.setText(pending ? "打开应用时将通过 Shizuku 确认屏幕类型"
                        : "连接支持视频输出的外接显示器后自动识别");
            }
            return;
        }
        Display.Mode mode = externalDisplay.getMode();
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        externalDisplay.getRealMetrics(metrics);
        monitorView.setText("外接屏 " + externalDisplay.getName() + " · "
                + mode.getPhysicalWidth() + "×" + mode.getPhysicalHeight()
                + " @ " + Math.round(mode.getRefreshRate()) + " Hz");
        if (monitorMetaView != null) {
            monitorMetaView.setText("系统 ID " + externalDisplay.getDisplayId() + " · 物理密度 " + metrics.densityDpi + " dpi");
        }
    }

    private void updateShizukuBadge() {
        if (shizukuBadge == null || theme == null) return;
        if (displayService != null) {
            shizukuBadge.setText("Shizuku 已连接");
            shizukuBadge.setTextColor(theme.accentBlueText);
            shizukuBadge.setBackground(roundedCard(theme.accentBlueSoftBg, theme.accentBlueSoftBorder, 8));
        } else {
            boolean binderReady = false;
            boolean granted = false;
            try {
                binderReady = Shizuku.pingBinder();
                if (binderReady) granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
            } catch (RuntimeException ignored) { }
            if (binderReady && granted) {
                shizukuBadge.setText("Shizuku 就绪");
                shizukuBadge.setTextColor(theme.accentBlueText);
                shizukuBadge.setBackground(roundedCard(theme.accentBlueSoftBg, theme.accentBlueSoftBorder, 8));
            } else if (binderReady) {
                shizukuBadge.setText("待授权 Shizuku");
                shizukuBadge.setTextColor(theme.amberText);
                shizukuBadge.setBackground(roundedCard(theme.amberSoftBg, theme.amberSoftBorder, 8));
            } else {
                shizukuBadge.setText("需启动 Shizuku");
                shizukuBadge.setTextColor(theme.amberText);
                shizukuBadge.setBackground(roundedCard(theme.amberSoftBg, theme.amberSoftBorder, 8));
            }
        }
    }

    private void updateDensityLabel() {
        if (densityView != null) densityView.setText(densityDpi + " DPI");
    }

    private void updateModeButtonStyle() {
        if (modeButton == null || theme == null) return;
        if (portraitMode) {
            styleBevelButton(modeButton,
                    theme.accentBlueSoftBg, theme.accentBlueSoftBg, theme.accentBlueSoftBorder,
                    theme.btnPressedTop, theme.btnPressedBottom, theme.accentBlueSoftBorder,
                    theme.btnDisabledBg, theme.btnDisabledBorder, theme.btnShadow,
                    theme.accentBlueText, 9);
        } else {
            styleNeutralBevelButton(modeButton, theme, 9);
        }
    }

    private void updateEditFavoritesButtonStyle() {
        if (editFavoritesButton == null || theme == null) return;
        if (editFavorites) {
            styleAccentRedButton(editFavoritesButton, theme, 8);
        } else {
            styleNeutralBevelButton(editFavoritesButton, theme, 8);
        }
    }

    private void setThemeStyle(ThemeStyle style) {
        style.save(getPreferences(MODE_PRIVATE));
        for (MainActivity activity : activeThemeTargets()) {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.themeStyle = style;
                activity.applyThemeModeState(activity.themeMode);
            }
        }
    }

    private void showSettings() {
        if (settingsDialog != null) return;
        int dialogTheme = theme != null && theme.isDark
                ? android.R.style.Theme_Material_NoActionBar
                : android.R.style.Theme_Material_Light_NoActionBar;
        android.app.Dialog dialog = new android.app.Dialog(this, dialogTheme);
        settingsDialog = dialog;

        FrameLayout dialogRoot = new FrameLayout(this);
        FrameLayout settingsBackdropSource = new FrameLayout(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(12), dp(14), dp(22));
        scroll.addView(body, new FrameLayout.LayoutParams(-1, -2));
        settingsBackdropSource.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        dialogRoot.addView(settingsBackdropSource, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout settingsTopBarHost = new FrameLayout(this);
        LiquidGlassEngine.LiquidGlassBackdropView settingsTopBarGlass =
                new LiquidGlassEngine.LiquidGlassBackdropView(this);
        settingsTopBarGlass.bindBackdropSource(settingsBackdropSource);
        settingsTopBarHost.addView(settingsTopBarGlass, new FrameLayout.LayoutParams(-1, 0, Gravity.TOP));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.VERTICAL);
        FrameLayout topBarInner = new FrameLayout(this);
        topBarInner.setPadding(dp(14), 0, dp(14), 0);
        topBar.addView(topBarInner, new LinearLayout.LayoutParams(-1, dp(52)));

        ImageView back = createTitleBarIconButton(R.drawable.ic_smartisan_back, "返回", v -> dialog.dismiss());
        topBarInner.addView(back, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.START | Gravity.CENTER_VERTICAL));

        TextView title = text("设置", 17.5f, true, theme.textPrimary);
        title.setLetterSpacing(0.02f);
        topBarInner.addView(title, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        View topDivider = new View(this);
        topBar.addView(topDivider, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        settingsTopBarHost.addView(topBar, new FrameLayout.LayoutParams(-1, -2));
        dialogRoot.addView(settingsTopBarHost, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        View topShadow = new View(this);
        dialogRoot.addView(topShadow, new FrameLayout.LayoutParams(-1, dp(4), Gravity.TOP));

        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> settingsTopBarGlass.invalidateBackdrop());
        topBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> {
            int barH = Math.max(0, b - t);
            if (settingsTopBarGlass.getLayoutParams() instanceof FrameLayout.LayoutParams glp
                    && glp.height != barH) {
                glp.height = barH;
                settingsTopBarGlass.setLayoutParams(glp);
            }
            if (scroll.getPaddingTop() != barH) scroll.setPadding(0, barH, 0, 0);
            if (topShadow.getLayoutParams() instanceof FrameLayout.LayoutParams lp && lp.topMargin != barH) {
                lp.topMargin = barH;
                topShadow.setLayoutParams(lp);
            }
            settingsTopBarGlass.invalidateBackdrop();
        });

        topBar.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(0, bars.top, 0, 0);
                topBarInner.setPadding(dp(14) + bars.left, 0, dp(14) + bars.right, 0);
            } else {
                view.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
                topBarInner.setPadding(dp(14) + insets.getSystemWindowInsetLeft(), 0,
                        dp(14) + insets.getSystemWindowInsetRight(), 0);
            }
            return insets;
        });
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                body.setPadding(dp(14) + bars.left, dp(12), dp(14) + bars.right, dp(22) + bars.bottom);
            } else {
                body.setPadding(dp(14) + insets.getSystemWindowInsetLeft(), dp(12),
                        dp(14) + insets.getSystemWindowInsetRight(),
                        dp(22) + insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        TextView appearanceHeader = settingsHeader(body, "外观");
        LiquidGlassEngine.LiquidGlassCardLayout appearanceCard = settingsGlassCard(body, 14);
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView styleLabel = text("主题风格", 13.5f, true, theme.textPrimary);
        styleRow.addView(styleLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout styleTray = buildSegmentTray();
        ThemeStyle[] styles = ThemeStyle.values();
        String[] styleLabels = new String[styles.length];
        for (int i = 0; i < styles.length; i++) styleLabels[i] = styles[i].label;
        TextView[] styleTabs = addSegmentOptions(styleTray, styleLabels,
                index -> setThemeStyle(styles[index]));
        styleRow.addView(styleTray, new LinearLayout.LayoutParams(-2, dp(32)));
        appearanceCard.addView(styleRow, fullWidth());

        View appearanceDivider = new View(this);
        LinearLayout.LayoutParams appDivParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        appDivParams.setMargins(0, dp(11), 0, dp(11));
        appearanceCard.addView(appearanceDivider, appDivParams);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView modeLabel = text("明暗模式", 13.5f, true, theme.textPrimary);
        modeRow.addView(modeLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout modeTray = buildSegmentTray();
        TextView[] modeTabs = addSegmentOptions(modeTray, new String[]{"跟随系统", "浅色", "暗色"},
                this::setThemeMode);
        modeRow.addView(modeTray, new LinearLayout.LayoutParams(-2, dp(32)));
        appearanceCard.addView(modeRow, fullWidth());

        View wallpaperDivider = new View(this);
        LinearLayout.LayoutParams wallDivParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        wallDivParams.setMargins(0, dp(11), 0, dp(11));
        appearanceCard.addView(wallpaperDivider, wallDivParams);

        LinearLayout wallpaperRow = new LinearLayout(this);
        wallpaperRow.setOrientation(LinearLayout.HORIZONTAL);
        wallpaperRow.setGravity(Gravity.CENTER_VERTICAL);
        wallpaperRow.setClickable(true);
        wallpaperRow.setFocusable(true);
        LinearLayout wallpaperTextCol = new LinearLayout(this);
        wallpaperTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView wallpaperTitle = text("外接屏壁纸", 13.5f, true, theme.textPrimary);
        TextView wallpaperSub = text(externalWallpaperStatusLabel(), 11f, false, theme.textMuted);
        externalWallpaperStatusView = wallpaperSub;
        wallpaperTextCol.addView(wallpaperTitle, fullWidth());
        wallpaperTextCol.addView(wallpaperSub, margins(0, 2, 0, 0));
        wallpaperRow.addView(wallpaperTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView wallpaperChevron = settingsRowChevron();
        wallpaperRow.addView(wallpaperChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        appearanceCard.addView(wallpaperRow, fullWidth());
        wallpaperRow.setOnClickListener(v -> showExternalWallpaperDialog());
        if (!nativeStatusBar) {
            wallpaperDivider.setVisibility(View.GONE);
            wallpaperRow.setVisibility(View.GONE);
        }

        TextView appsHeader = settingsHeader(body, "应用列表");
        LiquidGlassEngine.LiquidGlassCardLayout appsCardView = settingsGlassCard(body, 14);
        LinearLayout appsRow = new LinearLayout(this);
        appsRow.setOrientation(LinearLayout.HORIZONTAL);
        appsRow.setGravity(Gravity.CENTER_VERTICAL);
        appsRow.setClickable(true);
        appsRow.setFocusable(true);
        appsRow.setBackground(settingsOptionRowBackground(theme));
        LinearLayout appsTextCol = new LinearLayout(this);
        appsTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView sysAppsTitle = text("显示系统应用", 13.5f, true, theme.textPrimary);
        TextView sysAppsSub = text("在主页与外接屏快捷面板中列出系统应用", 11f, false, theme.textMuted);
        appsTextCol.addView(sysAppsTitle, fullWidth());
        appsTextCol.addView(sysAppsSub, margins(0, 2, 0, 0));
        LinearLayout.LayoutParams appsColParams = new LinearLayout.LayoutParams(0, -2, 1f);
        appsColParams.setMargins(0, 0, dp(12), 0);
        appsRow.addView(appsTextCol, appsColParams);

        Switch systemApps = new Switch(this);
        systemApps.setShowText(false);
        systemApps.setChecked(showSystemApps);
        appsRow.addView(systemApps, new LinearLayout.LayoutParams(-2, -2));
        appsCardView.addView(appsRow, fullWidth());
        appsRow.setOnClickListener(v -> systemApps.toggle());
        systemApps.setOnCheckedChangeListener((view, checked) -> {
            getPreferences(MODE_PRIVATE).edit().putBoolean("show_system_apps", checked).apply();
            for (MainActivity activity : activeThemeTargets()) {
                if (activity.isFinishing() || activity.isDestroyed()) continue;
                activity.showSystemApps = checked;
                activity.quickPanelAppCache = null;
                if (activity.mousePointerView != null) activity.mousePointerView.invalidate();
                if (activity.appGrid != null) activity.rebuildAppsGrid();
            }
        });

        View iconPackDivider = new View(this);
        LinearLayout.LayoutParams iconPackDividerParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        iconPackDividerParams.setMargins(0, dp(10), 0, dp(10));
        appsCardView.addView(iconPackDivider, iconPackDividerParams);

        LinearLayout iconPackRow = new LinearLayout(this);
        iconPackRow.setOrientation(LinearLayout.HORIZONTAL);
        iconPackRow.setGravity(Gravity.CENTER_VERTICAL);
        iconPackRow.setClickable(true);
        iconPackRow.setFocusable(true);
        LinearLayout iconPackTextCol = new LinearLayout(this);
        iconPackTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView iconPackTitle = text("应用图标", 13.5f, true, theme.textPrimary);
        TextView iconPackSub = text(iconPackSelectionLabel(selectedIconPack), 11f, false, theme.textMuted);
        iconPackTextCol.addView(iconPackTitle, fullWidth());
        iconPackTextCol.addView(iconPackSub, margins(0, 2, 0, 0));
        iconPackRow.addView(iconPackTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView iconPackChevron = settingsRowChevron();
        iconPackRow.addView(iconPackChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        appsCardView.addView(iconPackRow, fullWidth());
        iconPackRow.setOnClickListener(v -> showIconPackPicker(iconPackSub));

        TextView panelHeader = settingsHeader(body, "外接屏快捷面板");
        LiquidGlassEngine.LiquidGlassCardLayout panelCardView = settingsGlassCard(body, 14);
        LinearLayout tilesRow = new LinearLayout(this);
        tilesRow.setOrientation(LinearLayout.HORIZONTAL);
        tilesRow.setGravity(Gravity.CENTER_VERTICAL);
        tilesRow.setClickable(true);
        tilesRow.setFocusable(true);
        LinearLayout tilesTextCol = new LinearLayout(this);
        tilesTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView tilesTitle = text("快捷开关定制", 13.5f, true, theme.textPrimary);
        TextView tilesSub = text(quickTileSummaryLabel(), 11f, false, theme.textMuted);
        quickTileSummaryView = tilesSub;
        tilesTextCol.addView(tilesTitle, fullWidth());
        tilesTextCol.addView(tilesSub, margins(0, 2, 0, 0));
        tilesRow.addView(tilesTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView tilesChevron = settingsRowChevron();
        tilesRow.addView(tilesChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        panelCardView.addView(tilesRow, fullWidth());
        tilesRow.setOnClickListener(v -> showQuickTileEditorDialog());

        View panelDivider = new View(this);
        LinearLayout.LayoutParams panelDivParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        panelDivParams.setMargins(0, dp(10), 0, dp(10));
        panelCardView.addView(panelDivider, panelDivParams);

        LinearLayout notifPermRow = new LinearLayout(this);
        notifPermRow.setOrientation(LinearLayout.HORIZONTAL);
        notifPermRow.setGravity(Gravity.CENTER_VERTICAL);
        notifPermRow.setClickable(true);
        notifPermRow.setFocusable(true);
        LinearLayout notifPermTextCol = new LinearLayout(this);
        notifPermTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView notifPermTitle = text("通知读取权限", 13.5f, true, theme.textPrimary);
        TextView notifPermSub = text(notificationAccessSummaryLabel(), 11f, false, theme.textMuted);
        notificationAccessSummaryView = notifPermSub;
        notifPermTextCol.addView(notifPermTitle, fullWidth());
        notifPermTextCol.addView(notifPermSub, margins(0, 2, 0, 0));
        notifPermRow.addView(notifPermTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView notifPermChevron = settingsRowChevron();
        notifPermRow.addView(notifPermChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        panelCardView.addView(notifPermRow, fullWidth());
        notifPermRow.setOnClickListener(v -> grantOrOpenNotificationAccess());

        TextView helpHeader = settingsHeader(body, "帮助");
        LiquidGlassEngine.LiquidGlassCardLayout helpCardView = settingsGlassCard(body, 14);
        LinearLayout helpRow = new LinearLayout(this);
        helpRow.setOrientation(LinearLayout.HORIZONTAL);
        helpRow.setGravity(Gravity.CENTER_VERTICAL);
        helpRow.setClickable(true);
        helpRow.setFocusable(true);
        ImageView helpIcon = new ImageView(this);
        LinearLayout.LayoutParams helpIconParams = new LinearLayout.LayoutParams(dp(18), dp(18));
        helpIconParams.setMargins(0, 0, dp(10), 0);
        helpRow.addView(helpIcon, helpIconParams);
        LinearLayout helpTextCol = new LinearLayout(this);
        helpTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView helpTitle = text("帮助文档", 13.5f, true, theme.textPrimary);
        TextView helpSub = text("查看连接、分屏、鼠标与快捷手势说明", 11f, false, theme.textMuted);
        helpTextCol.addView(helpTitle, fullWidth());
        helpTextCol.addView(helpSub, margins(0, 2, 0, 0));
        helpRow.addView(helpTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView helpChevron = settingsRowChevron();
        helpRow.addView(helpChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        helpCardView.addView(helpRow, fullWidth());
        helpRow.setOnClickListener(v -> showOperationGuideDialog());

        TextView aboutHeader = settingsHeader(body, "关于");
        LiquidGlassEngine.LiquidGlassCardLayout aboutCardView = settingsGlassCard(body, 6);
        String version = installedVersion();

        LinearLayout checkUpdateRow = new LinearLayout(this);
        checkUpdateRow.setOrientation(LinearLayout.HORIZONTAL);
        checkUpdateRow.setGravity(Gravity.CENTER_VERTICAL);
        checkUpdateRow.setClickable(true);
        checkUpdateRow.setFocusable(true);
        LinearLayout checkTextCol = new LinearLayout(this);
        checkTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView checkUpdateTitle = text("检查更新", 13.5f, true, theme.textPrimary);
        TextView updateStatusSub = text("当前版本 v" + version, 11f, false, theme.textMuted);
        checkTextCol.addView(checkUpdateTitle, fullWidth());
        checkTextCol.addView(updateStatusSub, margins(0, 2, 0, 0));
        checkUpdateRow.addView(checkTextCol, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView versionChip = text("v" + version, 11f, true, theme.textSecondary);
        versionChip.setPadding(dp(8), dp(3), dp(8), dp(3));
        LinearLayout.LayoutParams verParams = new LinearLayout.LayoutParams(-2, -2);
        verParams.setMargins(dp(8), 0, dp(6), 0);
        checkUpdateRow.addView(versionChip, verParams);

        ImageView checkChevron = settingsRowChevron();
        checkUpdateRow.addView(checkChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        aboutCardView.addView(checkUpdateRow, fullWidth());

        View aboutDivider = new View(this);
        LinearLayout.LayoutParams aboutDivParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        aboutDivParams.setMargins(0, dp(11), 0, dp(11));
        aboutCardView.addView(aboutDivider, aboutDivParams);

        LinearLayout releasesRow = new LinearLayout(this);
        releasesRow.setOrientation(LinearLayout.HORIZONTAL);
        releasesRow.setGravity(Gravity.CENTER_VERTICAL);
        releasesRow.setClickable(true);
        releasesRow.setFocusable(true);
        LinearLayout relTextCol = new LinearLayout(this);
        relTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView releasesTitle = text("发行说明与历史版本", 13.5f, true, theme.textPrimary);
        TextView releasesSub = text("在 GitHub 查看更新日志与历史发布", 11f, false, theme.textMuted);
        relTextCol.addView(releasesTitle, fullWidth());
        relTextCol.addView(releasesSub, margins(0, 2, 0, 0));
        releasesRow.addView(relTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView releasesChevron = settingsRowChevron();
        releasesRow.addView(releasesChevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        aboutCardView.addView(releasesRow, fullWidth());

        checkUpdateRow.setOnClickListener(v -> checkForRelease(dialog, checkUpdateRow, updateStatusSub, version));
        releasesRow.setOnClickListener(v -> openReleaseUrl(ReleaseUpdate.RELEASES));

        applySettingsTheme = () -> {
            SmartisanPalette palette = theme;
            settingsBackdropSource.setBackground(pageBackground(palette));
            scroll.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            body.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            applySystemBarTheme(dialog.getWindow(), palette);
            settingsTopBarGlass.setGlassStyle(palette.style, palette.isDark);
            if (palette.glass) {
                topBar.setBackground(null);
            } else {
                topBar.setBackground(new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{palette.titleBarTop, palette.titleBarBottom}));
            }
            topDivider.setVisibility(palette.glass ? View.GONE : View.VISIBLE);
            topDivider.setBackgroundColor(palette.titleBarBorder);
            topShadow.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{palette.titleBarShadowStart, 0x00000000}));
            title.setTextColor(palette.textPrimary);
            styleTitleBarIconButton(back, R.drawable.ic_smartisan_back, palette);

            for (TextView header : new TextView[]{appearanceHeader, appsHeader, panelHeader, helpHeader, aboutHeader}) {
                header.setTextColor(palette.textSection);
            }
            for (LiquidGlassEngine.LiquidGlassCardLayout card : new LiquidGlassEngine.LiquidGlassCardLayout[]{
                    appearanceCard, appsCardView, panelCardView, helpCardView, aboutCardView}) {
                styleCard(card, palette, palette.cardBg);
            }
            styleLabel.setTextColor(palette.textPrimary);
            modeLabel.setTextColor(palette.textPrimary);
            appearanceDivider.setBackgroundColor(palette.divider);
            wallpaperDivider.setBackgroundColor(palette.divider);
            wallpaperTitle.setTextColor(palette.textPrimary);
            wallpaperSub.setTextColor(palette.textMuted);
            wallpaperRow.setBackground(settingsOptionRowBackground(palette));
            styleSettingsChevron(wallpaperChevron, palette);
            styleSegmentTray(styleTray, styleTabs, palette.style.ordinal(), palette);
            styleSegmentTray(modeTray, modeTabs, themeMode, palette);

            tilesTitle.setTextColor(palette.textPrimary);
            tilesSub.setTextColor(palette.textMuted);
            tilesRow.setBackground(settingsOptionRowBackground(palette));
            styleSettingsChevron(tilesChevron, palette);
            panelDivider.setBackgroundColor(palette.divider);
            notifPermTitle.setTextColor(palette.textPrimary);
            notifPermSub.setTextColor(palette.textMuted);
            notifPermRow.setBackground(settingsOptionRowBackground(palette));
            styleSettingsChevron(notifPermChevron, palette);

            sysAppsTitle.setTextColor(palette.textPrimary);
            sysAppsSub.setTextColor(palette.textMuted);
            systemApps.setTrackTintList(null);
            systemApps.setThumbTintList(null);
            systemApps.setTrackDrawable(buildSmartisanSwitchTrack(palette));
            systemApps.setThumbDrawable(buildSmartisanSwitchThumb(palette));
            // A replacement track starts in its default state even on a checked switch.
            systemApps.refreshDrawableState();
            iconPackTitle.setTextColor(palette.textPrimary);
            iconPackSub.setTextColor(palette.textMuted);
            iconPackDivider.setBackgroundColor(palette.divider);
            iconPackRow.setBackground(settingsOptionRowBackground(palette));
            styleSettingsChevron(iconPackChevron, palette);

            helpTitle.setTextColor(palette.textPrimary);
            helpSub.setTextColor(palette.textMuted);
            Drawable guideDrawable = getDrawable(R.drawable.ic_help_guide);
            if (guideDrawable != null) {
                Drawable tintedGuide = guideDrawable.mutate();
                tintedGuide.setTint(palette.textSecondary);
                helpIcon.setImageDrawable(tintedGuide);
            }
            styleSettingsChevron(helpChevron, palette);
            styleSettingsChevron(checkChevron, palette);
            styleSettingsChevron(releasesChevron, palette);

            checkUpdateTitle.setTextColor(palette.textPrimary);
            if (!updateCheckRunning && ("当前版本 v" + version).contentEquals(updateStatusSub.getText())) {
                updateStatusSub.setTextColor(palette.textMuted);
            }
            versionChip.setTextColor(palette.textSecondary);
            versionChip.setBackground(roundedCard(palette.chipBg, palette.chipBorder, 7));
            versionChip.setPadding(dp(8), dp(3), dp(8), dp(3));
            aboutDivider.setBackgroundColor(palette.divider);
            releasesTitle.setTextColor(palette.textPrimary);
            releasesSub.setTextColor(palette.textMuted);
            appsRow.setBackground(settingsOptionRowBackground(palette));
            helpRow.setBackground(settingsOptionRowBackground(palette));
            checkUpdateRow.setBackground(settingsOptionRowBackground(palette));
            releasesRow.setBackground(settingsOptionRowBackground(palette));
            settingsTopBarGlass.invalidateBackdrop();
        };

        dialog.setContentView(dialogRoot);
        dialog.setOnDismissListener(ignored -> {
            settingsDialog = null;
            applySettingsTheme = null;
            externalWallpaperStatusView = null;
            quickTileSummaryView = null;
            notificationAccessSummaryView = null;
        });
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setLayout(-1, -1);
        applySettingsTheme.run();
        dialogRoot.requestApplyInsets();
    }

    private String iconPackSelectionLabel(String packageName) {
        if (packageName == null || packageName.isEmpty()) return "默认图标（应用或系统资源）";
        try {
            android.content.pm.ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            return String.valueOf(getPackageManager().getApplicationLabel(info)) + "（未覆盖项使用默认图标）";
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return "所选图标包不可用，当前显示默认图标";
        }
    }

    private void showIconPackPicker(TextView summary) {
        List<IconPackManager.PackInfo> packs = IconPackManager.discover(this);
        CharSequence[] labels = new CharSequence[packs.size() + 1];
        labels[0] = "默认图标（应用或系统资源）";
        int checked = 0;
        for (int i = 0; i < packs.size(); i++) {
            IconPackManager.PackInfo pack = packs.get(i);
            labels[i + 1] = pack.label;
            if (pack.packageName.equals(selectedIconPack)) checked = i + 1;
        }
        new android.app.AlertDialog.Builder(this, theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("应用图标")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    String packageName = which == 0 ? "" : packs.get(which - 1).packageName;
                    getPreferences(MODE_PRIVATE).edit().putString(PREF_APP_ICON_PACK, packageName).apply();
                    for (MainActivity activity : activeThemeTargets()) {
                        if (activity.isFinishing() || activity.isDestroyed()) continue;
                        activity.selectedIconPack = packageName;
                        if (activity.iconPackManager == null) activity.iconPackManager = new IconPackManager(activity);
                        activity.iconPackManager.select(packageName);
                        activity.launcherIconCache.clear();
                        activity.panelLauncherIconCache.clear();
                        activity.recentIconCache.clear();
                        if (activity.appGrid != null) activity.rebuildAppsGrid();
                        if (activity.mousePointerView != null) {
                            activity.mousePointerView.invalidateRecentTasks();
                            activity.mousePointerView.invalidate();
                        }
                    }
                    if (summary != null) summary.setText(iconPackSelectionLabel(packageName));
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String externalWallpaperStatusLabel() {
        if (!ExternalWallpaperStore.hasWallpaper(this)) {
            return "未设置（默认跟随手机壁纸）";
        }
        return "已保存到 Pictures/BoxScreen";
    }

    private String quickTileSummaryLabel() {
        if (quickTileManager == null) return "默认开关布局";
        int cols = quickTileManager.getColumns();
        String colDesc = cols == QuickTileManager.COLUMNS_AUTO ? "宽度同应用" : "每行 " + cols + " 列";
        return "已启用 " + quickTileManager.enabledTiles().size() + " 个开关 · " + colDesc;
    }

    private String notificationAccessSummaryLabel() {
        return BoxScreenNotificationService.isPermissionGranted(this)
                ? "已授权（外接屏下拉面板可查看与清除通知）"
                : "未授权（点此通过 Shizuku 或系统设置开启）";
    }

    private void refreshSettingsSummaries() {
        if (externalWallpaperStatusView != null) {
            externalWallpaperStatusView.setText(externalWallpaperStatusLabel());
        }
        if (quickTileSummaryView != null) {
            quickTileSummaryView.setText(quickTileSummaryLabel());
        }
        if (notificationAccessSummaryView != null) {
            notificationAccessSummaryView.setText(notificationAccessSummaryLabel());
        }
    }

    private void showExternalWallpaperDialog() {
        int alertTheme = theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
        boolean exists = ExternalWallpaperStore.hasWallpaper(this);
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this, alertTheme)
                .setTitle("外接屏壁纸")
                .setMessage("图片会保存到 Pictures/BoxScreen/external_wallpaper.jpg，由外接屏壁纸模块应用。")
                .setPositiveButton("选择图片", (d, w) -> {
                    Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    picker.addCategory(Intent.CATEGORY_OPENABLE);
                    picker.setType("image/*");
                    startActivityForResult(picker, PICK_WALLPAPER_REQUEST);
                })
                .setNegativeButton("取消", null);
        if (exists) {
            builder.setNeutralButton("恢复默认", (d, w) -> {
                ExternalWallpaperStore.clear(this);
                refreshSettingsSummaries();
                Toast.makeText(this, "已清除外接屏自定义壁纸", Toast.LENGTH_SHORT).show();
            });
        }
        builder.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_WALLPAPER_REQUEST || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        new Thread(() -> {
            try {
                ExternalWallpaperStore.saveFromUri(this, uri);
                runOnUiThread(() -> {
                    refreshSettingsSummaries();
                    Toast.makeText(this, "已保存外接屏壁纸到 Pictures/BoxScreen", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.w(TAG, "save external wallpaper failed", e);
                runOnUiThread(() -> Toast.makeText(this,
                        "保存壁纸失败：" + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }, "boxscreen-save-wallpaper").start();
    }

    private void showQuickTileEditorDialog() {
        if (quickTileManager == null) return;
        int alertTheme = theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        scroll.addView(root, new FrameLayout.LayoutParams(-1, -2));

        TextView colLabel = text("开关宽度/列数", 13.5f, true, theme.textPrimary);
        root.addView(colLabel, margins(0, 0, 0, 6));
        LinearLayout colTray = buildSegmentTray();
        int[] colChoices = {QuickTileManager.COLUMNS_AUTO, 4, 5, 6};
        String[] colLabels = {"同应用", "4 列", "5 列", "6 列"};
        TextView[] colTabs = new TextView[colLabels.length];
        int selected = 0;
        for (int i = 0; i < colLabels.length; i++) {
            int index = i;
            TextView tab = text(colLabels[i], 11.5f, false, theme.textSecondary);
            tab.setGravity(Gravity.CENTER);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> {
                quickTileManager.setColumns(colChoices[index]);
                styleSegmentTray(colTray, colTabs, index, theme);
                refreshSettingsSummaries();
            });
            colTabs[i] = tab;
            colTray.addView(tab, new LinearLayout.LayoutParams(0, -1, 1f));
            if (colChoices[i] == quickTileManager.getColumns()) selected = i;
        }
        styleSegmentTray(colTray, colTabs, selected, theme);
        root.addView(colTray, new LinearLayout.LayoutParams(-1, dp(44)));

        TextView tipView = text("短按切换开关或触发动作，长按系统开关可直接跳转详细设置",
                11.5f, false, theme.textMuted);
        root.addView(tipView, margins(0, 8, 0, 4));

        Runnable[] rebuildList = new Runnable[1];
        Button addCustomBtn = new Button(this);
        addCustomBtn.setAllCaps(false);
        addCustomBtn.setText("添加自定义开关");
        addCustomBtn.setOnClickListener(v -> showAddCustomTileDialog(rebuildList[0]));
        root.addView(addCustomBtn, margins(0, 4, 0, 8));

        LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer, fullWidth());

        rebuildList[0] = () -> {
            listContainer.removeAllViews();
            List<QuickTileManager.TileSpec> all = quickTileManager.allTilesOrdered();
            List<QuickTileManager.TileSpec> enabled = quickTileManager.enabledTiles();
            for (QuickTileManager.TileSpec spec : all) {
                boolean isOn = quickTileManager.isEnabled(spec.id);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(6), dp(4), dp(6));

                Switch toggle = new Switch(this);
                toggle.setShowText(false);
                toggle.setChecked(isOn);
                toggle.setOnCheckedChangeListener((v, checked) -> {
                    quickTileManager.setEnabled(spec.id, checked);
                    refreshSettingsSummaries();
                    rebuildList[0].run();
                });
                row.addView(toggle, new LinearLayout.LayoutParams(-2, -2));

                String kind = spec.custom ? "自定义" : (spec.systemToggle ? "系统"
                        : (spec.settingsAction != null || spec.targetPackage != null ? "跳转" : "外屏"));
                TextView label = text(spec.label + " · " + kind,
                        13f, isOn, isOn ? theme.textPrimary : theme.textMuted);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.setMargins(dp(10), 0, dp(8), 0);
                row.addView(label, lp);

                if (spec.custom) {
                    Button delBtn = new Button(this);
                    delBtn.setText("删");
                    delBtn.setPadding(0, 0, 0, 0);
                    delBtn.setOnClickListener(v -> {
                        quickTileManager.removeCustomTile(spec.id);
                        refreshSettingsSummaries();
                        rebuildList[0].run();
                    });
                    row.addView(delBtn, new LinearLayout.LayoutParams(dp(44), dp(34)));
                }

                if (isOn) {
                    int idx = enabled.indexOf(spec);
                    Button upBtn = new Button(this);
                    upBtn.setText("↑");
                    upBtn.setPadding(0, 0, 0, 0);
                    upBtn.setEnabled(idx > 0);
                    upBtn.setOnClickListener(v -> {
                        quickTileManager.moveEnabledTile(spec.id, -1);
                        rebuildList[0].run();
                    });
                    row.addView(upBtn, new LinearLayout.LayoutParams(dp(40), dp(34)));

                    Button downBtn = new Button(this);
                    downBtn.setText("↓");
                    downBtn.setPadding(0, 0, 0, 0);
                    downBtn.setEnabled(idx >= 0 && idx < enabled.size() - 1);
                    downBtn.setOnClickListener(v -> {
                        quickTileManager.moveEnabledTile(spec.id, 1);
                        rebuildList[0].run();
                    });
                    row.addView(downBtn, new LinearLayout.LayoutParams(dp(40), dp(34)));
                }
                listContainer.addView(row, fullWidth());
            }
        };
        rebuildList[0].run();

        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this, alertTheme)
                .setTitle("定制快捷开关")
                .setView(scroll)
                .setPositiveButton("完成", null)
                .setNeutralButton("恢复默认", (d, w) -> {
                    quickTileManager.resetDefaults();
                    refreshSettingsSummaries();
                })
                .show();
        Window window = dialog.getWindow();
        if (window != null) {
            Rect bounds = new Rect();
            getWindow().getDecorView().getWindowVisibleDisplayFrame(bounds);
            int width = bounds.width();
            if (width <= 0) width = getResources().getDisplayMetrics().widthPixels;
            window.setLayout(Math.min(width, dp(560)), WindowManager.LayoutParams.WRAP_CONTENT);
        }
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void showAddCustomTileDialog(Runnable onAdded) {
        if (quickTileManager == null) return;
        int alertTheme = theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
        String[] presets = new String[]{
                "开发者选项 -> 定位到无线调试",
                "开发者选项",
                "个人热点设置",
                "位置信息设置",
                "显示与亮度设置",
                "应用管理",
                "选择已安装应用作为快捷卡片",
                "自定义系统设置 Action + 定位键"
        };
        new android.app.AlertDialog.Builder(this, alertTheme)
                .setTitle("添加自定义开关 / 快捷跳转")
                .setItems(presets, (d, which) -> {
                    switch (which) {
                        case 0:
                            quickTileManager.addCustomSettingsTile("无线调试页",
                                    android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
                                    "toggle_adb_wireless");
                            break;
                        case 1:
                            quickTileManager.addCustomSettingsTile("开发者选项",
                                    android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, null);
                            break;
                        case 2:
                            quickTileManager.addCustomSettingsTile("热点设置",
                                    "android.settings.TETHER_SETTINGS", null);
                            break;
                        case 3:
                            quickTileManager.addCustomSettingsTile("定位设置",
                                    android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS, null);
                            break;
                        case 4:
                            quickTileManager.addCustomSettingsTile("显示设置",
                                    android.provider.Settings.ACTION_DISPLAY_SETTINGS, null);
                            break;
                        case 5:
                            quickTileManager.addCustomSettingsTile("应用管理",
                                    android.provider.Settings.ACTION_APPLICATION_SETTINGS, null);
                            break;
                        case 6:
                            showPickAppForCustomTileDialog(onAdded);
                            return;
                        case 7:
                            showManualSettingsTileDialog(onAdded);
                            return;
                        default:
                            return;
                    }
                    refreshSettingsSummaries();
                    if (onAdded != null) onAdded.run();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showPickAppForCustomTileDialog(Runnable onAdded) {
        if (appEntries == null || appEntries.isEmpty()) refreshLaunchableApps();
        List<ResolveInfo> apps = new ArrayList<>(appEntries != null ? appEntries : Collections.emptyList());
        if (apps.isEmpty()) return;
        apps.sort((a, b) -> getLauncherLabel(a).compareToIgnoreCase(getLauncherLabel(b)));
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = getLauncherLabel(apps.get(i));
        }
        int alertTheme = theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
        new android.app.AlertDialog.Builder(this, alertTheme)
                .setTitle("选择要加入快捷开关的应用")
                .setItems(labels, (d, which) -> {
                    ResolveInfo info = apps.get(which);
                    if (info.activityInfo != null) {
                        quickTileManager.addCustomAppTile(labels[which],
                                info.activityInfo.packageName, info.activityInfo.name);
                        refreshSettingsSummaries();
                        if (onAdded != null) onAdded.run();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showManualSettingsTileDialog(Runnable onAdded) {
        int alertTheme = theme != null && theme.isDark
                ? android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK
                : android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(10), dp(18), dp(6));

        android.widget.EditText nameInput = new android.widget.EditText(this);
        nameInput.setHint("显示名称（如：无线调试）");
        form.addView(nameInput);

        android.widget.EditText actionInput = new android.widget.EditText(this);
        actionInput.setHint("Intent Action（如：android.settings.APPLICATION_DEVELOPMENT_SETTINGS）");
        actionInput.setText(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        form.addView(actionInput);

        android.widget.EditText keyInput = new android.widget.EditText(this);
        keyInput.setHint("可选定位键 :settings:fragment_args_key（如：toggle_adb_wireless）");
        keyInput.setText("toggle_adb_wireless");
        form.addView(keyInput);

        new android.app.AlertDialog.Builder(this, alertTheme)
                .setTitle("自定义系统设置跳转")
                .setView(form)
                .setPositiveButton("添加", (d, w) -> {
                    String name = nameInput.getText().toString().trim();
                    String action = actionInput.getText().toString().trim();
                    String key = keyInput.getText().toString().trim();
                    if (name.isEmpty() || action.isEmpty()) {
                        Toast.makeText(this, "名称和 Action 不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    quickTileManager.addCustomSettingsTile(name, action, key);
                    refreshSettingsSummaries();
                    if (onAdded != null) onAdded.run();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private volatile long lastNotifEnsureUptimeMs;

    private void ensureNotificationListenerPermissionAsync() {
        if (BoxScreenNotificationService.isConnected()) {
            BoxScreenNotificationService.refreshFromConnectedService();
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastNotifEnsureUptimeMs < 2500L) return;
        lastNotifEnsureUptimeMs = now;
        BoxScreenNotificationService.requestRebindIfNeeded(this);
        IDisplayService service = displayService;
        if (service == null) return;
        String component = BoxScreenNotificationService.componentString(this);
        new Thread(() -> {
            try {
                if (service.allowNotificationListener(component)) {
                    runOnUiThread(() -> {
                        refreshSettingsSummaries();
                        BoxScreenNotificationService.refreshFromConnectedService();
                        if (mousePointerView != null) mousePointerView.invalidate();
                    });
                }
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "auto allowNotificationListener failed", e);
            }
        }, "boxscreen-notif-perm").start();
    }

    private void grantOrOpenNotificationAccess() {
        if (BoxScreenNotificationService.isPermissionGranted(this)) {
            Toast.makeText(this, "已获得通知读取权限", Toast.LENGTH_SHORT).show();
            return;
        }
        IDisplayService service = displayService;
        if (service != null) {
            String component = BoxScreenNotificationService.componentString(this);
            new Thread(() -> {
                boolean ok = false;
                try {
                    ok = service.allowNotificationListener(component);
                } catch (RemoteException | RuntimeException e) {
                    Log.w(TAG, "allowNotificationListener failed", e);
                }
                boolean granted = ok && BoxScreenNotificationService.isPermissionGranted(this);
                runOnUiThread(() -> {
                    refreshSettingsSummaries();
                    if (granted) {
                        Toast.makeText(this, "已通过 Shizuku 授权读取通知", Toast.LENGTH_SHORT).show();
                    } else {
                        openNotificationListenerSystemSettings();
                    }
                });
            }, "boxscreen-grant-notif").start();
        } else {
            openNotificationListenerSystemSettings();
        }
    }

    private void openNotificationListenerSystemSettings() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (RuntimeException e) {
            Toast.makeText(this, "请前往系统设置授予 BoxScreen 通知访问权限", Toast.LENGTH_SHORT).show();
        }
    }

    private TextView settingsHeader(LinearLayout body, String label) {
        TextView header = text(label, 12.5f, true, theme.textSection);
        body.addView(header, margins(6, 0, 6, 6));
        return header;
    }

    private LiquidGlassEngine.LiquidGlassCardLayout settingsGlassCard(LinearLayout body, int bottomMarginDp) {
        LiquidGlassEngine.LiquidGlassCardLayout card = new LiquidGlassEngine.LiquidGlassCardLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        body.addView(card, margins(0, 0, 0, bottomMarginDp));
        return card;
    }

    private ImageView createTitleBarIconButton(int drawableRes, String contentDesc, View.OnClickListener onClick) {
        ImageView iv = new ImageView(this);
        iv.setContentDescription(contentDesc);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setPadding(dp(7), dp(7), dp(7), dp(7));
        iv.setClickable(true);
        iv.setFocusable(true);
        iv.setOnClickListener(onClick);
        if (theme != null) styleTitleBarIconButton(iv, drawableRes, theme);
        return iv;
    }

    private void styleTitleBarIconButton(ImageView iv, int drawableRes, SmartisanPalette palette) {
        if (iv == null || palette == null) return;
        if (palette.glass) {
            Drawable d = getDrawable(drawableRes);
            if (d != null) {
                Drawable tinted = d.mutate();
                tinted.setTint(palette.titleBarIcon);
                iv.setImageDrawable(tinted);
            }
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_pressed},
                    new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                            palette.isDark, dp(18), palette.btnPressedTop, palette.btnPressedBottom,
                            palette.btnPressedBorder, palette.isDark ? 0x60ffffff : 0xd8ffffff, Math.max(1f, dp(1))));
            states.addState(new int[0],
                    new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                            palette.isDark, dp(18), palette.btnTop, palette.btnBottom,
                            palette.btnBorder, palette.isDark ? 0x52ffffff : 0xc0ffffff, Math.max(1f, dp(1))));
            iv.setBackground(states);
            iv.setPadding(dp(8), dp(8), dp(8), dp(8));
        } else {
            Drawable normal = getDrawable(drawableRes);
            Drawable pressed = normal != null && normal.getConstantState() != null
                    ? normal.getConstantState().newDrawable(getResources()).mutate()
                    : getDrawable(drawableRes);
            if (normal != null) {
                normal = normal.mutate();
                normal.setTint(palette.titleBarIcon);
            }
            if (pressed != null) {
                pressed = pressed.mutate();
                int normalAlpha = (palette.titleBarIcon >>> 24) & 0xff;
                int pressedAlpha = Math.max(48, Math.round(normalAlpha * 0.55f));
                pressed.setTint((palette.titleBarIcon & 0x00ffffff) | (pressedAlpha << 24));
            }
            if (normal != null && pressed != null) {
                StateListDrawable iconStates = new StateListDrawable();
                iconStates.addState(new int[]{android.R.attr.state_pressed}, pressed);
                iconStates.addState(new int[0], normal);
                iv.setImageDrawable(iconStates);
            } else if (normal != null) {
                iv.setImageDrawable(normal);
            }
            iv.setBackground(null);
            iv.setPadding(dp(7), dp(7), dp(7), dp(7));
        }
    }

    private ImageView settingsRowChevron() {
        ImageView chevron = new ImageView(this);
        chevron.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        if (theme != null) styleSettingsChevron(chevron, theme);
        return chevron;
    }

    private void styleSettingsChevron(ImageView chevron, SmartisanPalette palette) {
        if (chevron == null || palette == null) return;
        Drawable d = getDrawable(R.drawable.ic_chevron_right);
        if (d != null) {
            Drawable tinted = d.mutate();
            tinted.setTint(palette.textMuted);
            chevron.setImageDrawable(tinted);
        }
    }

    private LinearLayout buildSegmentTray() {
        LinearLayout tray = new LinearLayout(this);
        tray.setOrientation(LinearLayout.HORIZONTAL);
        tray.setGravity(Gravity.CENTER_VERTICAL);
        tray.setPadding(dp(2), dp(2), dp(2), dp(2));
        return tray;
    }

    private TextView[] addSegmentOptions(LinearLayout tray, String[] labels,
                                         java.util.function.IntConsumer onSelect) {
        TextView[] tabs = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            TextView tab = text(labels[i], 11.5f, false, theme.textSecondary);
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(dp(28));
            tab.setSingleLine();
            int padding = dp(getResources().getConfiguration().screenWidthDp < 340 ? 5 : 9);
            tab.setPadding(padding, 0, padding, 0);
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> onSelect.accept(index));
            tray.addView(tab, new LinearLayout.LayoutParams(-2, -1));
            tabs[i] = tab;
        }
        return tabs;
    }

    private void styleSegmentTray(LinearLayout tray, TextView[] tabs, int selectedIndex,
                                  SmartisanPalette palette) {
        if (palette.clearGlass) {
            tray.setBackground(roundedCard(palette.searchBgTop, palette.searchBorder, 12));
        } else if (palette.glass) {
            tray.setBackground(new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                    palette.isDark, dp(12), palette.searchBgTop, palette.searchBgBottom,
                    palette.searchBorder, palette.isDark ? 0x24ffffff : 0x60ffffff, Math.max(1f, dp(1))));
        } else {
            GradientDrawable trayBg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{palette.searchBgTop, palette.searchBgBottom});
            trayBg.setCornerRadius(dp(8));
            trayBg.setStroke(Math.max(1, dp(1)), palette.searchBorder);
            tray.setBackground(trayBg);
        }
        tray.setPadding(dp(2), dp(2), dp(2), dp(2));
        for (int i = 0; i < tabs.length; i++) {
            TextView tab = tabs[i];
            int pl = tab.getPaddingLeft();
            int pt = tab.getPaddingTop();
            int pr = tab.getPaddingRight();
            int pb = tab.getPaddingBottom();
            tab.setSelected(i == selectedIndex);
            if (i == selectedIndex) {
                if (palette.clearGlass) {
                    tab.setBackground(roundedCard(palette.isDark ? 0x504bb6da : 0xdeffffff,
                            palette.cardBorder, 10));
                } else if (palette.glass) {
                    tab.setBackground(new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                            palette.isDark, dp(10), palette.btnTop, palette.btnBottom,
                            palette.btnBorder, palette.isDark ? 0x66ffffff : 0xe0ffffff, Math.max(1f, dp(1))));
                } else {
                    int top = palette.isDark ? 0xff4c525c : palette.btnTop;
                    int bot = palette.isDark ? 0xff3f444d : palette.btnBottom;
                    int border = palette.isDark ? 0xff262930 : palette.btnBorder;
                    tab.setBackground(buildBeveledFace(top, bot, border, palette.btnShadow, 6, false));
                }
                tab.setTextColor(palette.textPrimary);
                tab.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tab.setBackground(null);
                tab.setTextColor(palette.textSecondary);
                tab.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
            tab.setPadding(pl, pt, pr, pb);
        }
    }

    private String installedVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "未知";
        }
    }

    private void checkForRelease(android.app.Dialog dialog, View triggerRow, TextView status, String current) {
        if (updateCheckRunning) {
            status.setTextColor(theme.accentBlueText);
            status.setText("正在检查更新，请稍候…");
            return;
        }
        if (!ReleaseUpdate.isVersion(current)) {
            status.setTextColor(theme.amberText);
            status.setText("无法比较版本号，可在下方发布页查看");
            return;
        }
        updateCheckRunning = true;
        triggerRow.setEnabled(false);
        triggerRow.setAlpha(0.65f);
        status.setTextColor(theme.accentBlueText);
        status.setText("正在检查更新…");
        new Thread(() -> {
            ReleaseUpdate result;
            try {
                result = ReleaseUpdate.fetch();
            } catch (Exception e) {
                Log.w(TAG, "Unable to check GitHub release", e);
                result = null;
            }
            ReleaseUpdate release = result;
            runOnUiThread(() -> {
                updateCheckRunning = false;
                if (settingsDialog != dialog || !dialog.isShowing() || isDestroyed()) return;
                triggerRow.setEnabled(true);
                triggerRow.setAlpha(1f);
                if (release == null) {
                    status.setTextColor(theme.amberText);
                    status.setText("检查失败，点击重试");
                    return;
                }
                if (!release.isNewerThan(current)) {
                    status.setTextColor(theme.accentBlueText);
                    status.setText("已是最新版本");
                    return;
                }
                status.setTextColor(theme.accentBlueText);
                status.setText(release.downloadUrl == null
                        ? "发现新版本 v" + release.version + " · 点击查看"
                        : "发现新版本 v" + release.version + " · 点击下载");
                String notes = release.notes.length() > 6000
                        ? release.notes.substring(0, 6000) + "…" : release.notes;
                new android.app.AlertDialog.Builder(this, theme.isDark
                        ? android.R.style.Theme_Material_Dialog_Alert
                        : android.R.style.Theme_Material_Light_Dialog_Alert)
                        .setTitle("BoxScreen v" + release.version)
                        .setMessage(notes.isEmpty() ? "可在 GitHub 查看发布详情。" : notes)
                        .setNegativeButton("稍后", null)
                        .setPositiveButton(release.downloadUrl == null ? "查看发布页" : "下载更新",
                                (ignored, which) -> openReleaseUrl(release.downloadUrl == null
                                        ? release.pageUrl : release.downloadUrl))
                        .show();
            });
        }, "BoxScreen-release-check").start();
    }

    private void openReleaseUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "未找到可以打开 GitHub 的浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    private void showOperationGuideDialog() {
        if (isFinishing() || isDestroyed()) return;
        if (guideDialog != null && guideDialog.isShowing()) return;
        String html = readGuideAssetHtml();
        if (html == null) {
            Toast.makeText(this, "无法打开帮助文档", Toast.LENGTH_SHORT).show();
            return;
        }
        int dialogTheme = theme != null && theme.isDark
                ? android.R.style.Theme_Material_NoActionBar
                : android.R.style.Theme_Material_Light_NoActionBar;
        android.app.Dialog dialog = new android.app.Dialog(this, dialogTheme);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }

        guideContainer = new LinearLayout(this);
        guideContainer.setOrientation(LinearLayout.VERTICAL);

        guideTopBar = new LinearLayout(this);
        guideTopBar.setOrientation(LinearLayout.VERTICAL);
        guideTopBar.setOnApplyWindowInsetsListener((view, insets) -> {
            int topInset;
            if (Build.VERSION.SDK_INT >= 30) {
                topInset = insets.getInsets(WindowInsets.Type.statusBars()).top;
            } else {
                topInset = insets.getSystemWindowInsetTop();
            }
            view.setPadding(0, topInset, 0, 0);
            return insets;
        });

        FrameLayout topBarInner = new FrameLayout(this);
        topBarInner.setPadding(dp(14), 0, dp(14), 0);
        guideTopBar.addView(topBarInner, new LinearLayout.LayoutParams(-1, dp(52)));

        guideTitleView = text("帮助文档", 17, true, theme.textPrimary);
        guideTitleView.setLetterSpacing(0.02f);
        topBarInner.addView(guideTitleView, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        guideCloseButton = createTitleBarIconButton(R.drawable.ic_smartisan_back, "返回", v -> dialog.dismiss());
        topBarInner.addView(guideCloseButton, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.START | Gravity.CENTER_VERTICAL));

        guideTopDivider = new View(this);
        guideTopBar.addView(guideTopDivider, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        guideContainer.addView(guideTopBar, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout webFrame = new FrameLayout(this);
        webFrame.setOnApplyWindowInsetsListener((view, insets) -> {
            int bottomInset;
            if (Build.VERSION.SDK_INT >= 30) {
                bottomInset = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            } else {
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(0, 0, 0, bottomInset);
            return insets;
        });

        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request == null ? null : request.getUrl();
                return url == null || !url.toString().startsWith(GUIDE_BASE_URL);
            }
        });
        boolean useDark = theme != null && theme.isDark;
        html = html.replaceFirst("<html lang=\"zh-CN\">",
                useDark ? "<html lang=\"zh-CN\" class=\"dark\">" : "<html lang=\"zh-CN\" class=\"light\">");
        webView.loadDataWithBaseURL(GUIDE_BASE_URL, html, "text/html", "utf-8", null);
        webFrame.addView(webView, new FrameLayout.LayoutParams(-1, -1));

        guideTopShadow = new View(this);
        webFrame.addView(guideTopShadow, new FrameLayout.LayoutParams(-1, dp(4), Gravity.TOP));
        guideContainer.addView(webFrame, new LinearLayout.LayoutParams(-1, 0, 1f));

        dialog.setContentView(guideContainer);
        dialog.setCancelable(true);
        dialog.setOnDismissListener(d -> {
            if (guideWebView != null) {
                if (guideWebView.getParent() instanceof android.view.ViewGroup parent) {
                    parent.removeView(guideWebView);
                }
                guideWebView.stopLoading();
                guideWebView.loadUrl("about:blank");
                guideWebView.destroy();
                guideWebView = null;
            }
            if (guideDialog == d) {
                guideDialog = null;
                guideContainer = null;
                guideTopBar = null;
                guideTitleView = null;
                guideCloseButton = null;
                guideTopDivider = null;
                guideTopShadow = null;
            }
        });
        guideDialog = dialog;
        guideWebView = webView;
        applyGuideDialogTheme();
        dialog.show();
    }

    private void dismissGuideDialog() {
        if (guideDialog != null) {
            try { guideDialog.dismiss(); }
            catch (RuntimeException ignored) { }
            guideDialog = null;
        }
    }

    private String readGuideAssetHtml() {
        try (InputStream in = getAssets().open(GUIDE_ASSET_NAME);
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (IOException e) {
            Log.e(TAG, "failed to load guide asset " + GUIDE_ASSET_NAME, e);
            return null;
        }
    }

    private void status(String text) {
        if (statusView == null) return;
        if (text == null || text.isEmpty()) {
            statusView.setText("");
            statusView.setVisibility(View.GONE);
        } else {
            statusView.setText(text);
            statusView.setVisibility(View.VISIBLE);
        }
        if (homeTopBarGlass != null) homeTopBarGlass.invalidateBackdrop();
    }

    private TextView text(String value, int size, boolean bold) {
        return text(value, (float) size, bold, theme.textPrimary);
    }

    private TextView text(String value, float size, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundedCard(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if ((stroke >>> 24) != 0) d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    private Drawable pageBackground(SmartisanPalette palette) {
        if (!palette.glass) return new android.graphics.drawable.ColorDrawable(palette.pageBg);
        return palette.clearGlass ? new LiquidGlassEngine.ClearBackdropDrawable(palette.isDark)
                : new LiquidGlassEngine.LiquidAuroraBackdropDrawable(palette.isDark);
    }

    private void styleCard(LiquidGlassEngine.LiquidGlassCardLayout card, SmartisanPalette t, int flatColor) {
        card.configureGlass(t.style, t.isDark, t.glass ? 15f : 12f);
        if (!t.glass) card.setBackground(buildSmartisanCard(flatColor, t.cardBorder, t.cardShadow, 12));
    }

    private Drawable buildSmartisanCard(int bgColor, int borderColor, int shadowColor, int radiusDp) {
        GradientDrawable shadow = new GradientDrawable();
        shadow.setColor(shadowColor);
        shadow.setCornerRadius(dp(radiusDp));
        GradientDrawable body = roundedCard(bgColor, borderColor, radiusDp);
        LayerDrawable layer = new LayerDrawable(new Drawable[]{shadow, body});
        int lip = Math.max(1, dp(1));
        layer.setLayerInset(0, 0, lip, 0, 0);
        layer.setLayerInset(1, 0, 0, 0, lip);
        return layer;
    }

    private Drawable buildBeveledFace(int top, int bottom, int border, int shadowColor, int radiusDp, boolean pressed) {
        if (theme != null && theme.clearGlass) return roundedCard(top, border, radiusDp + 2);
        if (theme != null && theme.glass) {
            return new LiquidGlassEngine.LiquidGlassSurfaceDrawable(
                    theme.isDark, dp(radiusDp + 2), top, bottom, border,
                    theme.isDark ? 0x58ffffff : 0xd0ffffff, Math.max(1f, dp(1)));
        }
        int effectiveRadius = dp(Math.min(radiusDp, 7));
        GradientDrawable face = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        face.setCornerRadius(effectiveRadius);
        face.setStroke(Math.max(1, dp(1)), border);
        if (pressed || (shadowColor >>> 24) == 0) {
            return new InsetDrawable(face, 0, dp(1), 0, Math.max(1, dp(1)));
        }
        GradientDrawable shadow = new GradientDrawable();
        shadow.setColor(shadowColor);
        shadow.setCornerRadius(effectiveRadius);
        LayerDrawable layer = new LayerDrawable(new Drawable[]{shadow, face});
        int lip = Math.max(1, dp(1));
        layer.setLayerInset(0, 0, lip, 0, 0);
        layer.setLayerInset(1, 0, 0, 0, lip);
        return layer;
    }

    private void styleBevelButton(Button b,
            int normalTop, int normalBottom, int normalBorder,
            int pressedTop, int pressedBottom, int pressedBorder,
            int disabledBg, int disabledBorder, int shadowColor,
            int textColor, int radiusDp) {
        int pl = b.getPaddingLeft();
        int pt = b.getPaddingTop();
        int pr = b.getPaddingRight();
        int pb = b.getPaddingBottom();
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
                roundedCard(disabledBg, disabledBorder, radiusDp));
        states.addState(new int[]{android.R.attr.state_pressed},
                buildBeveledFace(pressedTop, pressedBottom, pressedBorder, shadowColor, radiusDp, true));
        states.addState(new int[0],
                buildBeveledFace(normalTop, normalBottom, normalBorder, shadowColor, radiusDp, false));
        b.setBackground(states);
        b.setPadding(pl, pt, pr, pb);
        b.setTextColor(textColor);
        b.setStateListAnimator(null);
        b.setElevation(0f);
    }

    private void styleNeutralBevelButton(Button b, SmartisanPalette t, int radiusDp) {
        styleBevelButton(b, t.btnTop, t.btnBottom, t.btnBorder,
                t.btnPressedTop, t.btnPressedBottom, t.btnPressedBorder,
                t.btnDisabledBg, t.btnDisabledBorder, t.btnShadow,
                t.textPrimary, radiusDp);
    }

    private void styleFlatDisabledButton(Button b, SmartisanPalette t, int radiusDp) {
        int pl = b.getPaddingLeft();
        int pt = b.getPaddingTop();
        int pr = b.getPaddingRight();
        int pb = b.getPaddingBottom();
        b.setBackground(roundedCard(t.btnDisabledBg, t.btnDisabledBorder, radiusDp));
        b.setPadding(pl, pt, pr, pb);
        b.setTextColor(t.textDisabled);
        b.setStateListAnimator(null);
        b.setElevation(0f);
    }

    private void styleAccentRedButton(Button b, SmartisanPalette t, int radiusDp) {
        styleBevelButton(b, t.accentRedTop, t.accentRedBottom, t.accentRedBorder,
                t.accentRedPressedTop, t.accentRedPressedBottom, t.accentRedPressedBorder,
                t.btnDisabledBg, t.btnDisabledBorder, t.btnShadow,
                0xffffffff, radiusDp);
    }

    private void styleSoftRedButton(Button b, SmartisanPalette t, int radiusDp) {
        styleBevelButton(b, t.softRedTop, t.softRedBottom, t.softRedBorder,
                t.softRedPressedTop, t.softRedPressedBottom, t.softRedBorder,
                t.btnDisabledBg, t.btnDisabledBorder, t.btnShadow,
                t.softRedText, radiusDp);
    }

    private Drawable buildSmartisanSwitchTrack(SmartisanPalette t) {
        GradientDrawable on = new GradientDrawable();
        on.setSize(dp(42), dp(24));
        on.setColor(t.switchOnTrack);
        on.setCornerRadius(dp(12));
        on.setStroke(Math.max(1, dp(1)), t.switchOnBorder);

        GradientDrawable off = new GradientDrawable();
        off.setSize(dp(42), dp(24));
        off.setColor(t.switchOffTrack);
        off.setCornerRadius(dp(12));
        off.setStroke(Math.max(1, dp(1)), t.switchOffBorder);

        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, on);
        track.addState(new int[0], off);
        return track;
    }

    private Drawable buildSmartisanSwitchThumb(SmartisanPalette t) {
        GradientDrawable knob = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.sliderThumbTop, t.sliderThumbBottom});
        knob.setSize(dp(18), dp(18));
        knob.setShape(GradientDrawable.OVAL);
        knob.setStroke(Math.max(1, dp(1)), t.sliderThumbBorder);
        return new InsetDrawable(knob, dp(3), dp(3), dp(3), dp(3));
    }

    private Drawable buildTileBackground(SmartisanPalette t, boolean selectedInEdit) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                roundedCard(t.tilePressedBg, 0x00000000, 10));
        if (selectedInEdit) {
            states.addState(new int[0], roundedCard(t.tileFavEditBg, t.tileFavEditBorder, 10));
        } else {
            states.addState(new int[0], roundedCard(0x00000000, 0x00000000, 10));
        }
        return states;
    }

    private Drawable settingsOptionRowBackground(SmartisanPalette palette) {
        if (palette == null) return roundedCard(0x00000000, 0x00000000, 10);
        if (!palette.glass) return buildTileBackground(palette, false);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                roundedCard(0x00000000, 0x00000000, 10));
        states.addState(new int[0], roundedCard(0x00000000, 0x00000000, 10));
        return states;
    }

    private TextView createFavoriteBadgeView(boolean editMode, boolean checked) {
        TextView badge = new TextView(this);
        badge.setGravity(Gravity.CENTER);
        badge.setTextSize(editMode ? 10 : 9);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        updateFavoriteBadgeView(badge, editMode, checked);
        return badge;
    }

    private void updateFavoriteBadgeView(TextView badge, boolean editMode, boolean checked) {
        if (badge == null || theme == null) return;
        if (checked) {
            GradientDrawable red = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{theme.accentRedTop, theme.accentRedBottom});
            red.setShape(GradientDrawable.OVAL);
            red.setStroke(Math.max(1, dp(1)), theme.cardBg);
            badge.setBackground(red);
            badge.setTextColor(0xffffffff);
            badge.setText(editMode ? "✓" : "★");
        } else {
            GradientDrawable empty = new GradientDrawable();
            empty.setShape(GradientDrawable.OVAL);
            empty.setColor(theme.isDark ? 0x661e2025 : 0xd0ffffff);
            empty.setStroke(Math.max(1, dp(1)), theme.textMuted);
            badge.setBackground(empty);
            badge.setText("");
        }
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTypeface(null, android.graphics.Typeface.BOLD);
        b.setMinHeight(dp(42));
        b.setMinimumHeight(dp(42));
        b.setPadding(dp(10), 0, dp(10), 0);
        if (theme != null) styleNeutralBevelButton(b, theme, 9);
        return b;
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams margins(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = fullWidth();
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return p;
    }

    private LinearLayout.LayoutParams cardMargins() { return margins(0, 6, 0, 12); }

    private LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, -2, 1f);
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private float dp(float value) { return value * getResources().getDisplayMetrics().density; }

}
