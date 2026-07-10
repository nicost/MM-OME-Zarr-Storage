package org.micromanager.mmomezarr;

/**
 * 2×2 block-averaging downsampler used to build pyramid levels, adapting the averaging scheme
 * of {@code NDTiffStorage.downsample}. Produces an image of dimensions
 * {@code ceil(width/2) × ceil(height/2)}; odd edges average only the available pixels.
 */
public final class Downsampler {

   private Downsampler() { }

   /** Downsampled width for a given source width. */
   public static int downWidth(int width) {
      return (width + 1) / 2;
   }

   /** Downsampled height for a given source height. */
   public static int downHeight(int height) {
      return (height + 1) / 2;
   }

   /**
    * Downsample a single plane by 2×2 averaging.
    *
    * @param pixels row-major primitive array of {@code width*height} elements
    * @param width  source width
    * @param height source height
    * @param type   pixel type
    * @return a new primitive array of {@code downWidth(width)*downHeight(height)} elements
    */
   public static Object downsample(Object pixels, int width, int height, PixelType type) {
      int dw = downWidth(width);
      int dh = downHeight(height);
      switch (type) {
         case GRAY8:  return downsample8((byte[]) pixels, width, height, dw, dh);
         case GRAY16: return downsample16((short[]) pixels, width, height, dw, dh);
         case GRAY32: return downsample32((float[]) pixels, width, height, dw, dh);
         default:     throw new IllegalArgumentException("Unsupported pixel type: " + type);
      }
   }

   private static byte[] downsample8(byte[] src, int w, int h, int dw, int dh) {
      byte[] out = new byte[dw * dh];
      for (int dy = 0; dy < dh; dy++) {
         for (int dx = 0; dx < dw; dx++) {
            int sum = 0;
            int n = 0;
            for (int oy = 0; oy < 2; oy++) {
               int sy = dy * 2 + oy;
               if (sy >= h) {
                  continue;
               }
               for (int ox = 0; ox < 2; ox++) {
                  int sx = dx * 2 + ox;
                  if (sx >= w) {
                     continue;
                  }
                  sum += src[sy * w + sx] & 0xFF;
                  n++;
               }
            }
            out[dy * dw + dx] = (byte) (sum / n);
         }
      }
      return out;
   }

   private static short[] downsample16(short[] src, int w, int h, int dw, int dh) {
      short[] out = new short[dw * dh];
      for (int dy = 0; dy < dh; dy++) {
         for (int dx = 0; dx < dw; dx++) {
            int sum = 0;
            int n = 0;
            for (int oy = 0; oy < 2; oy++) {
               int sy = dy * 2 + oy;
               if (sy >= h) {
                  continue;
               }
               for (int ox = 0; ox < 2; ox++) {
                  int sx = dx * 2 + ox;
                  if (sx >= w) {
                     continue;
                  }
                  sum += src[sy * w + sx] & 0xFFFF;
                  n++;
               }
            }
            out[dy * dw + dx] = (short) (sum / n);
         }
      }
      return out;
   }

   private static float[] downsample32(float[] src, int w, int h, int dw, int dh) {
      float[] out = new float[dw * dh];
      for (int dy = 0; dy < dh; dy++) {
         for (int dx = 0; dx < dw; dx++) {
            double sum = 0;
            int n = 0;
            for (int oy = 0; oy < 2; oy++) {
               int sy = dy * 2 + oy;
               if (sy >= h) {
                  continue;
               }
               for (int ox = 0; ox < 2; ox++) {
                  int sx = dx * 2 + ox;
                  if (sx >= w) {
                     continue;
                  }
                  sum += src[sy * w + sx];
                  n++;
               }
            }
            out[dy * dw + dx] = (float) (sum / n);
         }
      }
      return out;
   }
}
