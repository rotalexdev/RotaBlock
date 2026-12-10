cmake_minimum_required(VERSION 3.10.0)

project(ktreesitter_java LANGUAGES C)

find_package(JNI REQUIRED)

set(GRAMMAR_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../../tree-sitter-java/src")

add_library(ktreesitter-java SHARED "${GRAMMAR_DIR}/parser.c")

set_target_properties(ktreesitter-java PROPERTIES C_STANDARD 11)

target_include_directories(
    ktreesitter-java
    PRIVATE
    "${GRAMMAR_DIR}"
    ${JNI_INCLUDE_DIRS}
)
