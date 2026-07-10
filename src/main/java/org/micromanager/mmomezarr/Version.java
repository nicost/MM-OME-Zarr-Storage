package org.micromanager.mmomezarr;

/**
 * On-disk format version, kept deliberately separate from the library artifact version
 * (following the NDTiffStorage convention). This describes the layout and metadata
 * conventions written by {@link OMEZarrStorage}, not the Maven version of the jar.
 */
public final class Version {

   private Version() { }

   /** OME-NGFF specification version written into {@code multiscales}/{@code omero} blocks. */
   public static final String NGFF_VERSION = "0.5";

   /** Zarr format written (Zarr v3). */
   public static final int ZARR_FORMAT = 3;

   /** Layout/convention version of this library's on-disk output. */
   public static final int MAJOR = 1;
   public static final int MINOR = 0;
}
