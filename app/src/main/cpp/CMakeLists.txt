cmake_minimum_required(VERSION 3.23)
project(zip_sem_senha_native LANGUAGES CXX)

include(FetchContent)
set(BKCRACK_BUILD_DOC OFF CACHE BOOL "" FORCE)
set(BKCRACK_BUILD_TESTING OFF CACHE BOOL "" FORCE)
set(BKCRACK_BUILD_COVERAGE OFF CACHE BOOL "" FORCE)

FetchContent_Declare(
    bkcrack_source
    URL https://github.com/kimci86/bkcrack/archive/refs/tags/v1.8.1.tar.gz
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
)
FetchContent_MakeAvailable(bkcrack_source)

# Package the Android arm64 executable as an app asset; Java copies it to
# private storage and executes it for the optional ZipCrypto known-plaintext flow.
set(BKCRACK_ASSET_DIR "${CMAKE_CURRENT_LIST_DIR}/../assets")
file(MAKE_DIRECTORY "${BKCRACK_ASSET_DIR}")
set_target_properties(bkcrack PROPERTIES
    RUNTIME_OUTPUT_DIRECTORY "${BKCRACK_ASSET_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_RELEASE "${BKCRACK_ASSET_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_DEBUG "${BKCRACK_ASSET_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_RELWITHDEBINFO "${BKCRACK_ASSET_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_MINSIZEREL "${BKCRACK_ASSET_DIR}"
)
