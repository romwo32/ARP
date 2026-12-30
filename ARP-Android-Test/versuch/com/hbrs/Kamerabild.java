package com.hbrs;

import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.media.Image;

import androidx.camera.core.ImageInfo;
import androidx.camera.core.ImageProxy;

// BildAnalyse ruft an einem Kamerabild nur toBitmap() und close() auf.
final class Kamerabild implements ImageProxy {
    private final int[] pixel;
    private Rect ausschnitt = new Rect(0, 0, Testfeld.BILD_B, Testfeld.BILD_H);

    Kamerabild(int[] pixel) {
        this.pixel = pixel;
    }

    @Override public Bitmap toBitmap() {
        Bitmap bild = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
        bild.setPixels(pixel, 0, getWidth(), 0, 0, getWidth(), getHeight());
        return bild;
    }

    @Override public void close() {}
    @Override public int getWidth() { return Testfeld.BILD_B; }
    @Override public int getHeight() { return Testfeld.BILD_H; }
    @Override public int getFormat() { return PixelFormat.RGBA_8888; }
    @Override public Rect getCropRect() { return ausschnitt; }
    @Override public void setCropRect(Rect rect) {
        ausschnitt = rect == null ? new Rect(0, 0, getWidth(), getHeight()) : new Rect(rect);
    }
    @androidx.camera.core.ExperimentalGetImage
    @Override public Image getImage() { return null; }
    @Override public ImageInfo getImageInfo() { throw new UnsupportedOperationException(); }
    @Override public PlaneProxy[] getPlanes() { throw new UnsupportedOperationException(); }
}
