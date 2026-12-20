package com.google.android.libraries.play.hpe;

import android.content.Context;

/**
 * Mirrors the API that Google's Input SDK 1.1.1-beta compiles against.
 * Behaviour: every call is accepted and ignored.
 */
public class InputMappingManager {
    public interface MappingProvider {
        byte[] getInputMap();
    }

    public interface RemappingListener {
        void onInputMapRemapped(byte[] inputMap);
    }

    public InputMappingManager(Context context) {}

    public void register(MappingProvider provider) {}

    public void unregister(MappingProvider provider) {}

    public void registerRemappingListener(RemappingListener listener) {}

    public void unregisterRemappingListener(RemappingListener listener) {}

    public void setInputContext(byte[] inputContext) {}
}
