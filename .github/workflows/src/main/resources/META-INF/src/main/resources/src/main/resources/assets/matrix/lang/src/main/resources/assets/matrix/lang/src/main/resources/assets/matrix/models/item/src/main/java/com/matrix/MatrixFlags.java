package com.matrix;

/** Estado da Matrix no lado do cliente (classe sem imports de cliente, segura em servidor). */
public class MatrixFlags {
    public static volatile boolean clientActive = false;

    private MatrixFlags() {}
}
