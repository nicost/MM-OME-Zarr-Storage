package org.micromanager.mmomezarr;

/**
 * Pixel formats the storage understands, and their mapping to Zarr dtypes.
 *
 * <p>v1 supports single-component grayscale in 8-, 16- and 32-bit forms. RGB is not yet
 * supported (see README); OME-NGFF has no canonical interleaved-RGB representation.
 */
public enum PixelType {
   GRAY8("uint8", 1, 1),
   GRAY16("uint16", 2, 1),
   GRAY32("float32", 4, 1);

   private final String zarrDtype;
   private final int bytesPerPixel;
   private final int numComponents;

   PixelType(String zarrDtype, int bytesPerPixel, int numComponents) {
      this.zarrDtype = zarrDtype;
      this.bytesPerPixel = bytesPerPixel;
      this.numComponents = numComponents;
   }

   public String zarrDtype() {
      return zarrDtype;
   }

   public int bytesPerPixel() {
      return bytesPerPixel;
   }

   public int numComponents() {
      return numComponents;
   }

   public int bitDepth() {
      return bytesPerPixel * 8;
   }

   /**
    * Resolve a pixel type from the {@code (rgb, bitDepth)} pair used by the {@code putImage}
    * API (which mirrors NDTiffStorage's signature).
    *
    * @param rgb      whether the image has multiple colour components
    * @param bitDepth nominal bits per component (8, 16 or 32)
    */
   public static PixelType of(boolean rgb, int bitDepth) {
      if (rgb) {
         throw new UnsupportedOperationException(
               "RGB images are not supported in this version of MM-OME-Zarr-Storage.");
      }
      if (bitDepth <= 8) {
         return GRAY8;
      }
      if (bitDepth <= 16) {
         return GRAY16;
      }
      if (bitDepth <= 32) {
         return GRAY32;
      }
      throw new IllegalArgumentException("Unsupported bit depth: " + bitDepth);
   }

   /**
    * Resolve a pixel type from a Zarr dtype string (e.g. {@code "uint16"}).
    *
    * @throws IllegalArgumentException for dtypes this library cannot represent, rather than
    *         silently mis-reading the data
    */
   public static PixelType fromZarrDtype(String dtype) {
      for (PixelType t : values()) {
         if (t.zarrDtype.equals(dtype)) {
            return t;
         }
      }
      throw new IllegalArgumentException("Unsupported Zarr dtype: " + dtype
            + " (supported: uint8, uint16, float32)");
   }

   /** Number of pixels represented by a primitive pixel array of this type. */
   public int pixelCount(Object pixels) {
      switch (this) {
         case GRAY8:  return ((byte[]) pixels).length;
         case GRAY16: return ((short[]) pixels).length;
         case GRAY32: return ((float[]) pixels).length;
         default:     throw new IllegalStateException();
      }
   }
}
