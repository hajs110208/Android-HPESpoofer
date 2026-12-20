package com.hajs110208.hpespoofer;

import android.content.pm.FeatureInfo;
import android.os.Build;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

/**
 * Presents the device as a Google Play Games on PC device.
 *
 * <ul>
 *   <li>Every app in the module scope sees the HPE_EXPERIENCE system feature and can load the
 *       app-inputmapping classes.</li>
 *   <li>Only the packages listed in the "targets" setting also get android.os.Build rewritten.</li>
 * </ul>
 */
public class HpeSpoofer implements IXposedHookZygoteInit, IXposedHookLoadPackage {
    private static final String TAG = "[HPESpoofer] ";
    private static final String FEATURE = "com.google.android.play.feature.HPE_EXPERIENCE";
    private static final String INPUT_MAPPING_CLASS =
            "com.google.android.libraries.play.hpe.InputMappingSharedLib";

    private static String modulePath;

    @Override
    public void initZygote(StartupParam startupParam) {
        modulePath = startupParam.modulePath;
    }

    @Override
    public void handleLoadPackage(LoadPackageParam lpparam) {
        if (!lpparam.isFirstApplication) return;
        try {
            hookFeatures(lpparam.classLoader);
            injectInputMapping(lpparam.classLoader);

            XSharedPreferences prefs = new XSharedPreferences(Config.PACKAGE, Config.PREFS);
            final boolean[] target = {false};
            final String process = lpparam.processName;
            Config.forEachLine(prefs.getString(Config.KEY_TARGETS, Config.DEFAULT_TARGETS), pkg -> {
                if (Config.processMatches(process, pkg)) target[0] = true;
            });
            if (target[0]) spoofBuild(prefs.getString(Config.KEY_SPOOF, Config.DEFAULT_SPOOF));
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed in " + lpparam.processName + ": " + t);
        }
    }

    // ---- Build -------------------------------------------------------------------------------

    /** Each line is FIELD=value, naming a static String field of android.os.Build. */
    private static void spoofBuild(String conf) {
        Config.forEachLine(conf, line -> {
            int eq = line.indexOf('=');
            if (eq <= 0) return;
            String name = line.substring(0, eq).trim();
            String value = line.substring(eq + 1);
            try {
                Field field = Build.class.getDeclaredField(name);
                if (!Modifier.isStatic(field.getModifiers()) || field.getType() != String.class) {
                    return;
                }
                field.setAccessible(true);
                field.set(null, value);
            } catch (Throwable t) {
                XposedBridge.log(TAG + "cannot set Build." + name + ": " + t);
            }
        });
    }

    // ---- HPE_EXPERIENCE feature --------------------------------------------------------------

    private static void hookFeatures(ClassLoader cl) {
        Class<?> pm = XposedHelpers.findClassIfExists("android.app.ApplicationPackageManager", cl);
        if (pm == null) {
            XposedBridge.log(TAG + "ApplicationPackageManager not found");
            return;
        }

        XC_MethodHook hasFeature = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (FEATURE.equals(param.args[0])) param.setResult(true);
            }
        };
        try {
            XposedHelpers.findAndHookMethod(pm, "hasSystemFeature", String.class, hasFeature);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hasSystemFeature(String): " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(pm, "hasSystemFeature", String.class, int.class,
                    hasFeature);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hasSystemFeature(String, int): " + t);
        }

        try {
            XposedHelpers.findAndHookMethod(pm, "getSystemAvailableFeatures", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    FeatureInfo[] features = (FeatureInfo[]) param.getResult();
                    int length = features == null ? 0 : features.length;
                    for (int i = 0; i < length; i++) {
                        if (FEATURE.equals(features[i].name)) return;
                    }
                    FeatureInfo info = new FeatureInfo();
                    info.name = FEATURE;
                    FeatureInfo[] out = features == null
                            ? new FeatureInfo[1] : Arrays.copyOf(features, length + 1);
                    out[length] = info;
                    param.setResult(out);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "getSystemAvailableFeatures: " + t);
        }
    }

    // ---- app-inputmapping shared library -----------------------------------------------------

    /**
     * The Magisk module shipped app-inputmapping as a system shared library. Here the same
     * classes live in this APK, and are added to the app's class loader when the system does
     * not already provide them.
     */
    private static void injectInputMapping(ClassLoader cl) {
        try {
            cl.loadClass(INPUT_MAPPING_CLASS);
            return; // already provided by the system, or already injected
        } catch (ClassNotFoundException ignored) {
            // fall through and inject
        }

        String apk = findModulePath();
        if (apk == null) {
            XposedBridge.log(TAG + "module APK path unknown, input mapping not injected");
            return;
        }
        Object pathList = XposedHelpers.getObjectField(cl, "pathList");
        try {
            XposedHelpers.callMethod(pathList, "addDexPath",
                    new Class<?>[] {String.class, File.class, boolean.class}, apk, null, false);
        } catch (Throwable t) {
            XposedHelpers.callMethod(pathList, "addDexPath",
                    new Class<?>[] {String.class, File.class}, apk, null);
        }
    }

    private static String findModulePath() {
        if (modulePath != null) return modulePath;
        // Fallback: the module's own class loader prints the APK it was loaded from.
        Matcher m = Pattern.compile("zip file \"([^\"]+)\"")
                .matcher(String.valueOf(HpeSpoofer.class.getClassLoader()));
        return m.find() ? m.group(1) : null;
    }
}
