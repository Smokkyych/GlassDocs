/* -*- Mode: Java; tab-width: 4; indent-tabs-mode: nil; c-basic-offset: 4 -*- */
/*
 * This file is part of the LibreOffice project.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package org.libreoffice.kit;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.AssetManager;
import android.util.Log;

import java.nio.ByteBuffer;

// Native methods in this class are all implemented in
// sal/android/lo-bootstrap.c as the lo-bootstrap library is loaded with
// System.loadLibrary() and Android's JNI works only to such libraries, it
// seems.
public final class LibreOfficeKit
{
    private static String LOGTAG = LibreOfficeKit.class.getSimpleName();
    private static AssetManager mgr;

    // private constructor because instantiating would be meaningless
    private LibreOfficeKit() {
    }

    // Trigger library initialization - as this is done automatically by executing the "static" block, this method remains empty. However we need this to manually (at the right time) can force library initialization.
    public static void initializeLibrary() {
    }

    // Trigger initialization on the JNI - LOKit side.
    private static native boolean initializeNative(String dataDir, String cacheDir, String apkFile, AssetManager mgr);

    public static native ByteBuffer getLibreOfficeKitHandle();

    // Wrapper for putenv()
    public static native void putenv(String string);

    // A method that starts a thread to redirect stdout and stderr writes to
    // the Android logging mechanism, or stops the redirection.
    public static native void redirectStdio(boolean state);

    static boolean initializeDone = false;

    // This init() method should be called from the upper Java level of
    // LO-based apps.
    public static synchronized void init(Activity activity)
    {
        init((Context) activity);
    }

    public static synchronized boolean init(Context context)
    {
        if (initializeDone) {
            return true;
        }
        if (!NativeLibLoader.isLoaded()) {
            return false;
        }

        Context appCtx = context.getApplicationContext();
        mgr = appCtx.getResources().getAssets();

        ApplicationInfo applicationInfo = appCtx.getApplicationInfo();
        String dataDir = applicationInfo.dataDir;
        boolean isDebuggable = (applicationInfo.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (isDebuggable) {
            Log.i(LOGTAG, String.format("Initializing LibreOfficeKit, dataDir=%s\n", dataDir));
            redirectStdio(true);
        }

        String cacheDir = appCtx.getCacheDir().getAbsolutePath();
        String apkFile = appCtx.getPackageResourcePath();

        if (!initializeNative(dataDir, cacheDir, apkFile, mgr)) {
            Log.e(LOGTAG, "Initialize native failed!");
            return false;
        }
        initializeDone = true;
        return true;
    }

    public static boolean isNativeLoaded() {
        return NativeLibLoader.isLoaded();
    }

    // Now with static loading we always have all native code in one native
    // library which we always call liblo-native-code.so, regardless of the
    // app. The library has already been unpacked into /data/data/<app
    // name>/lib at installation time by the package manager.
    static {
        NativeLibLoader.load();
    }
}

class NativeLibLoader {
        private static boolean done = false;
        private static boolean loaded = false;

        protected static boolean isLoaded() {
            return loaded;
        }

        protected static synchronized void load() {
            if (done)
                return;
            done = true;
            try {
                System.loadLibrary("nspr4");
                System.loadLibrary("plds4");
                System.loadLibrary("plc4");
                System.loadLibrary("nssutil3");
                System.loadLibrary("freebl3");
                System.loadLibrary("sqlite3");
                System.loadLibrary("softokn3");
                System.loadLibrary("nss3");
                System.loadLibrary("nssckbi");
                System.loadLibrary("nssdbm3");
                System.loadLibrary("smime3");
                System.loadLibrary("ssl3");

                System.loadLibrary("c++_shared");
                System.loadLibrary("lo-native-code");
                loaded = true;
            } catch (Throwable t) {
                Log.e("LibreOfficeKit", "Failed to load LibreOfficeKit native libraries", t);
                loaded = false;
            }
        }
}

/* vim:set shiftwidth=4 softtabstop=4 expandtab: */
