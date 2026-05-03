package com.ams;

/**
 * Non-JavaFX launcher class. The shaded fat-jar uses this so JavaFX modules
 * can be put on the classpath without --module-path complaints.
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
