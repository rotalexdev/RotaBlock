#include <jni.h>
#include <stdint.h>

typedef struct TSLanguage TSLanguage;

extern const TSLanguage *tree_sitter_yaml(void);

JNIEXPORT jlong JNICALL
Java_dev_rotalex_rotablock_lang_yaml_YamlNative_yamlLanguage(JNIEnv *env, jobject self) {
    (void)env;
    (void)self;
    return (jlong)(intptr_t)tree_sitter_yaml();
}
