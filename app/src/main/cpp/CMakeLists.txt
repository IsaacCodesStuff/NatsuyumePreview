cmake_minimum_required(VERSION 3.22)
project(natsuyume_preview_native LANGUAGES CXX C)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# ---------------------------------------------------------------------------
# 1. Resolve and Validate External Engine Directory
# ---------------------------------------------------------------------------
if(NOT DEFINED NATSUYUME_ENGINE_DIR OR "${NATSUYUME_ENGINE_DIR}" STREQUAL "")
    # Fallback to standard development sibling layout:
    # app/src/main/cpp -> 6 levels up to Development/ -> Development/Natsuyume
    get_filename_component(DEFAULT_ENGINE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../../../../../Natsuyume" ABSOLUTE)
    set(NATSUYUME_ENGINE_DIR "${DEFAULT_ENGINE_DIR}")
endif()

message(STATUS "Natsuyume Engine directory: ${NATSUYUME_ENGINE_DIR}")

if(NOT EXISTS "${NATSUYUME_ENGINE_DIR}/core/CMakeLists.txt")
    message(FATAL_ERROR 
        "NatsuyumeEngine could not be found at '${NATSUYUME_ENGINE_DIR}'. "
        "Please specify 'natsuyume.engine.dir' in local.properties or pass "
        "-DNATSUYUME_ENGINE_DIR=<path> to CMake."
    )
endif()

# ---------------------------------------------------------------------------
# 2. Configure Engine Prebuilt & Dependency Paths
# ---------------------------------------------------------------------------
# core/CMakeLists.txt expects ${JNI_INCLUDE} and ${JNI_LIBS} to be set when ANDROID is true.
set(JNI_INCLUDE "${NATSUYUME_ENGINE_DIR}/android/jni/include")
set(JNI_LIBS    "${NATSUYUME_ENGINE_DIR}/android/jni/libs/${ANDROID_ABI}")

if(NOT EXISTS "${JNI_INCLUDE}/sqlite3.c")
    message(FATAL_ERROR "Engine JNI_INCLUDE invalid: missing '${JNI_INCLUDE}/sqlite3.c'")
endif()

if(NOT EXISTS "${JNI_LIBS}/libmpv.so")
    message(FATAL_ERROR "Engine JNI_LIBS invalid: missing '${JNI_LIBS}/libmpv.so' for ABI ${ANDROID_ABI}")
endif()

# ---------------------------------------------------------------------------
# 3. Reference Existing Engine Core CMake Subdirectory
# ---------------------------------------------------------------------------
add_subdirectory(
    "${NATSUYUME_ENGINE_DIR}/core"
    "${CMAKE_CURRENT_BINARY_DIR}/natsuyume_core"
)

# ---------------------------------------------------------------------------
# 4. JNI Bridge Shared Library
# ---------------------------------------------------------------------------
add_library(natsuyume_bridge SHARED
    natsuyume_bridge.cpp
)

target_include_directories(natsuyume_bridge PRIVATE
    "${NATSUYUME_ENGINE_DIR}/core/src"
    "${NATSUYUME_ENGINE_DIR}/core/src/core"
    "${NATSUYUME_ENGINE_DIR}/core/src/domain"
    "${NATSUYUME_ENGINE_DIR}/core/src/library"
    "${NATSUYUME_ENGINE_DIR}/core/src/playback"
    "${NATSUYUME_ENGINE_DIR}/core/src/player"
)

target_link_libraries(natsuyume_bridge PRIVATE
    natsuyume_core
    log
)
