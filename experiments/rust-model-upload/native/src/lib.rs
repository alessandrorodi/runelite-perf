//! JNI boundary. Everything unsafe about sharing the JVM's heap lives here.

mod kernel;

use jni_sys::*;
use kernel::*;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::ptr::null_mut;
use std::slice::from_raw_parts;

const ARRAYS: usize = 17;
/// Element size of each array, in the order Java passes them.
const SIZES: [usize; ARRAYS] = [4, 4, 4, 4, 4, 4, 4, 4, 4, 1, 2, 1, 1, 4, 4, 4, 1];

/// How the kernel reaches the arrays. 0 pins them and checks bounds.
const PIN_UNCHECKED: jint = 1;
const COPY: jint = 2;

/// Java returns to its own implementation on this value.
const FALLBACK: jlong = -1;

struct State {
    scratch: Box<Scratch>,
    copies: Vec<Vec<u64>>,
    batch: Vec<Owned>,
}

struct Owned {
    data: Vec<Vec<u64>>,
    len: [usize; ARRAYS],
    head: [i32; HEAD],
}

/// vertices, faces, radius, diameter, transparency, override x4, rotate, position x3, camera x3
const HEAD: usize = 16;

unsafe fn model<'a>(p: &[*const u8; ARRAYS], len: &[usize; ARRAYS], h: &[i32]) -> Model<'a> {
    unsafe fn s<'a, T>(p: *const u8, n: usize) -> &'a [T] {
        if p.is_null() { &[] } else { from_raw_parts(p.cast(), n) }
    }
    unsafe fn o<'a, T>(p: *const u8, n: usize) -> Option<&'a [T]> {
        (!p.is_null()).then(|| from_raw_parts(p.cast(), n))
    }
    Model {
        vertices: h[0] as usize,
        faces: h[1] as usize,
        radius: h[2],
        diameter: h[3],
        transparency: h[4] as i8,
        over: [h[5] as i8, h[6] as i8, h[7] as i8, h[8] as i8],
        v: [s(p[0], len[0]), s(p[1], len[1]), s(p[2], len[2])],
        i: [s(p[3], len[3]), s(p[4], len[4]), s(p[5], len[5])],
        c: [s(p[6], len[6]), s(p[7], len[7]), s(p[8], len[8])],
        trans: o(p[9], len[9]),
        tex: o(p[10], len[10]),
        bias: o(p[11], len[11]),
        tex_faces: o(p[12], len[12]),
        t: [s(p[13], len[13]), s(p[14], len[14]), s(p[15], len[15])],
        priorities: o(p[16], len[16]),
    }
}

fn place(h: &[i32], sin: f32, cos: f32) -> Place {
    Place { sin, cos, rotate: h[9] != 0, pos: [h[10], h[11], h[12]], cam: [h[13], h[14], h[15]] }
}

#[allow(clippy::too_many_arguments)]
fn run<const C: bool>(
    s: &mut Scratch, m: &Model, p: &Place, proj: Option<&Proj>, priority: bool, o: &mut Out, a: &mut Out,
) -> jlong {
    match proj {
        None => {
            s.temp::<C>(m, p, o);
        }
        Some(proj) => s.sorted::<C>(m, p, proj, o, a, priority),
    }
    (o.len as jlong) << 32 | a.len as jlong
}

/// `mode`: 0 temp, 1 sorted, 2 sorted by priority. Returns the ints written to each buffer, packed.
///
/// # Safety
/// The addresses must be writable for the given capacities, and `state` must come from `create`.
#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub unsafe extern "system" fn Java_rustup_Native_upload(
    env: *mut JNIEnv, _: jclass, state: jlong, access: jint, mode: jint, sin: jfloat, cos: jfloat,
    head: jintArray, proj: jfloatArray, opaque: jlong, opaque_cap: jint, alpha: jlong, alpha_cap: jint,
    a0: jarray, a1: jarray, a2: jarray, a3: jarray, a4: jarray, a5: jarray, a6: jarray, a7: jarray, a8: jarray,
    a9: jarray, a10: jarray, a11: jarray, a12: jarray, a13: jarray, a14: jarray, a15: jarray, a16: jarray,
) -> jlong {
    let arrays = [a0, a1, a2, a3, a4, a5, a6, a7, a8, a9, a10, a11, a12, a13, a14, a15, a16];
    let state = &mut *(state as *mut State);
    let jni = &**env;
    let mut h = [0i32; HEAD];
    jni.GetIntArrayRegion.unwrap()(env, head, 0, HEAD as jsize, h.as_mut_ptr());
    let mut pr = Proj::default();
    if mode != 0 {
        jni.GetFloatArrayRegion.unwrap()(env, proj, 0, 7, pr.0.as_mut_ptr());
    }
    let mut len = [0usize; ARRAYS];
    for (l, &a) in len.iter_mut().zip(&arrays) {
        if !a.is_null() {
            *l = jni.GetArrayLength.unwrap()(env, a) as usize;
        }
    }

    let mut ptrs = [std::ptr::null::<u8>(); ARRAYS];
    if access == COPY {
        for k in 0..ARRAYS {
            if arrays[k].is_null() {
                continue;
            }
            let n = len[k] as jsize;
            let to = &mut state.copies[k];
            if to.len() * 8 < len[k] * SIZES[k] {
                to.resize((len[k] * SIZES[k]).div_ceil(8), 0);
            }
            let to = to.as_mut_ptr();
            match SIZES[k] {
                1 => jni.GetByteArrayRegion.unwrap()(env, arrays[k], 0, n, to.cast()),
                2 => jni.GetShortArrayRegion.unwrap()(env, arrays[k], 0, n, to.cast()),
                _ if k < 3 => jni.GetFloatArrayRegion.unwrap()(env, arrays[k], 0, n, to.cast()),
                _ => jni.GetIntArrayRegion.unwrap()(env, arrays[k], 0, n, to.cast()),
            }
            ptrs[k] = to.cast();
        }
    } else {
        for k in 0..ARRAYS {
            if !arrays[k].is_null() {
                ptrs[k] = jni.GetPrimitiveArrayCritical.unwrap()(env, arrays[k], null_mut()) as *const u8;
            }
        }
    }

    // No JNI call may happen until the arrays are released, and no panic may cross into the JVM
    let result = catch_unwind(AssertUnwindSafe(|| {
        let m = model(&ptrs, &len, &h);
        let p = place(&h, sin, cos);
        let mut o = Out { ptr: opaque as *mut i32, cap: opaque_cap as usize, len: 0 };
        let mut a = Out { ptr: alpha as *mut i32, cap: alpha_cap as usize, len: 0 };
        let proj = (mode != 0).then_some(&pr);
        if access == PIN_UNCHECKED {
            run::<false>(&mut state.scratch, &m, &p, proj, mode == 2, &mut o, &mut a)
        } else {
            run::<true>(&mut state.scratch, &m, &p, proj, mode == 2, &mut o, &mut a)
        }
    }));

    if access != COPY {
        for k in (0..ARRAYS).rev() {
            if !ptrs[k].is_null() {
                jni.ReleasePrimitiveArrayCritical.unwrap()(env, arrays[k], ptrs[k] as *mut _, JNI_ABORT);
            }
        }
    }
    result.unwrap_or(FALLBACK)
}

#[no_mangle]
pub extern "system" fn Java_rustup_Native_create(_: *mut JNIEnv, _: jclass) -> jlong {
    // A panic is an expected fallback here, not something to print
    std::panic::set_hook(Box::new(|_| {}));
    let state = State { scratch: Scratch::new(), copies: vec![Vec::new(); ARRAYS], batch: Vec::new() };
    Box::into_raw(Box::new(state)) as jlong
}

/// Keeps a native copy of a model, to measure the kernel with no boundary at all.
///
/// # Safety
/// `state` must come from `create`.
#[no_mangle]
pub unsafe extern "system" fn Java_rustup_Native_keep(
    env: *mut JNIEnv, _: jclass, state: jlong, head: jintArray, arrays: jobjectArray,
) {
    let state = &mut *(state as *mut State);
    let jni = &**env;
    let mut o = Owned { data: Vec::new(), len: [0; ARRAYS], head: [0; HEAD] };
    jni.GetIntArrayRegion.unwrap()(env, head, 0, HEAD as jsize, o.head.as_mut_ptr());
    for k in 0..ARRAYS {
        let a = jni.GetObjectArrayElement.unwrap()(env, arrays, k as jsize);
        let mut to = Vec::new();
        if !a.is_null() {
            o.len[k] = jni.GetArrayLength.unwrap()(env, a) as usize;
            // One spare word, so that an empty array still differs from an absent one
            to.resize((o.len[k] * SIZES[k]).div_ceil(8) + 1, 0u64);
            let from = jni.GetPrimitiveArrayCritical.unwrap()(env, a, null_mut());
            std::ptr::copy_nonoverlapping(from as *const u8, to.as_mut_ptr().cast(), o.len[k] * SIZES[k]);
            jni.ReleasePrimitiveArrayCritical.unwrap()(env, a, from, JNI_ABORT);
        }
        o.data.push(to);
    }
    state.batch.push(o);
}

/// Uploads every kept model in one call. `rotations` holds a sine and a cosine per model.
///
/// # Safety
/// As for `upload`.
#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub unsafe extern "system" fn Java_rustup_Native_batch(
    env: *mut JNIEnv, _: jclass, state: jlong, mode: jint, rotations: jfloatArray, proj: jfloatArray,
    opaque: jlong, opaque_cap: jint, alpha: jlong, alpha_cap: jint,
) -> jlong {
    let state = &mut *(state as *mut State);
    let jni = &**env;
    let mut rot = vec![0f32; state.batch.len() * 2];
    jni.GetFloatArrayRegion.unwrap()(env, rotations, 0, rot.len() as jsize, rot.as_mut_ptr());
    let mut pr = Proj::default();
    jni.GetFloatArrayRegion.unwrap()(env, proj, 0, 7, pr.0.as_mut_ptr());
    let mut total = 0;
    for (owned, r) in state.batch.iter().zip(rot.chunks(2)) {
        let mut ptrs = [std::ptr::null::<u8>(); ARRAYS];
        for (p, d) in ptrs.iter_mut().zip(&owned.data) {
            if !d.is_empty() {
                *p = d.as_ptr().cast();
            }
        }
        let m = model(&ptrs, &owned.len, &owned.head);
        let p = place(&owned.head, r[0], r[1]);
        let mut o = Out { ptr: opaque as *mut i32, cap: opaque_cap as usize, len: 0 };
        let mut a = Out { ptr: alpha as *mut i32, cap: alpha_cap as usize, len: 0 };
        let proj = (mode != 0).then_some(&pr);
        let n = catch_unwind(AssertUnwindSafe(|| {
            run::<false>(&mut state.scratch, &m, &p, proj, mode == 2, &mut o, &mut a)
        }));
        total += n.map_or(0, |n| (n >> 32) + (n & 0xffff_ffff));
    }
    total
}

/// The address of a direct buffer, read once when the buffer is mapped.
///
/// # Safety
/// `buffer` must be a direct buffer.
#[no_mangle]
pub unsafe extern "system" fn Java_rustup_Native_address(env: *mut JNIEnv, _: jclass, buffer: jobject) -> jlong {
    (**env).GetDirectBufferAddress.unwrap()(env, buffer) as jlong
}

/// The cheapest possible call.
#[no_mangle]
pub extern "system" fn Java_rustup_Native_nothing(_: *mut JNIEnv, _: jclass) {}
