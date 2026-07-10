package org.micromanager.mmomezarr;

import java.util.Map;
import java.util.concurrent.Future;

/**
 * Multi-resolution (pyramid) extension of {@link OMEZarrAPI}. Each successive resolution level
 * is downsampled by a factor of two in x and y and stored as a separate OME-NGFF
 * {@code multiscales} dataset ({@code 0}, {@code 1}, {@code 2}, …). Levels can be added at any
 * time, and lower-resolution data can be written either automatically (2×2 averaging on
 * {@code putImage}) or explicitly by the caller.
 */
public interface MultiresOMEZarrAPI extends OMEZarrAPI {

   /** Number of resolution levels currently in the pyramid. */
   int getNumResLevels();

   /**
    * Ensure the pyramid has at least this many levels, creating new levels and back-filling
    * them from existing data as needed. Can be called at any time during or after writing.
    *
    * @param numLevels desired number of resolution levels (>= current)
    */
   void setMaxResolutionLevel(int numLevels);

   /**
    * Write a caller-supplied image to a specific resolution level, bypassing auto-downsampling.
    * This is the "write lower-resolution data at any point in time" path.
    *
    * @param resolutionLevel 0 = full resolution, 1 = downsampled ×2, etc.
    */
   Future<Void> putImage(Object pixels, String metadataJson, Map<String, Object> axes,
                         boolean rgb, int bitDepth, int imageHeight, int imageWidth,
                         int resolutionLevel);

   /** Get a single image at the given resolution level. */
   OMEZarrImage getImage(Map<String, Object> axes, int resolutionLevel);

   /** Whether an image exists at the given resolution level. */
   boolean hasImage(Map<String, Object> axes, int resolutionLevel);

   /** Essential metadata at the given resolution level. */
   EssentialImageMetadata getEssentialImageMetadata(Map<String, Object> axes, int resolutionLevel);
}
