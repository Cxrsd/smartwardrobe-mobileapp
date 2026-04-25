package com.wardrobeai.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

public class ImageUtils {

    private static final int MAX_SIZE = 1024;

    public static String saveImageFromUri(Context context, Uri uri) throws IOException {
        InputStream is = context.getContentResolver().openInputStream(uri);
        if (is == null) throw new IOException("Cannot open URI: " + uri);
        Bitmap bitmap = BitmapFactory.decodeStream(is);
        is.close();
        if (bitmap == null) throw new IOException("Cannot decode image");
        return saveBitmap(context, bitmap);
    }

    public static String saveBitmap(Context context, Bitmap bitmap) throws IOException {
        bitmap = resizeIfNeeded(bitmap, MAX_SIZE);

        File dir = new File(context.getFilesDir(), "images");
        if (!dir.exists()) dir.mkdirs();

        File file = new File(dir, UUID.randomUUID() + ".jpg");
        FileOutputStream fos = new FileOutputStream(file);
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
        fos.flush();
        fos.close();
        return file.getAbsolutePath();
    }

    public static Bitmap loadBitmap(String path) {
        return BitmapFactory.decodeFile(path);
    }

    public static boolean deleteImage(String path) {
        if (path == null) return false;
        File file = new File(path);
        return file.exists() && file.delete();
    }

    private static Bitmap resizeIfNeeded(Bitmap bitmap, int maxSize) {
        int w = bitmap.getWidth(), h = bitmap.getHeight();
        if (w <= maxSize && h <= maxSize) return bitmap;
        float ratio = (float) w / h;
        int nw, nh;
        if (w > h) { nw = maxSize; nh = Math.round(maxSize / ratio); }
        else        { nh = maxSize; nw = Math.round(maxSize * ratio); }
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true);
    }
}
