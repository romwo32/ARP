package com.hbrs;

import android.os.Bundle;

// Für den Start direkt über das App-Symbol auf dem Handy.
public final class TestActivity extends MainActivity2 {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        new Fahrversuch(this);
    }
}
