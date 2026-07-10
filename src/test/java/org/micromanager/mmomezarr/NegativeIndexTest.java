package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The dense-array core addresses planes by non-negative index; a negative axis index (which a
 * caller must map to a non-negative slot itself — the tiled bridge does this for signed
 * row/column coordinates) has no stored plane and must degrade gracefully instead of throwing
 * an out-of-domain error into the display path.
 */
class NegativeIndexTest {

   @Test
   void negativeAxisIndexReadsAsAbsentNotError(@TempDir Path dir) throws Exception {
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "neg", null, null);
      Map<String, Object> at0 = new LinkedHashMap<>();
      at0.put("column", 0);
      store.putImage(new short[]{1, 2, 3, 4}, null, at0, false, 16, 2, 2).get();
      store.finishedWriting();

      Map<String, Object> negative = new LinkedHashMap<>();
      negative.put("column", -1);
      assertFalse(store.hasImage(negative), "negative index should not be reported present");
      assertNull(store.getImage(negative), "negative index should read as absent, not throw");
      // A never-written large index likewise reads as absent rather than throwing.
      Map<String, Object> large = new LinkedHashMap<>();
      large.put("column", 99);
      assertNull(store.getImage(large));
      store.close();
   }
}
