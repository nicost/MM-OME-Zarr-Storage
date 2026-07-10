package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Reproduces the Explorer usage pattern that triggered a
 * "read outside of the array's domain" error: tiled writes keyed by row/column, the pyramid
 * grown mid-stream via {@link OMEZarrStorage#setMaxResolutionLevel}, then reads at every
 * resolution level (as the tiled viewer's {@code getDisplayImage} does). Uses a non-square,
 * non-power-of-two frame to exercise odd-dimension downsampling at multiple levels.
 */
class TiledPyramidReadTest {

   private static Map<String, Object> tile(int row, int col, int channel) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("row", row);
      a.put("column", col);
      a.put("channel", channel);
      return a;
   }

   @Test
   void readsEveryLevelForEveryTileAfterGrowingPyramid(@TempDir Path dir) throws Exception {
      int w = 100;
      int h = 60;
      int levels = 5;
      OMEZarrStorageConfig cfg = new OMEZarrStorageConfig().numResolutionLevels(1);
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "tiled", null, cfg);

      // Mimic Explorer: write a tile, then bump the max resolution level after each frame.
      for (int row = 0; row < 2; row++) {
         for (int col = 0; col < 2; col++) {
            short[] px = new short[w * h];
            java.util.Arrays.fill(px, (short) (row * 10 + col + 1));
            store.putImage(px, null, tile(row, col, 0), false, 16, h, w).get();
            store.setMaxResolutionLevel(levels);
         }
      }
      store.finishedWriting();

      assertEquals(levels, store.getNumResLevels());

      // Read every tile at every level — this is what the viewer's display path does.
      for (int row = 0; row < 2; row++) {
         for (int col = 0; col < 2; col++) {
            for (int level = 0; level < levels; level++) {
               Map<String, Object> axes = tile(row, col, 0);
               EssentialImageMetadata em = store.getEssentialImageMetadata(axes, level);
               assertNotNull(em, "essential null at level " + level);
               OMEZarrImage img = store.getImage(axes, level);
               assertNotNull(img, "image null at row=" + row + " col=" + col + " level=" + level);
               assertEquals(em.getWidth() * em.getHeight(), ((short[]) img.pix).length,
                     "pixel count mismatch at level " + level);
            }
         }
      }
      store.close();
   }
}
