//! Vanilla's terrain noise for a whole array of points at once, bit for bit: `BlendedNoise.compute` and
//! `NormalNoise.getValue`. Four points are computed side by side so the compiler can use vector instructions;
//! every sum and product keeps vanilla's order and nothing is fused.
//!
//! Buffers: `program` holds one noise (layout in `dev.lull.nat.NoisePrograms`), `io` holds the f64 arrays
//! x, y, z and the output, `count` values each.

pub(crate) const LANES: usize = 4;
pub(crate) type Four = [f64; LANES];

/// present u64, origin 3 x f64, permutation 256 bytes
const OCTAVE: usize = 8 + 24 + 256;
/// five factors, then 8 main, 16 lower and 16 upper octaves
const BLENDED_HEAD: usize = 5 * 8;
const BLENDED: usize = BLENDED_HEAD + 40 * OCTAVE;

/// `SimplexNoise.GRADIENT`
const GRADIENT: [[f64; 3]; 16] = [
    [1.0, 1.0, 0.0],
    [-1.0, 1.0, 0.0],
    [1.0, -1.0, 0.0],
    [-1.0, -1.0, 0.0],
    [1.0, 0.0, 1.0],
    [-1.0, 0.0, 1.0],
    [1.0, 0.0, -1.0],
    [-1.0, 0.0, -1.0],
    [0.0, 1.0, 1.0],
    [0.0, -1.0, 1.0],
    [0.0, 1.0, -1.0],
    [0.0, -1.0, -1.0],
    [1.0, 1.0, 0.0],
    [0.0, -1.0, 1.0],
    [-1.0, 1.0, 0.0],
    [0.0, -1.0, -1.0],
];

#[derive(Clone, Copy)]
struct Octave<'a> {
    origin: [f64; 3],
    permutation: &'a [u8; 256],
}

#[inline(always)]
fn lanes(value: impl FnMut(usize) -> f64) -> Four {
    std::array::from_fn(value)
}

fn f64_at(bytes: &[u8], at: usize) -> Option<f64> {
    Some(f64::from_le_bytes(*bytes.get(at..)?.first_chunk()?))
}

/// An octave slot; the outer `None` is a short buffer, the inner one an absent octave.
fn octave_at(bytes: &[u8], at: usize) -> Option<Option<Octave<'_>>> {
    let slot = bytes.get(at..at + OCTAVE)?;
    if slot[0] == 0 {
        return Some(None);
    }
    Some(Some(Octave {
        origin: [f64_at(slot, 8)?, f64_at(slot, 16)?, f64_at(slot, 24)?],
        permutation: slot[32..].first_chunk()?,
    }))
}

/// `Mth.floor`: an int that saturates, one lower when the double is below it.
#[inline(always)]
fn ifloor(value: f64) -> i32 {
    let i = value as i32;
    if value < f64::from(i) { i.wrapping_sub(1) } else { i }
}

/// `Mth.lfloor`, as a double: a long that saturates, one lower when the double is below it.
#[inline(always)]
fn lfloor(value: f64) -> f64 {
    let l = value as i64;
    (if value < l as f64 { l.wrapping_sub(1) } else { l }) as f64
}

/// `PerlinNoise.wrap`
#[inline(always)]
fn wrap(value: Four) -> Four {
    lanes(|l| value[l] - lfloor(value[l] / 3.3554432E7 + 0.5) * 3.3554432E7)
}

#[inline(always)]
fn lerp(t: Four, a: Four, b: Four) -> Four {
    lanes(|l| a[l] + t[l] * (b[l] - a[l]))
}

#[inline(always)]
fn smoothstep(value: Four) -> Four {
    lanes(|l| {
        let v = value[l];
        v * v * v * (v * (v * 6.0 - 15.0) + 10.0)
    })
}

/// `ImprovedNoise.noise(x, y, z, yScale, yMax)`
#[inline(always)]
fn octave(o: &Octave<'_>, x: Four, y: Four, z: Four, y_scale: f64, y_max: Four) -> Four {
    let p = o.permutation;
    let at = |index: i32| i32::from(p[(index & 255) as usize]);

    let x = lanes(|l| x[l] + o.origin[0]);
    let y = lanes(|l| y[l] + o.origin[1]);
    let z = lanes(|l| z[l] + o.origin[2]);
    let cell_x: [i32; LANES] = std::array::from_fn(|l| ifloor(x[l]));
    let cell_y: [i32; LANES] = std::array::from_fn(|l| ifloor(y[l]));
    let cell_z: [i32; LANES] = std::array::from_fn(|l| ifloor(z[l]));
    let dx = lanes(|l| x[l] - f64::from(cell_x[l]));
    let dy = lanes(|l| y[l] - f64::from(cell_y[l]));
    let dz = lanes(|l| z[l] - f64::from(cell_z[l]));
    let low_y = if y_scale != 0.0 {
        // vanilla's epsilon is a float
        let epsilon = f64::from(1.0E-7_f32);
        lanes(|l| {
            let limited = if y_max[l] >= 0.0 && y_max[l] < dy[l] {
                y_max[l]
            } else {
                dy[l]
            };
            dy[l] - f64::from(ifloor(limited / y_scale + epsilon)) * y_scale
        })
    } else {
        lanes(|l| dy[l] - 0.0)
    };

    // the gradient hash of the eight corners of each point, x varying fastest, then y, then z
    let mut hashes = [[0_usize; LANES]; 8];
    for l in 0..LANES {
        let (gx, gy, gz) = (cell_x[l], cell_y[l], cell_z[l]);
        let i = at(gx);
        let j = at(gx.wrapping_add(1));
        let k = at(i.wrapping_add(gy));
        let k_up = at(i.wrapping_add(gy).wrapping_add(1));
        let m = at(j.wrapping_add(gy));
        let m_up = at(j.wrapping_add(gy).wrapping_add(1));
        for (corner, base) in [k, m, k_up, m_up].into_iter().enumerate() {
            let near = base.wrapping_add(gz);
            hashes[corner][l] = (at(near) & 15) as usize;
            hashes[corner + 4][l] = (at(near.wrapping_add(1)) & 15) as usize;
        }
    }

    let x1 = lanes(|l| dx[l] - 1.0);
    let y1 = lanes(|l| low_y[l] - 1.0);
    let z1 = lanes(|l| dz[l] - 1.0);
    let dot = |corner: usize, x: Four, y: Four, z: Four| -> Four {
        let h = &hashes[corner];
        lanes(|l| {
            let g = &GRADIENT[h[l] & 15];
            g[0] * x[l] + g[1] * y[l] + g[2] * z[l]
        })
    };
    let c = [
        dot(0, dx, low_y, dz),
        dot(1, x1, low_y, dz),
        dot(2, dx, y1, dz),
        dot(3, x1, y1, dz),
        dot(4, dx, low_y, z1),
        dot(5, x1, low_y, z1),
        dot(6, dx, y1, z1),
        dot(7, x1, y1, z1),
    ];
    let sx = smoothstep(dx);
    let sy = smoothstep(dy);
    let sz = smoothstep(dz);
    lerp(
        sz,
        lerp(sy, lerp(sx, c[0], c[1]), lerp(sx, c[2], c[3])),
        lerp(sy, lerp(sx, c[4], c[5]), lerp(sx, c[6], c[7])),
    )
}

pub(crate) struct Blended<'a> {
    factors: [f64; 5],
    main: [Option<Octave<'a>>; 8],
    lower: [Option<Octave<'a>>; 16],
    upper: [Option<Octave<'a>>; 16],
}

impl<'a> Blended<'a> {
    pub(crate) fn read(program: &'a [u8]) -> Option<Self> {
        if program.len() < BLENDED {
            return None;
        }
        let mut factors = [0.0; 5];
        for (i, factor) in factors.iter_mut().enumerate() {
            *factor = f64_at(program, i * 8)?;
        }
        let mut blended = Self {
            factors,
            main: [None; 8],
            lower: [None; 16],
            upper: [None; 16],
        };
        let slots = blended
            .main
            .iter_mut()
            .chain(&mut blended.lower)
            .chain(&mut blended.upper);
        for (i, slot) in slots.enumerate() {
            *slot = octave_at(program, BLENDED_HEAD + i * OCTAVE)?;
        }
        Some(blended)
    }

    /// `BlendedNoise.compute` for four block positions.
    #[inline(always)]
    pub(crate) fn compute(&self, x: Four, y: Four, z: Four) -> Four {
        let [xz_multiplier, y_multiplier, xz_factor, y_factor, smear] = self.factors;
        let d0 = lanes(|l| x[l] * xz_multiplier);
        let d1 = lanes(|l| y[l] * y_multiplier);
        let d2 = lanes(|l| z[l] * xz_multiplier);
        let d3 = lanes(|l| d0[l] / xz_factor);
        let d4 = lanes(|l| d1[l] / y_factor);
        let d5 = lanes(|l| d2[l] / xz_factor);
        let d6 = y_multiplier * smear;
        let d7 = d6 / y_factor;

        let mut main = [0.0; LANES];
        let mut scale = 1.0;
        for o in &self.main {
            if let Some(o) = o {
                let n = octave(
                    o,
                    wrap(lanes(|l| d3[l] * scale)),
                    wrap(lanes(|l| d4[l] * scale)),
                    wrap(lanes(|l| d5[l] * scale)),
                    d7 * scale,
                    lanes(|l| d4[l] * scale),
                );
                main = lanes(|l| main[l] + n[l] / scale);
            }
            scale /= 2.0;
        }
        let blend = lanes(|l| (main[l] / 10.0 + 1.0) / 2.0);
        // a NaN blend computes both limits, as vanilla's two flags do
        #[allow(clippy::neg_cmp_op_on_partial_ord)]
        let need_lower: [bool; LANES] = std::array::from_fn(|l| !(blend[l] >= 1.0));
        #[allow(clippy::neg_cmp_op_on_partial_ord)]
        let need_upper: [bool; LANES] = std::array::from_fn(|l| !(blend[l] <= 0.0));

        let mut lower = [0.0; LANES];
        let mut upper = [0.0; LANES];
        let mut scale = 1.0;
        for j in 0..16 {
            let wx = wrap(lanes(|l| d0[l] * scale));
            let wy = wrap(lanes(|l| d1[l] * scale));
            let wz = wrap(lanes(|l| d2[l] * scale));
            let y_max = lanes(|l| d1[l] * scale);
            for (side, need, sum) in [
                (&self.lower, need_lower, &mut lower),
                (&self.upper, need_upper, &mut upper),
            ] {
                if need.contains(&true)
                    && let Some(o) = &side[j]
                {
                    let n = octave(o, wx, wy, wz, d6 * scale, y_max);
                    for l in 0..LANES {
                        if need[l] {
                            sum[l] += n[l] / scale;
                        }
                    }
                }
            }
            scale /= 2.0;
        }
        lanes(|l| {
            let (start, end, delta) = (lower[l] / 512.0, upper[l] / 512.0, blend[l]);
            let value = if delta < 0.0 {
                start
            } else if delta > 1.0 {
                end
            } else {
                start + delta * (end - start)
            };
            value / 128.0
        })
    }
}

#[derive(Clone, Copy)]
struct Level<'a> {
    octave: Octave<'a>,
    amplitude: f64,
    input: f64,
    value: f64,
}

struct Perlin<'a> {
    /// the present levels only, in vanilla's order
    levels: Vec<Level<'a>>,
}

impl<'a> Perlin<'a> {
    /// Reads one `PerlinNoise` at `*at` and moves `*at` past it. Each present level keeps its own two factors.
    fn read(program: &'a [u8], at: &mut usize) -> Option<Self> {
        let mut input = f64_at(program, *at)?;
        let mut value = f64_at(program, *at + 8)?;
        let count = usize::try_from(u64::from_le_bytes(
            *program.get(*at + 16..)?.first_chunk()?,
        ))
        .ok()?;
        // a count the program cannot hold is a short buffer: every level takes OCTAVE + 8 bytes
        if count > program.len() / (OCTAVE + 8) {
            return None;
        }
        *at += 24;
        let mut perlin = Self {
            levels: Vec::with_capacity(count),
        };
        for _ in 0..count {
            let slot = octave_at(program, *at)?;
            let amplitude = f64_at(program, *at + OCTAVE)?;
            if let Some(octave) = slot {
                perlin.levels.push(Level {
                    octave,
                    amplitude,
                    input,
                    value,
                });
            }
            input *= 2.0;
            value /= 2.0;
            *at += OCTAVE + 8;
        }
        Some(perlin)
    }

    /// `PerlinNoise.getValue` for four points.
    #[inline(always)]
    fn compute(&self, x: Four, y: Four, z: Four) -> Four {
        let mut sum = [0.0; LANES];
        for level in &self.levels {
            let n = octave(
                &level.octave,
                wrap(lanes(|l| x[l] * level.input)),
                wrap(lanes(|l| y[l] * level.input)),
                wrap(lanes(|l| z[l] * level.input)),
                0.0,
                [0.0; LANES],
            );
            sum = lanes(|l| sum[l] + level.amplitude * n[l] * level.value);
        }
        sum
    }
}

pub(crate) struct Normal<'a> {
    factor: f64,
    first: Perlin<'a>,
    second: Perlin<'a>,
}

impl<'a> Normal<'a> {
    pub(crate) fn read(program: &'a [u8]) -> Option<Self> {
        let factor = f64_at(program, 0)?;
        let mut at = 8;
        let first = Perlin::read(program, &mut at)?;
        let second = Perlin::read(program, &mut at)?;
        Some(Self {
            factor,
            first,
            second,
        })
    }

    #[inline(always)]
    pub(crate) fn compute(&self, x: Four, y: Four, z: Four) -> Four {
        const INPUT_FACTOR: f64 = 1.018_126_888_217_522_7;
        let a = self.first.compute(x, y, z);
        let b = self.second.compute(
            lanes(|l| x[l] * INPUT_FACTOR),
            lanes(|l| y[l] * INPUT_FACTOR),
            lanes(|l| z[l] * INPUT_FACTOR),
        );
        lanes(|l| (a[l] + b[l]) * self.factor)
    }
}

/// Runs `kernel` over `count` points: `input` holds the f64 arrays x, y, z, `output` the results, in blocks of four.
/// False when either is too short.
#[inline(always)]
fn fill(input: &[u8], output: &mut [u8], count: usize, kernel: impl Fn(Four, Four, Four) -> Four) -> bool {
    let (Some(input_size), Some(output_size)) = (count.checked_mul(24), count.checked_mul(8)) else {
        return false;
    };
    let (Some(input), Some(output)) = (input.get(..input_size), output.get_mut(..output_size)) else {
        return false;
    };
    let mut start = 0;
    while start < count {
        // the last block repeats the last point
        let read = |array: usize| {
            lanes(|l| {
                let at = (array * count + (start + l).min(count - 1)) * 8;
                f64_at(input, at).unwrap_or(0.0)
            })
        };
        let result = kernel(read(0), read(1), read(2));
        for (l, value) in result.iter().enumerate().take(count - start) {
            let at = (start + l) * 8;
            output[at..at + 8].copy_from_slice(&value.to_le_bytes());
        }
        start += LANES;
    }
    true
}

/// False when the program or the point arrays are too short. `io` holds the f64 arrays x, y, z and the output.
pub fn blended(program: &[u8], io: &mut [u8], count: usize) -> bool {
    let Some(noise) = Blended::read(program) else {
        return false;
    };
    let Some((input, output)) = split(io, count) else {
        return false;
    };
    fill(input, output, count, |x, y, z| noise.compute(x, y, z))
}

/// As [`blended`], for a `NormalNoise` program.
pub fn normal(program: &[u8], io: &mut [u8], count: usize) -> bool {
    let Some(noise) = Normal::read(program) else {
        return false;
    };
    let Some((input, output)) = split(io, count) else {
        return false;
    };
    fill(input, output, count, |x, y, z| noise.compute(x, y, z))
}

fn split(io: &mut [u8], count: usize) -> Option<(&[u8], &mut [u8])> {
    let (input, output) = io.get_mut(..count.checked_mul(32)?)?.split_at_mut(count * 24);
    Some((input, output))
}
