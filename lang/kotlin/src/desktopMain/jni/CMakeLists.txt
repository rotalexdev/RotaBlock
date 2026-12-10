cmake_minimum_required(VERSION 3.10.0)

project(ktreesitter_kotlin LANGUAGES C)

find_package(JNI REQUIRED)

set(GRAMMAR_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../../tree-sitter-kotlin/src")

add_library(ktreesitter-kotlin SHARED "${GRAMMAR_DIR}/parser.c" "${GRAMMAR_DIR}/scanner.c")

set_target_properties(ktreesitter-kotlin PROPERTIES C_STANDARD 11)

target_include_directories(
    ktreesitter-kotlin
    PRIVATE
    "${GRAMMAR_DIR}"
    ${JNI_INCLUDE_DIRS}
)
