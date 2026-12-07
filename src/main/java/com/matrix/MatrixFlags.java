package com.matrix;

/** Estado da Matrix (classe sem imports de cliente, segura em servidor). */
public class MatrixFlags {
    public static volatile boolean clientActive = false;
    public static volatile boolean serverActive = false;
    /** Momento (ms) da última mudança recebida no cliente, para o efeito na tela. */
    public static volatile long changedAt = 0L;

    private MatrixFlags() {}
}
