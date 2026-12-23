//! The chunk section walk of the renderer over flat arrays: the same queue as Embium's `GridWalk.walk`, which holds
//! the layout. Sections are visited breadth first from the camera's, outwards only, through the faces each section
//! can be seen through.

const OCCLUSION: u32 = 1;
const VIEW_ANGLE: u32 = 2;
const SHAPE: u32 = 4;
const REJECTS: u32 = 1;
const ACCEPTS: u32 = 2;
const VISIBLE: u32 = 1 << 31;
/// `OcclusionCuller.CHUNK_SECTION_SIZE`
const SIZE: f32 = 9.125;

const DOWN: u32 = 0;
const UP: u32 = 1;
const NORTH: u32 = 2;
const SOUTH: u32 = 3;
const WEST: u32 = 4;
const EAST: u32 = 5;
const ALL: u32 = 63;

/// The visibility bits of a path through a section between two of its faces, both ways.
const fn through(a: u32, b: u32) -> u64 {
    (1 << (a * 8 + b)) | (1 << (b * 8 + a))
}

#[repr(C)]
pub struct Frame {
    start: u32,
    stamp: u32,
    flags: u32,
    bits: u32,
    min_y: i32,
    origin: [i32; 3],
    camera_int: [i32; 3],
    camera_frac: [f32; 3],
    max_distance: f32,
    camera: [f64; 3],
    planes: [f32; 24],
}

#[repr(C)]
pub struct Shape {
    boxes: u32,
    plane_count: u32,
    reject: f64,
    accept: f64,
    planes: [f32; 52],
}

impl Shape {
    #[allow(clippy::neg_cmp_op_on_partial_ord)]
    #[inline(always)]
    fn contains(&self, x: f32, y: f32, z: f32) -> bool {
        let min = [x - SIZE, y - SIZE, z - SIZE];
        let max = [x + SIZE, y + SIZE, z + SIZE];
        let outside = |distance: f64| {
            (0..3).any(|axis| f64::from(max[axis]) < -distance || f64::from(min[axis]) > distance)
        };
        if self.boxes & REJECTS != 0 && outside(self.reject) {
            return false;
        }
        if self.boxes & ACCEPTS != 0 && !outside(self.accept) {
            return true;
        }
        let count = self.plane_count as usize;
        self.planes.as_chunks::<4>().0.iter().take(count).all(|&[a, b, c, d]| {
            let x = if a < 0.0 { min[0] } else { max[0] };
            let y = if b < 0.0 { min[1] } else { max[1] };
            let z = if c < 0.0 { min[2] } else { max[2] };
            !(a * x + (b * y + c * z) < -d)
        })
    }
}

#[repr(C)]
#[derive(Clone, Copy)]
pub struct Cell {
    visibility: u64,
    x: i32,
    z: i32,
    stamp: u32,
    incoming: u8,
    adjacency: u8,
    unused: [u8; 2],
}

/// The six planes by component, two empty lanes filling the vector, and for each the offset from a box's center to
/// the corner farthest along the plane's normal.
struct Planes {
    a: [f32; 8],
    b: [f32; 8],
    c: [f32; 8],
    d: [f32; 8],
    offset_x: [f32; 8],
    offset_y: [f32; 8],
    offset_z: [f32; 8],
}

impl Planes {
    fn read(raw: &[f32; 24]) -> Self {
        let mut planes = Planes {
            a: [0.0; 8],
            b: [0.0; 8],
            c: [0.0; 8],
            d: [0.0; 8],
            offset_x: [0.0; 8],
            offset_y: [0.0; 8],
            offset_z: [0.0; 8],
        };
        let corner = |normal: f32| if normal < 0.0 { -SIZE } else { SIZE };
        for (p, plane) in raw.as_chunks::<4>().0.iter().enumerate() {
            planes.a[p] = plane[0];
            planes.b[p] = plane[1];
            planes.c[p] = plane[2];
            planes.d[p] = plane[3];
            planes.offset_x[p] = corner(plane[0]);
            planes.offset_y[p] = corner(plane[1]);
            planes.offset_z[p] = corner(plane[2]);
        }
        planes
    }

    // the negated comparison is the Java one: a NaN distance is outside
    #[allow(clippy::neg_cmp_op_on_partial_ord)]
    #[inline(always)]
    fn contains(&self, x: f32, y: f32, z: f32) -> bool {
        let mut outside = false;
        for p in 0..8 {
            let dot = self.a[p] * (x + self.offset_x[p])
                + self.b[p] * (y + self.offset_y[p])
                + self.c[p] * (z + self.offset_z[p]);
            // the two empty lanes always pass
            outside |= p < 6 && !(dot >= -self.d[p]);
        }
        !outside
    }
}

struct Walk<'a> {
    frame: &'a Frame,
    planes: Planes,
    shape: Option<&'a Shape>,
    cells: &'a mut [Cell],
    queue: &'a mut [u32],
    tail: usize,
}

impl Walk<'_> {
    #[inline(always)]
    fn run(&mut self) {
        let start = self.frame.start as usize;
        self.cells[start].stamp = self.frame.stamp;
        self.queue[0] = self.frame.start | VISIBLE;
        self.tail = 1;
        let open = if self.frame.flags & OCCLUSION != 0 {
            connections(self.cells[start].visibility)
        } else {
            ALL
        };
        self.expand(start, open);
        let mut head = 1;
        while head < self.tail {
            self.process(head);
            head += 1;
        }
    }

    #[inline(always)]
    fn process(&mut self, head: usize) {
        let index = self.queue[head] as usize;
        let cell = self.cells[index];
        let x = cell.x;
        let y = self.frame.min_y + (index >> (2 * self.frame.bits)) as i32;
        let z = cell.z;
        if !self.in_distance(x << 4, y << 4, z << 4) || !self.in_frustum(x, y, z) {
            return;
        }
        self.queue[head] |= VISIBLE;

        let mut open = ALL;
        if self.frame.flags & OCCLUSION != 0 {
            let mut visibility = cell.visibility;
            if self.frame.flags & VIEW_ANGLE != 0 {
                visibility = self.mask_by_view_angle(x, y, z, visibility);
            }
            let incoming = u64::from(cell.incoming)
                .wrapping_mul((1 << 0) | (1 << 7) | (1 << 14) | (1 << 21) | (1 << 28) | (1 << 35));
            let from = (incoming & 0x0101_0101_0101) * 0xFF;
            open = connections(visibility & from);
        }
        self.expand(index, open & self.outward(x, y, z));
    }

    #[inline(always)]
    fn in_distance(&self, origin_x: i32, origin_y: i32, origin_z: i32) -> bool {
        // the point of the section's box nearest to the camera, along one axis
        let near = |origin: i32, camera: i32, fraction: f32| {
            let low = origin - camera;
            let nearest = if low > 0 {
                low
            } else if low + 16 < 0 {
                low + 16
            } else {
                0
            };
            nearest as f32 - fraction
        };
        let [int_x, int_y, int_z] = self.frame.camera_int;
        let [frac_x, frac_y, frac_z] = self.frame.camera_frac;
        let dx = near(origin_x, int_x, frac_x);
        let dy = near(origin_y, int_y, frac_y);
        let dz = near(origin_z, int_z, frac_z);
        let max = self.frame.max_distance;
        dx * dx + dz * dz < max * max && dy.abs() < max
    }

    #[inline(always)]
    fn in_frustum(&self, x: i32, y: i32, z: i32) -> bool {
        let [int_x, int_y, int_z] = self.frame.camera_int;
        let [frac_x, frac_y, frac_z] = self.frame.camera_frac;
        let x = (((x << 4) + 8) - int_x) as f32 - frac_x;
        let y = (((y << 4) + 8) - int_y) as f32 - frac_y;
        let z = (((z << 4) + 8) - int_z) as f32 - frac_z;
        match self.shape {
            Some(shape) => shape.contains(x, y, z),
            None => self.planes.contains(x, y, z),
        }
    }

    /// `OcclusionCuller.maskByViewAngle`
    #[inline(always)]
    fn mask_by_view_angle(&self, x: i32, y: i32, z: i32, visibility: u64) -> u64 {
        let [camera_x, camera_y, camera_z] = self.frame.camera;
        let dx = (camera_x - f64::from((x << 4) + 8)).abs();
        let dy = (camera_y - f64::from((y << 4) + 8)).abs();
        let dz = (camera_z - f64::from((z << 4) + 8)).abs();
        let mut closed = 0;
        if dx < dy || dx < dz {
            closed |= through(WEST, EAST);
        }
        if dy < dx || dy < dz {
            closed |= through(DOWN, UP);
        }
        if dz < dx || dz < dy {
            closed |= through(NORTH, SOUTH);
        }
        visibility & !closed
    }

    /// Away from the camera's section only.
    #[inline(always)]
    fn outward(&self, x: i32, y: i32, z: i32) -> u32 {
        let [origin_x, origin_y, origin_z] = self.frame.origin;
        u32::from(x <= origin_x) << WEST
            | u32::from(x >= origin_x) << EAST
            | u32::from(y <= origin_y) << DOWN
            | u32::from(y >= origin_y) << UP
            | u32::from(z <= origin_z) << NORTH
            | u32::from(z >= origin_z) << SOUTH
    }

    #[inline(always)]
    fn expand(&mut self, index: usize, open: u32) {
        let outgoing = open & u32::from(self.cells[index].adjacency);
        let row = 1usize << self.frame.bits;
        let layer = row << self.frame.bits;
        let x_mask = row - 1;
        let z_mask = x_mask << self.frame.bits;

        if outgoing & (1 << DOWN) != 0 {
            self.enqueue(index.wrapping_sub(layer), UP);
        }
        if outgoing & (1 << UP) != 0 {
            self.enqueue(index + layer, DOWN);
        }
        if outgoing & (1 << NORTH) != 0 {
            self.enqueue((index & !z_mask) | (index.wrapping_sub(row) & z_mask), SOUTH);
        }
        if outgoing & (1 << SOUTH) != 0 {
            self.enqueue((index & !z_mask) | ((index + row) & z_mask), NORTH);
        }
        if outgoing & (1 << WEST) != 0 {
            self.enqueue((index & !x_mask) | (index.wrapping_sub(1) & x_mask), EAST);
        }
        if outgoing & (1 << EAST) != 0 {
            self.enqueue((index & !x_mask) | ((index + 1) & x_mask), WEST);
        }
    }

    #[inline(always)]
    fn enqueue(&mut self, index: usize, from: u32) {
        let stamp = self.frame.stamp;
        let cell = &mut self.cells[index];
        if cell.stamp != stamp {
            cell.stamp = stamp;
            cell.incoming = 0;
            self.queue[self.tail] = index as u32;
            self.tail += 1;
        }
        cell.incoming |= 1 << from;
    }
}

/// Every direction some path of `visibility` leaves by.
#[inline(always)]
fn connections(visibility: u64) -> u32 {
    let mut folded = visibility;
    folded |= folded >> 32;
    folded |= folded >> 16;
    folded |= folded >> 8;
    folded as u32 & ALL
}

/// Walks the sections from the frame's start cell and returns the queue's length, or None, with nothing written, when
/// the buffers do not fit the frame.
pub fn walk(frame: &Frame, shape: Option<&Shape>, cells: &mut [Cell], queue: &mut [u32]) -> Option<usize> {
    let shape = if frame.flags & SHAPE != 0 {
        Some(shape?)
    } else {
        None
    };
    if frame.bits > 8 || frame.start as usize >= cells.len() || queue.len() < cells.len() {
        return None;
    }
    let mut walk = Walk {
        planes: Planes::read(&frame.planes),
        shape,
        frame,
        cells,
        queue,
        tail: 0,
    };
    walk.run();
    Some(walk.tail)
}
