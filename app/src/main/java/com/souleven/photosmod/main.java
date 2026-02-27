package com.souleven.photosmod;

import android.util.Log;
import java.util.Locale;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.neonorbit.dexplore.DexFactory;
import io.github.neonorbit.dexplore.Dexplore;
import io.github.neonorbit.dexplore.filter.*;
import io.github.neonorbit.dexplore.result.*;

// Original Developer : Revealed SoulEven (a.k.a SoulEven)
// Github : https://github.com/RevealedSoulEven
// Updated by Jules for Google Photos v7.64

public class main implements IXposedHookLoadPackage {

    String TAG = "XposedPhotosFIX";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {

        if (loadPackageParam.packageName.equals("com.google.android.apps.photos")) {
            Log.d(TAG, "Google Photos package found: " + loadPackageParam.packageName);

            try {
                // Look for class containing "/dcim/"
                ClassFilter classFilter = new ClassFilter.Builder()
                        .setReferenceTypes(ReferenceTypes.builder().addString().build())
                        .setReferenceFilter(pool ->
                                pool.stringsContain("/dcim/")
                        ).build();

                // Look for method containing "/dcim/" that returns boolean and takes a String as first arg
                MethodFilter methodFilter = new MethodFilter.Builder()
                        .setReferenceTypes(ReferenceTypes.builder().addString().build())
                        .setReferenceFilter(pool ->
                                pool.stringsContain("/dcim/")
                        )
                        .setReturnType("boolean") // Ensure return type is boolean
                        .setParamTypes("java.lang.String") // Ensure first parameter is String
                        .build();

                Dexplore dexplore = DexFactory.load(loadPackageParam.appInfo.sourceDir);

                // Use findMethod which returns the single match or throws if ambiguous/none
                // Ideally we'd handle potential multiple matches, but original code assumed one.
                // We'll trust the stronger filter to find the correct one.
                MethodData result = dexplore.findMethod(DexFilter.MATCH_ALL, classFilter, methodFilter);

                if (result != null) {
                    Log.d(TAG, "Method found: " + result.toString());
                    XposedBridge.hookMethod(result.loadMethod(loadPackageParam.classLoader), new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            boolean returnval = (Boolean) param.getResult();
                            // Main Logic
                            if (returnval) {
                                String path = param.args[0].toString();
                                // Check if path contains /dcim/camera/
                                if (!path.toLowerCase(Locale.US).contains("/dcim/camera/")) {
                                    // If it's a DCIM folder but NOT Camera, return false (treat as separate folder)
                                    param.setResult(false);
                                }
                            }
                        }
                    });
                } else {
                    Log.e(TAG, "Method not found matching criteria.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error in hook: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
