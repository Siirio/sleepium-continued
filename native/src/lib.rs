//! Sleepium's native library: the JNI entries of `dev.lull.nat.Natives`. No panic leaves an entry:
//! each returns a status that Java turns into a clear error (there is no Java path to fall back to).

mod blend;
mod cipher;
mod density;
mod jni;
mod noise;
mod sections;
mod selftest;
mod zlib;
mod zstd;

use jni::{Env, Object};
use std::panic::{self, AssertUnwindSafe};

/// Changes with any change to the entries. Java refuses a library that answers another one.
const ABI_VERSION: u32 = 10;

fn guard<T>(fallback: T, body: impl FnOnce() -> T) -> T {
    panic::catch_unwind(AssertUnwindSafe(body)).unwrap_or(fallback)
}

/// The ABI version in the high half. Runs the recorded vectors of the noise, section and density kernels: -1 when the
/// processor lacks x86-64-v3 or a kernel gives other bits than vanilla.
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_lull_nat_Natives_selfTest(_env: Env, _class: Object) -> i64 {
    guard(-1, || {
        if selftest::run().is_err() {
            return -1;
        }
        i64::from(ABI_VERSION) << 32
    })
}

/// 0 when the self-test passes, else `selftest::Failure` as a number (9: it panicked). For the error message only.
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_lull_nat_Natives_selfTestDetail(_env: Env, _class: Object) -> i32 {
    guard(9, || selftest::run().map_or_else(|failure| failure as i32, |()| 0))
}

/// The two buffers of a noise call and its point count: 0 when filled, -1 when refused.
///
/// # Safety
/// `env` is the current call's environment; `program` and `io` are two different live direct buffers or null.
unsafe fn noise_call(
    env: Env,
    program: Object,
    io: Object,
    count: i32,
    kernel: fn(&[u8], &mut [u8], usize) -> bool,
) -> i32 {
    guard(-1, || {
        let (Some(program), Some(io), Ok(count)) = (
            unsafe { jni::direct_buffer(env, program) },
            unsafe { jni::direct_buffer(env, io) },
            usize::try_from(count),
        ) else {
            return -1;
        };
        // Java keeps both buffers to this thread until the call returns, and they do not overlap
        let (program, io) = unsafe {
            (
                std::slice::from_raw_parts(program.0, program.1),
                std::slice::from_raw_parts_mut(io.0, io.1),
            )
        };
        if kernel(program, io, count) { 0 } else { -1 }
    })
}

/// # Safety
/// Called by the JVM, see [`noise_call`].
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Natives_noiseBlended(
    env: Env,
    _class: Object,
    program: Object,
    io: Object,
    count: i32,
) -> i32 {
    unsafe { noise_call(env, program, io, count, noise::blended) }
}

/// # Safety
/// Called by the JVM, see [`noise_call`].
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Natives_noiseNormal(
    env: Env,
    _class: Object,
    program: Object,
    io: Object,
    count: i32,
) -> i32 {
    unsafe { noise_call(env, program, io, count, noise::normal) }
}

/// A direct buffer as a slice of `T`, or None when it is missing or not aligned for it.
///
/// # Safety
/// `env` is the current call's environment, `buffer` a live direct buffer or null that nothing else reads or writes
/// while the slice lives, and every bit pattern is a `T`.
unsafe fn typed_buffer<'a, T>(env: Env, buffer: Object) -> Option<&'a mut [T]> {
    let (start, len) = unsafe { jni::direct_buffer(env, buffer) }?;
    let start = start.cast::<T>();
    if !start.is_aligned() {
        return None;
    }
    Some(unsafe { std::slice::from_raw_parts_mut(start, len / size_of::<T>()) })
}

/// The renderer's section walk: the number of queue entries written, or -1 when refused.
///
/// # Safety
/// Called by the JVM. The three are different live direct buffers that Java keeps to this thread during the call.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Natives_sectionWalk(
    env: Env,
    _class: Object,
    frame: Object,
    cells: Object,
    queue: Object,
) -> i32 {
    guard(-1, || {
        let shape = unsafe { typed_buffer::<u64>(env, frame) }
            .and_then(|words| words.get(size_of::<sections::Frame>() / 8..))
            .filter(|tail| size_of_val(*tail) >= size_of::<sections::Shape>())
            .map(|tail| unsafe { &*tail.as_ptr().cast::<sections::Shape>() });
        let (Some(frame), Some(cells), Some(queue)) = (
            unsafe { typed_buffer::<sections::Frame>(env, frame) },
            unsafe { typed_buffer::<sections::Cell>(env, cells) },
            unsafe { typed_buffer::<u32>(env, queue) },
        ) else {
            return -1;
        };
        let Some(frame) = frame.first() else {
            return -1;
        };
        sections::walk(frame, shape, cells, queue)
            .and_then(|length| i32::try_from(length).ok())
            .unwrap_or(-1)
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_panic_becomes_the_fallback() {
        assert_eq!(guard(-1, || panic!("expected by this test")), -1);
        assert_eq!(guard(-1, || 5), 5);
    }
}
