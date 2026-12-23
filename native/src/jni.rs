//! The two functions of the JNI table this library needs, so it has no dependency.

use std::ffi::c_void;

/// `JNIEnv *`: a pointer to a pointer to the function table.
pub type Env = *const *const *const c_void;
pub type Object = *const c_void;

// positions in JNINativeInterface_ (jni.h)
const GET_DIRECT_BUFFER_ADDRESS: usize = 230;
const GET_DIRECT_BUFFER_CAPACITY: usize = 231;

/// The start and length of a direct buffer; `None` for null or a buffer on the Java heap.
///
/// # Safety
/// `env` is the environment the JVM passed to the current call, `buffer` null or a live `java.nio.Buffer`.
pub unsafe fn direct_buffer(env: Env, buffer: Object) -> Option<(*mut u8, usize)> {
    if env.is_null() || buffer.is_null() {
        return None;
    }
    type Address = unsafe extern "system" fn(Env, Object) -> *mut u8;
    type Capacity = unsafe extern "system" fn(Env, Object) -> i64;
    let (start, capacity) = unsafe {
        let table = *env;
        let address: Address = std::mem::transmute(*table.add(GET_DIRECT_BUFFER_ADDRESS));
        let capacity: Capacity = std::mem::transmute(*table.add(GET_DIRECT_BUFFER_CAPACITY));
        (address(env, buffer), capacity(env, buffer))
    };
    if start.is_null() {
        return None;
    }
    Some((start, usize::try_from(capacity).ok()?))
}
