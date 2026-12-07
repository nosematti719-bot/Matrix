package com.matrix;

/** Estado da Matrix e da parada de tempo (sem imports de cliente, seguro em servidor). */
public class MatrixFlags {
    /** Visual da Matrix (céu e chuva de código). */
    public static volatile boolean clientActive = false;
    public static volatile boolean serverActive = false;
    /** Tempo parado (ZA WARUDO). */
    public static volatile boolean clientStop = false;
    public static volatile boolean serverStop = false;
    /** Tick do servidor em que o tempo volta sozinho (-1 = sem limite). */
    public static volatile int stopEndTick = -1;
    /** Momento (ms) da última mudança da parada de tempo, para o efeito na tela. */
    public static volatile long changedAt = 0L;

    private MatrixFlags() {}
}
