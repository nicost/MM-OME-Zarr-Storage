package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DownsamplerTest {

   @Test
   void averages2x2Blocks16bit() {
      // 4x4 with a known pattern; each 2x2 block averages to a predictable value.
      short[] src = new short[16];
      for (int i = 0; i < 16; i++) {
         src[i] = (short) i;
      }
      short[] out = (short[]) Downsampler.downsample(src, 4, 4, PixelType.GRAY16);
      assertEquals(4, out.length);
      // Block (0,0): pixels 0,1,4,5 -> avg 2 (integer)
      assertEquals(2, out[0]);
      // Block (0,1): pixels 2,3,6,7 -> avg 4
      assertEquals(4, out[1]);
      // Block (1,0): pixels 8,9,12,13 -> avg 10
      assertEquals(10, out[2]);
      // Block (1,1): pixels 10,11,14,15 -> avg 12
      assertEquals(12, out[3]);
   }

   @Test
   void handlesOddDimensions() {
      short[] src = {10, 20, 30};    // 3x1
      short[] out = (short[]) Downsampler.downsample(src, 3, 1, PixelType.GRAY16);
      assertEquals(Downsampler.downWidth(3), 2);
      assertEquals(Downsampler.downHeight(1), 1);
      assertEquals(2, out.length);
      assertEquals(15, out[0]); // avg(10,20)
      assertEquals(30, out[1]); // only pixel 30
   }

   @Test
   void downsamples8bitUnsigned() {
      byte[] src = {(byte) 200, (byte) 200, (byte) 200, (byte) 200};
      byte[] out = (byte[]) Downsampler.downsample(src, 2, 2, PixelType.GRAY8);
      assertArrayEquals(new byte[]{(byte) 200}, out);
   }

   @Test
   void downsamples32bitFloat() {
      float[] src = {1f, 2f, 3f, 4f};
      float[] out = (float[]) Downsampler.downsample(src, 2, 2, PixelType.GRAY32);
      assertEquals(2.5f, out[0], 1e-6);
   }
}
