package org.micromanager.mmomezarr.backend;

import dev.zarr.zarrjava.store.FilesystemStore;
import dev.zarr.zarrjava.store.Store;
import dev.zarr.zarrjava.store.StoreHandle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.stream.Stream;

/**
 * A zarr-java {@link Store} that writes every key atomically: data is written to a temporary
 * sibling file and then renamed into place ({@code ATOMIC_MOVE} where supported). This ensures
 * an out-of-process reader concurrently scanning the dataset never observes a half-written
 * chunk or {@code zarr.json} — a requirement for graceful read-while-write.
 *
 * <p>Reads, listing and deletion are delegated to a plain {@link FilesystemStore} rooted at the
 * same path, so file-layout semantics are identical. Only {@code set} is made atomic.
 */
public final class AtomicFilesystemStore implements Store.ListableStore {

   private final Path root;
   private final FilesystemStore delegate;

   public AtomicFilesystemStore(Path root) {
      this.root = root;
      this.delegate = new FilesystemStore(root);
   }

   @Override
   public boolean exists(String[] keys) {
      return delegate.exists(keys);
   }

   @Override
   public ByteBuffer get(String[] keys) {
      return delegate.get(keys);
   }

   @Override
   public ByteBuffer get(String[] keys, long start) {
      return delegate.get(keys, start);
   }

   @Override
   public ByteBuffer get(String[] keys, long start, long end) {
      return delegate.get(keys, start, end);
   }

   @Override
   public void delete(String[] keys) {
      delegate.delete(keys);
   }

   @Override
   public Stream<String> list(String[] keys) {
      return delegate.list(keys);
   }

   @Override
   public StoreHandle resolve(String... keys) {
      // Bind sub-handles to THIS store so their set() calls also go through the atomic path.
      return new StoreHandle(this, keys);
   }

   @Override
   public void set(String[] keys, ByteBuffer value) {
      Path target = pathFor(keys);
      try {
         Files.createDirectories(target.getParent());
         Path tmp = target.resolveSibling(target.getFileName() + ".tmp-"
               + Long.toHexString(System.nanoTime()));
         ByteBuffer dup = value.duplicate();
         try (FileChannel ch = FileChannel.open(tmp,
               StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            while (dup.hasRemaining()) {
               ch.write(dup);
            }
         }
         try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException e) {
         throw new UncheckedIOException("Failed atomic write to " + target, e);
      }
   }

   private Path pathFor(String[] keys) {
      Path p = root;
      for (String key : keys) {
         for (String part : key.split("/")) {
            if (!part.isEmpty()) {
               p = p.resolve(part);
            }
         }
      }
      return p;
   }
}
