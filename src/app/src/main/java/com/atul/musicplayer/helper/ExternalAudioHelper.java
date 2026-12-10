package com.atul.musicplayer.helper;

import android.content.Context;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.system.Os;

import com.atul.musicplayer.model.Music;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class ExternalAudioHelper {

    public static Music fromUri(Context context, Uri uri) {
        try {
            String name = nombre(context, uri);
            String path = rutaReal(context, uri);
            if (path == null) path = copiar(context, uri);

            String title = name, artist = "", album = "";
            long duration = 0;
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(path);
                String t = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                if (t != null) title = t;
                artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);
                String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (d != null) duration = Long.parseLong(d);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                r.release();
            }
            return new Music(artist, title, name, album, "", path,
                    0, 0, 0, 0, -1, duration, -1, Uri.EMPTY);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String nombre(Context context, Uri uri) {
        try (Cursor c = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return uri.getLastPathSegment();
    }

    private static String rutaReal(Context context, Uri uri) {
        if ("file".equals(uri.getScheme())) return uri.getPath();
        try (ParcelFileDescriptor fd = context.getContentResolver().openFileDescriptor(uri, "r")) {
            File f = new File(Os.readlink("/proc/self/fd/" + fd.getFd()));
            if (f.isFile() && f.canRead()) return f.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static String copiar(Context context, Uri uri) throws Exception {
        File tmp = new File(context.getCacheDir(), "externo.tmp");
        File dest = new File(context.getCacheDir(), "externo_audio");
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        if (!tmp.renameTo(dest)) throw new Exception("No se pudo guardar");
        return dest.getAbsolutePath();
    }
}
