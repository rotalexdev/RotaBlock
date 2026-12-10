#include <jni.h>
#include <stdint.h>

typedef struct TSLanguage TSLanguage;

extern const TSLanguage *tree_sitter_kotlin(void);

JNIEXPORT jlong JNICALL
Java_dev_rotalex_rotablock_lang_kotlin_KotlinNative_kotlinLanguage(JNIEnv *env, jobject self) {
    (void)env;
    (void)self;
    return (jlong)(intptr_t)tree_sitter_kotlin();
}
