package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadDuringWriteTest {

   private static Map<String, Object> axes(int t) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", t);
      return a;
   }

   private static short[] frame(int n, int v) {
      short[] px = new short[n];
      java.util.Arrays.fill(px, (short) v);
      return px;
   }

   @Test
   void readsImagesWhileWritingIsOngoing(@TempDir Path dir) throws Exception {
      int w = 32;
      int h = 32;
      int n = w * h;
      int frames = 200;
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "rdw", null, null);

      AtomicBoolean readerSawData = new AtomicBoolean(false);
      Thread reader = new Thread(() -> {
         for (int i = 0; i < 500; i++) {
            if (store.hasImage(axes(0))) {
               OMEZarrImage img = store.getImage(axes(0));
               if (img != null && img.pix != null) {
                  readerSawData.set(true);
                  return;
               }
            }
            try {
               Thread.sleep(1);
            } catch (InterruptedException e) {
               return;
            }
         }
      });
      reader.start();

      for (int t = 0; t < frames; t++) {
         store.putImage(frame(n, t), null, axes(t), false, 16, h, w);
         // The queue must never exceed its bounded capacity (back-pressure works).
         assertTrue(store.getWritingQueueTaskSize() <= store.getWritingQueueTaskMaxSize());
      }
      reader.join(5000);
      assertTrue(readerSawData.get(), "reader should have observed a frame mid-acquisition");

      store.finishedWriting();
      assertArrayEquals(frame(n, 150), (short[]) store.getImage(axes(150)).pix);
      store.close();
   }

   @Test
   void imageIsReadableImmediatelyAfterQueueing(@TempDir Path dir) throws Exception {
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "immediate", null, null);
      store.putImage(frame(64, 9), "{\"k\":1}", axes(0), false, 16, 8, 8);
      // No finishedWriting() yet: must be served from the write-pending buffer.
      assertTrue(store.hasImage(axes(0)));
      OMEZarrImage img = store.getImage(axes(0));
      assertNotNull(img);
      assertArrayEquals(frame(64, 9), (short[]) img.pix);
      assertNotNull(store.getImageMetadata(axes(0)));
      store.close();
   }
}
