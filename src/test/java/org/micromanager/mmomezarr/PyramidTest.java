package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PyramidTest {

   private static Map<String, Object> axes(int t) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", t);
      return a;
   }

   private static short[] uniform(int n, int value) {
      short[] px = new short[n];
      java.util.Arrays.fill(px, (short) value);
      return px;
   }

   @Test
   void autoDownsampleWritesAllLevels(@TempDir Path dir) throws Exception {
      int w = 16;
      int h = 16;
      OMEZarrStorageConfig cfg = new OMEZarrStorageConfig().numResolutionLevels(3);
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "pyr", null, cfg);
      store.putImage(uniform(w * h, 42), null, axes(0), false, 16, h, w);
      store.finishedWriting();

      assertEquals(3, store.getNumResLevels());
      // Level 1 = 8x8, level 2 = 4x4; uniform value is preserved by averaging.
      OMEZarrImage l1 = store.getImage(axes(0), 1);
      assertNotNull(l1);
      assertEquals(8 * 8, ((short[]) l1.pix).length);
      assertEquals(42, ((short[]) l1.pix)[0]);
      OMEZarrImage l2 = store.getImage(axes(0), 2);
      assertEquals(4 * 4, ((short[]) l2.pix).length);
      assertEquals(42, ((short[]) l2.pix)[0]);
      store.close();
   }

   @Test
   void explicitLevelWriteBypassesAutoDownsample(@TempDir Path dir) throws Exception {
      int w = 8;
      int h = 8;
      OMEZarrStorageConfig cfg = new OMEZarrStorageConfig()
            .numResolutionLevels(2).autoDownsample(false);
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "explicit", null, cfg);
      store.putImage(uniform(w * h, 100), null, axes(0), false, 16, h, w);
      // Caller supplies its own custom low-res data (value 7, not 100).
      store.putImage(uniform(4 * 4, 7), null, axes(0), false, 16, 4, 4, 1);
      store.finishedWriting();

      assertEquals(100, ((short[]) store.getImage(axes(0), 0).pix)[0]);
      assertEquals(7, ((short[]) store.getImage(axes(0), 1).pix)[0]);
      store.close();
   }

   @Test
   void addLevelsAfterWritingBackfills(@TempDir Path dir) throws Exception {
      int w = 16;
      int h = 16;
      // Start single-level, write data, then grow the pyramid.
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "grow", null, null);
      store.putImage(uniform(w * h, 55), null, axes(0), false, 16, h, w);
      store.putImage(uniform(w * h, 66), null, axes(1), false, 16, h, w);
      store.finishedWriting();
      assertEquals(1, store.getNumResLevels());

      store.setMaxResolutionLevel(3);
      assertEquals(3, store.getNumResLevels());

      assertTrue(store.hasImage(axes(0), 2));
      assertEquals(55, ((short[]) store.getImage(axes(0), 2).pix)[0]);
      assertEquals(66, ((short[]) store.getImage(axes(1), 1).pix)[0]);
      assertEquals(4 * 4, ((short[]) store.getImage(axes(0), 2).pix).length);
      store.close();

      // Metadata should now advertise 3 datasets.
      OMEZarrStorage reopened = OMEZarrStorage.load(dir.resolve("grow.ome.zarr").toString());
      assertEquals(3, reopened.getNumResLevels());
      reopened.close();
   }
}
