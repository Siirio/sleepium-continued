//! One zstd stream per direction of a connection, for `dev.lull.net`: it lives as long as the connection, so a packet
//! like the one a tick ago costs a few bytes. Every block is flushed, so it decodes at once on the other side.

use crate::jni::{Env, Object};
use zstd_safe::{CCtx, CParameter, DCtx, DParameter, InBuffer, OutBuffer, zstd_sys};

/// 512 KiB of history: bounds the memory both sides keep for one connection.
const WINDOW_LOG: u32 = 19;
const FAILED: i32 = -1;

pub struct Compressor(CCtx<'static>);

pub struct Decompressor(DCtx<'static>);

impl Compressor {
    pub fn new(level: i32) -> Option<Self> {
        let mut context = CCtx::try_create()?;
        context.set_parameter(CParameter::CompressionLevel(level)).ok()?;
        context.set_parameter(CParameter::WindowLog(WINDOW_LOG)).ok()?;
        Some(Self(context))
    }

    /// The compressed length of this block, or `FAILED` when `output` cannot take all of it (the stream is then lost).
    pub fn block(&mut self, input: &[u8], output: &mut [u8]) -> i32 {
        let mut source = InBuffer::around(input);
        let mut target = OutBuffer::around(output);
        let left = self.0.compress_stream2(&mut target, &mut source, zstd_sys::ZSTD_EndDirective::ZSTD_e_flush);
        match left {
            Ok(0) if source.pos() == input.len() => i32::try_from(target.pos()).unwrap_or(FAILED),
            _ => FAILED,
        }
    }
}

impl Decompressor {
    pub fn new() -> Option<Self> {
        let mut context = DCtx::try_create()?;
        context.set_parameter(DParameter::WindowLogMax(WINDOW_LOG)).ok()?;
        Some(Self(context))
    }

    /// Fills `output` exactly from one block; `FAILED` for anything else.
    pub fn block(&mut self, input: &[u8], output: &mut [u8]) -> i32 {
        let wanted = output.len();
        let mut source = InBuffer::around(input);
        let mut target = OutBuffer::around(output);
        while source.pos() < input.len() {
            let before = (source.pos(), target.pos());
            if self.0.decompress_stream(&mut target, &mut source).is_err() || before == (source.pos(), target.pos()) {
                return FAILED;
            }
        }
        if target.pos() != wanted {
            return FAILED;
        }
        // a block longer than announced leaves text inside the stream: ask for one more byte
        let mut spare = [0_u8; 1];
        let mut extra = OutBuffer::around(&mut spare[..]);
        if self.0.decompress_stream(&mut extra, &mut source).is_err() || extra.pos() != 0 {
            return FAILED;
        }
        i32::try_from(wanted).unwrap_or(FAILED)
    }
}

/// The two buffers of a call, cut to their lengths.
///
/// # Safety
/// As `zlib::buffers`.
unsafe fn call(env: Env, source: Object, source_len: i32, target: Object, target_len: i32, body: impl FnOnce(&[u8], &mut [u8]) -> i32) -> i32 {
    crate::guard(FAILED, || match unsafe { crate::zlib::buffers(env, source, source_len, target, target_len) } {
        Some((input, output)) => body(input, output),
        None => FAILED,
    })
}

/// A handle for `compress` and `freeCompressor`, 0 when none could be made.
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_lull_nat_Zstd_newCompressor(_env: Env, _class: Object, level: i32) -> i64 {
    crate::guard(0, || Compressor::new(level).map_or(0, |made| Box::into_raw(Box::new(made)) as i64))
}

/// # Safety
/// `handle` comes from `newCompressor`, is not freed, and one thread uses it; the buffers as `zlib::buffers`.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zstd_compress(env: Env, _class: Object, handle: i64, source: Object, source_len: i32, target: Object, target_len: i32) -> i32 {
    let Some(compressor) = (unsafe { (handle as *mut Compressor).as_mut() }) else { return FAILED };
    unsafe { call(env, source, source_len, target, target_len, |input, output| compressor.block(input, output)) }
}

/// # Safety
/// `handle` comes from `newCompressor` and is not used again.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zstd_freeCompressor(_env: Env, _class: Object, handle: i64) {
    if handle != 0 {
        drop(unsafe { Box::from_raw(handle as *mut Compressor) });
    }
}

/// A handle for `decompress` and `freeDecompressor`, 0 when none could be made.
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_lull_nat_Zstd_newDecompressor(_env: Env, _class: Object) -> i64 {
    crate::guard(0, || Decompressor::new().map_or(0, |made| Box::into_raw(Box::new(made)) as i64))
}

/// # Safety
/// `handle` comes from `newDecompressor`, is not freed, and one thread uses it; the buffers as `zlib::buffers`.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zstd_decompress(env: Env, _class: Object, handle: i64, source: Object, source_len: i32, target: Object, target_len: i32) -> i32 {
    let Some(decompressor) = (unsafe { (handle as *mut Decompressor).as_mut() }) else { return FAILED };
    unsafe { call(env, source, source_len, target, target_len, |input, output| decompressor.block(input, output)) }
}

/// # Safety
/// `handle` comes from `newDecompressor` and is not used again.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Zstd_freeDecompressor(_env: Env, _class: Object, handle: i64) {
    if handle != 0 {
        drop(unsafe { Box::from_raw(handle as *mut Decompressor) });
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn blocks_of_one_stream_come_back() {
        let mut out = Compressor::new(3).unwrap();
        let mut back = Decompressor::new().unwrap();
        let mut sizes = Vec::new();
        for length in [300_usize, 300, 1, 70_000, 1 << 20] {
            let data: Vec<u8> = (0..length).map(|i| (i % 251) as u8).collect();
            let mut packed = vec![0; length + length / 128 + 128];
            let n = out.block(&data, &mut packed);
            assert!(n > 0, "length {length}: {n}");
            sizes.push(n);
            let mut plain = vec![0; length];
            assert_eq!(back.block(&packed[..n as usize], &mut plain), length as i32);
            assert_eq!(plain, data);
        }
        assert!(sizes[1] < sizes[0], "the second like block uses the history: {sizes:?}");
    }

    #[test]
    fn a_wrong_size_or_damage_fails() {
        let data = vec![5; 1000];
        let mut packed = vec![0; 1200];
        let n = Compressor::new(3).unwrap().block(&data, &mut packed) as usize;
        assert_eq!(Decompressor::new().unwrap().block(&packed[..n], &mut vec![0; 999]), FAILED);
        assert_eq!(Decompressor::new().unwrap().block(&packed[..n], &mut vec![0; 1001]), FAILED);
        assert_eq!(Decompressor::new().unwrap().block(&[1, 2, 3, 4], &mut vec![0; 4]), FAILED);
    }
}
