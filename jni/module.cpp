// Presents android.os.Build as a Google Play Games on PC device, only in the
// packages listed in targets.txt. The HPE_EXPERIENCE feature itself comes from
// the permissions XML in the module, not from this library.
#include <jni.h>
#include "zygisk.hpp"
#include "config.h"

extern "C" {
int openat(int, const char *, int, ...);
long read(int, void *, __SIZE_TYPE__);
int close(int);
}

static bool read_file(int dir, const char *name, char *buf, int size) {
    int fd = openat(dir, name, 0 /* O_RDONLY */ | 02000000 /* O_CLOEXEC */);
    if (fd < 0) return false;
    int len = 0;
    long n;
    while (len < size - 1 && (n = read(fd, buf + len, size - 1 - len)) > 0) len += n;
    close(fd);
    buf[len] = 0;
    return true;
}

class HpeModule : public zygisk::ModuleBase {
public:
    void onLoad(zygisk::Api *a, JNIEnv *e) override {
        api = a;
        env = e;
    }

    void preAppSpecialize(zygisk::AppSpecializeArgs *args) override {
        // Nothing stays hooked, so the library can always be unloaded.
        api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
        if (!args->nice_name) return;
        const char *process = env->GetStringUTFChars(args->nice_name, nullptr);
        if (!process) return;

        int dir = api->getModuleDir();
        if (dir >= 0) {
            char buf[4096];
            bool target = false;
            if (read_file(dir, "targets.txt", buf, sizeof(buf))) {
                for_each_line(buf, [&](char *pkg) {
                    if (process_matches(process, pkg)) target = true;
                });
            }
            if (target && read_file(dir, "spoof.conf", buf, sizeof(buf))) spoof(buf);
            close(dir);
        }
        env->ReleaseStringUTFChars(args->nice_name, process);
    }

    void preServerSpecialize(zygisk::ServerSpecializeArgs *) override {
        api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
    }

private:
    zygisk::Api *api;
    JNIEnv *env;

    // Each line is FIELD=value, naming a static String field of android.os.Build.
    void spoof(char *conf) {
        jclass build = env->FindClass("android/os/Build");
        if (!build) {
            env->ExceptionClear();
            return;
        }
        for_each_line(conf, [&](char *line) {
            char *eq = line;
            while (*eq && *eq != '=') eq++;
            if (!*eq) return;
            *eq = 0;
            jfieldID field = env->GetStaticFieldID(build, line, "Ljava/lang/String;");
            if (!field) {
                env->ExceptionClear();
                return;
            }
            jstring value = env->NewStringUTF(eq + 1);
            if (!value) {
                env->ExceptionClear();
                return;
            }
            env->SetStaticObjectField(build, field, value);
            env->DeleteLocalRef(value);
        });
        env->DeleteLocalRef(build);
    }
};

REGISTER_ZYGISK_MODULE(HpeModule)
