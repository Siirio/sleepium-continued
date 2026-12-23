//! One column of a density function tree (`dev.lull.nat.DensityProgram`), bit for bit vanilla's: the points share x
//! and z and step along y. A point is computed only where its parent asks for it, so vanilla's short cuts
//! (range choice, multiply by zero, the min and max bounds) skip the same noise here as there.
//!
//! An instruction is 48 bytes: op, a, b, c (u32), p, q (f64), noise address and length (u64). A node names its
//! children by index; the last instruction is the root.
//!
//! A SPLINE reads its coordinate from child `a` and holds `b` points in the table its address and length name: per
//! point 16 bytes, `f32` location, `f32` derivative, `f32` constant, `u32` child (`u32::MAX`: the point's value is the
//! constant, else the index of a SPLINE instruction that is the point's value). It is vanilla's `CubicSpline.Multipoint`
//! in `f32` step for step.

use crate::jni::{Env, Object, direct_buffer};
use crate::noise::{Blended, Four, LANES, Normal};
use std::rc::Rc;

pub const INSTRUCTION: usize = 48;
/// Points computed together: the masks are one word.
const BLOCK: usize = 64;

pub mod op {
    pub const CONSTANT: u32 = 0;
    pub const INPUT: u32 = 1;
    pub const SCALAR: u32 = 2;
    pub const ADD: u32 = 3;
    pub const MUL: u32 = 4;
    pub const MIN: u32 = 5;
    pub const MAX: u32 = 6;
    pub const MUL_CONSTANT: u32 = 7;
    pub const ADD_CONSTANT: u32 = 8;
    pub const ABS: u32 = 9;
    pub const SQUARE: u32 = 10;
    pub const CUBE: u32 = 11;
    pub const HALF_NEGATIVE: u32 = 12;
    pub const QUARTER_NEGATIVE: u32 = 13;
    pub const SQUEEZE: u32 = 14;
    pub const CLAMP: u32 = 15;
    pub const RANGE: u32 = 16;
    pub const GRADIENT: u32 = 17;
    pub const NOISE: u32 = 18;
    pub const SHIFTED_NOISE: u32 = 19;
    pub const SHIFT: u32 = 20;
    pub const BLENDED: u32 = 21;
    pub const WEIRD: u32 = 22;
    pub const SPLINE: u32 = 23;
    pub const SIGNUM: u32 = 24;
    pub const DIV: u32 = 25;
    pub const SQRT: u32 = 26;
}

struct Instruction {
    op: u32,
    a: usize,
    b: usize,
    c: usize,
    p: f64,
    q: f64,
    noise: *const u8,
    noise_length: usize,
}

enum Noise<'a> {
    None,
    Normal(Normal<'a>),
    Blended(Blended<'a>),
    Spline(Rc<Spline>),
}

/// `CubicSpline.Multipoint` without the coordinate: the points of one level.
struct Spline {
    locations: Vec<f32>,
    derivatives: Vec<f32>,
    constants: Vec<f32>,
    /// the instruction that gives the point's value, if it is not a constant
    values: Vec<Option<usize>>,
}

impl Spline {
    /// `count` points from `bytes`; their children must come before instruction `index`.
    fn read(bytes: &[u8], count: usize, index: usize) -> Option<Self> {
        let table = bytes.get(..count.checked_mul(16)?)?;
        if count == 0 {
            return None;
        }
        let mut spline = Spline {
            locations: Vec::with_capacity(count),
            derivatives: Vec::with_capacity(count),
            constants: Vec::with_capacity(count),
            values: Vec::with_capacity(count),
        };
        for point in table.chunks_exact(16) {
            let float = |at: usize| f32::from_le_bytes(*point[at..].first_chunk().expect("4 bytes"));
            spline.locations.push(float(0));
            spline.derivatives.push(float(4));
            spline.constants.push(float(8));
            let child = u32::from_le_bytes(*point[12..].first_chunk().expect("4 bytes"));
            spline.values.push(if child == u32::MAX {
                None
            } else if (child as usize) < index {
                Some(child as usize)
            } else {
                return None;
            });
        }
        Some(spline)
    }

    /// `Mth.binarySearch(0, n, k -> start < locations[k]) - 1`, step by step.
    fn interval(&self, start: f32) -> i32 {
        let (mut min, mut length) = (0_i32, self.locations.len() as i32);
        while length > 0 {
            let half = length / 2;
            let k = min + half;
            if start < self.locations[k as usize] {
                length = half;
            } else {
                min = k + 1;
                length -= half + 1;
            }
        }
        min - 1
    }

    /// `CubicSpline.Multipoint.linearExtend`
    fn extend(&self, x: f32, value: f32, point: usize) -> f32 {
        let derivative = self.derivatives[point];
        if derivative == 0.0 { value } else { value + derivative * (x - self.locations[point]) }
    }
}

/// `Mth.lerp(delta, start, end)` on floats
#[inline(always)]
fn lerp(delta: f32, start: f32, end: f32) -> f32 {
    start + delta * (end - start)
}

/// The column's fixed part: where its points are and the values Java computed.
struct Column<'a> {
    x: f64,
    z: f64,
    y0: i32,
    step: i32,
    count: usize,
    scalars: &'a [f64],
    /// `count` values per input
    inputs: &'a [f64],
}

struct Machine<'a> {
    code: Vec<Instruction>,
    noises: Vec<Noise<'a>>,
    values: Vec<[f64; BLOCK]>,
    done: Vec<u64>,
}

fn bits(mut mask: u64) -> impl Iterator<Item = usize> {
    std::iter::from_fn(move || {
        (mask != 0).then(|| {
            let i = mask.trailing_zeros() as usize;
            mask &= mask - 1;
            i
        })
    })
}

/// `Math.min`
#[inline(always)]
fn java_min(a: f64, b: f64) -> f64 {
    if a.is_nan() {
        a
    } else if a == 0.0 && b == 0.0 && b.is_sign_negative() {
        b
    } else if a <= b {
        a
    } else {
        b
    }
}

/// `Math.max`
#[inline(always)]
fn java_max(a: f64, b: f64) -> f64 {
    if a.is_nan() {
        a
    } else if a == 0.0 && b == 0.0 && a.is_sign_negative() {
        b
    } else if a >= b {
        a
    } else {
        b
    }
}

/// `Math.signum(double)`: 1.0, -1.0, and the argument itself for both zeros and NaN (`f64::signum` gives 1.0 for +0.0)
#[inline(always)]
fn java_signum(value: f64) -> f64 {
    if value > 0.0 {
        1.0
    } else if value < 0.0 {
        -1.0
    } else {
        value
    }
}

/// Larion Forge Port's `sqrt`: 0 where the input is not above 0 (NaN is not below it: its root is NaN)
#[inline(always)]
fn larion_sqrt(value: f64) -> f64 {
    if value <= 0.0 { 0.0 } else { value.sqrt() }
}

/// Larion Forge Port's `div`: 0 where the divisor is exactly 0 (either zero, not NaN)
#[inline(always)]
fn larion_div(a: f64, b: f64) -> f64 {
    if b == 0.0 { 0.0 } else { a / b }
}

/// `Mth.clamp`
#[inline(always)]
fn clamp(value: f64, low: f64, high: f64) -> f64 {
    if value < low { low } else { java_min(value, high) }
}

/// `NoiseRouterData.QuantizedSpaghettiRarity`: type 0 is `getSpaghettiRarity3D`, 1 is `getSphaghettiRarity2D`.
fn rarity(kind: usize, value: f64) -> f64 {
    if kind == 0 {
        if value < -0.5 {
            0.75
        } else if value < 0.0 {
            1.0
        } else if value < 0.5 {
            1.5
        } else {
            2.0
        }
    } else if value < -0.75 {
        0.5
    } else if value < -0.5 {
        0.75
    } else if value < 0.5 {
        1.0
    } else if value < 0.75 {
        2.0
    } else {
        3.0
    }
}

/// Runs `sample` over the points of `mask`, four at a time, the last group padded with its last point.
fn sample(mask: u64, mut four: impl FnMut([usize; LANES]) -> Four, out: &mut [f64; BLOCK]) {
    let mut lane = [0_usize; LANES];
    let mut filled = 0;
    for i in bits(mask) {
        lane[filled] = i;
        filled += 1;
        if filled == LANES {
            let result = four(lane);
            for l in 0..LANES {
                out[lane[l]] = result[l];
            }
            filled = 0;
        }
    }
    if filled > 0 {
        for l in filled..LANES {
            lane[l] = lane[filled - 1];
        }
        let result = four(lane);
        for l in 0..filled {
            out[lane[l]] = result[l];
        }
    }
}

impl Machine<'_> {
    /// Fills `values[at]` for every point of `need` it does not hold yet. `base` is the block's first point.
    fn eval(&mut self, at: usize, need: u64, base: usize, column: &Column<'_>) {
        let todo = need & !self.done[at];
        if todo == 0 {
            return;
        }
        let Instruction { op, a, b, c, p, q, .. } = self.code[at];
        let y = |i: usize| f64::from(column.y0.wrapping_add((base + i) as i32 * column.step));
        let mut out = self.values[at];
        match op {
            op::CONSTANT => bits(todo).for_each(|i| out[i] = p),
            op::INPUT => bits(todo).for_each(|i| out[i] = column.inputs[a * column.count + base + i]),
            op::SCALAR => bits(todo).for_each(|i| out[i] = column.scalars[a]),
            op::ADD => {
                self.eval(a, todo, base, column);
                self.eval(b, todo, base, column);
                bits(todo).for_each(|i| out[i] = self.values[a][i] + self.values[b][i]);
            }
            op::MUL | op::MIN | op::MAX => {
                self.eval(a, todo, base, column);
                let left = self.values[a];
                let mut second = 0_u64;
                for i in bits(todo) {
                    let value = left[i];
                    let decided = match op {
                        op::MUL => value == 0.0,
                        op::MIN => value < p,
                        _ => value > p,
                    };
                    if decided {
                        out[i] = if op == op::MUL { 0.0 } else { value };
                    } else {
                        second |= 1 << i;
                    }
                }
                if second != 0 {
                    self.eval(b, second, base, column);
                    let right = &self.values[b];
                    for i in bits(second) {
                        out[i] = match op {
                            op::MUL => left[i] * right[i],
                            op::MIN => java_min(left[i], right[i]),
                            _ => java_max(left[i], right[i]),
                        };
                    }
                }
            }
            op::SIGNUM | op::SQRT => {
                self.eval(a, todo, base, column);
                bits(todo).for_each(|i| {
                    let value = self.values[a][i];
                    out[i] = if op == op::SIGNUM { java_signum(value) } else { larion_sqrt(value) };
                });
            }
            op::DIV => {
                // both are always computed, as in Larion's compute
                self.eval(a, todo, base, column);
                self.eval(b, todo, base, column);
                bits(todo).for_each(|i| out[i] = larion_div(self.values[a][i], self.values[b][i]));
            }
            op::RANGE => {
                self.eval(a, todo, base, column);
                let mut inside = 0_u64;
                for i in bits(todo) {
                    let value = self.values[a][i];
                    if value >= p && value < q {
                        inside |= 1 << i;
                    }
                }
                let outside = todo & !inside;
                if inside != 0 {
                    self.eval(b, inside, base, column);
                    bits(inside).for_each(|i| out[i] = self.values[b][i]);
                }
                if outside != 0 {
                    self.eval(c, outside, base, column);
                    bits(outside).for_each(|i| out[i] = self.values[c][i]);
                }
            }
            op::MUL_CONSTANT | op::ADD_CONSTANT | op::ABS..=op::CLAMP => {
                self.eval(a, todo, base, column);
                for i in bits(todo) {
                    let value = self.values[a][i];
                    out[i] = match op {
                        op::MUL_CONSTANT => value * p,
                        op::ADD_CONSTANT => value + p,
                        op::ABS => value.abs(),
                        op::SQUARE => value * value,
                        op::CUBE => value * value * value,
                        op::HALF_NEGATIVE => if value > 0.0 { value } else { value * 0.5 },
                        op::QUARTER_NEGATIVE => if value > 0.0 { value } else { value * 0.25 },
                        op::SQUEEZE => {
                            let v = clamp(value, -1.0, 1.0);
                            v / 2.0 - v * v * v / 24.0
                        }
                        _ => clamp(value, p, q),
                    };
                }
            }
            op::GRADIENT => {
                let (from, to) = (f64::from(a as u32 as i32), f64::from(b as u32 as i32));
                for i in bits(todo) {
                    let delta = (y(i) - from) / (to - from);
                    out[i] = if delta < 0.0 {
                        p
                    } else if delta > 1.0 {
                        q
                    } else {
                        p + delta * (q - p)
                    };
                }
            }
            op::NOISE => {
                if let Noise::Normal(noise) = &self.noises[at] {
                    sample(
                        todo,
                        |lane| {
                            noise.compute(
                                [column.x * p; LANES],
                                lane.map(|i| y(i) * q),
                                [column.z * p; LANES],
                            )
                        },
                        &mut out,
                    );
                }
            }
            op::SHIFTED_NOISE => {
                self.eval(a, todo, base, column);
                self.eval(b, todo, base, column);
                self.eval(c, todo, base, column);
                if let Noise::Normal(noise) = &self.noises[at] {
                    let (sx, sy, sz) = (&self.values[a], &self.values[b], &self.values[c]);
                    sample(
                        todo,
                        |lane| {
                            noise.compute(
                                lane.map(|i| column.x * p + sx[i]),
                                lane.map(|i| y(i) * q + sy[i]),
                                lane.map(|i| column.z * p + sz[i]),
                            )
                        },
                        &mut out,
                    );
                }
            }
            op::SHIFT => {
                if let Noise::Normal(noise) = &self.noises[at] {
                    sample(
                        todo,
                        |lane| {
                            noise
                                .compute(
                                    [column.x * 0.25; LANES],
                                    lane.map(|i| y(i) * 0.25),
                                    [column.z * 0.25; LANES],
                                )
                                .map(|v| v * 4.0)
                        },
                        &mut out,
                    );
                }
            }
            op::BLENDED => {
                if let Noise::Blended(noise) = &self.noises[at] {
                    sample(
                        todo,
                        |lane| noise.compute([column.x; LANES], lane.map(y), [column.z; LANES]),
                        &mut out,
                    );
                }
            }
            op::WEIRD => {
                self.eval(a, todo, base, column);
                let mut scale = [0.0; BLOCK];
                bits(todo).for_each(|i| scale[i] = rarity(b, self.values[a][i]));
                if let Noise::Normal(noise) = &self.noises[at] {
                    sample(
                        todo,
                        |lane| {
                            noise.compute(
                                lane.map(|i| column.x / scale[i]),
                                lane.map(|i| y(i) / scale[i]),
                                lane.map(|i| column.z / scale[i]),
                            )
                        },
                        &mut out,
                    );
                    bits(todo).for_each(|i| out[i] = scale[i] * out[i].abs());
                } else {
                    // a noise holder without a noise reads as 0
                    bits(todo).for_each(|i| out[i] = scale[i] * 0.0);
                }
            }
            op::SPLINE => {
                self.eval(a, todo, base, column);
                let Noise::Spline(table) = &self.noises[at] else {
                    return;
                };
                let table = Rc::clone(table);
                let points = table.locations.len();
                let mut coordinate = [0.0_f32; BLOCK];
                let mut interval = [0_i32; BLOCK];
                // the points each sub-spline has to answer: vanilla asks one or two per point and no others
                let mut need = vec![0_u64; points];
                for i in bits(todo) {
                    let f = self.values[a][i] as f32;
                    let k = table.interval(f);
                    coordinate[i] = f;
                    interval[i] = k;
                    if k < 0 {
                        need[0] |= 1 << i;
                    } else if k as usize == points - 1 {
                        need[points - 1] |= 1 << i;
                    } else {
                        need[k as usize] |= 1 << i;
                        need[k as usize + 1] |= 1 << i;
                    }
                }
                for (point, child) in table.values.iter().enumerate() {
                    if let Some(child) = *child {
                        if need[point] != 0 {
                            self.eval(child, need[point], base, column);
                        }
                    }
                }
                let value = |point: usize, i: usize| match table.values[point] {
                    Some(child) => self.values[child][i] as f32,
                    None => table.constants[point],
                };
                for i in bits(todo) {
                    let f = coordinate[i];
                    let k = interval[i];
                    let result = if k < 0 {
                        table.extend(f, value(0, i), 0)
                    } else if k as usize == points - 1 {
                        table.extend(f, value(points - 1, i), points - 1)
                    } else {
                        let k = k as usize;
                        let f1 = table.locations[k];
                        let f2 = table.locations[k + 1];
                        let f3 = (f - f1) / (f2 - f1);
                        let f4 = table.derivatives[k];
                        let f5 = table.derivatives[k + 1];
                        let f6 = value(k, i);
                        let f7 = value(k + 1, i);
                        let f8 = f4 * (f2 - f1) - (f7 - f6);
                        let f9 = -f5 * (f2 - f1) + (f7 - f6);
                        lerp(f3, f6, f7) + f3 * (1.0 - f3) * lerp(f3, f8, f9)
                    };
                    out[i] = f64::from(result);
                }
            }
            _ => {}
        }
        self.values[at] = out;
        self.done[at] |= todo;
    }
}

/// The instructions, their noises read once per column; `None` for a program that does not hold together.
///
/// # Safety
/// Every noise address and length in `program` names live program bytes that stay unchanged during the call.
unsafe fn read<'a>(program: &[u8]) -> Option<Machine<'a>> {
    let count = program.len() / INSTRUCTION;
    let mut code = Vec::with_capacity(count);
    let mut noises = Vec::with_capacity(count);
    for (index, bytes) in program.chunks_exact(INSTRUCTION).enumerate() {
        let word = |at: usize| Some(u32::from_le_bytes(*bytes.get(at..)?.first_chunk()?));
        let long = |at: usize| Some(u64::from_le_bytes(*bytes.get(at..)?.first_chunk()?));
        let instruction = Instruction {
            op: word(0)?,
            a: word(4)? as usize,
            b: word(8)? as usize,
            c: word(12)? as usize,
            p: f64::from_bits(long(16)?),
            q: f64::from_bits(long(24)?),
            noise: long(32)? as usize as *const u8,
            noise_length: usize::try_from(long(40)?).ok()?,
        };
        // children come before their parent, so the recursion ends
        let children = match instruction.op {
            op::ADD | op::MUL | op::MIN | op::MAX | op::DIV => [Some(instruction.a), Some(instruction.b), None],
            op::RANGE | op::SHIFTED_NOISE => [Some(instruction.a), Some(instruction.b), Some(instruction.c)],
            op::MUL_CONSTANT | op::ADD_CONSTANT | op::ABS..=op::CLAMP | op::WEIRD | op::SPLINE | op::SIGNUM | op::SQRT => {
                [Some(instruction.a), None, None]
            }
            _ => [None; 3],
        };
        if children.into_iter().flatten().any(|child| child >= index) {
            return None;
        }
        let noise = if instruction.noise.is_null() {
            if instruction.op == op::SPLINE {
                return None;
            }
            Noise::None
        } else {
            let data = unsafe { std::slice::from_raw_parts(instruction.noise, instruction.noise_length) };
            if instruction.op == op::SPLINE {
                Noise::Spline(Rc::new(Spline::read(data, instruction.b, index)?))
            } else if instruction.op == op::BLENDED {
                Noise::Blended(Blended::read(data)?)
            } else {
                Noise::Normal(Normal::read(data)?)
            }
        };
        code.push(instruction);
        noises.push(noise);
    }
    if code.is_empty() {
        return None;
    }
    Some(Machine {
        values: vec![[0.0; BLOCK]; code.len()],
        done: vec![0; code.len()],
        code,
        noises,
    })
}

/// The root's value at every point of the column into `out`.
fn run(machine: &mut Machine<'_>, column: &Column<'_>, out: &mut [f64]) {
    let root = machine.code.len() - 1;
    for (block, part) in out.chunks_mut(BLOCK).enumerate() {
        let base = block * BLOCK;
        machine.done.fill(0);
        let need = if part.len() == BLOCK { u64::MAX } else { (1 << part.len()) - 1 };
        machine.eval(root, need, base, column);
        part.copy_from_slice(&machine.values[root][..part.len()]);
    }
}

/// Where a direct buffer's bytes are, 0 for anything else.
///
/// # Safety
/// Called by the JVM with its environment and a live reference.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Natives_address(env: Env, _class: Object, buffer: Object) -> i64 {
    crate::guard(0, || unsafe { direct_buffer(env, buffer) }.map_or(0, |(at, _)| at as usize as i64))
}

/// `io` holds `scalar_count` f64 values, `input_count` arrays of `count`, then the `count` results. 0, or -1 when
/// refused.
///
/// # Safety
/// Called by the JVM with two different live direct buffers that this thread keeps during the call; the noise
/// programs the instructions address are direct buffers Java keeps alive with the program.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_dev_lull_nat_Natives_densityColumn(
    env: Env,
    _class: Object,
    program: Object,
    instructions: i32,
    io: Object,
    scalar_count: i32,
    input_count: i32,
    count: i32,
    x: i32,
    y0: i32,
    step: i32,
    z: i32,
) -> i32 {
    crate::guard(-1, || {
        let (Some((code, code_capacity)), Some((data, data_capacity))) =
            (unsafe { direct_buffer(env, program) }, unsafe { direct_buffer(env, io) })
        else {
            return -1;
        };
        let (Ok(instructions), Ok(scalar_count), Ok(input_count), Ok(count)) = (
            usize::try_from(instructions),
            usize::try_from(scalar_count),
            usize::try_from(input_count),
            usize::try_from(count),
        ) else {
            return -1;
        };
        let words = scalar_count + (input_count + 1) * count;
        if instructions * INSTRUCTION > code_capacity || words * 8 > data_capacity || !data.cast::<f64>().is_aligned() {
            return -1;
        }
        let code = unsafe { std::slice::from_raw_parts(code, instructions * INSTRUCTION) };
        let data = unsafe { std::slice::from_raw_parts_mut(data.cast::<f64>(), words) };
        let (read_only, out) = data.split_at_mut(scalar_count + input_count * count);
        let (scalars, inputs) = read_only.split_at(scalar_count);
        if unsafe { column(code, [x, y0, step, z], scalars, inputs, out) } { 0 } else { -1 }
    })
}

/// One column: the root's value at the `out.len()` points `y0 + i * step` of (`x`, `z`), `at` is `[x, y0, step, z]`.
/// False when the program does not hold together.
///
/// # Safety
/// Every noise address and length in `program` names live program bytes that stay unchanged during the call.
pub unsafe fn column(program: &[u8], at: [i32; 4], scalars: &[f64], inputs: &[f64], out: &mut [f64]) -> bool {
    let Some(mut machine) = (unsafe { read(program) }) else {
        return false;
    };
    let [x, y0, step, z] = at;
    let column = Column {
        x: f64::from(x),
        z: f64::from(z),
        y0,
        step,
        count: out.len(),
        scalars,
        inputs,
    };
    run(&mut machine, &column, out);
    true
}

#[cfg(test)]
mod tests {
    use super::*;

    fn instruction(op: u32, a: u32, b: u32, c: u32, p: f64, q: f64) -> Vec<u8> {
        let mut out = Vec::new();
        for word in [op, a, b, c] {
            out.extend(word.to_le_bytes());
        }
        out.extend(p.to_le_bytes());
        out.extend(q.to_le_bytes());
        out.extend([0; 16]);
        out
    }

    #[test]
    fn evaluates_across_blocks_with_short_cuts() {
        // range_choice(gradient, [0.5, inf), mul(input, gradient), -1)
        let program = [
            instruction(op::GRADIENT, 0, 100, 0, 0.0, 1.0),
            instruction(op::INPUT, 0, 0, 0, 0.0, 0.0),
            instruction(op::MUL, 1, 0, 0, 0.0, 0.0),
            instruction(op::CONSTANT, 0, 0, 0, -1.0, 0.0),
            instruction(op::RANGE, 0, 2, 3, 0.5, f64::INFINITY),
        ]
        .concat();
        let inputs: Vec<f64> = (0..150).map(f64::from).collect();
        let column = Column { x: 0.0, z: 0.0, y0: 0, step: 1, count: 150, scalars: &[], inputs: &inputs };
        let mut out = vec![0.0; 150];
        let mut machine = unsafe { read(&program) }.expect("a program");
        run(&mut machine, &column, &mut out);
        for (i, value) in out.iter().enumerate() {
            let gradient = (i as f64 / 100.0).min(1.0);
            let expected = if gradient >= 0.5 { i as f64 * gradient } else { -1.0 };
            assert_eq!(*value, expected, "point {i}");
        }
    }

    #[test]
    fn refuses_a_child_after_its_parent() {
        let program = instruction(op::ABS, 0, 0, 0, 0.0, 0.0);
        assert!(unsafe { read(&program) }.is_none());
    }
    // ---- SPLINE against a scalar reference written from CubicSpline.Multipoint.apply (Java source), no masks, no search

    struct Level {
        locations: Vec<f32>,
        derivatives: Vec<f32>,
        values: Vec<Value>,
        /// which input array is this level's coordinate
        input: usize,
    }

    enum Value {
        Constant(f32),
        Sub(Box<Level>),
    }

    /// xorshift64*: a fixed stream, so a failure repeats
    struct Rng(u64);

    impl Rng {
        fn next(&mut self) -> u64 {
            self.0 ^= self.0 >> 12;
            self.0 ^= self.0 << 25;
            self.0 ^= self.0 >> 27;
            self.0.wrapping_mul(0x2545_F491_4F6C_DD1D)
        }

        fn below(&mut self, n: usize) -> usize {
            (self.next() % n as u64) as usize
        }

        fn unit(&mut self) -> f64 {
            (self.next() >> 11) as f64 / (1_u64 << 53) as f64
        }

        fn range(&mut self, low: f64, high: f64) -> f64 {
            low + self.unit() * (high - low)
        }
    }

    fn random_level(rng: &mut Rng, depth: usize, inputs: &mut usize) -> Level {
        let input = *inputs;
        *inputs += 1;
        let points = 1 + rng.below(6);
        let mut locations: Vec<f32> = Vec::new();
        let mut at = rng.range(-3.0, 1.0) as f32;
        for _ in 0..points {
            locations.push(at);
            at += rng.range(0.001, 1.5) as f32;
        }
        let derivatives = (0..points)
            .map(|_| match rng.below(4) {
                0 => 0.0,
                1 => -0.0,
                2 => rng.range(-4.0, 4.0) as f32,
                _ => rng.range(-300.0, 300.0) as f32,
            })
            .collect();
        let values = (0..points)
            .map(|_| {
                if depth > 0 && rng.below(3) == 0 {
                    Value::Sub(Box::new(random_level(rng, depth - 1, inputs)))
                } else {
                    Value::Constant(match rng.below(5) {
                        0 => 0.0,
                        1 => rng.range(-1e30, 1e30) as f32,
                        _ => rng.range(-5.0, 5.0) as f32,
                    })
                }
            })
            .collect();
        Level { locations, derivatives, values, input }
    }

    fn all_levels<'a>(level: &'a Level, out: &mut Vec<&'a Level>) {
        out.push(level);
        for value in &level.values {
            if let Value::Sub(sub) = value {
                all_levels(sub, out);
            }
        }
    }

    /// `CubicSpline.Multipoint.apply`, the interval found by counting instead of by binary search
    fn reference(level: &Level, inputs: &[Vec<f64>], at: usize) -> f32 {
        let f = inputs[level.input][at] as f32;
        let n = level.locations.len();
        let first = (0..n).find(|&k| f < level.locations[k]).unwrap_or(n);
        let i = first as i64 - 1;
        let value = |k: usize| match &level.values[k] {
            Value::Constant(c) => *c,
            Value::Sub(sub) => reference(sub, inputs, at),
        };
        let extend = |k: usize| {
            let v = value(k);
            let d = level.derivatives[k];
            if d == 0.0 { v } else { v + d * (f - level.locations[k]) }
        };
        if i < 0 {
            extend(0)
        } else if i as usize == n - 1 {
            extend(n - 1)
        } else {
            let i = i as usize;
            let (f1, f2) = (level.locations[i], level.locations[i + 1]);
            let f3 = (f - f1) / (f2 - f1);
            let (f4, f5) = (level.derivatives[i], level.derivatives[i + 1]);
            let (f6, f7) = (value(i), value(i + 1));
            let f8 = f4 * (f2 - f1) - (f7 - f6);
            let f9 = -f5 * (f2 - f1) + (f7 - f6);
            let lerp = |d: f32, s: f32, e: f32| s + d * (e - s);
            lerp(f3, f6, f7) + f3 * (1.0 - f3) * lerp(f3, f8, f9)
        }
    }

    fn table(level: &Level, children: &[Option<usize>]) -> Vec<u8> {
        let mut bytes = Vec::new();
        for k in 0..level.locations.len() {
            bytes.extend(level.locations[k].to_le_bytes());
            bytes.extend(level.derivatives[k].to_le_bytes());
            bytes.extend(match &level.values[k] {
                Value::Constant(c) => *c,
                Value::Sub(_) => 0.0,
            }
            .to_le_bytes());
            bytes.extend(children[k].map_or(u32::MAX, |c| c as u32).to_le_bytes());
        }
        bytes
    }

    /// Instructions of `level` (children first) into `code`; the index of its SPLINE.
    fn emit(level: &Level, code: &mut Vec<u8>, tables: &mut Vec<Vec<u8>>, count: &mut usize) -> usize {
        let children: Vec<Option<usize>> = level
            .values
            .iter()
            .map(|v| match v {
                Value::Constant(_) => None,
                Value::Sub(sub) => Some(emit(sub, code, tables, count)),
            })
            .collect();
        code.extend(instruction(op::INPUT, level.input as u32, 0, 0, 0.0, 0.0));
        let coordinate = *count;
        *count += 1;
        tables.push(table(level, &children));
        let bytes = tables.last().expect("just pushed");
        let mut spline = instruction(op::SPLINE, coordinate as u32, level.locations.len() as u32, 0, 0.0, 0.0);
        spline[32..40].copy_from_slice(&(bytes.as_ptr() as usize as u64).to_le_bytes());
        spline[40..48].copy_from_slice(&(bytes.len() as u64).to_le_bytes());
        code.extend(spline);
        *count += 1;
        *count - 1
    }

    /// A coordinate value that sits where splines break: on a location, a float either side of it, between two
    /// floats, out of range, infinite, not a number, or a signed zero.
    fn coordinate(rng: &mut Rng, level: &Level) -> f64 {
        let location = f64::from(level.locations[rng.below(level.locations.len())]);
        match rng.below(14) {
            0 => location,
            1 => f64::from((location as f32).next_up()),
            2 => f64::from((location as f32).next_down()),
            3 => location + (f64::from((location as f32).next_up()) - location) / 2.0,
            4 => f64::NAN,
            5 => f64::INFINITY,
            6 => f64::NEG_INFINITY,
            7 => 0.0,
            8 => -0.0,
            9 => rng.range(-1e300, 1e300),
            10 => rng.range(-5.0, 5.0) * 1e-40,
            11 => rng.range(-10.0, 10.0),
            _ => rng.range(f64::from(level.locations[0]) - 1.0, f64::from(level.locations[level.locations.len() - 1]) + 1.0),
        }
    }

    #[test]
    fn spline_is_vanillas_cubic_spline_bit_for_bit() {
        let mut rng = Rng(0x5EED_0006_B000_0001);
        let count = 700;
        let mut compared = 0_u64;
        for tree in 0..400 {
            let mut inputs_used = 0;
            let root = random_level(&mut rng, 3, &mut inputs_used);
            let mut levels = Vec::new();
            all_levels(&root, &mut levels);
            let mut inputs = vec![Vec::new(); inputs_used];
            for level in &levels {
                inputs[level.input] = (0..count).map(|_| coordinate(&mut rng, level)).collect();
            }
            let (mut code, mut tables, mut size) = (Vec::new(), Vec::new(), 0);
            emit(&root, &mut code, &mut tables, &mut size);
            let flat: Vec<f64> = inputs.concat();
            let column = Column { x: 0.0, z: 0.0, y0: 0, step: 1, count, scalars: &[], inputs: &flat };
            let mut machine = unsafe { read(&code) }.expect("a program");
            let mut out = vec![0.0; count];
            run(&mut machine, &column, &mut out);
            for (i, got) in out.iter().enumerate() {
                let want = f64::from(reference(&root, &inputs, i));
                assert!(
                    got.to_bits() == want.to_bits() || (got.is_nan() && want.is_nan()),
                    "tree {tree} point {i}: rust {got} ({:x}), reference {want} ({:x})",
                    got.to_bits(),
                    want.to_bits()
                );
                compared += 1;
            }
        }
        assert!(compared >= 280_000);
    }

    #[test]
    fn spline_with_a_child_after_its_parent_is_refused() {
        let level = Level {
            locations: vec![0.0, 1.0],
            derivatives: vec![0.0, 0.0],
            values: vec![Value::Constant(1.0), Value::Constant(2.0)],
            input: 0,
        };
        let (mut code, mut tables, mut size) = (Vec::new(), Vec::new(), 0);
        emit(&level, &mut code, &mut tables, &mut size);
        // the table's second point now names the spline itself as its child
        let bytes = &mut tables[0];
        bytes[28..32].copy_from_slice(&1_u32.to_le_bytes());
        assert!(unsafe { read(&code) }.is_none());
    }
    // ---- Larion's ops against scalar Java-semantics references

    fn unary(op: u32, values: &[f64]) -> Vec<f64> {
        let program = [instruction(op::INPUT, 0, 0, 0, 0.0, 0.0), instruction(op, 0, 0, 0, 0.0, 0.0)].concat();
        let column = Column { x: 0.0, z: 0.0, y0: 0, step: 1, count: values.len(), scalars: &[], inputs: values };
        let mut machine = unsafe { read(&program) }.expect("a program");
        let mut out = vec![0.0; values.len()];
        run(&mut machine, &column, &mut out);
        out
    }

    fn special_values() -> Vec<f64> {
        let mut values = vec![
            0.0, -0.0, 1.0, -1.0, 0.5, -0.5, f64::NAN, f64::INFINITY, f64::NEG_INFINITY, f64::MIN_POSITIVE, -f64::MIN_POSITIVE,
            5e-324, -5e-324, f64::MAX, -f64::MAX, 2.0, 4.0, 1e-300, 123456.789, -123456.789,
        ];
        let mut rng = Rng(0x51_6E_00_01);
        for _ in 0..2000 {
            values.push(f64::from_bits(rng.next()));
            values.push(rng.range(-10.0, 10.0));
        }
        values
    }

    fn same(a: f64, b: f64) -> bool {
        a.to_bits() == b.to_bits() || (a.is_nan() && b.is_nan())
    }

    #[test]
    fn signum_keeps_signed_zero_and_nan_unlike_rust() {
        let values = special_values();
        for (value, got) in values.iter().zip(unary(op::SIGNUM, &values)) {
            // Math.signum: written out from its documentation (the sign of the argument; zeros and NaN unchanged)
            let want = if value.is_nan() || *value == 0.0 { *value } else if *value > 0.0 { 1.0 } else { -1.0 };
            assert!(same(got, want), "signum({value:e}) = {got}, want {want}");
        }
        // the one Rust gets wrong, the reason this op is written by hand
        assert_eq!(unary(op::SIGNUM, &[-0.0])[0].to_bits(), (-0.0_f64).to_bits());
        assert_eq!(1.0_f64.copysign(-0.0), -1.0);
        assert_eq!(0.0_f64.signum(), 1.0);
    }

    #[test]
    fn sqrt_is_zero_up_to_zero_and_ieee_above() {
        let values = special_values();
        for (value, got) in values.iter().zip(unary(op::SQRT, &values)) {
            let want = if value.is_nan() { f64::NAN } else if *value <= 0.0 { 0.0 } else { value.sqrt() };
            assert!(same(got, want), "sqrt({value:e}) = {got}, want {want}");
            if *value <= 0.0 {
                assert_eq!(got.to_bits(), 0.0_f64.to_bits(), "a non-positive input gives +0.0");
            }
        }
    }

    #[test]
    fn division_by_zero_is_zero_and_nan_divides() {
        let values = special_values();
        let n = values.len();
        // inputs: first all values, second the values shifted by 7 so every pair of kinds meets
        let mut inputs = values.clone();
        inputs.extend((0..n).map(|i| values[(i + 7) % n]));
        let program = [
            instruction(op::INPUT, 0, 0, 0, 0.0, 0.0),
            instruction(op::INPUT, 1, 0, 0, 0.0, 0.0),
            instruction(op::DIV, 0, 1, 0, 0.0, 0.0),
        ]
        .concat();
        let column = Column { x: 0.0, z: 0.0, y0: 0, step: 1, count: n, scalars: &[], inputs: &inputs };
        let mut machine = unsafe { read(&program) }.expect("a program");
        let mut out = vec![0.0; n];
        run(&mut machine, &column, &mut out);
        for i in 0..n {
            let (a, b) = (values[i], values[(i + 7) % n]);
            let want = if b == 0.0 { 0.0 } else { a / b };
            assert!(same(out[i], want), "{a:e} / {b:e} = {}, want {want}", out[i]);
        }
    }
}
