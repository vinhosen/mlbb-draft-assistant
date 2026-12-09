/// Fast frame difference detector to skip unchanged draft HUD frames before running OCR.
/// Computes mean sampled byte-delta and 64-bit gradient hash across raw pixel/luma buffers.
pub fn has_frame_changed(prev_buf: &[u8], curr_buf: &[u8]) -> bool {
    has_frame_changed_with_threshold(prev_buf, curr_buf, 0.035)
}

pub fn has_frame_changed_with_threshold(prev_buf: &[u8], curr_buf: &[u8], threshold: f32) -> bool {
    if curr_buf.is_empty() {
        return false;
    }
    if prev_buf.is_empty() || prev_buf.len() != curr_buf.len() {
        return true;
    }

    let step = (curr_buf.len() / 512).max(1);
    let mut sum_diff: u64 = 0;
    let mut samples: u64 = 0;

    let mut i = 0;
    while i < curr_buf.len() {
        let diff = prev_buf[i].abs_diff(curr_buf[i]) as u64;
        sum_diff += diff;
        samples += 1;
        i += step;
    }

    if samples == 0 {
        return false;
    }

    let normalized_delta = (sum_diff as f32) / ((samples as f32) * 255.0);
    if normalized_delta >= threshold {
        return true;
    }

    let prev_sig = block_signature_64(prev_buf);
    let curr_sig = block_signature_64(curr_buf);
    let hamming = (prev_sig ^ curr_sig).count_ones();
    hamming >= 6 && normalized_delta >= (threshold * 0.4)
}

fn block_signature_64(buf: &[u8]) -> u64 {
    let buckets = 64usize;
    let chunk = (buf.len() / buckets).max(1);
    let mut avgs = [0u32; 64];

    for (b_idx, slot) in avgs.iter_mut().enumerate() {
        let start = (b_idx * chunk).min(buf.len());
        let end = ((b_idx + 1) * chunk).min(buf.len());
        if start >= end {
            continue;
        }
        let step = ((end - start) / 16).max(1);
        let mut total = 0u32;
        let mut count = 0u32;
        let mut idx = start;
        while idx < end {
            total += buf[idx] as u32;
            count += 1;
            idx += step;
        }
        *slot = total.checked_div(count).unwrap_or(0);
    }

    let mut hash = 0u64;
    for i in 0..64 {
        let next = avgs[(i + 1) % 64];
        if avgs[i] > next {
            hash |= 1u64 << i;
        }
    }
    hash
}
