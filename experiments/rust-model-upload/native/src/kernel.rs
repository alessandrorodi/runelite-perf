//! Port of `ModelUploader.uploadTempModel` and `uploadSortedModel` (RuneLite, BSD 2-Clause, Copyright (c)
//! 2018, Adam <Adam@sigterm.info>). Same sort-then-emit order as the staged Java version, same output bytes.
//!
//! `C` selects bounds checks. With `C = true` a bad index panics, and the JNI layer turns that into a fallback
//! to the Java code. With `C = false` a bad index is undefined behaviour, which is what unchecked native code
//! would risk in the client's own process.

const MAX_VERTICES: usize = 6500;
const MAX_FACES: usize = 8192;
const MAX_DIAMETER: usize = 6000;
const MAX_PER_PRIORITY: usize = 4000;
pub const FACE: usize = 18;
const NONE: u16 = u16::MAX;

#[derive(Clone, Copy, Default)]
pub struct Model<'a> {
    pub vertices: usize,
    pub faces: usize,
    pub radius: i32,
    pub diameter: i32,
    pub v: [&'a [f32]; 3],
    pub i: [&'a [i32]; 3],
    pub c: [&'a [i32]; 3],
    pub t: [&'a [i32]; 3],
    pub trans: Option<&'a [i8]>,
    pub bias: Option<&'a [i8]>,
    pub tex: Option<&'a [i16]>,
    pub tex_faces: Option<&'a [i8]>,
    pub priorities: Option<&'a [i8]>,
    pub transparency: i8,
    /// amount, hue, saturation, luminance
    pub over: [i8; 4],
}

#[derive(Clone, Copy, Default)]
pub struct Place {
    pub sin: f32,
    pub cos: f32,
    pub rotate: bool,
    pub pos: [i32; 3],
    /// camera in model space
    pub cam: [i32; 3],
}

/// Camera x, y, z, pitch sine and cosine, yaw sine and cosine: the harness's stand-in projection.
#[derive(Clone, Copy, Default)]
pub struct Proj(pub [f32; 7]);

impl Proj {
    #[inline(always)]
    fn project(&self, x: f32, y: f32, z: f32) -> [f32; 3] {
        let [cx, cy, cz, ps, pc, ys, yc] = self.0;
        let (x, y, z) = (x - cx, y - cy, z - cz);
        let (a, b) = (x * yc + z * ys, z * yc - x * ys);
        [a, y * pc - b * ps, y * ps + b * pc]
    }
}

pub struct Scratch {
    x: [f32; MAX_VERTICES],
    y: [f32; MAX_VERTICES],
    z: [f32; MAX_VERTICES],
    px: [f32; MAX_VERTICES],
    py: [f32; MAX_VERTICES],
    dist: [i32; MAX_VERTICES],
    head: [u16; MAX_DIAMETER],
    next: [u16; MAX_FACES],
    order: [u16; MAX_FACES],
    by_priority: [[u16; MAX_PER_PRIORITY]; 12],
    dynamic: [[i32; MAX_PER_PRIORITY]; 2],
}

/// Destination in the mapped vertex buffer. Never read, because mapped memory may be write-combined.
pub struct Out {
    pub ptr: *mut i32,
    pub cap: usize,
    pub len: usize,
}

impl Out {
    #[inline(always)]
    fn face(&mut self, f: [i32; FACE]) {
        assert!(self.cap - self.len >= FACE);
        // SAFETY: the assert keeps the write inside the buffer the caller passed
        unsafe { self.ptr.add(self.len).cast::<[i32; FACE]>().write_unaligned(f) };
        self.len += FACE;
    }
}

#[inline(always)]
fn at<T: Copy, const C: bool>(s: &[T], i: usize) -> T {
    if C {
        s[i]
    } else {
        // SAFETY: none, this is the deliberately unchecked variant
        unsafe { *s.get_unchecked(i) }
    }
}

impl Scratch {
    pub fn new() -> Box<Self> {
        // SAFETY: every field is an array of integers or floats, for which zero is valid
        unsafe { Box::new_zeroed().assume_init() }
    }

    #[inline(always)]
    fn transform(&mut self, m: &Model, p: &Place) {
        let n = m.vertices;
        let [ox, oy, oz] = p.pos.map(|v| v as f32);
        let (vx, vy, vz) = (&m.v[0][..n], &m.v[1][..n], &m.v[2][..n]);
        let (x, y, z) = (&mut self.x[..n], &mut self.y[..n], &mut self.z[..n]);
        if p.rotate {
            for i in 0..n {
                x[i] = (vz[i] * p.sin + vx[i] * p.cos) + ox;
                z[i] = (vz[i] * p.cos - vx[i] * p.sin) + oz;
            }
        } else {
            for i in 0..n {
                x[i] = vx[i] + ox;
                z[i] = vz[i] + oz;
            }
        }
        for i in 0..n {
            y[i] = vy[i] + oy;
        }
    }

    #[inline(always)]
    pub fn temp<const C: bool>(&mut self, m: &Model, p: &Place, out: &mut Out) -> usize {
        self.transform(m, p);
        let start = out.len;
        for f in 0..m.faces {
            if at::<_, C>(m.c[2], f) == -2 {
                continue;
            }
            let trans = m.trans.map_or(0, |t| at::<_, C>(t, f) as u8 as i32);
            out.face(self.build::<C>(m, p, f, trans));
        }
        (out.len - start) / 6
    }

    #[inline(always)]
    pub fn sorted<const C: bool>(
        &mut self, m: &Model, p: &Place, proj: &Proj, opaque: &mut Out, alpha: &mut Out, by_priority: bool,
    ) {
        self.transform(m, p);
        let n = m.vertices;
        let zero = proj.project(p.pos[0] as f32, p.pos[1] as f32, p.pos[2] as f32)[2] as i32;
        {
            let (x, y, z) = (&self.x[..n], &self.y[..n], &self.z[..n]);
            let (px, py, dist) = (&mut self.px[..n], &mut self.py[..n], &mut self.dist[..n]);
            for i in 0..n {
                let q = proj.project(x[i], y[i], z[i]);
                dist[i] = (q[2] as i32).wrapping_sub(zero);
                px[i] = if q[2] >= 50. { q[0] / q[2] } else { -5000. };
                py[i] = q[1] / q[2];
            }
        }

        if m.diameter >= MAX_DIAMETER as i32 {
            return;
        }
        let diameter = m.diameter as usize;
        self.head[..diameter].fill(NONE);

        let (mut min, mut max) = (diameter, 0);
        for f in (0..m.faces.min(MAX_FACES)).rev() {
            if at::<_, C>(m.c[2], f) == -2 {
                continue;
            }
            let [a, b, c] = m.i.map(|i| at::<_, C>(i, f) as usize);
            let (ax, bx, cx) = (at::<_, C>(&self.px, a), at::<_, C>(&self.px, b), at::<_, C>(&self.px, c));
            let (ay, by, cy) = (at::<_, C>(&self.py, a), at::<_, C>(&self.py, b), at::<_, C>(&self.py, c));
            let near = ax == -5000. || bx == -5000. || cx == -5000.;
            if near || (ax - bx) * (cy - by) - (cx - bx) * (ay - by) > 0. {
                let sum = at::<_, C>(&self.dist, a)
                    .wrapping_add(at::<_, C>(&self.dist, b))
                    .wrapping_add(at::<_, C>(&self.dist, c));
                let d = m.radius.wrapping_add(sum / 3) as usize;
                assert!(d < diameter);
                self.next[f] = self.head[d];
                self.head[d] = f as u16;
                min = min.min(d);
                max = max.max(d);
            }
        }

        let visible = match m.priorities {
            Some(pri) if by_priority => self.order_by_priority::<C>(pri, min, max),
            _ => {
                let mut len = 0;
                for d in (min..=max).rev() {
                    let mut f = self.head[d];
                    while f != NONE {
                        self.order[len] = f;
                        len += 1;
                        f = self.next[f as usize];
                    }
                }
                len
            }
        };

        for i in 0..visible {
            let f = self.order[i] as usize;
            let trans = transparency(m.transparency, m.trans.map_or(0, |t| at::<_, C>(t, f) as u8 as i32));
            let face = self.build::<C>(m, p, f, trans);
            if face[3] & !0xff_ffff != 0 {
                alpha.face(face)
            } else {
                opaque.face(face)
            }
        }
    }

    /// Priorities 0 to 9 in turn, back to front, with 10 and then 11 merged in by distance.
    fn order_by_priority<const C: bool>(&mut self, pri: &[i8], min: usize, max: usize) -> usize {
        let mut count = [0usize; 12];
        let mut total = [0i32; 12];
        for d in (min..=max).rev() {
            let mut f = self.head[d];
            while f != NONE {
                let p = at::<_, C>(pri, f as usize) as usize;
                let i = count[p];
                count[p] += 1;
                self.by_priority[p][i] = f;
                if p < 10 {
                    total[p] = total[p].wrapping_add(d as i32);
                } else {
                    self.dynamic[p - 10][i] = d as i32;
                }
                f = self.next[f as usize];
            }
        }
        let average = |a: usize, b: usize| match (count[a] + count[b]) as i32 {
            0 => 0,
            n => total[a].wrapping_add(total[b]) / n,
        };
        let limits = [(0, average(1, 2)), (3, average(3, 4)), (5, average(6, 8))];

        let mut len = 0;
        let (order, by_priority, dynamic) = (&mut self.order, &self.by_priority, &self.dynamic);
        let mut moving = (0..2).flat_map(|k| (0..count[10 + k]).map(move |i| (by_priority[10 + k][i], dynamic[k][i]))).peekable();
        for p in 0..10 {
            if let Some(&(_, limit)) = limits.iter().find(|l| l.0 == p) {
                while let Some((f, _)) = moving.next_if(|m| m.1 > limit) {
                    order[len] = f;
                    len += 1;
                }
            }
            for &f in &by_priority[p][..count[p]] {
                order[len] = f;
                len += 1;
            }
        }
        for (f, _) in moving {
            order[len] = f;
            len += 1;
        }
        len
    }

    #[inline(always)]
    fn build<const C: bool>(&self, m: &Model, p: &Place, f: usize, trans: i32) -> [i32; FACE] {
        let mut c = m.c.map(|c| at::<_, C>(c, f));
        if c[2] == -1 {
            c = [c[0]; 3];
        }
        let texture = m.tex.map_or(-1, |t| at::<_, C>(t, f) as i32);
        if m.over[0] > 0 && texture == -1 {
            c = c.map(|c| hsl(c, m.over));
        }
        let ab = trans << 24 | m.bias.map_or(0, |b| at::<_, C>(b, f) as u8 as i32) << 16;
        let texture = (texture + 1) & 0xffff;
        let [a, b, d] = m.i.map(|i| at::<_, C>(i, f) as usize);

        let (u, v) = match m.tex_faces.map(|t| at::<_, C>(t, f)) {
            Some(t) if t != -1 => uvs::<C>(m, p.cam, [a, b, d], t as u8 as usize),
            _ => ([0, 256, 0], [0, 0, 256]),
        };
        let mut out = [0; FACE];
        for (k, i) in [a, b, d].into_iter().enumerate() {
            out[k * 6] = at::<_, C>(&self.x, i).to_bits() as i32;
            out[k * 6 + 1] = at::<_, C>(&self.y, i).to_bits() as i32;
            out[k * 6 + 2] = at::<_, C>(&self.z, i).to_bits() as i32;
            out[k * 6 + 3] = ab | c[k];
            out[k * 6 + 4] = (u[k] & 0xffff) << 16 | texture;
            out[k * 6 + 5] = v[k] & 0xffff;
        }
        out
    }
}

fn transparency(model: i8, face: i32) -> i32 {
    match model as u8 as i32 {
        255 => 255,
        t if t > 0 && face < 253 => face + ((253 - face) * t >> 8),
        _ => face,
    }
}

fn hsl(c: i32, [amount, hue, sat, lum]: [i8; 4]) -> i32 {
    let mix = |v: i32, to: i8| if to == -1 { v } else { v + ((amount as u8 as i32) * (to as i32 - v) >> 7) };
    (mix(c >> 10 & 63, hue) << 10 | mix(c >> 7 & 7, sat) << 7 | mix(c & 127, lum)) & 0xffff
}

type V3 = [f32; 3];
#[inline(always)]
fn sub(a: V3, b: V3) -> V3 {
    [a[0] - b[0], a[1] - b[1], a[2] - b[2]]
}
#[inline(always)]
fn dot(a: V3, b: V3) -> f32 {
    a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
}
#[inline(always)]
fn cross(a: V3, b: V3) -> V3 {
    [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
}

#[inline(always)]
fn uvs<const C: bool>(m: &Model, cam: [i32; 3], face: [usize; 3], t: usize) -> ([i32; 3], [i32; 3]) {
    let vertex = |i: usize| m.v.map(|v| at::<_, C>(v, i));
    let cam = cam.map(|c| c as f32);
    let tex = m.t.map(|x| vertex(at::<_, C>(x, t) as usize));
    let tangent = sub(tex[1], tex[0]);
    let bitangent = sub(tex[2], tex[0]);
    let normal = cross(tangent, bitangent);

    let mut rel = [[0.; 3]; 3];
    for k in 0..3 {
        let v = vertex(face[k]);
        let ray = sub(cam, v);
        let scale = dot(sub(tex[k], v), normal) / dot(ray, normal);
        rel[k] = sub([v[0] + ray[0] * scale, v[1] + ray[1] * scale, v[2] + ray[2] * scale], tex[0]);
    }
    let ua = cross(bitangent, normal);
    let ud = 1. / dot(ua, tangent);
    let va = cross(tangent, normal);
    let vd = 1. / dot(va, bitangent);
    (rel.map(|r| (dot(ua, r) * ud * 256.) as i32), rel.map(|r| (dot(va, r) * vd * 256.) as i32))
}
