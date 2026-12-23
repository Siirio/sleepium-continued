//! The load-time self-test: the kernels run on recorded inputs and must give the recorded bits. The vectors in
//! `selftest/vectors.bin` come from vanilla's own classes and Embium's Java walk (the developer check
//! `gradlew nativeExact -PwriteVectors` writes them and every run proves the file is still what they give), so a
//! library that loads on a processor or runtime that computes anything else is refused before the game uses it.
//! Runs once at startup, about a millisecond.

use crate::{density, noise, sections};

const MAGIC: u32 = 0x5650_4C53;
static VECTORS: &[u8] = include_bytes!("../selftest/vectors.bin");

/// Why the self-test failed; the numbers are the answers of `selfTestDetail`.
#[derive(Debug, PartialEq, Eq, Clone, Copy)]
pub enum Failure {
    Cpu = 1,
    Vectors = 2,
    Normal = 3,
    Blended = 4,
    Walk = 5,
    Density = 6,
}

/// Every Apple processor runs what the library is built for; the vectors below still check the answers.
#[cfg(not(target_arch = "x86_64"))]
pub fn cpu_ok() -> bool {
    true
}

/// The features x86-64-v3 code may use.
#[cfg(target_arch = "x86_64")]
pub fn cpu_ok() -> bool {
    use std::arch::is_x86_feature_detected as has;
    has!("avx") && has!("avx2") && has!("fma") && has!("bmi1") && has!("bmi2") && has!("lzcnt")
        && has!("movbe") && has!("f16c") && has!("popcnt")
}

struct Reader<'a> {
    bytes: &'a [u8],
    at: usize,
}

impl<'a> Reader<'a> {
    fn word(&mut self) -> Option<usize> {
        let value = u32::from_le_bytes(*self.bytes.get(self.at..)?.first_chunk()?);
        self.at += 4;
        Some(value as usize)
    }

    /// `length` bytes, then the padding to 8.
    fn take(&mut self, length: usize) -> Option<&'a [u8]> {
        let part = self.bytes.get(self.at..self.at.checked_add(length)?)?;
        self.at = (self.at + length).next_multiple_of(8);
        Some(part)
    }
}

/// `words` as 8-aligned storage holding `bytes`.
fn aligned(bytes: &[u8]) -> Vec<u64> {
    let mut words = vec![0_u64; bytes.len().div_ceil(8)];
    // the vector is at least `bytes.len()` bytes long
    unsafe { std::ptr::copy_nonoverlapping(bytes.as_ptr(), words.as_mut_ptr().cast::<u8>(), bytes.len()) };
    words
}

fn noise_case(reader: &mut Reader<'_>, kernel: fn(&[u8], &mut [u8], usize) -> bool) -> Option<bool> {
    let (program_len, count) = (reader.word()?, reader.word()?);
    let program = reader.take(program_len)?;
    let points = reader.take(count.checked_mul(24)?)?;
    let expected = reader.take(count.checked_mul(8)?)?;
    let mut io = vec![0_u8; count * 32];
    io[..count * 24].copy_from_slice(points);
    Some(kernel(program, &mut io, count) && io[count * 24..] == *expected)
}

fn walk_case(reader: &mut Reader<'_>) -> Option<bool> {
    let (frame_len, cells_len, queue_len) = (reader.word()?, reader.word()?, reader.word()?);
    // keeps the arrays on 8 bytes
    reader.word()?;
    let frame = aligned(reader.take(frame_len)?);
    let mut cells = aligned(reader.take(cells_len)?);
    let expected_cells = reader.take(cells_len)?;
    let expected_queue = reader.take(queue_len.checked_mul(4)?)?;
    if frame_len < size_of::<sections::Frame>() || cells_len % size_of::<sections::Cell>() != 0 {
        return None;
    }
    let cell_count = cells_len / size_of::<sections::Cell>();
    let mut queue = vec![0_u32; cell_count];
    // the storage is 8-aligned, as long as the types and every bit pattern is a value of them
    let (frame, cells) = unsafe {
        (
            &*frame.as_ptr().cast::<sections::Frame>(),
            std::slice::from_raw_parts_mut(cells.as_mut_ptr().cast::<sections::Cell>(), cell_count),
        )
    };
    let length = sections::walk(frame, None, cells, &mut queue)?;
    let cells_bytes = unsafe { std::slice::from_raw_parts(cells.as_ptr().cast::<u8>(), cells_len) };
    let queue_bytes: Vec<u8> = queue[..length].iter().flat_map(|entry| entry.to_le_bytes()).collect();
    Some(length == queue_len && queue_bytes == expected_queue && cells_bytes == expected_cells)
}

/// A signed word.
impl Reader<'_> {
    fn signed(&mut self) -> Option<i32> {
        Some(self.word()? as u32 as i32)
    }
}

/// `bytes` as little-endian doubles.
fn doubles(bytes: &[u8]) -> Vec<f64> {
    bytes.chunks_exact(8).map(|chunk| f64::from_le_bytes(chunk.try_into().expect("8 bytes"))).collect()
}

/// One recorded density column: the program of `dev.lull.nat.DensityColumn` with its noise programs and spline
/// tables as blobs (an instruction's noise address is the blob's number plus one, 0 for none), its scalar and input
/// values, and the doubles vanilla's own tree gives. Layout: `NativeExactness.vectors` on the Java side.
fn density_case(reader: &mut Reader<'_>) -> Option<bool> {
    let (instructions, count, scalar_count, input_count, blob_count) =
        (reader.word()?, reader.word()?, reader.word()?, reader.word()?, reader.word()?);
    // keeps the next fields on 8 bytes
    reader.word()?;
    reader.word()?;
    reader.word()?;
    let at = [reader.signed()?, reader.signed()?, reader.signed()?, reader.signed()?];
    let mut blobs = Vec::with_capacity(blob_count);
    for _ in 0..blob_count {
        let length = reader.word()?;
        reader.word()?;
        blobs.push(aligned(reader.take(length)?));
    }
    let mut program = reader.take(instructions.checked_mul(density::INSTRUCTION)?)?.to_vec();
    let scalars = doubles(reader.take(scalar_count.checked_mul(8)?)?);
    let inputs = doubles(reader.take(input_count.checked_mul(count)?.checked_mul(8)?)?);
    let expected = reader.take(count.checked_mul(8)?)?;
    for instruction in program.chunks_exact_mut(density::INSTRUCTION) {
        let blob = u64::from_le_bytes(instruction[32..40].try_into().expect("8 bytes")) as usize;
        if blob != 0 {
            let address = blobs.get(blob - 1)?.as_ptr() as usize as u64;
            instruction[32..40].copy_from_slice(&address.to_le_bytes());
        }
    }
    let mut out = vec![0.0_f64; count];
    // every address in `program` is a blob of this function, alive and unchanged until the call returns
    if !unsafe { density::column(&program, at, &scalars, &inputs, &mut out) } {
        return Some(false);
    }
    let bits: Vec<u8> = out.iter().flat_map(|value| value.to_bits().to_le_bytes()).collect();
    Some(bits == expected)
}

pub fn run() -> Result<(), Failure> {
    if !cpu_ok() {
        return Err(Failure::Cpu);
    }
    run_vectors(VECTORS)
}

fn run_vectors(vectors: &[u8]) -> Result<(), Failure> {
    let mut reader = Reader { bytes: vectors, at: 0 };
    if reader.word() != Some(MAGIC as usize) {
        return Err(Failure::Vectors);
    }
    reader.at = 8;
    for (case, failure) in [(0, Failure::Normal), (1, Failure::Blended)] {
        let kernel = if case == 0 { noise::normal } else { noise::blended };
        match noise_case(&mut reader, kernel) {
            Some(true) => {}
            Some(false) => return Err(failure),
            None => return Err(Failure::Vectors),
        }
    }
    match walk_case(&mut reader) {
        Some(true) => {}
        Some(false) => return Err(Failure::Walk),
        None => return Err(Failure::Vectors),
    }
    let Some(cases) = reader.word() else {
        return Err(Failure::Vectors);
    };
    // keeps the cases on 8 bytes
    if reader.word().is_none() {
        return Err(Failure::Vectors);
    }
    for _ in 0..cases {
        match density_case(&mut reader) {
            Some(true) => {}
            Some(false) => return Err(Failure::Density),
            None => return Err(Failure::Vectors),
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_recorded_vectors_pass() {
        assert_eq!(run(), Ok(()));
    }

    #[test]
    fn a_changed_vector_is_refused() {
        let mut bytes = VECTORS.to_vec();
        // the first expected result of the normal noise: flip one bit of its last byte
        let program_len = u32::from_le_bytes(bytes[8..12].try_into().unwrap()) as usize;
        let count = u32::from_le_bytes(bytes[12..16].try_into().unwrap()) as usize;
        let expected = 16 + (program_len.next_multiple_of(8)) + count * 24;
        bytes[expected + 7] ^= 1;
        assert_eq!(run_vectors(&bytes), Err(Failure::Normal));
    }

    #[test]
    fn a_changed_density_result_is_refused() {
        let mut bytes = VECTORS.to_vec();
        // the last bytes of the file are the last density case's expected results
        let last = bytes.len() - 1;
        bytes[last] ^= 1;
        assert_eq!(run_vectors(&bytes), Err(Failure::Density));
    }

    #[test]
    fn a_cut_density_case_is_damaged_vectors() {
        let bytes = &VECTORS[..VECTORS.len() - 16];
        assert_eq!(run_vectors(bytes), Err(Failure::Vectors));
    }
}

