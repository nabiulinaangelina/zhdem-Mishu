package com.zhduparnya.app;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

@CapacitorPlugin(name = "MediaExport")
public class MediaExportPlugin extends Plugin {
    @PluginMethod
    public void saveFile(PluginCall call) {
        String encoded = call.getString("data");
        String fileName = call.getString("name");
        String mimeType = call.getString("mimeType", "application/octet-stream");
        if (mimeType.contains(";")) mimeType = mimeType.substring(0, mimeType.indexOf(';')).trim();
        if (encoded == null || encoded.isEmpty() || fileName == null || fileName.isEmpty()) {
            call.reject("Не переданы данные или имя файла.");
            return;
        }

        try {
            byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
            Context context = getContext();
            String savedLocation;
            String savedFolder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, mimeType);
                values.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Жду парня");
                values.put(MediaStore.Downloads.IS_PENDING, 1);

                Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IllegalStateException("Android не создал файл в Загрузках.");

                try {
                    try (OutputStream output = context.getContentResolver().openOutputStream(uri)) {
                        if (output == null) throw new IllegalStateException("Не удалось открыть файл для записи.");
                        output.write(bytes);
                        output.flush();
                    }
                    ContentValues ready = new ContentValues();
                    ready.put(MediaStore.Downloads.IS_PENDING, 0);
                    if (context.getContentResolver().update(uri, ready, null, null) <= 0) {
                        throw new IllegalStateException("Android не завершил сохранение видео.");
                    }
                } catch (Exception error) {
                    context.getContentResolver().delete(uri, null, null);
                    throw error;
                }

                savedLocation = uri.toString();
                savedFolder = "Загрузки/Жду парня";
            } else {
                File externalDownloads = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (externalDownloads == null) throw new IllegalStateException("Папка Загрузки недоступна.");
                File downloads = new File(externalDownloads, "Жду парня");
                if (!downloads.exists() && !downloads.mkdirs()) {
                    throw new IllegalStateException("Не удалось создать папку для видео.");
                }
                File destination = new File(downloads, fileName);
                try (FileOutputStream output = new FileOutputStream(destination)) {
                    output.write(bytes);
                    output.flush();
                }
                savedLocation = destination.getAbsolutePath();
                savedFolder = "Файлы приложения/Загрузки/Жду парня";
            }

            JSObject result = new JSObject();
            result.put("name", fileName);
            result.put("location", savedLocation);
            result.put("folder", savedFolder);
            call.resolve(result);
        } catch (Exception error) {
            call.reject("Не удалось сохранить видео: " + error.getMessage(), error);
        }
    }
}
