//! zlib streams (RFC 1950) for region files and packets, the work of `java.util.zip.Deflater` and `Inflater`
//! on zlib-rs. The compressed bytes are not the JDK's byte for byte; what they inflate to is, and every zlib
//! reads them. Each thread keeps its deflate and inflate state, so a call allocates nothing.

use crate::jni::{Env, Object, direct_buffer};
use std::cell::RefCell;
use zlib_rs::{Deflate, DeflateFlush, Inflate, InflateFlush, Status};

/// `java.util.zip.Deflater`'s default level, the one vanilla uses for both.
const LEVEL: i32 = 6;
const WINDOW_BITS: u8 = 15;

/// The stream is not zlib data, or wants a preset dictionary.
pub const CORRUPT: i32 = -1;
/// The output is full and the stream goes on (compression: the output is too small).
pub const OUTPUT_FULL: i32 = -2;
/// The input ended before the stream did; the output past what was written is zeroed, as a fresh Java array is.
pub const TRUNCATED: i32 = -3;

thread_local! {
    static DEFLATE: RefCell<Deflate> = RefCell::new(Deflate::new(LEVEL, true, WINDOW_BITS));
    static INFLATE: RefCell<Inflate> = RefCell::new(Inflate::new(true, WINDOW_BITS));
}

/// The compressed length, or `OUTPUT_FULL`.
pub fn compress(input: &[u8], output: &mut [u8]) -> i32 {
    DEFLATE.with_borrow_mut(|state| {
        state.reset();
        match state.compress(input, output, DeflateFlush::Finish) {
            Ok(Status::StreamEnd) => i32::try_from(state.total_out()).unwrap_or(OUTPUT_FULL),
            _ => OUTPUT_FULL,
        }
    })
}

/// The decompressed length of a whole stream, or one of `CORRUPT`, `OUTPUT_FULL`, `TRUNCATED`.
pub fn decompress(input: &[u8], output: &mut [u8]) -> i32 {
    INFLATE.with_borrow_mut(|state| {
        state.reset(true);
        match state.decompress(input, output, InflateFlush::Finish) {
            Ok(Status::StreamEnd) => i32::try_from(state.total_out()).unwrap_or(CORRUPT),
            Ok(_) => {
                let written = state.total_out() as usize;
                if written >= output.len() {
                    OUTPUT_FULL
                } else {
                    output[written..].fill(0);
                    TRUNCATED
                }
            }
            Err(_) => CORRUPT,
        }
    })
}

/// The first `source_len` bytes of `source` and the first `target_len` of `target`, two different direct buffers.
///
/// # Safety
/// `env` is the current call's environment; the buffers are live direct buffers or null that only this thread
/// touches during the call.
pub(crate) unsafe fn buffers<'a>(
    env: Env,
    source: Object,
    source_len: i32,
    target: Object,
    target_len: i32,
) -> Option<(&'a [u8], &'a mut [u8])> {
    let (from, from_capacity) = unsafe { direct_buffer(env, source) }?;
    let (to, to_capacity) = unsafe { direct_buffer(env, target) }?;
    let from_len = usize::try_from(source_len).ok().filter(|n| *n <= from_capacity)?;
    let to_len = usize::try_from(target_len).ok().filter(|n| *n <= to_capacity)?;
    Some(unsafe {
        (
            std::slice::from_raw_parts(from, from_len),
            std::slice::from_raw_parts_mut(to, to_len),
        )
    })
}

/// # Safety
/// Called by the JVM, see [`buffers`].
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zlib_deflateRaw(
    env: Env,
    _class: Object,
    source: Object,
    source_len: i32,
    target: Object,
    target_len: i32,
) -> i32 {
    crate::guard(CORRUPT, || {
        match unsafe { buffers(env, source, source_len, target, target_len) } {
            Some((input, output)) => compress(input, output),
            None => CORRUPT,
        }
    })
}

/// # Safety
/// Called by the JVM, see [`buffers`].
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zlib_inflateRaw(
    env: Env,
    _class: Object,
    source: Object,
    source_len: i32,
    target: Object,
    target_len: i32,
) -> i32 {
    crate::guard(CORRUPT, || {
        match unsafe { buffers(env, source, source_len, target, target_len) } {
            Some((input, output)) => decompress(input, output),
            None => CORRUPT,
        }
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample(length: usize) -> Vec<u8> {
        let mut state = 1_u32;
        (0..length)
            .map(|i| {
                state = state.wrapping_mul(1_103_515_245).wrapping_add(12_345);
                if i % 512 < 400 { (i % 31) as u8 } else { (state >> 16) as u8 }
            })
            .collect()
    }

    #[test]
    fn round_trips_and_reuses_its_state() {
        for length in [0, 1, 255, 4096, 70_000, 1 << 20, 300] {
            let data = sample(length);
            let mut packed = vec![0; length + length / 8 + 64];
            let n = compress(&data, &mut packed);
            assert!(n > 0, "length {length}: {n}");
            let mut back = vec![0xAA; length];
            assert_eq!(decompress(&packed[..n as usize], &mut back), length as i32);
            assert_eq!(back, data);
        }
    }

    #[test]
    fn says_why_it_stops() {
        let data = sample(10_000);
        let mut packed = vec![0; 11_000];
        let n = compress(&data, &mut packed) as usize;
        assert_eq!(compress(&data, &mut [0; 16]), OUTPUT_FULL);
        assert_eq!(decompress(&packed[..n], &mut [0; 100]), OUTPUT_FULL);
        let mut back = vec![0xAA; 10_000];
        assert_eq!(decompress(&packed[..n / 2], &mut back), TRUNCATED);
        assert_eq!(back[9_999], 0);
        assert_eq!(decompress(&[1, 2, 3, 4], &mut back), CORRUPT);
    }
}
