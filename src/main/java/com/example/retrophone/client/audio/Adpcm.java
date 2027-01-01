package com.example.retrophone.client.audio;

/** IMA ADPCM: 16-bit samples to 4 bits each. Every packet carries its state, so lost packets are harmless. */
public final class Adpcm {
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66,
            73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449,
            494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272,
            2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493,
            10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};

    private int predictor, index;

    /** @param pcm an even number of samples. */
    public byte[] encode(short[] pcm) {
        byte[] out = new byte[4 + pcm.length / 2];
        out[0] = (byte) (predictor >> 8);
        out[1] = (byte) predictor;
        out[2] = (byte) index;
        for (int i = 0; i < pcm.length; i++) {
            int step = STEP[index];
            int diff = pcm[i] - predictor;
            int code = diff < 0 ? 8 : 0;
            diff = Math.abs(diff);
            if (diff >= step) { code |= 4; diff -= step; }
            if (diff >= step >> 1) { code |= 2; diff -= step >> 1; }
            if (diff >= step >> 2) code |= 1;
            advance(code);
            out[4 + i / 2] |= (byte) (i % 2 == 0 ? code : code << 4);
        }
        return out;
    }

    public static short[] decode(byte[] data) {
        if (data.length < 4) return new short[0];
        Adpcm state = new Adpcm();
        state.predictor = (short) ((data[0] << 8) | (data[1] & 0xFF));
        state.index = Math.clamp(data[2], 0, STEP.length - 1);
        short[] pcm = new short[(data.length - 4) * 2];
        for (int i = 0; i < pcm.length; i++) {
            int code = (data[4 + i / 2] >> (i % 2 == 0 ? 0 : 4)) & 0xF;
            state.advance(code);
            pcm[i] = (short) state.predictor;
        }
        return pcm;
    }

    private void advance(int code) {
        int step = STEP[index];
        int delta = step >> 3;
        if ((code & 4) != 0) delta += step;
        if ((code & 2) != 0) delta += step >> 1;
        if ((code & 1) != 0) delta += step >> 2;
        predictor = Math.clamp(predictor + ((code & 8) != 0 ? -delta : delta), -32768, 32767);
        index = Math.clamp(index + INDEX[code & 7], 0, STEP.length - 1);
    }
}
