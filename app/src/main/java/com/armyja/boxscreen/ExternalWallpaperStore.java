package com.armyja.boxscreen;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Persists an optional external-display wallpaper image in a public shared MediaStore path
 * ({@code Pictures/BoxScreen/external_wallpaper.jpg}) so both BoxScreen (without root/hook) and
 * the optional SystemUI hook module can access it cleanly.
 */
final class ExternalWallpaperStore {
    static final String FILE_NAME = "external_wallpaper.jpg";
    static final String RELATIVE_DIR = Environment.DIRECTORY_PICTURES + "/BoxScreen";
    static final String SHARED_FILE_PATH = "/storage/emulated/0/Pictures/BoxScreen/" + FILE_NAME;
    static final String ACTION_WALLPAPER_CHANGED = "com.armyja.boxscreen.ACTION_EXTERNAL_WALLPAPER_CHANGED";
    private static final int MAX_EDGE_PX = 3840;

    private ExternalWallpaperStore() {}

    static boolean hasWallpaper(Context context) {
        if (new File(SHARED_FILE_PATH).isFile()) return true;
        if (context == null) return false;
        ContentResolver resolver = context.getContentResolver();
        try (Cursor cursor = queryExisting(resolver)) {
            return cursor != null && cursor.moveToFirst();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    static void saveFromUri(Context context, Uri sourceUri) throws IOException {
        if (context == null || sourceUri == null) {
            throw new IllegalArgumentException("Missing wallpaper source");
        }
        ContentResolver resolver = context.getContentResolver();
        Bitmap bitmap = decodeNormalizedBitmap(resolver, sourceUri);
        if (bitmap == null) {
            throw new IOException("无法解码所选图片");
        }
        try {
            deleteExisting(resolver);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, FILE_NAME);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= 29) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_DIR);
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
            }
            Uri targetUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (targetUri == null) {
                throw new IOException("无法创建共享壁纸文件");
            }
            boolean committed = false;
            try (OutputStream out = resolver.openOutputStream(targetUri)) {
                if (out == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    throw new IOException("写入外接屏壁纸失败");
                }
                committed = true;
            } finally {
                if (!committed) {
                    resolver.delete(targetUri, null, null);
                } else if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues ready = new ContentValues();
                    ready.put(MediaStore.Images.Media.IS_PENDING, 0);
                    resolver.update(targetUri, ready, null, null);
                }
            }
            notifyChanged(context);
        } finally {
            bitmap.recycle();
        }
    }

    static boolean clear(Context context) {
        if (context == null) return false;
        boolean deleted = deleteExisting(context.getContentResolver());
        File direct = new File(SHARED_FILE_PATH);
        if (direct.isFile() && direct.delete()) deleted = true;
        notifyChanged(context);
        return deleted;
    }

    static void notifyChanged(Context context) {
        Intent intent = new Intent(ACTION_WALLPAPER_CHANGED);
        intent.setPackage("com.android.systemui");
        context.sendBroadcast(intent);
    }

    private static Cursor queryExisting(ContentResolver resolver) {
        if (Build.VERSION.SDK_INT >= 29) {
            return resolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Images.Media._ID},
                    MediaStore.Images.Media.RELATIVE_PATH + "=? AND " + MediaStore.Images.Media.DISPLAY_NAME + "=?",
                    new String[]{RELATIVE_DIR + "/", FILE_NAME},
                    null);
        }
        return resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Images.Media._ID},
                MediaStore.Images.Media.DISPLAY_NAME + "=?",
                new String[]{FILE_NAME},
                null);
    }

    private static boolean deleteExisting(ContentResolver resolver) {
        boolean removed = false;
        try (Cursor cursor = queryExisting(resolver)) {
            while (cursor != null && cursor.moveToNext()) {
                long id = cursor.getLong(0);
                Uri item = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, Long.toString(id));
                if (resolver.delete(item, null, null) > 0) removed = true;
            }
        } catch (RuntimeException ignored) {}
        File direct = new File(SHARED_FILE_PATH);
        if (direct.isFile() && direct.delete()) removed = true;
        return removed;
    }

    private static Bitmap decodeNormalizedBitmap(ContentResolver resolver, Uri sourceUri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(sourceUri)) {
            if (in == null) throw new IOException("无法读取所选图片");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int sampleSize = 1;
        while (bounds.outWidth / sampleSize > MAX_EDGE_PX || bounds.outHeight / sampleSize > MAX_EDGE_PX) {
            sampleSize *= 2;
        }
        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = sampleSize;
        decodeOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded;
        try (InputStream in = resolver.openInputStream(sourceUri)) {
            if (in == null) return null;
            decoded = BitmapFactory.decodeStream(in, null, decodeOpts);
        }
        if (decoded == null) return null;

        int rotation = 0;
        try (InputStream exifIn = resolver.openInputStream(sourceUri)) {
            if (exifIn != null) {
                int orientation = new ExifInterface(exifIn).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (orientation == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
                else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
                else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
            }
        } catch (IOException | RuntimeException ignored) {}

        if (rotation == 0) return decoded;
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (rotated != decoded) decoded.recycle();
        return rotated;
    }
}
