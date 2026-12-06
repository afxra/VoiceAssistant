package com.voiceassistant.app;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;

public class MusicController {

    private static MediaPlayer mediaPlayer;
    private static long lastPlayedId = -1;

    public interface Callback {
        void onResult(String message);
    }

    public static void playMusic(Context context, Callback callback) {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            callback.onResult("موزیک در حال پخش است.");
            return;
        }
        // ادامه از آخرین موزیک یا اولین موزیک
        if (lastPlayedId != -1) {
            playById(context, lastPlayedId, callback);
        } else {
            playFirst(context, callback);
        }
    }

    public static void playSpecific(Context context, String title, Callback callback) {
        ContentResolver resolver = context.getContentResolver();
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String selection = MediaStore.Audio.Media.TITLE + " LIKE ?";
        String[] args = {"%" + title + "%"};
        String[] projection = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE};

        try (Cursor cursor = resolver.query(uri, projection, selection, args, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                long id = cursor.getLong(0);
                String found = cursor.getString(1);
                playById(context, id, result -> callback.onResult("پخش: " + found));
            } else {
                callback.onResult("موزیکی با این نام پیدا نشد: " + title);
            }
        } catch (Exception e) {
            callback.onResult("خطا در جستجوی موزیک.");
        }
    }

    public static void stopMusic(Callback callback) {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
            callback.onResult("موزیک متوقف شد.");
        } else {
            callback.onResult("موزیکی در حال پخش نیست.");
        }
    }

    private static void playFirst(Context context, Callback callback) {
        ContentResolver resolver = context.getContentResolver();
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE};
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";

        try (Cursor cursor = resolver.query(uri, projection, selection, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                long id = cursor.getLong(0);
                String title = cursor.getString(1);
                playById(context, id, result -> callback.onResult("پخش: " + title));
            } else {
                callback.onResult("هیچ موزیکی در دستگاه پیدا نشد.");
            }
        } catch (Exception e) {
            callback.onResult("خطا در دسترسی به موزیک.");
        }
    }

    private static void playById(Context context, long id, Callback callback) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            Uri songUri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(context, songUri);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                mp.start();
                lastPlayedId = id;
                callback.onResult("موزیک شروع شد.");
            });
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                callback.onResult("خطا در پخش موزیک.");
                return true;
            });
        } catch (Exception e) {
            callback.onResult("خطا در پخش موزیک: " + e.getMessage());
        }
    }
}
