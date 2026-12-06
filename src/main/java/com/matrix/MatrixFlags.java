package com.matrix;

/** Estado da Matrix (classe sem imports de cliente, segura em servidor). */
public class MatrixFlags {
    public static volatile boolean clientActive = false;
    public static volatile boolean serverActive = false;

    private MatrixFlags() {}
}
