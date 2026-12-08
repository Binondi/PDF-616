#include <jni.h>
#include <android/bitmap.h>
#include <algorithm>
#include <cstdint>
#include <cstring>
#include <vector>

namespace {

inline uint8_t clampU8(float v) {
    if (v <= 0.0f) return 0;
    if (v >= 255.0f) return 255;
    return static_cast<uint8_t>(v + 0.5f);
}

inline int clampInt(int v, int lo, int hi) {
    return v < lo ? lo : (v > hi ? hi : v);
}

} // namespace

extern "C" JNIEXPORT void JNICALL
Java_com_devsorg_pdftoolkit_data_ScannerNative_nativeSharpenBitmap(
        JNIEnv* env,
        jobject /* thiz */,
        jobject bitmap,
        jfloat strength
) {
    if (strength <= 0.01f || bitmap == nullptr) return;

    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS) return;
    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888 || info.width < 3 || info.height < 3) return;

    void* pixelsPtr = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixelsPtr) != ANDROID_BITMAP_RESULT_SUCCESS) return;

    const uint32_t w = info.width;
    const uint32_t h = info.height;
    const uint32_t stride = info.stride;
    auto* pixels = static_cast<uint8_t*>(pixelsPtr);

    // Copy source buffer once so we read uncorrupted neighbors
    std::vector<uint8_t> src(static_cast<size_t>(stride) * h);
    std::memcpy(src.data(), pixels, src.size());

    const float s = static_cast<float>(strength);
    for (uint32_t y = 1; y < h - 1; ++y) {
        const uint8_t* rowUp = src.data() + static_cast<size_t>(y - 1) * stride;
        const uint8_t* rowCur = src.data() + static_cast<size_t>(y) * stride;
        const uint8_t* rowDn = src.data() + static_cast<size_t>(y + 1) * stride;
        uint8_t* outRow = pixels + static_cast<size_t>(y) * stride;

        for (uint32_t x = 1; x < w - 1; ++x) {
            const size_t i = static_cast<size_t>(x) * 4;
            const size_t iL = i - 4;
            const size_t iR = i + 4;

            for (int c = 0; c < 3; ++c) {
                const float center = static_cast<float>(rowCur[i + c]);
                const float avg = (
                    static_cast<float>(rowUp[i + c]) +
                    static_cast<float>(rowDn[i + c]) +
                    static_cast<float>(rowCur[iL + c]) +
                    static_cast<float>(rowCur[iR + c])
                ) * 0.25f;
                outRow[i + c] = clampU8(center + (center - avg) * s);
            }
        }
    }

    AndroidBitmap_unlockPixels(env, bitmap);
}

extern "C" JNIEXPORT void JNICALL
Java_com_devsorg_pdftoolkit_data_ScannerNative_nativeCleanDocumentBitmap(
        JNIEnv* env,
        jobject /* thiz */,
        jobject bitmap,
        jobject bgBitmap,
        jfloat blackPoint,
        jfloat whitePoint,
        jfloat whiteSnap,
        jboolean boostSaturation,
        jboolean bwOnly
) {
    if (bitmap == nullptr || bgBitmap == nullptr) return;

    AndroidBitmapInfo info;
    AndroidBitmapInfo bgInfo;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS) return;
    if (AndroidBitmap_getInfo(env, bgBitmap, &bgInfo) != ANDROID_BITMAP_RESULT_SUCCESS) return;
    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        bgInfo.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        info.width != bgInfo.width ||
        info.height != bgInfo.height) {
        return;
    }

    void* pixelsPtr = nullptr;
    void* bgPixelsPtr = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixelsPtr) != ANDROID_BITMAP_RESULT_SUCCESS) return;
    if (AndroidBitmap_lockPixels(env, bgBitmap, &bgPixelsPtr) != ANDROID_BITMAP_RESULT_SUCCESS) {
        AndroidBitmap_unlockPixels(env, bitmap);
        return;
    }

    const uint32_t w = info.width;
    const uint32_t h = info.height;
    const uint32_t stride = info.stride;
    const uint32_t bgStride = bgInfo.stride;
    auto* pixels = static_cast<uint8_t*>(pixelsPtr);
    const auto* bgPixels = static_cast<const uint8_t*>(bgPixelsPtr);

    const float bp = static_cast<float>(blackPoint);
    const float span = std::max(1.0f, static_cast<float>(whitePoint) - bp);
    const float invSpan255 = 255.0f / span;
    const float snap = static_cast<float>(whiteSnap);

    for (uint32_t y = 0; y < h; ++y) {
        uint8_t* row = pixels + static_cast<size_t>(y) * stride;
        const uint8_t* bgRow = bgPixels + static_cast<size_t>(y) * bgStride;

        for (uint32_t x = 0; x < w; ++x) {
            const size_t i = static_cast<size_t>(x) * 4;
            const float sr = static_cast<float>(row[i]);
            const float sg = static_cast<float>(row[i + 1]);
            const float sb = static_cast<float>(row[i + 2]);

            const float br = static_cast<float>(clampInt(bgRow[i], 36, 255));
            const float bg = static_cast<float>(clampInt(bgRow[i + 1], 36, 255));
            const float bb = static_cast<float>(clampInt(bgRow[i + 2], 36, 255));

            float nr = std::min(255.0f, sr * 255.0f / br);
            float ng = std::min(255.0f, sg * 255.0f / bg);
            float nb = std::min(255.0f, sb * 255.0f / bb);

            nr = std::clamp((nr - bp) * invSpan255, 0.0f, 255.0f);
            ng = std::clamp((ng - bp) * invSpan255, 0.0f, 255.0f);
            nb = std::clamp((nb - bp) * invSpan255, 0.0f, 255.0f);

            if (bwOnly) {
                const uint8_t lum = clampU8(nr * 0.299f + ng * 0.587f + nb * 0.114f);
                row[i] = lum;
                row[i + 1] = lum;
                row[i + 2] = lum;
            } else if (nr > snap && ng > snap && nb > snap) {
                row[i] = 255;
                row[i + 1] = 255;
                row[i + 2] = 255;
            } else {
                if (boostSaturation) {
                    const float gray = nr * 0.299f + ng * 0.587f + nb * 0.114f;
                    constexpr float sat = 1.4f;
                    nr = gray + (nr - gray) * sat;
                    ng = gray + (ng - gray) * sat;
                    nb = gray + (nb - gray) * sat;
                }
                row[i] = clampU8(nr);
                row[i + 1] = clampU8(ng);
                row[i + 2] = clampU8(nb);
            }
            row[i + 3] = 255;
        }
    }

    AndroidBitmap_unlockPixels(env, bgBitmap);
    AndroidBitmap_unlockPixels(env, bitmap);
}

