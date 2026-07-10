# Wiring MM-OME-Zarr-Storage into Micro-Manager

MM-OME-Zarr-Storage has no Micro-Manager dependency. To use it as a Micro-Manager acquisition
backend you write a thin adapter that implements `org.micromanager.data.Storage` and delegates
to `OMEZarrStorage`. This adapter lives in the Micro-Manager repository (alongside the existing
`NDTiffAdapter`), not in this library.

A complete, compiling reference implementation — built against small stub interfaces so it needs
no Micro-Manager on the classpath — is in
`src/test/java/org/micromanager/mmomezarr/examples/MmStorageAdapterExample.java`, with an
end-to-end test in the same package. The notes below explain the mapping; the example is the
copy-paste starting point.

## The `Storage` SPI

`org.micromanager.data.Storage` (in `mmstudio`) is what the adapter implements. The relevant
methods and how each maps onto this library:

| `Storage` method | MM-OME-Zarr-Storage call |
| --- | --- |
| `putImage(Image)` | `putImage(pixels, metadataJson, axes, rgb, bitDepth, h, w)` |
| `getImage(Coords)` | `getImage(axes)` → build a `DefaultImage` from `OMEZarrImage` |
| `hasImage(Coords)` | `hasImage(axes)` |
| `getMaxIndex(axis)` / `getAxes()` / `getMaxIndices()` | derive from `getAxesSet()` |
| `getSummaryMetadata()` | parse `getSummaryMetadata()` JSON |
| `getNumImages()` | `getAxesSet().size()` |
| `freeze()` | `finishedWriting()` |
| `close()` | `close()` |

## Coords ⇄ axes map

Micro-Manager `Coords` is `axisName -> non-negative Integer`, and **index 0 is omitted** (an
all-zero image has an empty Coords). Convert both ways treating a missing axis as 0:

```java
Map<String,Object> axes = new LinkedHashMap<>();
for (String axis : coords.getAxes()) {
    axes.put(axis, Math.max(coords.getIndex(axis), 0));
}
```

Standard MM axes are `channel`, `z`, `time`, `position` (see `Coords.CHANNEL` etc.); custom
axes are allowed and pass through unchanged. Map `position` to this library's position axis
(the default axis name is `"position"`, configurable via `OMEZarrStorageConfig.positionAxis`)
so multi-position acquisitions become separate OME-Zarr image groups.

## Metadata as JSON strings

This library takes and returns metadata as opaque JSON **strings**, which is exactly what
Micro-Manager already produces. Convert `SummaryMetadata`/`Metadata` to JSON with
`org.micromanager.internal.propertymap.NonPropertyMapJSONFormats` (via each object's
`toPropertyMap()` / `fromPropertyMap()`), and hand the resulting string to the constructor and
to `putImage`. On read, rebuild `Metadata` from the returned `OMEZarrImage.metadataJson`.

`OMEZarrStorage.setCustomMetadata(key, json)` / `getCustomMetadata(key)` give you a place for
anything outside the OME schema (it is stored under a `micro-manager` namespace in the root
group and never pollutes the OME metadata).

## Lazy creation after SummaryMetadata

As with `NDTiffAdapter`, the store cannot be constructed until summary metadata is available
(it carries pixel dimensions, axis order, channel names, etc.). Subscribe to the Datastore's
`DataProviderHasNewSummaryMetadataEvent` and construct `OMEZarrStorage` in that handler, before
the first `putImage`.

## Pixel types and resolution

Build the `(rgb, bitDepth)` pair from `Image.getNumComponents()` and
`Image.getBytesPerPixel()`. This library supports GRAY8/GRAY16/GRAY32; it closes NDTiff's
GRAY32 gap. Micro-Manager's Datastore is single-resolution, so the adapter only ever uses
resolution level 0 — the pyramid is available to other consumers (viewers, downstream tools)
but the adapter neither writes nor reads levels > 0.

## Registering the backend

To let Micro-Manager choose this backend, add a dataset-type sniff (analogous to
`NDTiffAdapter.isNDTiffDataSet(dir)` — e.g. presence of a `zarr.json` with an OME `multiscales`
or `bioformats2raw.layout` attribute) and wire it into `DefaultDataManager` and
`MMAcquisition.getAppropriateStorage()`.
