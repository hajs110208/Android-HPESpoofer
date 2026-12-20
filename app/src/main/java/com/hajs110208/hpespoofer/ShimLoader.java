package com.hajs110208.hpespoofer;

/**
 * Parent of the app's class loader that answers only for the app-inputmapping classes, taken
 * from this module's APK. Everything else goes to the original parent as before.
 */
final class ShimLoader extends ClassLoader {
    private static final String PREFIX = "com.google.android.libraries.play.hpe.";

    private final ClassLoader shim;

    ShimLoader(ClassLoader parent, ClassLoader shim) {
        super(parent);
        this.shim = shim;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (name.startsWith(PREFIX)) {
            try {
                return shim.loadClass(name);
            } catch (ClassNotFoundException ignored) {
                // fall through to the original parent
            }
        }
        return super.loadClass(name, resolve);
    }
}
