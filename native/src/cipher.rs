//! The protocol encryption of `dev.lull.nat.NativeCipher`: AES-128 in CFB8 mode on the processor's AES instructions,
//! with the bytes of Java's `AES/CFB8/NoPadding`. Encryption is serial (each byte needs the one before); decryption
//! knows every shift register from the received bytes and runs eight blocks side by side.

use crate::jni::{self, Env, Object};
use crate::guard;

const fn sbox() -> [u8; 256] {
    let mut table = [0x63_u8; 256];
    let (mut p, mut q) = (1_u8, 1_u8);
    loop {
        // p walks the field by 3, q by its inverse
        p = p ^ (p << 1) ^ if p & 0x80 != 0 { 0x1B } else { 0 };
        q ^= q << 1;
        q ^= q << 2;
        q ^= q << 4;
        if q & 0x80 != 0 {
            q ^= 0x09;
        }
        table[p as usize] = q ^ q.rotate_left(1) ^ q.rotate_left(2) ^ q.rotate_left(3) ^ q.rotate_left(4) ^ 0x63;
        if p == 1 {
            return table;
        }
    }
}

static SBOX: [u8; 256] = sbox();

fn expand(key: &[u8; 16]) -> [[u8; 16]; 11] {
    let mut rounds = [*key; 11];
    let mut constant = 1_u8;
    for round in 1..11 {
        let last = rounds[round - 1];
        let mut word = [
            SBOX[last[13] as usize] ^ constant,
            SBOX[last[14] as usize],
            SBOX[last[15] as usize],
            SBOX[last[12] as usize],
        ];
        for column in 0..4 {
            for row in 0..4 {
                word[row] ^= last[column * 4 + row];
                rounds[round][column * 4 + row] = word[row];
            }
        }
        constant = (constant << 1) ^ if constant & 0x80 != 0 { 0x1B } else { 0 };
    }
    rounds
}

pub struct Cipher {
    rounds: [[u8; 16]; 11],
    register: [u8; 16],
    decrypt: bool,
}

impl Cipher {
    /// None when the processor has no AES instructions.
    pub fn new(key: &[u8; 16], iv: &[u8; 16], decrypt: bool) -> Option<Self> {
        supported().then(|| Self { rounds: expand(key), register: *iv, decrypt })
    }

    pub fn process(&mut self, data: &mut [u8]) {
        // `new` refuses a processor without the instructions
        unsafe {
            if self.decrypt {
                arch::decrypt(&self.rounds, &mut self.register, data);
            } else {
                arch::encrypt(&self.rounds, &mut self.register, data);
            }
        }
    }
}

#[cfg(target_arch = "x86_64")]
fn supported() -> bool {
    std::arch::is_x86_feature_detected!("aes") && std::arch::is_x86_feature_detected!("ssse3")
}

#[cfg(target_arch = "aarch64")]
fn supported() -> bool {
    std::arch::is_aarch64_feature_detected!("aes")
}

#[cfg(not(any(target_arch = "x86_64", target_arch = "aarch64")))]
fn supported() -> bool {
    false
}

/// How many blocks decryption runs side by side.
#[cfg(any(target_arch = "x86_64", target_arch = "aarch64"))]
const LANES: usize = 8;

#[cfg(target_arch = "x86_64")]
mod arch {
    use super::LANES;
    use std::arch::x86_64::*;

    #[target_feature(enable = "sse2")]
    unsafe fn load(bytes: &[u8]) -> __m128i {
        debug_assert!(bytes.len() >= 16);
        unsafe { _mm_loadu_si128(bytes.as_ptr().cast()) }
    }

    #[target_feature(enable = "aes")]
    unsafe fn blocks<const N: usize>(keys: &[__m128i; 11], mut state: [__m128i; N]) -> [__m128i; N] {
        for s in &mut state {
            *s = _mm_xor_si128(*s, keys[0]);
        }
        for key in &keys[1..10] {
            for s in &mut state {
                *s = _mm_aesenc_si128(*s, *key);
            }
        }
        for s in &mut state {
            *s = _mm_aesenclast_si128(*s, keys[10]);
        }
        state
    }

    #[target_feature(enable = "aes,ssse3")]
    pub unsafe fn encrypt(rounds: &[[u8; 16]; 11], register: &mut [u8; 16], data: &mut [u8]) {
        let keys: [__m128i; 11] = std::array::from_fn(|i| unsafe { load(&rounds[i]) });
        let mut state = unsafe { load(register) };
        for byte in data {
            let [stream] = unsafe { blocks(&keys, [state]) };
            *byte ^= _mm_cvtsi128_si32(stream) as u8;
            state = _mm_alignr_epi8::<1>(_mm_cvtsi32_si128(i32::from(*byte)), state);
        }
        unsafe { _mm_storeu_si128(register.as_mut_ptr().cast(), state) };
    }

    #[target_feature(enable = "aes,ssse3")]
    pub unsafe fn decrypt(rounds: &[[u8; 16]; 11], register: &mut [u8; 16], data: &mut [u8]) {
        let keys: [__m128i; 11] = std::array::from_fn(|i| unsafe { load(&rounds[i]) });
        let mut groups = data.chunks_exact_mut(LANES);
        for group in &mut groups {
            // the register, then this group's received bytes: register i is the 16 bytes from i
            let mut window = [0_u8; 16 + LANES];
            window[..16].copy_from_slice(register);
            window[16..].copy_from_slice(group);
            let states: [__m128i; LANES] = std::array::from_fn(|i| unsafe { load(&window[i..]) });
            let streams = unsafe { blocks(&keys, states) };
            for (byte, stream) in group.iter_mut().zip(streams) {
                *byte ^= _mm_cvtsi128_si32(stream) as u8;
            }
            register.copy_from_slice(&window[LANES..]);
        }
        for byte in groups.into_remainder() {
            let [stream] = unsafe { blocks(&keys, [load(register)]) };
            let received = *byte;
            *byte ^= _mm_cvtsi128_si32(stream) as u8;
            register.copy_within(1.., 0);
            register[15] = received;
        }
    }
}

#[cfg(target_arch = "aarch64")]
mod arch {
    use super::LANES;
    use std::arch::aarch64::*;

    #[target_feature(enable = "neon")]
    unsafe fn load(bytes: &[u8]) -> uint8x16_t {
        debug_assert!(bytes.len() >= 16);
        unsafe { vld1q_u8(bytes.as_ptr()) }
    }

    #[target_feature(enable = "aes")]
    unsafe fn blocks<const N: usize>(keys: &[uint8x16_t; 11], mut state: [uint8x16_t; N]) -> [uint8x16_t; N] {
        for key in &keys[..9] {
            for s in &mut state {
                *s = vaesmcq_u8(vaeseq_u8(*s, *key));
            }
        }
        for s in &mut state {
            *s = veorq_u8(vaeseq_u8(*s, keys[9]), keys[10]);
        }
        state
    }

    #[target_feature(enable = "aes")]
    pub unsafe fn encrypt(rounds: &[[u8; 16]; 11], register: &mut [u8; 16], data: &mut [u8]) {
        let keys: [uint8x16_t; 11] = std::array::from_fn(|i| unsafe { load(&rounds[i]) });
        let mut state = unsafe { load(register) };
        for byte in data {
            let [stream] = unsafe { blocks(&keys, [state]) };
            *byte ^= vgetq_lane_u8::<0>(stream);
            state = vextq_u8::<1>(state, vdupq_n_u8(*byte));
        }
        unsafe { vst1q_u8(register.as_mut_ptr(), state) };
    }

    #[target_feature(enable = "aes")]
    pub unsafe fn decrypt(rounds: &[[u8; 16]; 11], register: &mut [u8; 16], data: &mut [u8]) {
        let keys: [uint8x16_t; 11] = std::array::from_fn(|i| unsafe { load(&rounds[i]) });
        let mut groups = data.chunks_exact_mut(LANES);
        for group in &mut groups {
            let mut window = [0_u8; 16 + LANES];
            window[..16].copy_from_slice(register);
            window[16..].copy_from_slice(group);
            let states: [uint8x16_t; LANES] = std::array::from_fn(|i| unsafe { load(&window[i..]) });
            let streams = unsafe { blocks(&keys, states) };
            for (byte, stream) in group.iter_mut().zip(streams) {
                *byte ^= vgetq_lane_u8::<0>(stream);
            }
            register.copy_from_slice(&window[LANES..]);
        }
        for byte in groups.into_remainder() {
            let [stream] = unsafe { blocks(&keys, [load(register)]) };
            let received = *byte;
            *byte ^= vgetq_lane_u8::<0>(stream);
            register.copy_within(1.., 0);
            register[15] = received;
        }
    }
}

#[cfg(not(any(target_arch = "x86_64", target_arch = "aarch64")))]
mod arch {
    pub unsafe fn encrypt(_: &[[u8; 16]; 11], _: &mut [u8; 16], _: &mut [u8]) {}
    pub unsafe fn decrypt(_: &[[u8; 16]; 11], _: &mut [u8; 16], _: &mut [u8]) {}
}

/// A stream for the 16-byte key at the start of `key` (the IV is the key, as the game sets the protocol cipher up):
/// its handle, or 0 when refused.
///
/// # Safety
/// Called by the JVM; `key` is a live direct buffer or null.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_NativeCipher_newCipher(env: Env, _class: Object, key: Object, decrypt: u8) -> i64 {
    guard(0, || {
        let Some((start, length)) = (unsafe { jni::direct_buffer(env, key) }) else {
            return 0;
        };
        if length < 16 {
            return 0;
        }
        let key = unsafe { *start.cast::<[u8; 16]>() };
        Cipher::new(&key, &key, decrypt != 0).map_or(0, |cipher| Box::into_raw(Box::new(cipher)) as i64)
    })
}

/// Ciphers the first `length` bytes of `data` in place: 0, or -1 when refused.
///
/// # Safety
/// Called by the JVM; `handle` is one `newCipher` gave, not yet freed and used by this thread alone, `data` a live
/// direct buffer or null.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_NativeCipher_process(env: Env, _class: Object, handle: i64, data: Object, length: i32) -> i32 {
    guard(-1, || {
        let (Some(cipher), Some((start, capacity)), Ok(length)) = (
            unsafe { (handle as *mut Cipher).as_mut() },
            unsafe { jni::direct_buffer(env, data) },
            usize::try_from(length),
        ) else {
            return -1;
        };
        if length > capacity {
            return -1;
        }
        cipher.process(unsafe { std::slice::from_raw_parts_mut(start, length) });
        0
    })
}

/// # Safety
/// Called by the JVM once per handle `newCipher` gave.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_NativeCipher_freeCipher(_env: Env, _class: Object, handle: i64) {
    guard((), || {
        if handle != 0 {
            drop(unsafe { Box::from_raw(handle as *mut Cipher) });
        }
    });
}

#[cfg(test)]
mod tests {
    use super::*;

    fn hex(text: &str) -> Vec<u8> {
        (0..text.len()).step_by(2).map(|i| u8::from_str_radix(&text[i..i + 2], 16).unwrap()).collect()
    }

    fn block(text: &str) -> [u8; 16] {
        hex(text).try_into().unwrap()
    }

    #[test]
    fn the_key_schedule_is_fips_197s() {
        assert_eq!(SBOX[0x53], 0xED);
        assert_eq!(expand(&block("2b7e151628aed2a6abf7158809cf4f3c"))[10], block("d014f9a8c9ee2589e13f0cc8b6630ca6"));
    }

    /// NIST SP 800-38A, F.3.7 and F.3.8 (CFB8-AES128).
    #[test]
    fn nist_cfb8_vectors() {
        let key = block("2b7e151628aed2a6abf7158809cf4f3c");
        let iv = block("000102030405060708090a0b0c0d0e0f");
        let plain = hex("6bc1bee22e409f96e93d7e117393172aae2d");
        let coded = hex("3b79424c9c0dd436bace9e0ed4586a4f32b9");
        let mut data = plain.clone();
        Cipher::new(&key, &iv, false).expect("AES instructions").process(&mut data);
        assert_eq!(data, coded);
        Cipher::new(&key, &iv, true).expect("AES instructions").process(&mut data);
        assert_eq!(data, plain);
    }

    #[test]
    fn pieces_of_any_length_give_the_whole_streams_bytes() {
        let key = block("000102030405060708090a0b0c0d0e0f");
        let plain: Vec<u8> = (0..4096_u32).map(|i| (i * 31 + (i >> 5)) as u8).collect();
        let mut whole = plain.clone();
        Cipher::new(&key, &key, false).unwrap().process(&mut whole);
        for piece in [1, 7, 8, 9, 16, 17, 63, 1000] {
            let (mut coded, mut back) = (plain.clone(), whole.clone());
            let mut encrypting = Cipher::new(&key, &key, false).unwrap();
            coded.chunks_mut(piece).for_each(|part| encrypting.process(part));
            assert_eq!(coded, whole, "encrypting in pieces of {piece}");
            let mut decrypting = Cipher::new(&key, &key, true).unwrap();
            back.chunks_mut(piece).for_each(|part| decrypting.process(part));
            assert_eq!(back, plain, "decrypting in pieces of {piece}");
        }
    }
}
