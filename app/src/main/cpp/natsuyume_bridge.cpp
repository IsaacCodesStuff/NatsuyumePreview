#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <mutex>
#include <atomic>
#include <memory>
#include <functional>

#include "natsuyumecore.h"
#include "coretypes.h"
#include "metadata.h"

#define LOG_TAG "NatsuyumeBridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

// Global VM pointer
JavaVM *g_jvm = nullptr;

// Singleton NatsuyumeCore instance (lives for application process lifetime)
std::unique_ptr<Natsuyume::NatsuyumeCore> g_core = nullptr;

// Serialization mutex: serializes all Kotlin -> Native mutating/reading calls
std::mutex g_apiMutex;

// Callback listener mutex: protects access to the global listener reference
std::mutex g_listenerMutex;
jobject    g_listenerGlobalRef = nullptr;

// In-flight callback lease counter
std::atomic<uint32_t> g_activeCallbacks{0};

// Cached JNI class and method references
jclass    g_coreTrackClass = nullptr;
jmethodID g_coreTrackCtor = nullptr;

jclass    g_listenerClass = nullptr;
jmethodID g_midOnPlaybackStateChanged = nullptr;
jmethodID g_midOnPositionChanged      = nullptr;
jmethodID g_midOnDurationChanged      = nullptr;
jmethodID g_midOnTrackChanged         = nullptr;
jmethodID g_midOnScanningChanged      = nullptr;
jmethodID g_midOnScanProgressChanged  = nullptr;
jmethodID g_midOnLibraryChanged       = nullptr;
jmethodID g_midOnQueueChanged         = nullptr;

// Helper: Obtain JNIEnv for the current thread, attaching as daemon if needed
JNIEnv *getOrAttachJniEnv() {
    if (!g_jvm) return nullptr;
    JNIEnv *env = nullptr;
    jint res = g_jvm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6);
    if (res == JNI_OK) {
        return env;
    }
    if (res == JNI_EDETACHED) {
        JavaVMAttachArgs args;
        args.version = JNI_VERSION_1_6;
        args.name = "NatsuyumeNativeCallback";
        args.group = nullptr;
        if (g_jvm->AttachCurrentThreadAsDaemon(&env, &args) == JNI_OK) {
            return env;
        }
        LOGE("Failed to attach current thread as daemon");
        return nullptr;
    }
    LOGE("GetEnv failed with code %d", res);
    return nullptr;
}

// Convert a C++ CoreTrack into a Java CoreTrack jobject
jobject createJavaCoreTrack(JNIEnv *env, const Natsuyume::CoreTrack &track) {
    if (!track.isValid() || !g_coreTrackClass || !g_coreTrackCtor) {
        return nullptr;
    }

    jstring pathStr   = env->NewStringUTF(track.path.c_str());
    jstring titleStr  = env->NewStringUTF(track.title.c_str());
    jstring artistStr = env->NewStringUTF(track.artist.c_str());
    jstring albumStr  = env->NewStringUTF(track.album.c_str());
    jlong durationMs  = static_cast<jlong>(track.duration);

    jobject obj = env->NewObject(
        g_coreTrackClass, g_coreTrackCtor,
        pathStr, titleStr, artistStr, albumStr, durationMs
    );

    env->DeleteLocalRef(pathStr);
    env->DeleteLocalRef(titleStr);
    env->DeleteLocalRef(artistStr);
    env->DeleteLocalRef(albumStr);
    return obj;
}

jbyteArray createJavaByteArray(JNIEnv *env, const std::vector<uint8_t> &bytes) {
    if (bytes.empty()) {
        return nullptr;
    }

    jbyteArray arr = env->NewByteArray(static_cast<jsize>(bytes.size()));
    if (!arr) {
        return nullptr;
    }

    env->SetByteArrayRegion(
        arr,
        0,
        static_cast<jsize>(bytes.size()),
        reinterpret_cast<const jbyte *>(bytes.data())
    );
    return arr;
}

jobjectArray createJavaCoreTrackArray(JNIEnv *env, const std::vector<Natsuyume::CoreTrack> &tracks) {
    jsize count = static_cast<jsize>(tracks.size());
    jobjectArray array = env->NewObjectArray(count, g_coreTrackClass, nullptr);
    if (!array) return nullptr;

    for (jsize i = 0; i < count; ++i) {
        jobject item = createJavaCoreTrack(env, tracks[i]);
        env->SetObjectArrayElement(array, i, item);
        if (item) {
            env->DeleteLocalRef(item);
        }
    }

    return array;
}

// Safe callback dispatch using local reference and lifetime protection
void dispatchCallback(std::function<void(JNIEnv *, jobject)> invokeFn) {
    g_activeCallbacks.fetch_add(1, std::memory_order_relaxed);

    JNIEnv *env = getOrAttachJniEnv();
    if (!env) {
        g_activeCallbacks.fetch_sub(1, std::memory_order_release);
        return;
    }

    jobject localListenerRef = nullptr;
    {
        std::lock_guard<std::mutex> lock(g_listenerMutex);
        if (g_listenerGlobalRef) {
            localListenerRef = env->NewLocalRef(g_listenerGlobalRef);
        }
    }

    if (localListenerRef) {
        invokeFn(env, localListenerRef);

        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
        }

        env->DeleteLocalRef(localListenerRef);
    }

    g_activeCallbacks.fetch_sub(1, std::memory_order_release);
}

// Wire C++ CoreCallbacks to Java listener methods
void setupEngineCallbacks(Natsuyume::NatsuyumeCore *core) {
    core->callbacks.onPlaybackStateChanged = [](bool isPlaying) {
        dispatchCallback([isPlaying](JNIEnv *env, jobject listener) {
            if (g_midOnPlaybackStateChanged) {
                env->CallVoidMethod(listener, g_midOnPlaybackStateChanged, static_cast<jboolean>(isPlaying));
            }
        });
    };

    core->callbacks.onPositionChanged = [](int64_t positionMs) {
        dispatchCallback([positionMs](JNIEnv *env, jobject listener) {
            if (g_midOnPositionChanged) {
                env->CallVoidMethod(listener, g_midOnPositionChanged, static_cast<jlong>(positionMs));
            }
        });
    };

    core->callbacks.onDurationChanged = [](int64_t durationMs) {
        dispatchCallback([durationMs](JNIEnv *env, jobject listener) {
            if (g_midOnDurationChanged) {
                env->CallVoidMethod(listener, g_midOnDurationChanged, static_cast<jlong>(durationMs));
            }
        });
    };

    core->callbacks.onTrackChanged = [](const Natsuyume::CoreTrack &track) {
        dispatchCallback([&track](JNIEnv *env, jobject listener) {
            if (g_midOnTrackChanged) {
                jobject jTrack = createJavaCoreTrack(env, track);
                env->CallVoidMethod(listener, g_midOnTrackChanged, jTrack);
                if (jTrack) {
                    env->DeleteLocalRef(jTrack);
                }
            }
        });
    };

    core->callbacks.onScanningChanged = [](bool isScanning) {
        dispatchCallback([isScanning](JNIEnv *env, jobject listener) {
            if (g_midOnScanningChanged) {
                env->CallVoidMethod(listener, g_midOnScanningChanged, static_cast<jboolean>(isScanning));
            }
        });
    };

    core->callbacks.onScanProgressChanged = [](int current, int total, const std::string &file) {
        dispatchCallback([current, total, file](JNIEnv *env, jobject listener) {
            if (g_midOnScanProgressChanged) {
                jstring fileStr = env->NewStringUTF(file.c_str());
                env->CallVoidMethod(listener, g_midOnScanProgressChanged,
                                    static_cast<jint>(current),
                                    static_cast<jint>(total),
                                    fileStr);
                env->DeleteLocalRef(fileStr);
            }
        });
    };

    core->callbacks.onLibraryChanged = []() {
        dispatchCallback([](JNIEnv *env, jobject listener) {
            if (g_midOnLibraryChanged) {
                env->CallVoidMethod(listener, g_midOnLibraryChanged);
            }
        });
    };

    core->callbacks.onQueueChanged = []() {
        dispatchCallback([](JNIEnv *env, jobject listener) {
            if (g_midOnQueueChanged) {
                env->CallVoidMethod(listener, g_midOnQueueChanged);
            }
        });
    };
}

} // namespace

extern "C" {

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    g_jvm = vm;
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) {
        LOGE("JNI_OnLoad: GetEnv failed");
        return JNI_ERR;
    }

    // Cache CoreTrack class
    jclass localTrackCls = env->FindClass("ics/natsuyume/core/CoreTrack");
    if (!localTrackCls) {
        LOGE("JNI_OnLoad: Could not find ics.natsuyume.core.CoreTrack");
        return JNI_ERR;
    }
    g_coreTrackClass = static_cast<jclass>(env->NewGlobalRef(localTrackCls));
    env->DeleteLocalRef(localTrackCls);

    g_coreTrackCtor = env->GetMethodID(
        g_coreTrackClass,
        "<init>",
        "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V"
    );
    if (!g_coreTrackCtor) {
        LOGE("JNI_OnLoad: Could not find CoreTrack constructor");
        return JNI_ERR;
    }

    // Cache NatsuyumeBridgeListener interface & methods
    jclass localListenerCls = env->FindClass("ics/natsuyume/core/NatsuyumeBridgeListener");
    if (!localListenerCls) {
        LOGE("JNI_OnLoad: Could not find ics.natsuyume.core.NatsuyumeBridgeListener");
        return JNI_ERR;
    }
    g_listenerClass = static_cast<jclass>(env->NewGlobalRef(localListenerCls));
    env->DeleteLocalRef(localListenerCls);

    g_midOnPlaybackStateChanged = env->GetMethodID(g_listenerClass, "onPlaybackStateChanged", "(Z)V");
    g_midOnPositionChanged      = env->GetMethodID(g_listenerClass, "onPositionChanged",      "(J)V");
    g_midOnDurationChanged      = env->GetMethodID(g_listenerClass, "onDurationChanged",      "(J)V");
    g_midOnTrackChanged         = env->GetMethodID(g_listenerClass, "onTrackChanged",         "(Lics/natsuyume/core/CoreTrack;)V");
    g_midOnScanningChanged      = env->GetMethodID(g_listenerClass, "onScanningChanged",      "(Z)V");
    g_midOnScanProgressChanged  = env->GetMethodID(g_listenerClass, "onScanProgressChanged",  "(IILjava/lang/String;)V");
    g_midOnLibraryChanged       = env->GetMethodID(g_listenerClass, "onLibraryChanged",       "()V");
    g_midOnQueueChanged         = env->GetMethodID(g_listenerClass, "onQueueChanged",         "()V");

    LOGI("JNI_OnLoad completed successfully");
    return JNI_VERSION_1_6;
}

JNIEXPORT jboolean JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeInit(
    JNIEnv *env,
    jobject /* thiz */,
    jstring jdataDir,
    jobject jlistener
) {
    std::lock_guard<std::mutex> apiLock(g_apiMutex);

    if (g_core) {
        LOGI("nativeInit: Engine already initialized for process");
        return JNI_TRUE;
    }

    if (!jdataDir) {
        LOGE("nativeInit: dataDir is null");
        return JNI_FALSE;
    }

    const char *dataDirChars = env->GetStringUTFChars(jdataDir, nullptr);
    std::string dataDir(dataDirChars);
    env->ReleaseStringUTFChars(jdataDir, dataDirChars);

    {
        std::lock_guard<std::mutex> listenerLock(g_listenerMutex);
        if (g_listenerGlobalRef) {
            env->DeleteGlobalRef(g_listenerGlobalRef);
            g_listenerGlobalRef = nullptr;
        }
        if (jlistener) {
            g_listenerGlobalRef = env->NewGlobalRef(jlistener);
        }
    }

    try {
        auto core = std::make_unique<Natsuyume::NatsuyumeCore>();
        core->setDataDir(dataDir);
        setupEngineCallbacks(core.get());

        if (!core->init()) {
            LOGE("nativeInit: NatsuyumeCore::init() returned false");
            return JNI_FALSE;
        }

        g_core = std::move(core);
        LOGI("nativeInit: NatsuyumeCore initialized successfully at %s", dataDir.c_str());
        return JNI_TRUE;
    } catch (const std::exception &e) {
        LOGE("nativeInit: Exception during init: %s", e.what());
        return JNI_FALSE;
    } catch (...) {
        LOGE("nativeInit: Unknown exception during init");
        return JNI_FALSE;
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativePlay(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->play();
    } catch (...) {
        LOGE("nativePlay: exception in g_core->play()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativePause(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->pause();
    } catch (...) {
        LOGE("nativePause: exception in g_core->pause()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeSeekTo(JNIEnv * /* env */, jobject /* thiz */, jlong positionMs) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->seekTo(static_cast<int64_t>(positionMs));
    } catch (...) {
        LOGE("nativeSeekTo: exception in g_core->seekTo()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativePlayNext(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->playNext();
    } catch (...) {
        LOGE("nativePlayNext: exception in g_core->playNext()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativePlayPrevious(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->playPrevious();
    } catch (...) {
        LOGE("nativePlayPrevious: exception in g_core->playPrevious()");
    }
}

JNIEXPORT jboolean JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeIsPlaying(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return JNI_FALSE;
    try {
        return g_core->isPlaying() ? JNI_TRUE : JNI_FALSE;
    } catch (...) {
        return JNI_FALSE;
    }
}

JNIEXPORT jlong JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetPosition(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return 0;
    try {
        return static_cast<jlong>(g_core->position());
    } catch (...) {
        return 0;
    }
}

JNIEXPORT jlong JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetDuration(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return 0;
    try {
        return static_cast<jlong>(g_core->duration());
    } catch (...) {
        return 0;
    }
}

JNIEXPORT jobject JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetCurrentTrack(JNIEnv *env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return nullptr;
    try {
        Natsuyume::CoreTrack track = g_core->currentTrack();
        return createJavaCoreTrack(env, track);
    } catch (...) {
        return nullptr;
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeScanFolder(JNIEnv *env, jobject /* thiz */, jstring jfolderPath) {
    if (!jfolderPath) return;
    const char *folderChars = env->GetStringUTFChars(jfolderPath, nullptr);
    std::string folderPath(folderChars);
    env->ReleaseStringUTFChars(jfolderPath, folderChars);

    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->scanFolder(folderPath);
    } catch (...) {
        LOGE("nativeScanFolder: exception in g_core->scanFolder()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeCancelScan(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->cancelScan();
    } catch (...) {
        LOGE("nativeCancelScan: exception in g_core->cancelScan()");
    }
}

JNIEXPORT jboolean JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeIsScanning(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return JNI_FALSE;
    try {
        return g_core->isScanning() ? JNI_TRUE : JNI_FALSE;
    } catch (...) {
        return JNI_FALSE;
    }
}

JNIEXPORT jint JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetScanProgress(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return 0;
    try {
        return static_cast<jint>(g_core->scanProgress());
    } catch (...) {
        return 0;
    }
}

JNIEXPORT jint JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetScanTotal(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return 0;
    try {
        return static_cast<jint>(g_core->scanTotal());
    } catch (...) {
        return 0;
    }
}

JNIEXPORT jstring JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetScanningFile(JNIEnv *env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return env->NewStringUTF("");
    try {
        std::string file = g_core->scanningFile();
        return env->NewStringUTF(file.c_str());
    } catch (...) {
        return env->NewStringUTF("");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeDrainLibraryCallbacks(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->drainLibraryCallbacks();
    } catch (...) {
        LOGE("nativeDrainLibraryCallbacks: exception");
    }
}

JNIEXPORT jobjectArray JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetTracksForPlaylist(JNIEnv *env, jobject /* thiz */, jint playlistId) {
    std::vector<Natsuyume::CoreTrack> tracks;
    {
        std::lock_guard<std::mutex> lock(g_apiMutex);
        if (g_core) {
            try {
                tracks = g_core->tracksForPlaylist(static_cast<int>(playlistId));
            } catch (...) {
                LOGE("nativeGetTracksForPlaylist: exception");
            }
        }
    }

    return createJavaCoreTrackArray(env, tracks);
}

JNIEXPORT jint JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetAllSongsPlaylistId(JNIEnv * /* env */, jobject /* thiz */) {
    try {
        return static_cast<jint>(Natsuyume::NatsuyumeCore::allSongsPlaylistId());
    } catch (...) {
        return 0;
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeOpenFilesInNewQueue(
    JNIEnv *env,
    jobject /* thiz */,
    jobjectArray jpaths,
    jstring jname,
    jboolean jshuffle
) {
    if (!jpaths) return;

    jsize count = env->GetArrayLength(jpaths);
    std::vector<std::string> paths;
    paths.reserve(count);

    for (jsize i = 0; i < count; ++i) {
        auto jstr = static_cast<jstring>(env->GetObjectArrayElement(jpaths, i));
        if (jstr) {
            const char *chars = env->GetStringUTFChars(jstr, nullptr);
            if (chars) {
                paths.emplace_back(chars);
                env->ReleaseStringUTFChars(jstr, chars);
            }
            env->DeleteLocalRef(jstr);
        }
    }

    std::string name;
    if (jname) {
        const char *nameChars = env->GetStringUTFChars(jname, nullptr);
        if (nameChars) {
            name = nameChars;
            env->ReleaseStringUTFChars(jname, nameChars);
        }
    }

    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->openFilesInNewQueue(paths, name, jshuffle == JNI_TRUE);
    } catch (...) {
        LOGE("nativeOpenFilesInNewQueue: exception in g_core->openFilesInNewQueue()");
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeJumpToTrack(JNIEnv * /* env */, jobject /* thiz */, jint index) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->jumpToTrack(static_cast<int>(index));
    } catch (...) {
        LOGE("nativeJumpToTrack: exception in g_core->jumpToTrack()");
    }
}

JNIEXPORT jbyteArray JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetTrackArtwork(JNIEnv *env, jobject /* thiz */, jstring jpath) {
    if (!jpath) return nullptr;

    const char *pathChars = env->GetStringUTFChars(jpath, nullptr);
    if (!pathChars) return nullptr;
    std::string path(pathChars);
    env->ReleaseStringUTFChars(jpath, pathChars);

    if (path.empty()) return nullptr;

    try {
        Track track = Metadata::read(path, true);
        if (!track.hasCoverArt()) {
            return nullptr;
        }
        return createJavaByteArray(env, track.coverArtData);
    } catch (...) {
        LOGE("nativeGetTrackArtwork: exception reading artwork for %s", path.c_str());
        return nullptr;
    }
}

JNIEXPORT jbyteArray JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetAlbumArtwork(JNIEnv *env, jobject /* thiz */, jstring jalbumName) {
    if (!jalbumName) return nullptr;

    const char *albumChars = env->GetStringUTFChars(jalbumName, nullptr);
    if (!albumChars) return nullptr;
    std::string albumName(albumChars);
    env->ReleaseStringUTFChars(jalbumName, albumChars);

    if (albumName.empty()) return nullptr;

    std::string firstTrackPath;
    {
        std::lock_guard<std::mutex> lock(g_apiMutex);
        if (!g_core) return nullptr;
        try {
            std::vector<Natsuyume::CoreTrack> tracks = g_core->tracksForAlbum(albumName);
            if (!tracks.empty()) {
                firstTrackPath = tracks.front().path;
            }
        } catch (...) {
            LOGE("nativeGetAlbumArtwork: exception querying tracksForAlbum for %s", albumName.c_str());
            return nullptr;
        }
    }

    if (firstTrackPath.empty()) {
        return nullptr;
    }

    try {
        Track track = Metadata::read(firstTrackPath, true);
        if (!track.hasCoverArt()) {
            return nullptr;
        }
        return createJavaByteArray(env, track.coverArtData);
    } catch (...) {
        LOGE("nativeGetAlbumArtwork: exception reading artwork for %s", firstTrackPath.c_str());
        return nullptr;
    }
}

JNIEXPORT jobjectArray JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetQueueTracks(JNIEnv *env, jobject /* thiz */) {
    std::vector<Natsuyume::CoreTrack> tracks;
    {
        std::lock_guard<std::mutex> lock(g_apiMutex);
        if (g_core) {
            try {
                tracks = g_core->trackList();
            } catch (...) {
                LOGE("nativeGetQueueTracks: exception");
            }
        }
    }

    return createJavaCoreTrackArray(env, tracks);
}

JNIEXPORT jint JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeGetPlayingTrackIndex(JNIEnv * /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return -1;
    try {
        return static_cast<jint>(g_core->viewedTrackIndex());
    } catch (...) {
        LOGE("nativeGetPlayingTrackIndex: exception");
        return -1;
    }
}

JNIEXPORT void JNICALL
Java_ics_natsuyume_core_NatsuyumeBridge_nativeJumpToTrackByPath(JNIEnv *env, jobject /* thiz */, jstring jpath) {
    if (!jpath) return;

    const char *pathChars = env->GetStringUTFChars(jpath, nullptr);
    if (!pathChars) return;
    std::string path(pathChars);
    env->ReleaseStringUTFChars(jpath, pathChars);

    if (path.empty()) return;

    std::lock_guard<std::mutex> lock(g_apiMutex);
    if (!g_core) return;
    try {
        g_core->jumpToTrackByPath(path);
    } catch (...) {
        LOGE("nativeJumpToTrackByPath: exception in g_core->jumpToTrackByPath()");
    }
}

} // extern "C"
