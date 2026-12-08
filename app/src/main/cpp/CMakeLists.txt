cmake_minimum_required(VERSION 3.22.1)
project("pdftoolkit_native")

add_library(
    pdftoolkit_native
    SHARED
    scanner_native.cpp
)

find_library(
    jnigraphics-lib
    jnigraphics
)

find_library(
    log-lib
    log
)

target_link_libraries(
    pdftoolkit_native
    ${jnigraphics-lib}
    ${log-lib}
)

