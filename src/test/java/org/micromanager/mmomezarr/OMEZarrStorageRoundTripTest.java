package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OMEZarrStorageRoundTripTest {

   private static Map<String, Object> axes(int t, int c) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", t);
      a.put("channel", c);
      return a;
   }

   private static short[] frame(int w, int h, int value) {
      short[] px = new short[w * h];
      java.util.Arrays.fill(px, (short) value);
      return px;
   }

   @Test
   void writesAndReadsBackAllFrames(@TempDir Path dir) throws Exception {
      int t = 3;
      int c = 2;
      int w = 8;
      int h = 8;
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "rt", "{\"foo\":\"bar\"}", null);
      for (int ti = 0; ti < t; ti++) {
         for (int ci = 0; ci < c; ci++) {
            store.putImage(frame(w, h, ti * 10 + ci),
                  "{\"ElapsedTimeMs\":" + (ti * 100) + "}", axes(ti, ci),
                  false, 16, h, w);
         }
      }
      store.finishedWriting();

      // Read back from the same (finished) instance.
      for (int ti = 0; ti < t; ti++) {
         for (int ci = 0; ci < c; ci++) {
            OMEZarrImage img = store.getImage(axes(ti, ci));
            assertNotNull(img, "missing t=" + ti + " c=" + ci);
            assertArrayEquals(frame(w, h, ti * 10 + ci), (short[]) img.pix);
            assertTrue(img.metadataJson.contains("ElapsedTimeMs"));
         }
      }
      assertEquals(t * c, store.getAxesSet().size());
      assertEquals("{\"foo\":\"bar\"}", store.getSummaryMetadata());
      store.close();

      // Reopen from disk and verify persistence.
      OMEZarrStorage reopened = OMEZarrStorage.load(
            dir.resolve("rt.ome.zarr").toString());
      assertTrue(reopened.hasImage(axes(2, 1)));
      OMEZarrImage img = reopened.getImage(axes(2, 1));
      assertArrayEquals(frame(w, h, 21), (short[]) img.pix);
      EssentialImageMetadata em = reopened.getEssentialImageMetadata(axes(0, 0));
      assertEquals(w, em.getWidth());
      assertEquals(h, em.getHeight());
      assertEquals(16, em.getBitDepth());
      reopened.close();
   }

   @Test
   void missingImageReturnsNull(@TempDir Path dir) throws Exception {
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "miss", null, null);
      store.putImage(frame(4, 4, 5), null, axes(0, 0), false, 16, 4, 4);
      store.finishedWriting();
      assertNull(store.getImage(axes(5, 5)));
      assertFalse(store.hasImage(axes(5, 5)));
      store.close();
   }
}
