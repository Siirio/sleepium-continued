//! Animated-texture frame blending: the interpolated frame of an animated texture, from two frames of its sheet.
//!
//! The math is the two mods' own (GeckoLib's `AnimatableTexture` and KnightLib's `KnightLibAnimatedTextures`, identical):
//! per pixel the alpha byte of frame A, and each colour byte `(int) (mix * a + (1.0 - mix) * b)` in doubles, truncated
//! toward zero. No fused multiply-add: every product and sum is rounded as Java rounds it.

use crate::jni::{Env, Object};

/// `dev.lull.nat.Blend.frameRaw`: 0 when written, -1 when a frame is outside the sheet (Java then runs the mod's own
/// loop, which throws what it always threw). `size`, `sheet`, `a`, `b` are (w, h), (sheet w, sheet h) and the two
/// frame origins (x, y), two i32 to an i64: one JNI call per frame, no objects.
///
/// # Safety
/// `dst` addresses `w * h` live pixels and `src` `sheet_w * sheet_h` live pixels that nothing else touches during the
/// call; Java passes `NativeImage.pixels` of two open images.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Blend_frameRaw(
    _env: Env,
    _class: Object,
    dst: i64,
    src: i64,
    size: i64,
    sheet: i64,
    a: i64,
    b: i64,
    mix: f64,
) -> i32 {
    crate::guard(-1, || {
        let unpack = |v: i64| ((v >> 32) as i32, v as i32);
        let ((w, h), (sw, sh), (ax, ay), (bx, by)) = (unpack(size), unpack(sheet), unpack(a), unpack(b));
        if dst == 0 || src == 0 || [w, h, sw, sh, ax, ay, bx, by].iter().any(|v| *v < 0) {
            return -1;
        }
        let ok = unsafe {
            blend_frame(
                dst as *mut u32,
                src as *const u32,
                w as usize,
                h as usize,
                sw as usize,
                sh as usize,
                (ax as usize, ay as usize),
                (bx as usize, by as usize),
                mix,
            )
        };
        if ok { 0 } else { -1 }
    })
}

/// The sheet and the destination are `NativeImage` pixel memory (RGBA, one `u32` per pixel, rows contiguous).
///
/// Returns false, writing nothing, when a frame does not lie inside the sheet.
///
/// # Safety
/// `dst` addresses `w * h` pixels and `src` addresses `sheet_w * sheet_h` pixels, both live and not aliased.
#[allow(clippy::too_many_arguments)]
pub unsafe fn blend_frame(
    dst: *mut u32,
    src: *const u32,
    w: usize,
    h: usize,
    sheet_w: usize,
    sheet_h: usize,
    a: (usize, usize),
    b: (usize, usize),
    mix: f64,
) -> bool {
    let inside = |(x, y): (usize, usize)| {
        x.checked_add(w).is_some_and(|e| e <= sheet_w) && y.checked_add(h).is_some_and(|e| e <= sheet_h)
    };
    if w == 0 || h == 0 || !inside(a) || !inside(b) {
        return false;
    }
    let one_minus = 1.0 - mix;
    for row in 0..h {
        // SAFETY: rows y..y + h of both frames are inside the sheet (checked above), row `row` of dst is inside dst
        let (out, pa, pb) = unsafe {
            (
                std::slice::from_raw_parts_mut(dst.add(row * w), w),
                std::slice::from_raw_parts(src.add((a.1 + row) * sheet_w + a.0), w),
                std::slice::from_raw_parts(src.add((b.1 + row) * sheet_w + b.0), w),
            )
        };
        // SAFETY: the loader refuses an x86-64 processor without AVX2 before anything can call this
        #[cfg(target_arch = "x86_64")]
        unsafe {
            row_avx2(out, pa, pb, mix, one_minus)
        };
        #[cfg(not(target_arch = "x86_64"))]
        row_scalar(out, pa, pb, mix, one_minus);
    }
    true
}

#[inline(always)]
fn channel(mix: f64, one_minus: f64, a: u32, b: u32, shift: u32) -> u32 {
    let (ca, cb) = (f64::from((a >> shift) & 255), f64::from((b >> shift) & 255));
    // `as i32` truncates toward zero like Java's d2i
    ((mix * ca + one_minus * cb) as i32 as u32) << shift
}

fn pixel(mix: f64, one_minus: f64, a: u32, b: u32) -> u32 {
    (a & 0xFF00_0000)
        | channel(mix, one_minus, a, b, 16)
        | channel(mix, one_minus, a, b, 8)
        | channel(mix, one_minus, a, b, 0)
}

pub fn row_scalar(out: &mut [u32], a: &[u32], b: &[u32], mix: f64, one_minus: f64) {
    for ((o, &a), &b) in out.iter_mut().zip(a).zip(b) {
        *o = pixel(mix, one_minus, a, b);
    }
}

#[cfg(target_arch = "x86_64")]
#[target_feature(enable = "avx2")]
unsafe fn row_avx2(out: &mut [u32], a: &[u32], b: &[u32], mix: f64, one_minus: f64) {
    use std::arch::x86_64::*;
    let n = out.len();
    let (mixv, omv) = (_mm256_set1_pd(mix), _mm256_set1_pd(one_minus));
    let mask = _mm_set1_epi32(255);
    let mut i = 0;
    while i + 4 <= n {
        // SAFETY: i + 4 <= n for all three slices
        let (va, vb) = unsafe {
            (
                _mm_loadu_si128(a.as_ptr().add(i).cast()),
                _mm_loadu_si128(b.as_ptr().add(i).cast()),
            )
        };
        let mut acc = _mm_and_si128(va, _mm_set1_epi32(0xFF00_0000u32 as i32));
        macro_rules! mix_channel {
            ($shift:literal) => {{
                let ca = _mm256_cvtepi32_pd(_mm_and_si128(_mm_srli_epi32::<$shift>(va), mask));
                let cb = _mm256_cvtepi32_pd(_mm_and_si128(_mm_srli_epi32::<$shift>(vb), mask));
                let v = _mm256_add_pd(_mm256_mul_pd(mixv, ca), _mm256_mul_pd(omv, cb));
                acc = _mm_or_si128(acc, _mm_slli_epi32::<$shift>(_mm256_cvttpd_epi32(v)));
            }};
        }
        mix_channel!(16);
        mix_channel!(8);
        mix_channel!(0);
        // SAFETY: as above
        unsafe { _mm_storeu_si128(out.as_mut_ptr().add(i).cast(), acc) };
        i += 4;
    }
    row_scalar(&mut out[i..], &a[i..], &b[i..], mix, one_minus);
}

#[cfg(test)]
mod tests {
    use super::*;

    fn lcg(state: &mut u64) -> u32 {
        *state = state.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
        (*state >> 32) as u32
    }

    /// Java's loop, written out the long way
    fn reference(a: u32, b: u32, mix: f64) -> u32 {
        let c = |s: u32| (mix * f64::from((a >> s) & 255) + (1.0 - mix) * f64::from((b >> s) & 255)) as i32;
        (a & 0xFF00_0000) | ((c(16) as u32) << 16) | ((c(8) as u32) << 8) | c(0) as u32
    }

    #[test]
    fn avx2_and_scalar_match_the_reference() {
        let mut s = 7;
        for &mix in &[1.0, 0.999, 0.5, 1.0 / 3.0, 0.2, 1e-9, 0.7071067811865476, 17.0 / 20.0] {
            for n in [1usize, 3, 4, 5, 16, 37, 64] {
                let a: Vec<u32> = (0..n).map(|_| lcg(&mut s)).collect();
                let b: Vec<u32> = (0..n).map(|_| lcg(&mut s)).collect();
                let want: Vec<u32> = a.iter().zip(&b).map(|(&a, &b)| reference(a, b, mix)).collect();
                let mut got = vec![0; n];
                row_scalar(&mut got, &a, &b, mix, 1.0 - mix);
                assert_eq!(got, want);
                let mut got = vec![0; n];
                #[cfg(target_arch = "x86_64")]
                {
                    unsafe { row_avx2(&mut got, &a, &b, mix, 1.0 - mix) };
                    assert_eq!(got, want);
                }
            }
        }
    }

    #[test]
    fn refuses_a_frame_outside_the_sheet() {
        let sheet = vec![0u32; 16 * 16];
        let mut dst = vec![0u32; 16];
        unsafe {
            assert!(blend_frame(dst.as_mut_ptr(), sheet.as_ptr(), 4, 4, 16, 16, (12, 12), (0, 0), 0.5));
            assert!(!blend_frame(dst.as_mut_ptr(), sheet.as_ptr(), 4, 4, 16, 16, (13, 0), (0, 0), 0.5));
            assert!(!blend_frame(dst.as_mut_ptr(), sheet.as_ptr(), 4, 4, 16, 16, (0, 0), (0, 13), 0.5));
        }
    }
}
